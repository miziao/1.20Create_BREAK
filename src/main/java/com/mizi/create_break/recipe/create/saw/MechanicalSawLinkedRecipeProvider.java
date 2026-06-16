package com.mizi.create_break.recipe.create.saw;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.ProcessingOutputSingleInputLinkedRecipeProvider;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.saw.CuttingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;

@BreakTableLinkedProviderEntry(
        modId = "create",
        blocks = "create:mechanical_saw",
        displays = @BreakTableLinkedProviderEntry.Display(category = "create:sawing"),
        jei = {
                @BreakTableLinkedProviderEntry.JeiBinding(
                        category = "create:sawing",
                        recipeClass = "com.simibubi.create.content.kinetics.saw.CuttingRecipe"
                ),
                @BreakTableLinkedProviderEntry.JeiBinding(
                        category = "create:block_cutting",
                        recipeClass = "com.simibubi.create.compat.jei.category.BlockCuttingCategory$CondensedBlockCuttingRecipe"
                )
        }
)
public class MechanicalSawLinkedRecipeProvider
        extends ProcessingOutputSingleInputLinkedRecipeProvider<CuttingRecipe> {
    @Override
    @SuppressWarnings("unchecked")
    protected RecipeType<CuttingRecipe> recipeType() {
        return (RecipeType<CuttingRecipe>) AllRecipeTypes.CUTTING.getType();
    }

    @Override
    protected List<ProcessingOutput> outputs(CuttingRecipe recipe) {
        return recipe.getRollableResults();
    }

    @Override
    protected BreakTableRecipeOption createRecipeOption(
            CuttingRecipe recipe,
            ItemStack result,
            List<BreakTableItemSource> sources,
            Container linkedStorage
    ) {
        return new MechanicalSawBreakTableRecipeOption(
                recipe,
                result,
                sources,
                linkedStorage,
                bonusOutputs(recipe)
        );
    }
}
