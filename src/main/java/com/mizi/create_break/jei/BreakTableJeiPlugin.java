package com.mizi.create_break.jei;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.block.BlockRegistry;
import com.mizi.create_break.client.screen.BreakTableScreen;
import com.mizi.create_break.menu.BreakTableMenu;
import com.mizi.create_break.menu.MenuRegistry;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public class BreakTableJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return CreateBreak.getResource("jei_plugin");
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(
                BreakTableMenu.class,
                MenuRegistry.BREAK_TABLE_MENU.get(),
                RecipeTypes.CRAFTING,
                BreakTableMenu.CRAFT_SLOT_START,
                BreakTableMenu.CRAFT_SLOT_COUNT,
                BreakTableMenu.INV_SLOT_START,
                36
        );
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(RecipeTypes.CRAFTING, BlockRegistry.BREAK_TABLE.get());
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(BreakTableScreen.class, 88, 32, 28, 23, RecipeTypes.CRAFTING);
    }
}
