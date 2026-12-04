package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/** 7 breit, 3 tief; die Rakete liegt in der Mitte. Nur der Teil vorne in der Mitte hält den Inhalt. */
public class WarheadTableBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 20);
    /** 0 leer, 1 Hülle, 2 TNT, 3 Pulver, 4 Stahl, 5 Kampfstoff, 6 fertig, 7 Granatenhülle. */
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 7);
    public static final IntegerProperty AGENT = IntegerProperty.create("agent", 0, 6);
    /** Montage läuft: die Arme arbeiten schnell. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty WORKING =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("working");
    public static final int ANCHOR = 3;
    private static final int WIDTH = 7, PARTS = 21;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 12, 16);

    public WarheadTableBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, ANCHOR)
                .setValue(STAGE, 0).setValue(AGENT, 0).setValue(WORKING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, STAGE, AGENT, WORKING);
    }

    private static BlockPos offset(int part, Direction facing) {
        Rotation rotation = switch (facing) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
        return new BlockPos(part % WIDTH - ANCHOR, 0, part / WIDTH).rotate(rotation);
    }

    private static BlockPos anchor(BlockState state, BlockPos pos) {
        return pos.subtract(offset(state.getValue(PART), state.getValue(FACING)));
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        for (int part = 0; part < PARTS; part++) {
            BlockPos at = context.getClickedPos().offset(offset(part, facing));
            if (!context.getLevel().getWorldBorder().isWithinBounds(at) || !context.getLevel().getBlockState(at).canBeReplaced(context)) {
                if (!context.getLevel().isClientSide && context.getPlayer() != null) {
                    context.getPlayer().displayClientMessage(Component.translatable("msg.gpz_bioweapons.table_space"), true);
                }
                return null;
            }
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        for (int part = 0; part < PARTS; part++) {
            if (part != ANCHOR) level.setBlock(pos.offset(offset(part, state.getValue(FACING))), state.setValue(PART, part), 3);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        BlockPos at = anchor(state, pos);
        if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp
                && level.getBlockEntity(at) instanceof WarheadTableBlockEntity table) {
            net.minecraftforge.network.NetworkHooks.openScreen(sp, table, at);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (state.is(next.getBlock())) {
            super.onRemove(state, level, pos, next, moving);
            return;
        }
        if (level.getBlockEntity(pos) instanceof WarheadTableBlockEntity table) table.drop();
        super.onRemove(state, level, pos, next, moving);
        BlockPos origin = anchor(state, pos);
        for (int part = 0; part < PARTS; part++) {
            BlockPos at = origin.offset(offset(part, state.getValue(FACING)));
            BlockState other = level.getBlockState(at);
            if (other.is(this) && other.getValue(PART) == part && other.getValue(FACING) == state.getValue(FACING)) {
                level.setBlock(at, Blocks.AIR.defaultBlockState(), 35);
            }
        }
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == ANCHOR ? new WarheadTableBlockEntity(pos, state) : null;
    }

    @Override
    @Nullable
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != BioweaponsMod.TABLE_BE.get()) return null;
        return (l, p, s, be) -> ((WarheadTableBlockEntity) be).tick();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Militaerischer Sprengkopf-Montagetisch 7 x 3
 */
