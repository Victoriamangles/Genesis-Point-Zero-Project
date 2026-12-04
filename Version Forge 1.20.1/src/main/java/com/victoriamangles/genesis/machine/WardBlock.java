package com.victoriamangles.genesis.machine;

import com.victoriamangles.genesis.player.PlayerDataEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Laborgeräte ohne eigenes Menü: Mikroskope, Probentisch, Krankenbett. */
public class WardBlock extends HorizontalDirectionalBlock {

    private final String id;

    public WardBlock(Properties props, String id) {
        super(props);
        this.id = id;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (id) {
            case "hospital_bed" -> Block.box(0, 0, 0, 16, 9, 16);
            case "microscope" -> Block.box(3, 0, 3, 13, 15, 13);
            case "prep_table" -> Block.box(0, 0, 0, 16, 14, 16);
            default -> Block.box(1, 0, 1, 15, 16, 15);
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (id.equals("microscope") || id.equals("electron_microscope")) {
            if (level.isClientSide) {
                ItemStack stack = player.getMainHandItem().copy();
                boolean electron = id.equals("electron_microscope");
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.victoriamangles.genesis.client.MicroscopeScreen.open(stack, electron));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (Assays.handles(id)) {
            if (!Assays.ready(id, player)) {
                if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.genesis.assay." + id), false);
            } else if (level.isClientSide) {
                ItemStack stack = player.getMainHandItem().copy();
                String device = id;
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.victoriamangles.genesis.client.MicroscopeScreen.openAssay(stack, device));
            } else {
                // Erbgut-Nachweise gehen an die Meldestelle
                var sample = com.victoriamangles.genesis.lab.SampleData.read(player.getMainHandItem());
                String material = Assays.material(id, com.victoriamangles.genesis.lab.SampleData.path(player.getMainHandItem()));
                if (!id.equals("elisa_reader") && !sample.pathogen.isEmpty() && com.victoriamangles.genesis.core.Diagnostics.pcr(material, sample.pathogen))
                    com.victoriamangles.genesis.world.Surveillance.report((net.minecraft.server.level.ServerLevel) level, sample.pathogen, sample.source, pos);
                if (!player.isCreative()) player.getOffhandItem().shrink(1);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (id.equals("hospital_bed")) rest(level, p);
        else if (id.equals("prep_table")) PrepTable.prepare(p);
        else if (id.equals("health_office")) com.victoriamangles.genesis.world.Surveillance.show(p);
        return InteractionResult.CONSUME;
    }

    /** Pflege lindert, heilt aber nicht. */
    private void rest(Level level, ServerPlayer p) {
        if (p.getCooldowns().isOnCooldown(asItem())) return;
        p.getCooldowns().addCooldown(asItem(), 1200);
        var d = PlayerDataEvents.get(p);
        if (d != null) d.symptomsSuppressedExpiry = level.getGameTime() + 6000;
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 0));
        p.removeEffect(MobEffects.WEAKNESS);
        p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        p.sendSystemMessage(Component.translatable("message.genesis.bed.rest"));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Mikroskope, Probentisch und Krankenbett (1.20.1)
 */
