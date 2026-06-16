package com.mizi.create_break.recipe;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;
import java.util.Optional;

public abstract class SimpleBreakTableLinkedRecipeProvider<C extends Container, R extends Recipe<C>>
        extends AbstractBreakTableLinkedRecipeProvider {
    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();

        for (R recipe : context.level().getRecipeManager().getAllRecipesFor(recipeType())) {
            List<Ingredient> ingredients = ingredients(recipe);
            Optional<List<BreakTableItemSource>> sources = findIngredientSourcesPreferCraftSlots(
                    context,
                    ingredients,
                    linkedStorage
            );

            if (sources.isEmpty()) {
                continue;
            }

            ItemStack result = result(context, recipe);
            if (!isDisplayableResult(context, result)) {
                continue;
            }

            Container sourceStorage = usesLinkedStorage(sources.get()) ? linkedStorage : null;
            recipes.add(createRecipeOption(recipe, result, sources.get(), sourceStorage));
        }
    }

    protected List<Ingredient> ingredients(R recipe) {
        return recipe.getIngredients().stream()
                .filter(this::isUsableItemIngredient)
                .toList();
    }

    protected ItemStack result(BreakTableRecipeContext context, R recipe) {
        return recipe.getResultItem(context.level().registryAccess()).copy();
    }

    protected BreakTableRecipeOption createRecipeOption(
            R recipe,
            ItemStack result,
            List<BreakTableItemSource> sources,
            Container linkedStorage
    ) {
        return new BreakTableRecipeOption(recipe, result, sources, linkedStorage);
    }

    protected abstract RecipeType<R> recipeType();

    private boolean usesLinkedStorage(List<BreakTableItemSource> sources) {
        return sources.stream().anyMatch(BreakTableItemSource::isStorageSlot);
    }
}
