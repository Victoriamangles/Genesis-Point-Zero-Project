package com.victoriamangles.genesis.lab;

import com.victoriamangles.genesis.Consent;
import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.GeneSources;
import com.victoriamangles.genesis.core.PathogenDefinitions;
import com.victoriamangles.genesis.core.SampleInfo;
import com.victoriamangles.genesis.pathogen.MobInfection;
import net.minecraft.network.chat.Component;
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
import net.minecraftforge.registries.ForgeRegistries;

/** Abstrichtupfer bzw. Probenbecher: Rechtsklick auf ein Wesen, Schleichen + Rechtsklick für die eigene Probe. */
public class SwabItem extends Item {

    private final String result;

    public SwabItem(Properties props, String result) {
        super(props);
        this.result = result;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer sp) take(sp, sp, stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) take(sp, target, player.getItemInHand(hand));
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    private void take(ServerPlayer user, LivingEntity target, ItemStack stack) {
        SampleInfo s = new SampleInfo();
        s.time = user.level().getGameTime();
        if (target instanceof ServerPlayer tp) {
            if (tp != user && GenesisConfig.BLOOD_CONSENT.get() && !Consent.check(user, tp, "blood")) return;
            s.source = tp.getGameProfile().getName();
            SyringeItem.fillPathogen(tp, s);
        } else {
            var type = ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
            s.mob = type == null ? "" : type.toString();
            s.source = target.getName().getString();
            s.pathogen = GeneSources.ZOMBIES.contains(s.mob) ? PathogenDefinitions.INFECTED : MobInfection.firstPathogen(target);
            s.stage = MobInfection.firstStage(target);
        }
        ItemStack sample = new ItemStack(GenesisMod.ITEM_MAP.get(result).get());
        SampleData.write(sample, s);
        if (!user.isCreative()) stack.shrink(1);
        if (!user.getInventory().add(sample)) user.drop(sample, false);
        user.level().playSound(null, target.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.6f, 1.6f);
        user.sendSystemMessage(Component.translatable("message.genesis." + result + ".taken", target.getDisplayName()));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Abstrich und Stuhlprobe (1.20.1)
 */
