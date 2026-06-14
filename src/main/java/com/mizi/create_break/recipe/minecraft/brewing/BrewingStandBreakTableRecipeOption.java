package com.mizi.create_break.recipe.minecraft.brewing;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;

public class BrewingStandBreakTableRecipeOption extends BreakTableRecipeOption {
    public BrewingStandBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage
    ) {
        super(recipe, result, consumedSources, linkedStorage);
    }

    public BrewingStandBreakTableRecipeOption(
            ResourceLocation recipeId,
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage
    ) {
        super(recipeId, recipe, result, consumedSources, linkedStorage);
    }
}
