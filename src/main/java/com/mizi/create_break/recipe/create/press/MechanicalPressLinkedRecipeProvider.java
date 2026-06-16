package com.mizi.create_break.recipe.create.press;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.ProcessingOutputSingleInputLinkedRecipeProvider;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;

@BreakTableLinkedProviderEntry(
        modId = "create",
        blocks = "create:mechanical_press",
        displays = @BreakTableLinkedProviderEntry.Display(category = "create:pressing"),
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "create:pressing",
                recipeClass = "com.simibubi.create.content.kinetics.press.PressingRecipe"
        )
)
public class MechanicalPressLinkedRecipeProvider
        extends ProcessingOutputSingleInputLinkedRecipeProvider<PressingRecipe> {
    @Override
    @SuppressWarnings("unchecked")
    protected RecipeType<PressingRecipe> recipeType() {
        return (RecipeType<PressingRecipe>) AllRecipeTypes.PRESSING.getType();
    }

    @Override
    protected List<ProcessingOutput> outputs(PressingRecipe recipe) {
        return recipe.getRollableResults();
    }

    @Override
    protected BreakTableRecipeOption createRecipeOption(
            PressingRecipe recipe,
            ItemStack result,
            List<BreakTableItemSource> sources,
            Container linkedStorage
    ) {
        return new MechanicalPressBreakTableRecipeOption(
                recipe,
                result,
                sources,
                linkedStorage,
                bonusOutputs(recipe)
        );
    }
}
