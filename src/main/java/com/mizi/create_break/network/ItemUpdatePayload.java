package com.mizi.create_break.network;

import com.mizi.create_break.CreateBreak;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record ItemUpdatePayload(List<ItemStack> items) implements CustomPacketPayload {
    public static final Type<ItemUpdatePayload> TYPE = new Type<>(CreateBreak.getResource("item_update"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemUpdatePayload> STREAM_CODEC =
            StreamCodec.of(ItemUpdatePayload::encode, ItemUpdatePayload::decode);

    public ItemUpdatePayload {
        items = items.stream()
                .map(ItemStack::copy)
                .toList();
    }

    public static void encode(RegistryFriendlyByteBuf buffer, ItemUpdatePayload payload) {
        buffer.writeVarInt(payload.items().size());
        for (ItemStack item : payload.items()) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, item);
        }
    }

    public static ItemUpdatePayload decode(RegistryFriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        List<ItemStack> items = new ArrayList<>(size);
        for (int index = 0; index < size; index++) {
            items.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer));
        }
        return new ItemUpdatePayload(items);
    }

    public static void handle(ItemUpdatePayload payload, IPayloadContext context) {
        ClientPayloadHandler.handleItemUpdate(payload.items());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
