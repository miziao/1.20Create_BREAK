package com.mizi.create_break.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record ItemUpdatePayload(List<ItemStack> items) {

    public static void encode(ItemUpdatePayload msg, FriendlyByteBuf buffer) {
        buffer.writeCollection(msg.items(), FriendlyByteBuf::writeItem);
    }

    public static ItemUpdatePayload decode(FriendlyByteBuf buffer) {
        return new ItemUpdatePayload(buffer.readCollection(ArrayList::new, FriendlyByteBuf::readItem));
    }

    public static void handle(ItemUpdatePayload msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> ClientPayloadHandler.handleItemUpdate(msg.items(), ctx));
        });
        ctx.get().setPacketHandled(true);
    }
}