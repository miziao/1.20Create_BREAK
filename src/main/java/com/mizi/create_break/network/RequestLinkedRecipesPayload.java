package com.mizi.create_break.network;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.menu.BreakTableMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestLinkedRecipesPayload() implements CustomPacketPayload {
    public static final Type<RequestLinkedRecipesPayload> TYPE = new Type<>(CreateBreak.getResource("request_linked_recipes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RequestLinkedRecipesPayload> STREAM_CODEC =
            StreamCodec.unit(new RequestLinkedRecipesPayload());

    public static void handle(RequestLinkedRecipesPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof BreakTableMenu menu) {
            menu.requestLinkedRecipeDisplaySync();
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
