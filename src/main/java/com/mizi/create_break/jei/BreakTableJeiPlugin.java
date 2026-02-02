package com.mizi.create_break.jei;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.menu.BreakTableMenu;
import com.mizi.create_break.menu.MenuRegistry;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.CraftingRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@JeiPlugin
public class BreakTableJeiPlugin implements IModPlugin {

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(CreateBreak.MODID, "jei_plugin");
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        // 注册常规工作台合成配方（3x3）的转移处理器
        registration.addRecipeTransferHandler(new IRecipeTransferInfo<BreakTableMenu, CraftingRecipe>() {

            @Override
            public Class<? extends BreakTableMenu> getContainerClass() {
                return BreakTableMenu.class;
            }

            @Override
            public mezz.jei.api.recipe.RecipeType<CraftingRecipe> getRecipeType() {
                return RecipeTypes.CRAFTING;
            }

            @Override
            public Optional<MenuType<BreakTableMenu>> getMenuType() {
                return Optional.of(MenuRegistry.BREAK_TABLE_MENU.get());
            }

            @Override
            public boolean canHandle(BreakTableMenu menu, CraftingRecipe recipe) {
                return menu.getTotalCraftingSlots() >= 9;
            }

            @Override
            public List<Slot> getRecipeSlots(BreakTableMenu menu, CraftingRecipe recipe) {
                List<Slot> slots = new ArrayList<>();
                int totalCrafting = menu.getTotalCraftingSlots();

                for (int i = 1; i <= Math.min(totalCrafting, 9); i++) {
                    slots.add(menu.slots.get(i));
                }
                return slots;
            }

            @Override
            public List<Slot> getInventorySlots(BreakTableMenu menu, CraftingRecipe recipe) {
                int inventoryStart = 1 + menu.getTotalCraftingSlots();
                List<Slot> slots = new ArrayList<>();

                for (int i = inventoryStart; i < inventoryStart + 36; i++) {
                    if (i < menu.slots.size()) {
                        slots.add(menu.slots.get(i));
                    }
                }
                return slots;
            }
        });
    }
}