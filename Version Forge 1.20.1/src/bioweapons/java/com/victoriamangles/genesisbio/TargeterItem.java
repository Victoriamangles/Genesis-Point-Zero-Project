package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class TargeterItem extends Item {
    public TargeterItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide && context.getPlayer() != null) {
            BlockPos pos = context.getClickedPos();
            CompoundTag tag = context.getItemInHand().getOrCreateTag();
            tag.putInt("tx", pos.getX());
            tag.putInt("tz", pos.getZ());
            tag.putString("dim", level.dimension().location().toString());
            context.getPlayer().displayClientMessage(Component.translatable("msg.gpz_bioweapons.marked", pos.getX(), pos.getZ()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Markierter Ort, nur in derselben Dimension. */
    @Nullable
    public static BlockPos target(ItemStack stack, Level level) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !level.dimension().location().toString().equals(tag.getString("dim"))) return null;
        return new BlockPos(tag.getInt("tx"), 0, tag.getInt("tz"));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        lines.add(tag == null ? Component.translatable("msg.gpz_bioweapons.unmarked")
                : Component.translatable("msg.gpz_bioweapons.marked", tag.getInt("tx"), tag.getInt("tz")));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Zielgeraet: merkt sich einen Ort
 */
