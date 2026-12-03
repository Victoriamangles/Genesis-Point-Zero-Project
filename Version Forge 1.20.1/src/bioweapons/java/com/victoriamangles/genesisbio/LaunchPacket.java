package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record LaunchPacket(BlockPos pos, int x, int z) {

    void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeInt(x);
        buf.writeInt(z);
    }

    static LaunchPacket read(FriendlyByteBuf buf) {
        return new LaunchPacket(buf.readBlockPos(), buf.readInt(), buf.readInt());
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            // nur wer das Fenster genau dieser Station offen hat, darf sie bedienen
            if (player == null || !(player.containerMenu instanceof LaunchStationMenu menu) || !menu.pos.equals(pos)
                    || !menu.stillValid(player)) return;
            if (player.level().getBlockEntity(pos) instanceof LaunchStationBlockEntity be) {
                be.setTarget(x, z, player.getUUID());
                player.displayClientMessage(be.launch(), false);
            }
        });
        context.get().setPacketHandled(true);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Client-Befehl: Ziel setzen und starten
 */
