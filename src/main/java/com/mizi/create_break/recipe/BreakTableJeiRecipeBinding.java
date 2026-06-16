package com.mizi.create_break.recipe;

import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

public record BreakTableJeiRecipeBinding(ResourceLocation categoryId, String recipeClassName) {
    public BreakTableJeiRecipeBinding {
        categoryId = Objects.requireNonNull(categoryId);
        recipeClassName = Objects.requireNonNull(recipeClassName);
    }
}
