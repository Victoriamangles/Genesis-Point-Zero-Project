package com.victoriamangles.genesis.machine;

import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.BioagentRules;
import com.victoriamangles.genesis.lab.SampleData;
import com.victoriamangles.genesis.pathogen.Bioagents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bioagent Dispenser (2.6): Werfer-Block (Vanilla-Redstone-Logik, 3×3-Inventar), schießt nur Kampfstoff-Pfeile
 * geradeaus in Blickrichtung. Trichter füllen nur Kampfstoff-Pfeile ein (Entscheidung 67).
 */
public final class BioagentDispenser {

    private BioagentDispenser() {}

    public static boolean accepts(ItemStack stack) {
        BioagentRules.Bioagent b = BioagentRules.parse(SampleData.path(stack));
        return b != null && b.form() == BioagentRules.Form.ARROW;
    }

    public static class Block extends DispenserBlock {
        public Block(Properties props) { super(props); }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Entity(pos, state);
        }

        @Override
        protected void dispenseFrom(ServerLevel level, BlockState state, BlockPos pos) {
            if (!(level.getBlockEntity(pos) instanceof Entity be)) return;
            int slot = be.getRandomSlot(level.getRandom());
            ItemStack stack = slot < 0 ? ItemStack.EMPTY : be.getItem(slot);
            BioagentRules.Bioagent b = BioagentRules.parse(SampleData.path(stack));
            if (b == null || b.form() != BioagentRules.Form.ARROW) {
                level.levelEvent(1001, pos, 0); // Klick: leer oder falsches Item
                return;
            }
            Direction d = state.getValue(FACING);
            Arrow a = new Arrow(level, pos.getX() + 0.5 + d.getStepX() * 0.7, pos.getY() + 0.5 + d.getStepY() * 0.7, pos.getZ() + 0.5 + d.getStepZ() * 0.7, stack.copyWithCount(1), null);
            a.pickup = AbstractArrow.Pickup.DISALLOWED;
            a.shoot(d.getStepX(), d.getStepY(), d.getStepZ(), 1.6f, 1f);
            Bioagents.mark(a, b.pathogen());
            level.addFreshEntity(a);
            stack.shrink(1);
            be.setChanged();
            level.levelEvent(1002, pos, 0); // Abschuss-Geräusch
        }
    }

    public static class Entity extends DispenserBlockEntity {
        public Entity(BlockPos pos, BlockState state) {
            super(GenesisMod.BIOAGENT_DISPENSER_BE.get(), pos, state);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return accepts(stack);
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.genesis.bioagent_dispenser");
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Bioagent Dispenser: Werfer für Kampfstoff-Pfeile (26.3)
 */
