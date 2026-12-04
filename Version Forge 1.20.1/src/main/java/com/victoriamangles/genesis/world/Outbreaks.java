package com.victoriamangles.genesis.world;

import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.pathogen.DiagnosticItem;
import com.victoriamangles.genesis.pathogen.ThermometerItem;
import net.minecraft.world.entity.LivingEntity;
import com.victoriamangles.genesis.pathogen.MobInfection;
import com.victoriamangles.genesis.pathogen.PathogenManager;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IPathogen;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/** Dorfausbrüche, das Behandeln kranker Dorfbewohner und die zugehörigen Fortschritte. */
public final class Outbreaks {

    private Outbreaks() {}

    private static final String[] DISEASES = {"influenza", "measles", "diphtheria", "tuberculosis"};

    /** Alle 5 Minuten je Spieler: steht er in einem Dorf, kann dort eine Krankheit ausbrechen. */
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.tickCount % 6000 != 0) return;
        if (p.isSpectator() || p.getRandom().nextDouble() >= GenesisConfig.OUTBREAK_CHANCE.get()) return;
        List<Villager> villagers = p.level().getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(48));
        if (villagers.size() < 4 || villagers.stream().anyMatch(v -> !MobInfection.firstPathogen(v).isEmpty())) return;
        IPathogen disease = GenesisRegistries.pathogen(GenesisIds.MODID + ":" + DISEASES[p.getRandom().nextInt(DISEASES.length)]);
        if (disease != null && MobInfection.infect(villagers.get(p.getRandom().nextInt(villagers.size())), disease, null))
            p.sendSystemMessage(Component.translatable("message.genesis.outbreak").withStyle(ChatFormatting.GOLD));
    }

    /** Rechtsklick mit passendem Medikament auf einen kranken Dorfbewohner heilt ihn (vor dem Handelsfenster). */
    @SubscribeEvent
    public static void treat(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Villager v) || !(event.getEntity() instanceof ServerPlayer p)) return;
        ItemStack stack = event.getItemStack();
        CompoundTag root = v.getPersistentData().getCompound("genesis_pathogens");
        for (String id : new ArrayList<>(root.getAllKeys())) {
            IPathogen disease = GenesisRegistries.pathogen(id);
            if (disease == null || !disease.canHeal(v, PathogenManager.read(root.getCompound(id)).stage, stack)) continue;
            root.remove(id);
            v.getPersistentData().put("genesis_pathogens", root);
            if (!p.isCreative()) stack.shrink(1);
            p.sendSystemMessage(Component.translatable("message.genesis.villager_cured").withStyle(ChatFormatting.GREEN));
            v.playSound(SoundEvents.VILLAGER_YES, 1f, 1f);
            award(p, "world/healer");
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }
    }

    /** Messgeräte gehen vor: sonst öffnet sich erst das Handelsfenster, oder das Tier setzt sich bzw. wird geritten. */
    @SubscribeEvent
    public static void examine(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!(event.getTarget() instanceof LivingEntity target) || !(stack.getItem() instanceof ThermometerItem || stack.getItem() instanceof DiagnosticItem
                || stack.getItem() instanceof com.victoriamangles.genesis.lab.SwabItem || stack.getItem() instanceof com.victoriamangles.genesis.pathogen.PatientFileItem
                || stack.getItem() instanceof com.victoriamangles.genesis.pathogen.IsolationItem)) return;
        stack.getItem().interactLivingEntity(stack, event.getEntity(), target, event.getHand());
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void trade(TradeWithVillagerEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && event.getAbstractVillager() instanceof Villager v
                && v.getVillagerData().getProfession() == Doctor.PROFESSION.get()) award(p, "world/doctor");
    }

    private static void award(ServerPlayer p, String path) {
        Advancement a = p.server.getAdvancements().getAdvancement(ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, path));
        if (a != null) p.getAdvancements().award(a, "has");
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Dorfausbrueche, Behandlung von Dorfbewohnern, Welt-Fortschritte (1.20.1)
 */
