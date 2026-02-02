package com.mizi.create_break.jei;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.menu.BreakTableMenu;
import com.mizi.create_break.menu.MenuRegistry;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.CraftingRecipe;

import java.util.List;

@JeiPlugin
public class BreakTableJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(CreateBreak.MODID, "jei_plugin");
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new mezz.jei.api.recipe.transfer.IRecipeTransferInfo<BreakTableMenu, net.minecraft.world.item.crafting.CraftingRecipe>() {
            @Override
            public Class<? extends BreakTableMenu> getContainerClass() { return BreakTableMenu.class; }
            @Override
            public mezz.jei.api.recipe.RecipeType<net.minecraft.world.item.crafting.CraftingRecipe> getRecipeType() { return RecipeTypes.CRAFTING; }

            @Override
            public boolean canHandle(BreakTableMenu breakTableMenu, CraftingRecipe craftingRecipe) {
                return false;
            }

            @Override
            public java.util.Optional<MenuType<BreakTableMenu>> getMenuType() { return java.util.Optional.of(MenuRegistry.BREAK_TABLE_MENU.get()); }
            @Override
            public List<Slot> getRecipeSlots(BreakTableMenu menu, CraftingRecipe recipe) {
                return menu.slots.subList(1, 1 + menu.getTotalCraftingSlots());
            }
            @Override
            public java.util.List<Slot> getInventorySlots(BreakTableMenu menu, net.minecraft.world.item.crafting.CraftingRecipe recipe) {
                int start = 1 + menu.getTotalCraftingSlots();
                return menu.slots.subList(start, start + 36);
            }
        });
    }
}