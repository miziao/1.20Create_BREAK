package com.mizi.create_break.recipe.create.crafter;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidOutputs;
import com.mizi.create_break.recipe.storage.BreakTableLinkedStorages;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MechanicalCrafterLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final String MECHANICAL_CRAFTER_ID = "create:mechanical_crafter";

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return isMechanicalCrafter(context.sourceState());
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Optional<Container> linkedStorage = BreakTableLinkedStorages.findFirst(context.level(), context.tablePos());

        for (MechanicalCraftingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(mechanicalCraftingRecipeType())) {
            List<Ingredient> ingredients = requiredIngredients(recipe);

            if (ingredients.isEmpty()) {
                continue;
            }

            Optional<List<BreakTableItemSource>> craftOnlySources = findSources(
                    context,
                    ingredients,
                    null
            );

            if (craftOnlySources.isPresent()) {
                addRecipeOption(context, recipes, recipe, craftOnlySources.get(), null);
                continue;
            }

            if (linkedStorage.isEmpty()) {
                continue;
            }

            Optional<List<BreakTableItemSource>> sourcesWithStorage = findSources(
                    context,
                    ingredients,
                    linkedStorage.get()
            );

            sourcesWithStorage.ifPresent(sources ->
                    addRecipeOption(context, recipes, recipe, sources, linkedStorage.get())
            );
        }
    }

    private void addRecipeOption(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            MechanicalCraftingRecipe recipe,
            List<BreakTableItemSource> sources,
            Container linkedStorage
    ) {
        ItemStack result = recipe.getResultItem(context.level().registryAccess()).copy();

        if (result.isEmpty()) {
            return;
        }

        if (!result.isItemEnabled(context.level().enabledFeatures())) {
            return;
        }

        recipes.add(new BreakTableRecipeOption(
                recipe,
                result,
                sources,
                linkedStorage
        ));
    }

    private List<Ingredient> requiredIngredients(MechanicalCraftingRecipe recipe) {
        return recipe.getIngredients().stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .toList();
    }

    private Optional<List<BreakTableItemSource>> findSources(
            BreakTableRecipeContext context,
            List<Ingredient> ingredients,
            Container linkedStorage
    ) {
        AvailableIngredientPool pool = createAvailableIngredientPool(context, linkedStorage);

        List<BreakTableItemSource> sources = new ArrayList<>();
        for (int i = 0; i < ingredients.size(); i++) {
            sources.add(null);
        }

        return assignIngredient(context, ingredients, pool, sources, 0)
                ? Optional.of(sources)
                : Optional.empty();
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

            if (BreakTableFluidOutputs.shouldIgnoreAsCraftingIngredient(stack)) {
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

                if (BreakTableFluidOutputs.shouldIgnoreAsCraftingIngredient(stack)) {
                    continue;
                }

                sources.add(BreakTableItemSource.storage(slot));
                counts.add(stack.getCount());
            }
        }

        return new AvailableIngredientPool(sources, counts, linkedStorage);
    }

    private boolean assignIngredient(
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

        for (int i = 0; i < pool.sources.size(); i++) {
            if (pool.counts.get(i) <= 0) {
                continue;
            }

            BreakTableItemSource source = pool.sources.get(i);
            ItemStack stack = getStack(context, pool.linkedStorage, source);

            if (stack.isEmpty()) {
                continue;
            }

            if (!ingredient.test(stack)) {
                continue;
            }

            pool.counts.set(i, pool.counts.get(i) - 1);
            assignedSources.set(index, source);

            if (assignIngredient(context, ingredients, pool, assignedSources, index + 1)) {
                return true;
            }

            pool.counts.set(i, pool.counts.get(i) + 1);
            assignedSources.set(index, null);
        }

        return false;
    }

    private ItemStack getStack(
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

    @SuppressWarnings("unchecked")
    private RecipeType<MechanicalCraftingRecipe> mechanicalCraftingRecipeType() {
        return (RecipeType<MechanicalCraftingRecipe>) AllRecipeTypes.MECHANICAL_CRAFTING.getType();
    }

    private boolean isMechanicalCrafter(BlockState state) {
        return MECHANICAL_CRAFTER_ID.equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock())));
    }

    private static class AvailableIngredientPool {
        private final List<BreakTableItemSource> sources;
        private final List<Integer> counts;
        private final Container linkedStorage;

        private AvailableIngredientPool(
                List<BreakTableItemSource> sources,
                List<Integer> counts,
                Container linkedStorage
        ) {
            this.sources = sources;
            this.counts = counts;
            this.linkedStorage = linkedStorage;
        }
    }
}