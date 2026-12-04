package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record StatusPacket(BlockPos pos, int cols, int rows, int energy, int capacity, int mode, int reach, int autofuel, int fuel, boolean together, byte[] cells) {

    void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeVarInt(cols);
        buf.writeVarInt(rows);
        buf.writeVarInt(energy);
        buf.writeVarInt(capacity);
        buf.writeVarInt(mode);
        buf.writeVarInt(reach);
        buf.writeVarInt(autofuel);
        buf.writeVarInt(fuel);
        buf.writeBoolean(together);
        buf.writeByteArray(cells);
    }

    static StatusPacket read(FriendlyByteBuf buf) {
        return new StatusPacket(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readByteArray(SiloGroup.MAX_SIDE * SiloGroup.MAX_SIDE));
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TerminalScreen.receive(this)));
        context.get().setPacketHandled(true);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Stand des Verbunds an das offene Fenster
 */
