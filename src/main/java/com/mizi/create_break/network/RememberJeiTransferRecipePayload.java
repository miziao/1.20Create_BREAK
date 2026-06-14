package com.mizi.create_break.network;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.menu.BreakTableMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RememberJeiTransferRecipePayload(ResourceLocation recipeId) implements CustomPacketPayload {
    public static final Type<RememberJeiTransferRecipePayload> TYPE = new Type<>(CreateBreak.getResource("remember_jei_transfer_recipe"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RememberJeiTransferRecipePayload> STREAM_CODEC =
            StreamCodec.of(RememberJeiTransferRecipePayload::encode, RememberJeiTransferRecipePayload::decode);

    public static void encode(RegistryFriendlyByteBuf buffer, RememberJeiTransferRecipePayload payload) {
        buffer.writeResourceLocation(payload.recipeId());
    }

    public static RememberJeiTransferRecipePayload decode(RegistryFriendlyByteBuf buffer) {
        return new RememberJeiTransferRecipePayload(buffer.readResourceLocation());
    }

    public static void handle(RememberJeiTransferRecipePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof BreakTableMenu menu) {
            menu.rememberJeiTransferRecipe(payload.recipeId());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
