package com.mizi.create_break.recipe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public abstract class AbstractBreakTableLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    protected Optional<SourceMatch> findFirstMatchingSource(
            BreakTableRecipeContext context,
            Container linkedStorage,
            java.util.function.Predicate<ItemStack> matcher
    ) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (canUseStack(stack) && matcher.test(stack)) {
                return Optional.of(new SourceMatch(BreakTableItemSource.craft(slot), null, stack));
            }
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);

                if (canUseStack(stack) && matcher.test(stack)) {
                    return Optional.of(new SourceMatch(BreakTableItemSource.storage(slot), linkedStorage, stack));
                }
            }
        }

        return Optional.empty();
    }

    protected Optional<List<BreakTableItemSource>> findIngredientSourcesPreferCraftSlots(
            BreakTableRecipeContext context,
            List<Ingredient> ingredients,
            Container linkedStorage
    ) {
        Optional<List<BreakTableItemSource>> craftOnlySources = findIngredientSources(context, ingredients, null);

        if (craftOnlySources.isPresent()) {
            return craftOnlySources;
        }

        return linkedStorage == null
                ? Optional.empty()
                : findIngredientSources(context, ingredients, linkedStorage);
    }

    protected Optional<List<BreakTableItemSource>> findIngredientSources(
            BreakTableRecipeContext context,
            List<Ingredient> ingredients,
            Container linkedStorage
    ) {
        List<Ingredient> filteredIngredients = ingredients.stream()
                .filter(this::isUsableItemIngredient)
                .sorted(Comparator.comparingInt(ingredient -> countCandidateSources(context, linkedStorage, ingredient)))
                .toList();

        if (filteredIngredients.isEmpty()) {
            return Optional.empty();
        }

        AvailableIngredientPool pool = createAvailableIngredientPool(context, linkedStorage);
        List<BreakTableItemSource> sources = new ArrayList<>();

        for (int i = 0; i < filteredIngredients.size(); i++) {
            sources.add(null);
        }

        return assignIngredient(context, filteredIngredients, pool, sources, 0)
                ? Optional.of(sources)
                : Optional.empty();
    }

    protected int countCandidateSources(
            BreakTableRecipeContext context,
            Container linkedStorage,
            Ingredient ingredient
    ) {
        int candidates = 0;

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (canUseStack(stack) && ingredient.test(stack)) {
                candidates++;
            }
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);

                if (canUseStack(stack) && ingredient.test(stack)) {
                    candidates++;
                }
            }
        }

        return candidates;
    }

    protected AvailableIngredientPool createAvailableIngredientPool(
            BreakTableRecipeContext context,
            Container linkedStorage
    ) {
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

        return new AvailableIngredientPool(sources, counts, linkedStorage);
    }

    protected boolean assignIngredient(
            BreakTableRecipeContext context,
            List<Ingredient> ingredients,
            AvailableIngredientPool pool,
            List<BreakTableItemSource> assignedSources,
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
            ItemStack stack = getStack(context, pool.linkedStorage(), source);

            if (stack.isEmpty() || !ingredient.test(stack)) {
                continue;
            }

            pool.counts().set(i, pool.counts().get(i) - 1);
            assignedSources.set(index, source);

            if (assignIngredient(context, ingredients, pool, assignedSources, index + 1)) {
                return true;
            }

            pool.counts().set(i, pool.counts().get(i) + 1);
            assignedSources.set(index, null);
        }

        return false;
    }

    protected ItemStack getStack(
            BreakTableRecipeContext context,
            Container linkedStorage,
            BreakTableItemSource source
    ) {
        if (source.isCraftSlot()) {
            return context.inputs().getItem(source.slot());
        }

        if (source.isStorageSlot() && linkedStorage != null) {
            return linkedStorage.getItem(source.slot());
        }

        return ItemStack.EMPTY;
    }

    protected boolean canUseStack(ItemStack stack) {
        return !stack.isEmpty();
    }

    protected boolean isUsableItemIngredient(Ingredient ingredient) {
        return ingredient != null
                && (!ingredient.isEmpty() || ingredient.getItems().length > 0);
    }

    protected SimpleContainer singleInputContainer(ItemStack stack) {
        ItemStack input = stack.copy();
        input.setCount(1);

        SimpleContainer container = new SimpleContainer(1);
        container.setItem(0, input);
        return container;
    }

    protected RecipeWrapper singleInput(ItemStack stack) {
        return inputWrapper(List.of(stack));
    }

    protected RecipeWrapper twoInput(ItemStack first, ItemStack second) {
        return inputWrapper(List.of(first, second));
    }

    protected RecipeWrapper inputWrapper(List<ItemStack> stacks) {
        ItemStackHandler handler = new ItemStackHandler(stacks.size());

        for (int slot = 0; slot < stacks.size(); slot++) {
            ItemStack input = stacks.get(slot).copy();
            input.setCount(1);
            handler.setStackInSlot(slot, input);
        }

        return new RecipeWrapper(handler);
    }

    protected <T> List<T> bonusOutputs(List<T> outputs) {
        if (outputs.size() <= 1) {
            return List.of();
        }

        return List.copyOf(outputs.subList(1, outputs.size()));
    }

    protected boolean isDisplayableResult(BreakTableRecipeContext context, ItemStack result) {
        return !result.isEmpty() && result.isItemEnabled(context.level().enabledFeatures());
    }

    protected ResourceLocation id(String namespace, String path) {
        return BreakTableRecipeCategories.id(namespace, path);
    }

    protected record SourceMatch(
            BreakTableItemSource source,
            Container linkedStorage,
            ItemStack stack
    ) {
        protected SourceMatch {
            stack = stack.copy();
        }
    }

    protected record AvailableIngredientPool(
            List<BreakTableItemSource> sources,
            List<Integer> counts,
            Container linkedStorage
    ) {
    }
}
