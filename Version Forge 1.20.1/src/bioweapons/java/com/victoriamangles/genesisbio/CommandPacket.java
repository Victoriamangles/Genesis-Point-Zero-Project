package com.victoriamangles.genesisbio;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CommandPacket(int action, int a, int b) {

    public static final int REFRESH = 0, TOGGLE = 1, ROW = 2, ALL = 3, NONE = 4, LAUNCH = 5, UNLOAD = 6, TARGET = 7, MODE = 8, FUEL = 9, ORDER = 10;

    void write(FriendlyByteBuf buf) {
        buf.writeVarInt(action);
        buf.writeInt(a);
        buf.writeInt(b);
    }

    static CommandPacket read(FriendlyByteBuf buf) {
        return new CommandPacket(buf.readVarInt(), buf.readInt(), buf.readInt());
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            // nur das Terminal, dessen Fenster der Spieler gerade offen hat
            if (player == null || !(player.containerMenu instanceof TerminalMenu menu) || !menu.stillValid(player)
                    || !(player.level().getBlockEntity(menu.pos) instanceof TerminalBlockEntity terminal)) return;
            switch (action) {
                case TOGGLE -> terminal.toggle(a, b);
                case ROW -> terminal.toggleRow(a);
                case ALL -> terminal.selectAll(true);
                case NONE -> terminal.selectAll(false);
                case TARGET -> terminal.setTarget(a, b, player.getUUID());
                case LAUNCH -> {
                    terminal.setTarget(a, b, player.getUUID());
                    player.displayClientMessage(terminal.launch(), false);
                }
                case UNLOAD -> terminal.unload(player);
                case MODE -> terminal.toggleMode();
                case FUEL -> terminal.toggleFuel();
                case ORDER -> terminal.toggleOrder();
                default -> { }
            }
            terminal.send(player);
        });
        context.get().setPacketHandled(true);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Befehle aus dem Fenster des Start-Terminals
 */
