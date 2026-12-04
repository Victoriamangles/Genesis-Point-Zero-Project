package com.victoriamangles.genesis.lab;

import com.victoriamangles.genesis.Consent;
import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.GeneSources;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.core.PathogenDefinitions;
import com.victoriamangles.genesis.core.SampleInfo;
import com.victoriamangles.genesis.pathogen.PathogenManager;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import com.victoriamangles.genesislib.event.PlayerBloodSampleEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Leere Spritze (2.1): Rechtsklick auf Spieler/Mob in 2,5 Blöcken nimmt Blut ab (kostet das Ziel 1 Herz).
 * Schleichen + Rechtsklick in die Luft: eigene Probe. Ergibt blood_sample_player bzw. blood_sample_mob mit Daten.
 */
public class SyringeItem extends Item {

    public static final double RANGE = 2.5;

    public SyringeItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        return draw(sp, sp, stack) ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        if (player.distanceTo(target) > RANGE + target.getBbWidth() / 2) {
            sp.sendSystemMessage(Component.translatable("message.genesis.syringe.too_far"));
            return InteractionResult.FAIL;
        }
        return draw(sp, target, player.getItemInHand(hand)) ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    private boolean draw(ServerPlayer user, LivingEntity target, ItemStack syringe) {
        SampleInfo s = new SampleInfo();
        s.time = user.level().getGameTime();
        String result;
        if (target instanceof ServerPlayer tp) {
            if (tp != user && GenesisConfig.BLOOD_CONSENT.get() && !Consent.check(user, tp, "blood")) return false;
            if (MinecraftForge.EVENT_BUS.post(new PlayerBloodSampleEvent(tp, user))) return false;
            s.source = tp.getGameProfile().getName();
            fillPathogen(tp, s);
            s.history = com.victoriamangles.genesis.pathogen.Records.history(tp);
            result = "blood_sample_player";
        } else {
            ResourceLocation type = ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
            s.mob = type == null ? "" : type.toString();
            s.source = target.getName().getString();
            if (GeneSources.ZOMBIES.contains(s.mob)) s.pathogen = PathogenDefinitions.INFECTED;
            else s.pathogen = com.victoriamangles.genesis.pathogen.MobInfection.firstPathogen(target);
            s.history = com.victoriamangles.genesis.pathogen.Records.history(target);
            s.stage = com.victoriamangles.genesis.pathogen.MobInfection.firstStage(target);
            result = "blood_sample_mob";
        }
        handlingRisk(user, target, s.pathogen);
        target.hurt(user.level().damageSources().playerAttack(user), 2f);
        ItemStack sample = new ItemStack(GenesisMod.ITEM_MAP.get(result).get());
        SampleData.write(sample, s);
        if (!user.getAbilities().instabuild) syringe.shrink(1);
        if (!user.getInventory().add(sample)) user.drop(sample, false);
        user.level().playSound(null, target.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.8f, 1.4f);
        user.sendSystemMessage(Component.translatable("message.genesis.syringe.drawn", target.getDisplayName()));
        return true;
    }

    /** Blutabnahme an Infizierten ohne Handschutz (BioSeal): 10 % Ansteckung des Abnehmenden (Entscheidung 61). */
    private static void handlingRisk(ServerPlayer user, LivingEntity target, String pathogen) {
        if (pathogen.isEmpty() || target == user || user.isCreative()
                || com.victoriamangles.genesis.pathogen.BioSeal.handsProtected(user)
                || user.getRandom().nextFloat() >= com.victoriamangles.genesis.core.BioSealRules.HANDLING_RISK) return;
        if (pathogen.equals(PathogenDefinitions.INFECTED)) {
            com.victoriamangles.genesis.pathogen.ZombieManager.tryInfect(user, 1f, target);
            return;
        }
        com.victoriamangles.genesislib.IPathogen p = com.victoriamangles.genesislib.GenesisRegistries.pathogen(GenesisIds.MODID + ":" + pathogen);
        if (p != null && PathogenManager.stage(user, p.getId().toString()) < 0) PathogenManager.infect(user, p, target);
    }

    /** Erreger mit Vorrang Infiziert > Corona > Herpes (auch latent). */
    static void fillPathogen(ServerPlayer p, SampleInfo s) {
        fillFound(p, s);
        GenesisPlayerData data = PlayerDataEvents.get(p);
        if (data == null || s.pathogen == null || s.pathogen.isEmpty()) return;
        var tag = data.activePathogens.get(GenesisIds.MODID + ":" + s.pathogen);
        if (tag != null) s.strain = com.victoriamangles.genesis.pathogen.Strains.describe(com.victoriamangles.genesis.pathogen.Strains.read(tag)).trim();
    }

    private static void fillFound(ServerPlayer p, SampleInfo s) {
        for (String path : new String[]{PathogenDefinitions.INFECTED, PathogenDefinitions.CORONA}) {
            int st = PathogenManager.stage(p, path);
            if (st >= 0) {
                s.pathogen = path;
                s.stage = st;
                return;
            }
        }
        GenesisPlayerData d = PlayerDataEvents.get(p);
        if (d != null && d.herpesPresent) {
            s.pathogen = PathogenDefinitions.HERPES;
            s.stage = d.herpesOutbreakStage;
        }
        // sonst der erste Daten-Erreger, den der Spieler trägt
        if (s.pathogen == null || s.pathogen.isEmpty()) if (d != null) for (String id : d.activePathogens.keySet()) {
            if (com.victoriamangles.genesislib.GenesisRegistries.pathogen(id) instanceof com.victoriamangles.genesis.pathogen.DataPathogen dp) {
                s.pathogen = dp.def().path();
                s.stage = PathogenManager.stage(p, id);
                break;
            }
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Leere Spritze – Blutabnahme bei Spielern und Mobs (1.20.1)
 */
