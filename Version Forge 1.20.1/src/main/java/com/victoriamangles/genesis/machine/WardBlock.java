package com.victoriamangles.genesis.machine;

import com.victoriamangles.genesis.core.SampleInfo;
import com.victoriamangles.genesis.lab.SampleData;
import com.victoriamangles.genesis.pathogen.DataPathogen;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import com.victoriamangles.genesislib.GenesisRegistries;
import net.minecraft.ChatFormatting;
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

/** Mikroskop (Proben ansehen) und Krankenbett (Ruhe und Pflege). */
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
            default -> Block.box(1, 0, 1, 15, 16, 15);
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (id.equals("hospital_bed")) rest(level, p);
        else look(p, p.getItemInHand(hand));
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

    /** Lichtmikroskop: Bakterien, Pilze und Parasiten sind sichtbar, Viren sind dafür zu klein. */
    private void look(ServerPlayer p, ItemStack stack) {
        String item = SampleData.path(stack);
        if (item == null || !item.startsWith("blood_sample")) {
            p.sendSystemMessage(Component.translatable("message.genesis.microscope.need_sample"));
            return;
        }
        SampleInfo s = SampleData.read(stack);
        if (s.healthy()) {
            p.sendSystemMessage(Component.translatable("message.genesis.microscope.clean").withStyle(ChatFormatting.GREEN));
            return;
        }
        String path = s.pathogen.substring(s.pathogen.indexOf(':') + 1);
        if (!(GenesisRegistries.pathogen("genesis:" + path) instanceof DataPathogen data) || data.kind().equals("virus")) {
            p.sendSystemMessage(Component.translatable("message.genesis.microscope.too_small").withStyle(ChatFormatting.YELLOW));
            return;
        }
        p.sendSystemMessage(Component.translatable("message.genesis.microscope.found",
                Component.translatable("pathogen.genesis." + path)).withStyle(ChatFormatting.GOLD));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Mikroskop und Krankenbett (1.20.1)
 */
