package com.mizi.create_break.recipe.create.millstone;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.ProcessingOutputSingleInputLinkedRecipeProvider;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.millstone.MillingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;

@BreakTableLinkedProviderEntry(
        modId = "create",
        blocks = "create:millstone",
        displays = @BreakTableLinkedProviderEntry.Display(category = "create:milling"),
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "create:milling",
                recipeClass = "com.simibubi.create.content.kinetics.crusher.AbstractCrushingRecipe"
        )
)
public class MillstoneLinkedRecipeProvider
        extends ProcessingOutputSingleInputLinkedRecipeProvider<MillingRecipe> {
    @Override
    @SuppressWarnings("unchecked")
    protected RecipeType<MillingRecipe> recipeType() {
        return (RecipeType<MillingRecipe>) AllRecipeTypes.MILLING.getType();
    }

    @Override
    protected List<ProcessingOutput> outputs(MillingRecipe recipe) {
        return recipe.getRollableResults();
    }

    @Override
    protected BreakTableRecipeOption createRecipeOption(
            MillingRecipe recipe,
            ItemStack result,
            List<BreakTableItemSource> sources,
            Container linkedStorage
    ) {
        return new MillstoneBreakTableRecipeOption(
                recipe,
                result,
                sources,
                linkedStorage,
                bonusOutputs(recipe)
        );
    }
}
