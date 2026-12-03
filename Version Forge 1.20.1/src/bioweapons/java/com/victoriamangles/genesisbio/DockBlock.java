package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fluids.FluidUtil;

/**
 * Wird wie das Terminal vorne an eine Anlage gebaut (die Vorderseite zeigt weg vom Silo). Steht dort keine
 * Anlage, schaut es zum Spieler; der Tank darf auch frei stehen.
 */
public class DockBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public enum Kind { TANK, ENERGY, ITEM, FLUID }

    public final Kind kind;

    /** vorne hängt etwas dran: dann schließt ein Stutzen die halbe Blocktiefe bis zur Blockgrenze */
    public static final BooleanProperty CONNECTED = BooleanProperty.create("connected");

    public DockBlock(Properties props, Kind kind) {
        super(props);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CONNECTED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, CONNECTED); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction own = context.getHorizontalDirection().getOpposite();
        for (Direction facing : new Direction[] {own, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            if (TerminalBlock.silo(context.getLevel(), context.getClickedPos(), facing) != null) {
                return connect(defaultBlockState().setValue(FACING, facing), context.getLevel(), context.getClickedPos());
            }
        }
        return connect(defaultBlockState().setValue(FACING, own), context.getLevel(), context.getClickedPos());
    }

    private static BlockState connect(BlockState state, BlockGetter level, BlockPos pos) {
        return state.setValue(CONNECTED, level.getBlockEntity(pos.relative(state.getValue(FACING))) != null);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
        return side == state.getValue(FACING) ? connect(state, level, pos) : state;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        VoxelShape body = switch (facing) {
            case SOUTH -> Block.box(0, 0, 0, 16, 16, 8);
            case EAST -> Block.box(0, 0, 0, 8, 16, 16);
            case WEST -> Block.box(8, 0, 0, 16, 16, 16);
            default -> Block.box(0, 0, 8, 16, 16, 16);
        };
        if (!state.getValue(CONNECTED)) return body;
        VoxelShape neck = switch (facing) {
            case SOUTH -> Block.box(5, 5, 8, 11, 11, 16);
            case EAST -> Block.box(8, 5, 5, 16, 11, 11);
            case WEST -> Block.box(0, 5, 5, 8, 11, 11);
            default -> Block.box(5, 5, 0, 11, 11, 8);
        };
        return Shapes.or(body, neck);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return kind == Kind.TANK ? new FuelTankBlockEntity(pos, state) : new PortBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || kind != Kind.ITEM) return null;
        return (l, p, s, be) -> {
            if (be instanceof PortBlockEntity port) port.pull();
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FuelTankBlockEntity tank)) return InteractionResult.PASS;
        if (player.getItemInHand(hand).is(BioweaponsMod.TEST_CELL.get())) {
            if (!level.isClientSide) tank.fill();
        } else if (FluidUtil.interactWithFluidHandler(player, hand, tank.tank)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("msg.gpz_bioweapons.tank",
                    String.format(java.util.Locale.GERMANY, "%,d", tank.tank.getFluidAmount()),
                    String.format(java.util.Locale.GERMANY, "%,d", FuelTankBlockEntity.CAPACITY)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Anschluesse vor dem Silo: Tank und Ports
 */
