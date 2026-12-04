package com.victoriamangles.genesis.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Impfstoff-Kühlschrank: 27 Lagerplätze. */
public class VaccineFridgeBlock extends WardBlock implements EntityBlock {

    public VaccineFridgeBlock(Properties props) {
        super(props, "vaccine_fridge");
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VaccineFridgeBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer p && level.getBlockEntity(pos) instanceof VaccineFridgeBlockEntity fridge) p.openMenu(fridge);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof VaccineFridgeBlockEntity fridge)
            Containers.dropContents(level, pos, fridge.items);
        super.onRemove(state, level, pos, newState, moving);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Impfstoff-Kühlschrank (1.20.1)
 */
