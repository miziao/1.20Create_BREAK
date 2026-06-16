package com.mizi.create_break.recipe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BreakTableLinkedRecipeDisplayCollector {
    private final Map<ResourceLocation, BreakTableLinkedRecipeDisplay> displays = new LinkedHashMap<>();

    public void add(ResourceLocation categoryId, ItemStack displayStack) {
        add(categoryId, displayStack, ItemStack.EMPTY);
    }

    public void add(ResourceLocation categoryId, ItemStack displayStack, ItemStack secondaryDisplayStack) {
        if (this.displays.containsKey(categoryId)) {
            return;
        }

        this.displays.put(categoryId, new BreakTableLinkedRecipeDisplay(
                categoryId,
                displayStack,
                secondaryDisplayStack,
                BreakTableRecipeCategories.name(categoryId)
        ));
    }

    public List<BreakTableLinkedRecipeDisplay> toList() {
        return List.copyOf(this.displays.values());
    }
}
