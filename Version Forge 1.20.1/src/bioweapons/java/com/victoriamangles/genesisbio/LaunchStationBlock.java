package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Startanlage 3 breit, 3 tief, 5 hoch. Ein Gegenstand baut alles auf; die vordere mittlere Zelle hält
 * Inventar und Strom. Bedient wird über ein eigenes Terminal davor. Wird ein Teil abgebaut, verschwindet die ganze Anlage.
 */
public class LaunchStationBlock extends BaseEntityBlock {

    public static final IntegerProperty CELL = IntegerProperty.create("cell", 0,
            SiloLayout.WIDTH * SiloLayout.DEPTH * SiloLayout.HEIGHT - 1);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Rakete in der Anlage: 0 keine, sonst die Sorte (siehe {@link BioRocket#agentOf}). */
    public static final IntegerProperty AGENT = IntegerProperty.create("agent", 0, 12);

    /** 0 = Einzelanlage, sonst Teil eines Großsilos: 1 + Seitenwand + 2 * Stirnwand + 4 * Tor. */
    public static final IntegerProperty MERGE = IntegerProperty.create("merge", 0, 8);

    public LaunchStationBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(CELL, SiloLayout.TERMINAL)
                .setValue(FACING, Direction.NORTH).setValue(AGENT, 0).setValue(MERGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CELL, FACING, AGENT, MERGE);
    }

    private static Rotation rotation(Direction facing) {
        return switch (facing) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** Lage einer Zelle, vom Terminal aus gesehen. */
    public static BlockPos offset(int cell, Direction facing) {
        int x = cell % SiloLayout.WIDTH;
        int z = cell / SiloLayout.WIDTH % SiloLayout.DEPTH;
        int y = cell / (SiloLayout.WIDTH * SiloLayout.DEPTH);
        return new BlockPos(x - 1, y, z).rotate(rotation(facing));
    }

    public static BlockPos terminal(BlockState state, BlockPos pos) {
        return pos.subtract(offset(state.getValue(CELL), state.getValue(FACING)));
    }

    /** Mitte der Startfläche, auf Höhe des Terminals. */
    public static BlockPos padCentre(BlockState terminal, BlockPos pos) {
        return pos.offset(new BlockPos(0, 0, 1).rotate(rotation(terminal.getValue(FACING))));
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        Level level = context.getLevel();
        for (int cell : SiloLayout.CELLS) {
            BlockPos at = context.getClickedPos().offset(offset(cell, facing));
            if (level.isOutsideBuildHeight(at) || !level.getWorldBorder().isWithinBounds(at)
                    || !level.getBlockState(at).canBeReplaced(context)) {
                if (!level.isClientSide && context.getPlayer() != null) {
                    context.getPlayer().displayClientMessage(Component.translatable("msg.gpz_bioweapons.no_space"), true);
                }
                return null;
            }
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        SiloMerge.changed(level, padCentre(state, pos));
        for (int cell : SiloLayout.CELLS) {
            if (cell != SiloLayout.TERMINAL) {
                level.setBlock(pos.offset(offset(cell, state.getValue(FACING))), state.setValue(CELL, cell), 3);
            }
        }
    }

    /** Auch ohne Spieler gesetzt (WorldEdit, Befehle): den Verbund neu prüfen, sonst bleiben alte Wände stehen. */
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!old.is(this) && state.getValue(CELL) == SiloLayout.TERMINAL) SiloMerge.changed(level, padCentre(state, pos));
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (state.getValue(CELL) == SiloLayout.TERMINAL
                    && level.getBlockEntity(pos) instanceof LaunchStationBlockEntity be) {
                Containers.dropContents(level, pos, be.items);
            }
            if (state.getValue(CELL) == SiloLayout.TERMINAL) {
                // die Nachbarn prüfen, ob ihr Großsilo noch vollständig ist
                BlockPos centre = padCentre(state, pos);
                for (Direction d : Direction.Plane.HORIZONTAL) SiloMerge.changed(level, centre.relative(d, SiloLayout.WIDTH));
            }
            super.onRemove(state, level, pos, next, moving);
            BlockPos origin = terminal(state, pos);
            Direction facing = state.getValue(FACING);
            for (int cell : SiloLayout.CELLS) {
                BlockPos at = origin.offset(offset(cell, facing));
                BlockState other = level.getBlockState(at);
                if (other.is(this) && other.getValue(CELL) == cell && other.getValue(FACING) == facing) {
                    level.setBlock(at, Blocks.AIR.defaultBlockState(), 35);
                }
            }
            return;
        }
        super.onRemove(state, level, pos, next, moving);
    }

