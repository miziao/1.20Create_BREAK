package com.mizi.create_break.network;

import com.mizi.create_break.client.screen.BreakTableScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import java.util.List;


public class ClientPacketHandler {
    public static void handleItemUpdate(List<ItemStack> items) {
        if (Minecraft.getInstance().screen instanceof BreakTableScreen screen) {
            screen.updateStoredItems(items);
        }
    }
}