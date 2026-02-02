package com.mizi.create_break.network;

import com.mizi.create_break.menu.BreakTableMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ServerPayloadHandler {

    public static void handleStoredItemClick(ClickStoredItemPayload payload, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player != null && player.containerMenu instanceof BreakTableMenu menu) {
                menu.handleStoredItemClick(payload.index());
            }
        });
        context.get().setPacketHandled(true);
    }
}