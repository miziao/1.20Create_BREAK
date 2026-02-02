package com.mizi.create_break.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class ItemUpdatePacket {
    private final List<ItemStack> items;

    public ItemUpdatePacket(List<ItemStack> items) {
        this.items = items;
    }

    public static void encode(ItemUpdatePacket msg, FriendlyByteBuf buffer) {
        buffer.writeCollection(msg.items, FriendlyByteBuf::writeItem);
    }

    public static ItemUpdatePacket decode(FriendlyByteBuf buffer) {
        return new ItemUpdatePacket(buffer.readCollection(ArrayList::new, FriendlyByteBuf::readItem));
    }

    public static void handle(ItemUpdatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> ClientAccess.handleItemUpdate(msg.items));
        });
        ctx.get().setPacketHandled(true);
    }

    private static class ClientAccess {
        private static void handleItemUpdate(List<ItemStack> items) {
            if (net.minecraft.client.Minecraft.getInstance().screen instanceof com.mizi.create_break.client.screen.BreakTableScreen screen) {
                screen.updateStoredItems(items);
            }
        }
    }
}