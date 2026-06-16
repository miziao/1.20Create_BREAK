package com.mizi.create_break.recipe;

import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;

public abstract class ProcessingOutputSingleInputLinkedRecipeProvider<R extends Recipe<RecipeWrapper>>
        extends SingleInputLinkedRecipeProvider<R> {
    @Override
    protected ItemStack result(BreakTableRecipeContext context, R recipe) {
        return primaryResult(outputs(recipe));
    }

    protected abstract List<ProcessingOutput> outputs(R recipe);

    protected ItemStack primaryResult(List<ProcessingOutput> outputs) {
        if (outputs.isEmpty()) {
            return ItemStack.EMPTY;
        }

        return outputs.get(0).getStack().copy();
    }

    protected List<ProcessingOutput> bonusOutputs(R recipe) {
        return bonusOutputs(outputs(recipe));
    }
}
