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
        if (level.isClientSide() || type != GenesisMod.LAB_MACHINE_BE.get()) return null;
        return (lvl, pos, st, be) -> ((LabMachineBlockEntity) be).serverTick();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // Desinfector: schleichend mit leerer Hand = 5 Min. Händedesinfektion (3.5, Entscheidung 71)
        if (machine == LabRecipes.Machine.DESINFECTOR && player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) {
            GenesisPlayerData d = level.isClientSide() ? null : PlayerDataEvents.get(player);
            if (d != null && player instanceof ServerPlayer sp) {
                d.disinfectionExpiry = level.getGameTime() + 6000;
                sp.sendSystemMessage(Component.translatable("message.genesis.soap.disinfected"));
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.8f, 1.3f);
            }
            return InteractionResult.SUCCESS;
        }
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof LabMachineBlockEntity be && player instanceof ServerPlayer sp)
            sp.openMenu(be, buf -> buf.writeVarInt(machine.ordinal()));
        return InteractionResult.SUCCESS;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Gemeinsamer Block für Inkubator, DNA Analyser und DNA Breeder (26.3)
 */
