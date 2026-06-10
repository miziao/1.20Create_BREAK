package com.mizi.create_break.network;

import com.mizi.create_break.client.screen.BreakTableScreen;
import com.mizi.create_break.menu.BreakTableMenu;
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

    public static void handleLinkedRecipeUpdate(LinkedRecipeUpdatePayload payload, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Minecraft minecraft = Minecraft.getInstance();

            if (minecraft.player == null || !(minecraft.player.containerMenu instanceof BreakTableMenu menu)) {
                return;
            }

            if (menu.containerId != payload.containerId()) {
                return;
            }

            menu.updateLinkedRecipes(payload.recipes());

            if (minecraft.screen instanceof BreakTableScreen screen && screen.getMenu() == menu) {
                screen.updateLinkedRecipes(payload.recipes());
            }
        });
        ctx.get().setPacketHandled(true);
    }

    public static void handleFluidResultPreview(FluidResultPreviewPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Minecraft minecraft = Minecraft.getInstance();

            if (minecraft.player == null || !(minecraft.player.containerMenu instanceof BreakTableMenu menu)) {
                return;
            }

            if (menu.containerId != payload.containerId()) {
                return;
            }

            menu.updateFluidResultPreview(payload.fluid());
        });
        ctx.get().setPacketHandled(true);
    }
}