    /** Beladen von Hand und Test-Energiezelle; bedient wird die Anlage an einem Terminal davor. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        boolean testCell = held.is(BioweaponsMod.TEST_CELL.get());
        boolean ammo = LaunchStationBlockEntity.isWarhead(held);
        if (!testCell && !ammo) {
            if (!level.isClientSide && hand == InteractionHand.MAIN_HAND && held.isEmpty()) {
                player.displayClientMessage(Component.translatable("msg.gpz_bioweapons.use_terminal"), true);
            }
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && level.getBlockEntity(terminal(state, pos)) instanceof LaunchStationBlockEntity be) {
            if (testCell) {
                for (SiloGroup.Member m : SiloGroup.members(level, be, state.getValue(FACING))) m.silo().fill();
                player.displayClientMessage(Component.translatable("msg.gpz_bioweapons.filled", LaunchStationBlockEntity.ENERGY_PER_LAUNCH), true);
            } else {
                be.insert(held, player.getAbilities().instabuild);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(MERGE) > 0) return mergedShape(state);
        double[] b = SiloLayout.BOUNDS.get(state.getValue(CELL));
        return b == null ? Shapes.empty() : turned(state.getValue(FACING), b);
    }

    /** Boden und Außenmauern des Großsilos. */
    private static VoxelShape mergedShape(BlockState state) {
        int cell = state.getValue(CELL), bits = state.getValue(MERGE) - 1;
        int x = cell % SiloLayout.WIDTH, z = cell / SiloLayout.WIDTH % SiloLayout.DEPTH;
        int base = cell / (SiloLayout.WIDTH * SiloLayout.DEPTH) * 16;
        Direction facing = state.getValue(FACING);
        VoxelShape shape = base == 0 ? Block.box(0, 0, 0, 16, 7, 16) : Shapes.empty();
        if ((bits & 1) != 0) {
            double top = Math.min(16, 59 - base);
            if (top > 0) shape = Shapes.or(shape, turned(facing, x == 0 ? new double[] {0, 0, 0, 9, top, 16} : new double[] {7, 0, 0, 16, top, 16}));
        }
        if ((bits & 2) != 0) {
            double top = Math.min(16, (z == 0 ? 23 : 59) - base);
            if (top > 0) shape = Shapes.or(shape, turned(facing, z == 0 ? new double[] {0, 0, 0, 16, top, 9} : new double[] {0, 0, 7, 16, top, 16}));
        }
        return shape;
    }

    private static VoxelShape turned(Direction facing, double[] b) {
        return switch (facing) {
            case EAST -> Block.box(16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]);
            case SOUTH -> Block.box(16 - b[3], b[1], 16 - b[5], 16 - b[0], b[4], 16 - b[2]);
            case WEST -> Block.box(b[2], b[1], 16 - b[3], b[5], b[4], 16 - b[0]);
            default -> Block.box(b[0], b[1], b[2], b[3], b[4], b[5]);
        };
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) { return true; }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1f; }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new LaunchStationBlockEntity(pos, state); }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || state.getValue(CELL) != SiloLayout.TERMINAL) return null;
        return createTickerHelper(type, BioweaponsMod.STATION_BE.get(), (l, p, s, be) -> be.tick());
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Mehrblock der Startanlage
 */
