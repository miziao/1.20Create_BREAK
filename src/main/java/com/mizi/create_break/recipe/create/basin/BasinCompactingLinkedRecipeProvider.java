package com.mizi.create_break.recipe.create.basin;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidInputMatcher;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSource;
import com.mizi.create_break.recipe.storage.BreakTableLinkedStorages;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.mixer.CompactingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@BreakTableLinkedProviderEntry(
        modId = "create",
        blocks = "create:basin",
        displays = @BreakTableLinkedProviderEntry.Display(category = "create:compacting"),
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "create:compacting",
                recipeClass = "com.simibubi.create.content.kinetics.mixer.CompactingRecipe"
        )
)
public class BasinCompactingLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final String BASIN_ID = "create:basin";

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return isBasin(context.sourceState());
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();

        for (CompactingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(compactingRecipeType())) {
            Optional<List<BreakTableItemSource>> craftOnlyItemSources = findItemSources(
                    context,
                    recipe.getIngredients(),
                    null
            );

            Optional<List<BreakTableFluidSource>> craftOnlyFluidSources = craftOnlyItemSources.isPresent()
                    ? BreakTableFluidInputMatcher.find(
                    context.inputs(),
                    recipe.getFluidIngredients(),
                    craftOnlyItemSources.get()
            )
                    : Optional.empty();

            if (craftOnlyItemSources.isPresent() && craftOnlyFluidSources.isPresent()) {
                addRecipeOption(
                        context,
                        recipes,
                        recipe,
                        craftOnlyItemSources.get(),
                        null,
                        craftOnlyFluidSources.get()
                );
                continue;
            }

            if (linkedStorage == null) {
                continue;
            }

            Optional<List<BreakTableItemSource>> itemSourcesWithStorage = findItemSources(
                    context,
                    recipe.getIngredients(),
                    linkedStorage
            );

            if (itemSourcesWithStorage.isEmpty()) {
                continue;
            }

            Optional<List<BreakTableFluidSource>> fluidSources = BreakTableFluidInputMatcher.find(
                    context.inputs(),
                    recipe.getFluidIngredients(),
                    itemSourcesWithStorage.get()
            );

            if (fluidSources.isEmpty()) {
                continue;
            }

            addRecipeOption(
                    context,
                    recipes,
                    recipe,
                    itemSourcesWithStorage.get(),
                    linkedStorage,
                    fluidSources.get()
            );
        }
    }

    private void addRecipeOption(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            CompactingRecipe recipe,
            List<BreakTableItemSource> itemSources,
            Container linkedStorage,
            List<BreakTableFluidSource> fluidSources
    ) {
        List<ProcessingOutput> itemOutputs = recipe.getRollableResults();

        List<FluidStack> fluidOutputs = recipe.getFluidResults().stream()
                .filter(fluid -> !fluid.isEmpty())
                .map(FluidStack::copy)
                .toList();

        ItemStack result = primaryResult(itemOutputs);

        if (result.isEmpty() && fluidOutputs.isEmpty()) {
            return;
        }

        if (!result.isEmpty() && !result.isItemEnabled(context.level().enabledFeatures())) {
            return;
        }

        recipes.add(new BasinCompactingBreakTableRecipeOption(
                recipe,
                result,
                itemSources,
                linkedStorage,
                fluidSources,
                fluidOutputs,
                bonusOutputs(itemOutputs)
        ));
    }

    private Optional<List<BreakTableItemSource>> findItemSources(
            BreakTableRecipeContext context,
            List<Ingredient> ingredients,
            Container linkedStorage
    ) {
        List<Ingredient> filteredIngredients = ingredients.stream()
                .filter(this::isUsableItemIngredient)
                .toList();

        AvailableIngredientPool pool = createAvailableIngredientPool(context, linkedStorage);

        List<BreakTableItemSource> assignedSources = new ArrayList<>();
        for (int i = 0; i < filteredIngredients.size(); i++) {
            assignedSources.add(null);
        }

        return assignIngredient(context, filteredIngredients, pool, assignedSources, 0)
                ? Optional.of(assignedSources)
                : Optional.empty();
    }

    private boolean isUsableItemIngredient(Ingredient ingredient) {
        return ingredient != null
                && (!ingredient.isEmpty() || ingredient.getItems().length > 0);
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

        for (int i = 0; i < pool.sources().size(); i++) {
            if (pool.counts().get(i) <= 0) {
                continue;
            }

            BreakTableItemSource source = pool.sources().get(i);
            ItemStack stack = getStack(context, pool.linkedStorage(), source);

            if (stack.isEmpty()) {
                continue;
            }

            if (!ingredient.test(stack)) {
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

    private ItemStack primaryResult(List<ProcessingOutput> outputs) {
        if (outputs.isEmpty()) {
            return ItemStack.EMPTY;
        }

        return outputs.get(0).getStack().copy();
    }

    private List<ProcessingOutput> bonusOutputs(List<ProcessingOutput> outputs) {
        if (outputs.size() <= 1) {
            return List.of();
        }

        return List.copyOf(outputs.subList(1, outputs.size()));
    }

    @SuppressWarnings("unchecked")
    private RecipeType<CompactingRecipe> compactingRecipeType() {
        return (RecipeType<CompactingRecipe>) AllRecipeTypes.COMPACTING.getType();
    }

    private boolean isBasin(BlockState state) {
        return BASIN_ID.equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock())));
    }

    private record AvailableIngredientPool(
            List<BreakTableItemSource> sources,
            List<Integer> counts,
            Container linkedStorage
    ) {
    }
}
