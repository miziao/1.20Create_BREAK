package com.mizi.create_break.network;

import com.mizi.create_break.menu.BreakTableMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ClickStoredItemPayload(int index) {

    public static void encode(ClickStoredItemPayload msg, FriendlyByteBuf buffer) {
        buffer.writeInt(msg.index());
    }

    public static ClickStoredItemPayload decode(FriendlyByteBuf buffer) {
        return new ClickStoredItemPayload(buffer.readInt());
    }

    public static void handle(ClickStoredItemPayload msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.containerMenu instanceof BreakTableMenu menu) {
                menu.handleStoredItemClick(msg.index());
            }
        });
        ctx.get().setPacketHandled(true);
    }
}