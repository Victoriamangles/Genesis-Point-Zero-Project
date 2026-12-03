package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class MasterTerminalBlock extends TerminalBlock implements EntityBlock {

    public MasterTerminalBlock(Properties p) { super(p); }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MasterTerminalBlockEntity(pos, state); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof MasterTerminalBlockEntity master) {
            if (silo(level, pos, state.getValue(FACING)) == null) {
                player.displayClientMessage(Component.translatable("msg.gpz_bioweapons.needs_silo"), true);
            } else if (player.getItemInHand(hand).is(BioweaponsMod.TEST_CELL.get())) {
                int n = master.fillAll();
                player.displayClientMessage(Component.translatable("msg.gpz_bioweapons.filled_all", n), true);
            } else {
                master.send(sp, true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MasterTerminalBlockEntity master) {
            master.redstone(level.hasNeighborSignal(pos));
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Master-Terminal: steuert alle verbundenen Anlagen
 */
