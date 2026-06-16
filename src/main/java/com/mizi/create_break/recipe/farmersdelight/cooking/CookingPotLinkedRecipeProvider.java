package com.mizi.create_break.recipe.farmersdelight.cooking;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.storage.BreakTableLinkedStorages;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.registries.ForgeRegistries;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@BreakTableLinkedProviderEntry(
        modId = "farmersdelight",
        blocks = "farmersdelight:cooking_pot",
        displays = @BreakTableLinkedProviderEntry.Display(category = "farmersdelight:cooking"),
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "farmersdelight:cooking",
                recipeClass = "vectorwing.farmersdelight.common.crafting.CookingPotRecipe"
        )
)
public class CookingPotLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final ResourceLocation COOKING_POT_ID = Objects.requireNonNull(
            ResourceLocation.tryBuild("farmersdelight", "cooking_pot")
    );

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return COOKING_POT_ID.equals(ForgeRegistries.BLOCKS.getKey(context.sourceState().getBlock()));
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();

        for (CookingPotRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(cookingRecipeType())) {
            Optional<SourceMatch> sourceMatch = findSources(context, linkedStorage, recipe);

            if (sourceMatch.isEmpty()) {
                continue;
            }

            ItemStack result = recipe.getResultItem(context.level().registryAccess()).copy();

            if (result.isEmpty()) {
                continue;
            }

            if (!result.isItemEnabled(context.level().enabledFeatures())) {
                continue;
            }

            recipes.add(new CookingPotBreakTableRecipeOption(
                    recipe,
                    result,
                    sourceMatch.get().ingredientSources(),
                    sourceMatch.get().containerSource(),
                    sourceMatch.get().linkedStorage()
            ));
        }
    }

    @SuppressWarnings("unchecked")
    private RecipeType<CookingPotRecipe> cookingRecipeType() {
        return (RecipeType<CookingPotRecipe>) ModRecipeTypes.COOKING.get();
    }

    private Optional<SourceMatch> findSources(
            BreakTableRecipeContext context,
            Container linkedStorage,
            CookingPotRecipe recipe
    ) {
        ItemStack requiredContainer = resolveRequiredContainer(context, recipe);
        List<Ingredient> ingredients = recipe.getIngredients().stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .sorted((left, right) -> Integer.compare(
                        countCandidateSources(left, context, linkedStorage),
                        countCandidateSources(right, context, linkedStorage)
                ))
                .toList();

        SourcePool pool = createSourcePool(context, linkedStorage);
        List<BreakTableItemSource> ingredientSources = new ArrayList<>();
        return assignSources(recipe, ingredients, requiredContainer, pool, ingredientSources, 0);
    }

    private int countCandidateSources(
            Ingredient ingredient,
            BreakTableRecipeContext context,
            Container linkedStorage
    ) {
        int candidates = 0;

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (!canUseStack(stack)) {
                continue;
            }

            if (ingredient.test(stack)) {
                candidates++;
            }
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);

                if (!canUseStack(stack)) {
                    continue;
                }

                if (ingredient.test(stack)) {
                    candidates++;
                }
            }
        }

        return candidates;
    }

    private SourcePool createSourcePool(BreakTableRecipeContext context, Container linkedStorage) {
        List<BreakTableItemSource> sources = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (!canUseStack(stack)) {
                continue;
            }

            sources.add(BreakTableItemSource.craft(slot));
            counts.add(stack.getCount());
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);

                if (!canUseStack(stack)) {
                    continue;
                }

                sources.add(BreakTableItemSource.storage(slot));
                counts.add(stack.getCount());
            }
        }

        return new SourcePool(sources, counts, context, linkedStorage);
    }

    private Optional<SourceMatch> assignSources(
            CookingPotRecipe recipe,
            List<Ingredient> ingredients,
            ItemStack requiredContainer,
            SourcePool pool,
            List<BreakTableItemSource> ingredientSources,
            int index
    ) {
        if (index >= ingredients.size()) {
            return reserveContainerAndValidate(recipe, requiredContainer, pool, ingredientSources);
        }

        Ingredient ingredient = ingredients.get(index);

        for (int i = 0; i < pool.sources().size(); i++) {
            if (pool.counts().get(i) <= 0) {
                continue;
            }

            BreakTableItemSource source = pool.sources().get(i);
            ItemStack stack = getStackForSource(source, pool.context(), pool.linkedStorage());

            if (stack.isEmpty() || !ingredient.test(stack)) {
                continue;
            }

            pool.counts().set(i, pool.counts().get(i) - 1);
            ingredientSources.add(source);

            Optional<SourceMatch> match = assignSources(
                    recipe,
                    ingredients,
                    requiredContainer,
                    pool,
                    ingredientSources,
                    index + 1
            );
            if (match.isPresent()) {
                return match;
            }

            pool.counts().set(i, pool.counts().get(i) + 1);
            ingredientSources.remove(ingredientSources.size() - 1);
        }

        return Optional.empty();
    }

    private Optional<SourceMatch> reserveContainerAndValidate(
            CookingPotRecipe recipe,
            ItemStack requiredContainer,
            SourcePool pool,
            List<BreakTableItemSource> ingredientSources
    ) {
        if (requiredContainer.isEmpty()) {
            return Optional.of(new SourceMatch(List.copyOf(ingredientSources), null, pool.linkedStorage()));
        }

        for (int i = 0; i < pool.sources().size(); i++) {
            if (pool.counts().get(i) <= 0) {
                continue;
            }

            BreakTableItemSource source = pool.sources().get(i);
            ItemStack stack = getStackForSource(source, pool.context(), pool.linkedStorage());

            if (stack.isEmpty()) {
                continue;
            }

            if (!ItemStack.isSameItem(requiredContainer, stack)) {
                continue;
            }

            pool.counts().set(i, pool.counts().get(i) - 1);

            return Optional.of(new SourceMatch(
                    List.copyOf(ingredientSources),
                    source,
                    pool.linkedStorage()
            ));
        }

        return Optional.empty();
    }

    private ItemStack resolveRequiredContainer(BreakTableRecipeContext context, CookingPotRecipe recipe) {
        ItemStack requiredContainer = recipe.getOutputContainer().copy();

        if (!requiredContainer.isEmpty()) {
            requiredContainer.setCount(1);
            return requiredContainer;
        }

        ItemStack result = recipe.getResultItem(context.level().registryAccess()).copy();

        if (!result.getCraftingRemainingItem().isEmpty()) {
            ItemStack fallback = result.getCraftingRemainingItem();
            fallback.setCount(1);
            return fallback;
        }

        return ItemStack.EMPTY;
    }

    private ItemStack getStackForSource(
            BreakTableItemSource source,
            BreakTableRecipeContext context,
            Container linkedStorage
    ) {
        if (source.isCraftSlot()) {
            return context.inputs().getItem(source.slot());
        }

        if (source.isStorageSlot() && linkedStorage != null) {
            return linkedStorage.getItem(source.slot());
        }

        return ItemStack.EMPTY;
    }

    private boolean canUseStack(ItemStack stack) {
        return !stack.isEmpty();
    }

    private record SourcePool(
            List<BreakTableItemSource> sources,
            List<Integer> counts,
            BreakTableRecipeContext context,
            Container linkedStorage
    ) {
    }

    private record SourceMatch(
            List<BreakTableItemSource> ingredientSources,
            BreakTableItemSource containerSource,
            Container linkedStorage
    ) {
    }
}
