package com.mizi.create_break.network;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.menu.BreakTableMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ClickStoredItemPayload(int index) implements CustomPacketPayload {
    public static final Type<ClickStoredItemPayload> TYPE = new Type<>(CreateBreak.getResource("click_stored_item"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClickStoredItemPayload> STREAM_CODEC =
            StreamCodec.of(ClickStoredItemPayload::encode, ClickStoredItemPayload::decode);

    public static void encode(RegistryFriendlyByteBuf buffer, ClickStoredItemPayload payload) {
        buffer.writeVarInt(payload.index());
    }

    public static ClickStoredItemPayload decode(RegistryFriendlyByteBuf buffer) {
        return new ClickStoredItemPayload(buffer.readVarInt());
    }

    public static void handle(ClickStoredItemPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof BreakTableMenu menu) {
            menu.handleStoredItemClick(payload.index());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
