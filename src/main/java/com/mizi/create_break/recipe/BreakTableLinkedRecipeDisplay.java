package com.mizi.create_break.recipe;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public record BreakTableLinkedRecipeDisplay(
        ResourceLocation categoryId,
        ItemStack fallbackIcon,
        ItemStack secondaryFallbackIcon,
        Component categoryName
) {
    public BreakTableLinkedRecipeDisplay(ResourceLocation categoryId, ItemStack fallbackIcon, Component categoryName) {
        this(categoryId, fallbackIcon, ItemStack.EMPTY, categoryName);
    }

    public BreakTableLinkedRecipeDisplay {
        fallbackIcon = fallbackIcon.copy();
        secondaryFallbackIcon = secondaryFallbackIcon.copy();
    }
}
