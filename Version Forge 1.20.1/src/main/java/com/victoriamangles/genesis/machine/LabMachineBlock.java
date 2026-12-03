package com.victoriamangles.genesis.machine;

import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.LabRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

/** Inkubator, DNA Analyser und DNA Breeder (3.2–3.4): gemeinsamer Block, die Maschine bestimmt das Verhalten. */
public class LabMachineBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public final LabRecipes.Machine machine;

    public LabMachineBlock(Properties props, LabRecipes.Machine machine) {
        super(props);
        this.machine = machine;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CentrifugeBlock.ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, CentrifugeBlock.ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LabMachineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != GenesisMod.LAB_MACHINE_BE.get()) return null;
        return (lvl, pos, st, be) -> ((LabMachineBlockEntity) be).serverTick();
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        // Desinfector: schleichend mit leerer Hand = 5 Min. Händedesinfektion (3.5, Entscheidung 71)
        if (machine == LabRecipes.Machine.DESINFECTOR && player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) {
            GenesisPlayerData d = PlayerDataEvents.get(player);
            if (d != null) {
                d.disinfectionExpiry = level.getGameTime() + 6000;
                player.sendSystemMessage(Component.translatable("message.genesis.soap.disinfected"));
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.8f, 1.3f);
            }
            return InteractionResult.CONSUME;
        }
        if (level.getBlockEntity(pos) instanceof LabMachineBlockEntity be && player instanceof ServerPlayer sp)
            NetworkHooks.openScreen(sp, be, buf -> buf.writeVarInt(machine.ordinal()));
        return InteractionResult.CONSUME;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof LabMachineBlockEntity be)
            for (int i = 0; i < be.items.getSlots(); i++) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), be.items.getStackInSlot(i));
        super.onRemove(state, level, pos, newState, moved);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Gemeinsamer Block für Inkubator, DNA Analyser und DNA Breeder (1.20.1)
 */
