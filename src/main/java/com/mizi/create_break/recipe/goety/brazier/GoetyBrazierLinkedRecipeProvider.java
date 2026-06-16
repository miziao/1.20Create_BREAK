package com.mizi.create_break.recipe.goety.brazier;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@BreakTableLinkedProviderEntry(
        modId = "goety",
        blocks = "goety:necro_brazier",
        displays = @BreakTableLinkedProviderEntry.Display(category = "goety:brazier"),
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "goety:brazier",
                recipeClass = "com.Polarice3.Goety.common.crafting.BrazierRecipe"
        ),
        transfers = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "goety:brazier",
                recipeClass = "com.Polarice3.Goety.common.crafting.BrazierRecipe"
        )
)
public class GoetyBrazierLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final ResourceLocation GOETY_NECRO_BRAZIER_BLOCK = id("goety", "necro_brazier");
    private static final ResourceLocation GOETY_BRAZIER_RECIPE_TYPE = id("goety", "brazier");

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return GOETY_NECRO_BRAZIER_BLOCK.equals(ForgeRegistries.BLOCKS.getKey(context.sourceState().getBlock()));
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();

        for (Recipe<?> recipe : context.level().getRecipeManager().getRecipes()) {
            if (!isGoetyBrazierRecipe(recipe)) {
                continue;
            }

            Optional<List<BreakTableItemSource>> sources = findIngredientSources(context, linkedStorage, recipe);
            if (sources.isEmpty()) {
                continue;
            }

            ItemStack result = recipe.getResultItem(context.level().registryAccess()).copy();
            if (result.isEmpty() || !result.isItemEnabled(context.level().enabledFeatures())) {
                continue;
            }

            recipes.add(new GoetyBrazierBreakTableRecipeOption(
                    recipe,
                    result,
                    sources.get(),
                    linkedStorage
            ));
        }
    }

    private boolean isGoetyBrazierRecipe(Recipe<?> recipe) {
        ResourceLocation recipeTypeId = ForgeRegistries.RECIPE_TYPES.getKey(recipe.getType());
        if (GOETY_BRAZIER_RECIPE_TYPE.equals(recipeTypeId)) {
            return true;
        }

        return recipe.getClass().getName().equals("com.Polarice3.Goety.common.crafting.BrazierRecipe");
    }

    private Optional<List<BreakTableItemSource>> findIngredientSources(
            BreakTableRecipeContext context,
            Container linkedStorage,
            Recipe<?> recipe
    ) {
        List<Ingredient> ingredients = recipe.getIngredients().stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .sorted(Comparator.comparingInt(ingredient -> countCandidateSources(context, linkedStorage, ingredient)))
                .toList();

        if (ingredients.isEmpty()) {
            return Optional.empty();
        }

        AvailableIngredientPool pool = createAvailableIngredientPool(context, linkedStorage);
        List<BreakTableItemSource> ingredientSources = new ArrayList<>();

        for (int i = 0; i < ingredients.size(); i++) {
            ingredientSources.add(null);
        }

        return assignIngredientSource(context, linkedStorage, ingredients, pool, ingredientSources, 0)
                ? Optional.of(ingredientSources)
                : Optional.empty();
    }

    private int countCandidateSources(
            BreakTableRecipeContext context,
            Container linkedStorage,
            Ingredient ingredient
    ) {
        int candidates = 0;

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (!stack.isEmpty() && ingredient.test(stack)) {
                candidates++;
            }
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);

                if (!stack.isEmpty() && ingredient.test(stack)) {
                    candidates++;
                }
            }
        }

        return candidates;
    }

    private AvailableIngredientPool createAvailableIngredientPool(
            BreakTableRecipeContext context,
            Container linkedStorage
    ) {
        List<BreakTableItemSource> sources = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (stack.isEmpty()) {
                continue;
            }

            sources.add(BreakTableItemSource.craft(slot));
            counts.add(stack.getCount());
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);

                if (stack.isEmpty()) {
                    continue;
                }

                sources.add(BreakTableItemSource.storage(slot));
                counts.add(stack.getCount());
            }
        }

        return new AvailableIngredientPool(sources, counts);
    }

    private boolean assignIngredientSource(
            BreakTableRecipeContext context,
            Container linkedStorage,
            List<Ingredient> ingredients,
            AvailableIngredientPool pool,
            List<BreakTableItemSource> ingredientSources,
            int index
    ) {
        if (index >= ingredients.size()) {
            return true;
        }

        Ingredient ingredient = ingredients.get(index);

        for (int i = 0; i < pool.sources().size(); i++) {
            if (pool.counts().get(i) <= 0) {
                continue;
            }

            BreakTableItemSource source = pool.sources().get(i);
            ItemStack stack = getStack(context.inputs(), linkedStorage, source);

            if (stack.isEmpty() || !ingredient.test(stack)) {
                continue;
            }

            pool.counts().set(i, pool.counts().get(i) - 1);
            ingredientSources.set(index, source);

            if (assignIngredientSource(context, linkedStorage, ingredients, pool, ingredientSources, index + 1)) {
                return true;
            }

            pool.counts().set(i, pool.counts().get(i) + 1);
            ingredientSources.set(index, null);
        }

        return false;
    }

    private ItemStack getStack(CraftingContainer inputs, Container linkedStorage, BreakTableItemSource source) {
        if (source.isCraftSlot()) {
            return inputs.getItem(source.slot());
        }

        if (source.isStorageSlot() && linkedStorage != null) {
            return linkedStorage.getItem(source.slot());
        }

        return ItemStack.EMPTY;
    }

    private static ResourceLocation id(String namespace, String path) {
        return Objects.requireNonNull(ResourceLocation.tryBuild(namespace, path));
    }

    private record AvailableIngredientPool(
            List<BreakTableItemSource> sources,
            List<Integer> counts
    ) {
    }
}
