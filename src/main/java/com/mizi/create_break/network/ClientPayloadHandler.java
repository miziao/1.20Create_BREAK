package com.mizi.create_break.network;

import com.mizi.create_break.client.screen.BreakTableScreen;
import com.mizi.create_break.menu.BreakTableMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class ClientPayloadHandler {


    public static void handleItemUpdate(List<ItemStack> items) {
        if (Minecraft.getInstance().screen instanceof BreakTableScreen screen) {
            screen.updateStoredItems(items);
        }
    }

    public static void handleLinkedRecipeUpdate(LinkedRecipeUpdatePayload payload) {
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
    }

    public static void handleFluidResultPreview(FluidResultPreviewPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null || !(minecraft.player.containerMenu instanceof BreakTableMenu menu)) {
            return;
        }

        if (menu.containerId != payload.containerId()) {
            return;
        }

        menu.updateFluidResultPreview(payload.fluid());
    }
}
