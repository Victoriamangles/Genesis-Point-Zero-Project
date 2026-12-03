package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record MasterStatusPacket(BlockPos pos, boolean open, int x, int z, int cols, int rows, byte[] cells) {

    void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeBoolean(open);
        buf.writeInt(x);
        buf.writeInt(z);
        buf.writeVarInt(cols);
        buf.writeVarInt(rows);
        buf.writeByteArray(cells);
    }

    static MasterStatusPacket read(FriendlyByteBuf buf) {
        return new MasterStatusPacket(buf.readBlockPos(), buf.readBoolean(), buf.readInt(), buf.readInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readByteArray(MasterTerminalBlockEntity.MAX_SIDE * MasterTerminalBlockEntity.MAX_SIDE));
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MasterScreen.receive(this)));
        context.get().setPacketHandled(true);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Stand des Verbunds an den Client
 */
