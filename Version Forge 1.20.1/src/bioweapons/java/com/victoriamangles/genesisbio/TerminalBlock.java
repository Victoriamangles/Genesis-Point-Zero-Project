package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/** Wird vorne an eine Anlage gebaut und bedient alle damit verbundenen. Redstone startet die angewählten. */
public class TerminalBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public TerminalBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    /** Die Anlage hinter dem Terminal (Position ihrer Datenzelle), oder null. */
    @Nullable
    public static BlockPos silo(BlockGetter level, BlockPos pos, Direction facing) {
        BlockPos behind = pos.relative(facing.getOpposite());
        BlockState state = level.getBlockState(behind);
        // nur die untere vordere Reihe, und das Terminal muss auf der Vorderseite stehen
        if (!state.is(BioweaponsMod.STATION.get()) || state.getValue(LaunchStationBlock.FACING) != facing
                || state.getValue(LaunchStationBlock.CELL) >= SiloLayout.WIDTH) return null;
        return LaunchStationBlock.terminal(state, behind);
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction own = context.getHorizontalDirection().getOpposite();
        for (Direction facing : new Direction[] {own, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            if (silo(context.getLevel(), context.getClickedPos(), facing) != null) return defaultBlockState().setValue(FACING, facing);
        }
        if (!context.getLevel().isClientSide && context.getPlayer() != null) {
            context.getPlayer().displayClientMessage(Component.translatable("msg.gpz_bioweapons.needs_silo"), true);
        }
        return null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new TerminalBlockEntity(pos, state); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof TerminalBlockEntity terminal) {
            if (silo(level, pos, state.getValue(FACING)) == null) {
                player.displayClientMessage(Component.translatable("msg.gpz_bioweapons.needs_silo"), true);
            } else if (player.getItemInHand(hand).is(BioweaponsMod.TEST_CELL.get())) {
                player.displayClientMessage(Component.translatable("msg.gpz_bioweapons.filled_all", terminal.fillAll()), true);
            } else {
                NetworkHooks.openScreen(sp, terminal, buf -> {
                    buf.writeBlockPos(pos);
                    buf.writeInt(terminal.x());
                    buf.writeInt(terminal.z());
                });
                terminal.send(sp);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TerminalBlockEntity terminal) {
            terminal.redstone(level.hasNeighborSignal(pos));
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof TerminalBlockEntity terminal) {
            Containers.dropContents(level, pos, terminal.items);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    @SuppressWarnings("unchecked")
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != BioweaponsMod.TERMINAL_BE.get()) return null;
        return (l, p, s, be) -> ((TerminalBlockEntity) be).tick();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case EAST -> Block.box(0, 0, 0, 14, 16, 16);
            case SOUTH -> Block.box(0, 0, 0, 16, 16, 14);
            case WEST -> Block.box(2, 0, 0, 16, 16, 16);
            default -> Block.box(0, 0, 2, 16, 16, 16);
        };
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Start-Terminal: bedient den Verbund dahinter
 */
