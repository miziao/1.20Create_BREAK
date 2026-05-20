package com.mizi.create_break.network;

import com.mizi.create_break.client.screen.BreakTableScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

public class ClientPayloadHandler {


    public static void handleItemUpdate(List<ItemStack> items, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            if (Minecraft.getInstance().screen instanceof BreakTableScreen screen) {
                screen.updateStoredItems(items);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}