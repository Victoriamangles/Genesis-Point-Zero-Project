package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record MasterCommandPacket(BlockPos pos, int action, int a, int b) {

    public static final int REFRESH = 0, TOGGLE = 1, ALL = 2, NONE = 3, LAUNCH = 4, LOAD = 5, TARGET = 6;

    void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeVarInt(action);
        buf.writeInt(a);
        buf.writeInt(b);
    }

    static MasterCommandPacket read(FriendlyByteBuf buf) {
        return new MasterCommandPacket(buf.readBlockPos(), buf.readVarInt(), buf.readInt(), buf.readInt());
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            // nur wer direkt am Terminal steht, darf es bedienen
            if (player == null || !player.level().isLoaded(pos)
                    || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64
                    || !(player.level().getBlockEntity(pos) instanceof MasterTerminalBlockEntity master)) return;
            switch (action) {
                case TOGGLE -> master.toggle(a, b);
                case ALL -> master.selectAll(true);
                case NONE -> master.selectAll(false);
                case TARGET -> master.setTarget(a, b, player.getUUID());
                case LAUNCH -> {
                    master.setTarget(a, b, player.getUUID());
                    player.displayClientMessage(master.launch(), false);
                }
                case LOAD -> player.displayClientMessage(master.load(player), false);
                default -> { }
            }
            master.send(player, false);
        });
        context.get().setPacketHandled(true);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Befehle vom Fenster des Master-Terminals
 */
