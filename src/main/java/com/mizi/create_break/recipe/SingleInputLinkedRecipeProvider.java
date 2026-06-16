package com.mizi.create_break.recipe;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.items.wrapper.RecipeWrapper;

import java.util.List;
import java.util.Optional;

public abstract class SingleInputLinkedRecipeProvider<R extends Recipe<RecipeWrapper>>
        extends AbstractBreakTableLinkedRecipeProvider {
    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();

        for (R recipe : context.level().getRecipeManager().getAllRecipesFor(recipeType())) {
            Optional<SourceMatch> sourceMatch = findFirstMatchingSource(
                    context,
                    linkedStorage,
                    stack -> recipe.matches(singleInput(stack), context.level())
            );

            if (sourceMatch.isEmpty()) {
                continue;
            }

            ItemStack result = result(context, recipe);
            if (!isDisplayableResult(context, result)) {
                continue;
            }

            recipes.add(createRecipeOption(
                    recipe,
                    result,
                    List.of(sourceMatch.get().source()),
                    sourceMatch.get().linkedStorage()
            ));
        }
    }

    protected abstract RecipeType<R> recipeType();

    protected abstract ItemStack result(BreakTableRecipeContext context, R recipe);

    protected BreakTableRecipeOption createRecipeOption(
            R recipe,
            ItemStack result,
            List<BreakTableItemSource> sources,
            Container linkedStorage
    ) {
        return new BreakTableRecipeOption(recipe, result, sources, linkedStorage);
    }
}
