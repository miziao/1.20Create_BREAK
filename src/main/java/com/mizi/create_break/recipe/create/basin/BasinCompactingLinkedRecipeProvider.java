package com.mizi.create_break.recipe.create.basin;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidOutputs;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSource;
import com.mizi.create_break.recipe.storage.BreakTableLinkedStorages;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.mixer.CompactingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.foundation.fluid.FluidIngredient;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BasinCompactingLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final String BASIN_ID = "create:basin";

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return isBasin(context.sourceState());
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Optional<Container> linkedStorage = BreakTableLinkedStorages.findFirst(context.level(), context.tablePos());

        for (CompactingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(compactingRecipeType())) {
            Optional<List<BreakTableItemSource>> craftOnlyItemSources = findItemSources(
                    context,
                    recipe.getIngredients(),
                    null
            );

            Optional<List<BreakTableFluidSource>> craftOnlyFluidSources = craftOnlyItemSources.isPresent()
                    ? findFluidSources(context, recipe.getFluidIngredients(), craftOnlyItemSources.get())
                    : Optional.empty();

            if (craftOnlyItemSources.isPresent() && craftOnlyFluidSources.isPresent()) {
                addRecipeOption(context, recipes, recipe, craftOnlyItemSources.get(), null, craftOnlyFluidSources.get());
                continue;
            }

            if (linkedStorage.isEmpty()) {
                continue;
            }

            Optional<List<BreakTableItemSource>> itemSourcesWithStorage = findItemSources(
                    context,
                    recipe.getIngredients(),
                    linkedStorage.get()
            );

            if (itemSourcesWithStorage.isEmpty()) {
                continue;
            }

            Optional<List<BreakTableFluidSource>> fluidSources = findFluidSources(
                    context,
                    recipe.getFluidIngredients(),
                    itemSourcesWithStorage.get()
            );

            if (fluidSources.isEmpty()) {
                continue;
            }

            addRecipeOption(context, recipes, recipe, itemSourcesWithStorage.get(), linkedStorage.get(), fluidSources.get());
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
                .filter(ingredient -> !ingredient.isEmpty())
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

    private Optional<List<BreakTableFluidSource>> findFluidSources(
            BreakTableRecipeContext context,
            List<FluidIngredient> fluidIngredients,
            List<BreakTableItemSource> itemSources
    ) {
        if (fluidIngredients.isEmpty()) {
            return Optional.of(List.of());
        }

        List<BreakTableFluidSource> sources = new ArrayList<>();
        List<ItemStack> simulatedInputs = copyInputStacks(context);

        for (FluidIngredient fluidIngredient : fluidIngredients) {
            Optional<BreakTableFluidSource> source = findAndSimulateFluidSource(
                    context,
                    fluidIngredient,
                    itemSources,
                    simulatedInputs
            );

            if (source.isEmpty()) {
                return Optional.empty();
            }

            sources.add(source.get());
        }

        return Optional.of(sources);
    }

    private Optional<BreakTableFluidSource> findAndSimulateFluidSource(
            BreakTableRecipeContext context,
            FluidIngredient fluidIngredient,
            List<BreakTableItemSource> itemSources,
            List<ItemStack> simulatedInputs
    ) {
        int requiredAmount = fluidIngredient.getRequiredAmount();

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            if (usesCraftSlot(itemSources, slot)) {
                continue;
            }

            ItemStack simulatedStack = simulatedInputs.get(slot);
            if (simulatedStack.isEmpty()) {
                continue;
            }

            IFluidHandlerItem handler = simulatedStack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
            if (handler == null) {
                continue;
            }

            for (int tank = 0; tank < handler.getTanks(); tank++) {
                FluidStack stored = handler.getFluidInTank(tank).copy();

                if (stored.isEmpty()) {
                    continue;
                }

                if (stored.getAmount() < requiredAmount) {
                    continue;
                }

                if (!fluidIngredient.test(stored)) {
                    continue;
                }

                FluidStack requested = stored.copy();
                requested.setAmount(requiredAmount);

                FluidStack drained = handler.drain(requested, IFluidHandler.FluidAction.EXECUTE);
                if (drained.getAmount() < requiredAmount) {
                    continue;
                }

                simulatedInputs.set(slot, handler.getContainer());

                FluidStack sourceFluid = drained.copy();
                sourceFluid.setAmount(requiredAmount);
                return Optional.of(new BreakTableFluidSource(slot, sourceFluid));
            }
        }

        return Optional.empty();
    }

    private boolean usesCraftSlot(List<BreakTableItemSource> sources, int slot) {
        for (BreakTableItemSource source : sources) {
            if (source.isCraftSlot() && source.slot() == slot) {
                return true;
            }
        }

        return false;
    }

    private List<ItemStack> copyInputStacks(BreakTableRecipeContext context) {
        List<ItemStack> stacks = new ArrayList<>();

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack copy = context.inputs().getItem(slot).copy();
            copy.setCount(1);
            stacks.add(copy);
        }

        return stacks;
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