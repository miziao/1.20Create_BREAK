package com.mizi.create_break.network;

import com.mizi.create_break.menu.BreakTableMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record RequestLinkedRecipesPayload() {
    public static void encode(RequestLinkedRecipesPayload msg, FriendlyByteBuf buffer) {
    }

    public static RequestLinkedRecipesPayload decode(FriendlyByteBuf buffer) {
        return new RequestLinkedRecipesPayload();
    }

    public static void handle(RequestLinkedRecipesPayload msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.containerMenu instanceof BreakTableMenu menu) {
                menu.requestLinkedRecipeDisplaySync();
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
