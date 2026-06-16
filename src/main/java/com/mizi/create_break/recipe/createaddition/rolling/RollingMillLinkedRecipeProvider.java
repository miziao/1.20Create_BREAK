package com.mizi.create_break.recipe.createaddition.rolling;

import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.SingleInputLinkedRecipeProvider;
import com.mrh0.createaddition.index.CARecipes;
import com.mrh0.createaddition.recipe.rolling.RollingRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

@BreakTableLinkedProviderEntry(
        modId = "createaddition",
        blocks = "createaddition:rolling_mill",
        displays = @BreakTableLinkedProviderEntry.Display(category = "createaddition:rolling"),
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "createaddition:rolling",
                recipeClass = "com.mrh0.createaddition.recipe.rolling.RollingRecipe"
        )
)
public class RollingMillLinkedRecipeProvider extends SingleInputLinkedRecipeProvider<RollingRecipe> {
    @Override
    @SuppressWarnings("unchecked")
    protected RecipeType<RollingRecipe> recipeType() {
        return (RecipeType<RollingRecipe>) CARecipes.ROLLING_TYPE.get();
    }

    @Override
    protected ItemStack result(BreakTableRecipeContext context, RollingRecipe recipe) {
        return recipe.getResultItem(context.level().registryAccess()).copy();
    }
}
