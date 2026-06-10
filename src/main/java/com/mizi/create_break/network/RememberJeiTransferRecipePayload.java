package com.mizi.create_break.network;

import com.mizi.create_break.menu.BreakTableMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record RememberJeiTransferRecipePayload(ResourceLocation recipeId) {
    public static void encode(RememberJeiTransferRecipePayload msg, FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(msg.recipeId());
    }

    public static RememberJeiTransferRecipePayload decode(FriendlyByteBuf buffer) {
        return new RememberJeiTransferRecipePayload(buffer.readResourceLocation());
    }

    public static void handle(RememberJeiTransferRecipePayload msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.containerMenu instanceof BreakTableMenu menu) {
                menu.rememberJeiTransferRecipe(msg.recipeId());
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
