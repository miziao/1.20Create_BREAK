package com.mizi.create_break.recipe.create.sequenced;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidOutputs;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSource;
import com.mizi.create_break.recipe.storage.BreakTableLinkedStorages;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.fluid.FluidIngredient;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SequencedAssemblyLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final String DEPOT_ID = "create:depot";

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return isDepot(context.sourceState());
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Optional<Container> linkedStorage = BreakTableLinkedStorages.findFirst(context.level(), context.tablePos());

        for (SequencedAssemblyRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(sequencedAssemblyRecipeType())) {
            Optional<SequencedAssemblyRequirements> requirements = collectRequirements(recipe);
            if (requirements.isEmpty()) {
                continue;
            }

            Optional<List<BreakTableItemSource>> craftOnlySources = findItemSources(
                    context,
                    requirements.get().itemIngredients(),
                    null
            );

            Optional<List<BreakTableFluidSource>> craftOnlyFluidSources = craftOnlySources.isPresent()
                    ? findFluidSources(context, requirements.get().fluidIngredients(), craftOnlySources.get())
                    : Optional.empty();

            if (craftOnlySources.isPresent() && craftOnlyFluidSources.isPresent()) {
                addRecipeOption(context, recipes, recipe, craftOnlySources.get(), null, craftOnlyFluidSources.get());
                continue;
            }

            if (linkedStorage.isEmpty()) {
                continue;
            }

            Optional<List<BreakTableItemSource>> sourcesWithStorage = findItemSources(
                    context,
                    requirements.get().itemIngredients(),
                    linkedStorage.get()
            );

            if (sourcesWithStorage.isEmpty()) {
                continue;
            }

            Optional<List<BreakTableFluidSource>> fluidSources = findFluidSources(
                    context,
                    requirements.get().fluidIngredients(),
                    sourcesWithStorage.get()
            );

            if (fluidSources.isEmpty()) {
                continue;
            }

            addRecipeOption(context, recipes, recipe, sourcesWithStorage.get(), linkedStorage.get(), fluidSources.get());
        }
    }

    private Optional<SequencedAssemblyRequirements> collectRequirements(SequencedAssemblyRecipe recipe) {
        List<Ingredient> itemIngredients = new ArrayList<>();
        List<FluidIngredient> fluidIngredients = new ArrayList<>();

        Ingredient initialIngredient = recipe.getIngredient();
        if (initialIngredient == null || initialIngredient.isEmpty()) {
            return Optional.empty();
        }

        itemIngredients.add(initialIngredient);

        ItemStack transitionalItem = getTransitionalItem(recipe);
        List<?> sequence = getSequence(recipe);
        int loops = recipe.getLoops();

        for (int loop = 0; loop < loops; loop++) {
            for (Object sequencedRecipe : sequence) {
                Object innerRecipe = getInnerRecipe(sequencedRecipe);
                if (innerRecipe == null) {
                    continue;
                }

                for (Ingredient ingredient : getRecipeIngredients(innerRecipe)) {
                    if (ingredient.isEmpty()) {
                        continue;
                    }

                    if (!transitionalItem.isEmpty() && ingredient.test(transitionalItem)) {
                        continue;
                    }

                    itemIngredients.add(ingredient);
                }

                fluidIngredients.addAll(getFluidIngredients(innerRecipe));
            }
        }

        if (recipe.resultPool.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new SequencedAssemblyRequirements(itemIngredients, fluidIngredients));
    }

    private void addRecipeOption(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            SequencedAssemblyRecipe recipe,
            List<BreakTableItemSource> itemSources,
            Container linkedStorage,
            List<BreakTableFluidSource> fluidSources
    ) {
        ItemStack displayResult = primaryResult(recipe.resultPool);

        if (displayResult.isEmpty()) {
            return;
        }

        if (!displayResult.isItemEnabled(context.level().enabledFeatures())) {
            return;
        }

        recipes.add(new SequencedAssemblyBreakTableRecipeOption(
                recipe,
                displayResult,
                itemSources,
                linkedStorage,
                fluidSources,
                recipe.resultPool
        ));
    }

    private Optional<List<BreakTableItemSource>> findItemSources(
            BreakTableRecipeContext context,
            List<Ingredient> ingredients,
            Container linkedStorage
    ) {
        AvailableIngredientPool pool = createAvailableIngredientPool(context, linkedStorage);

        List<BreakTableItemSource> assignedSources = new ArrayList<>();
        for (int i = 0; i < ingredients.size(); i++) {
            assignedSources.add(null);
        }

        return assignIngredient(context, ingredients, pool, assignedSources, 0)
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

    private ItemStack primaryResult(List<ProcessingOutput> resultPool) {
        if (resultPool.isEmpty()) {
            return ItemStack.EMPTY;
        }

        return resultPool.get(0).getStack().copy();
    }

    private ItemStack getTransitionalItem(SequencedAssemblyRecipe recipe) {
        try {
            Method method = recipe.getClass().getMethod("getTransitionalItem");
            Object value = method.invoke(recipe);

            if (value instanceof ItemStack stack) {
                return stack.copy();
            }
        } catch (ReflectiveOperationException ignored) {
        }

        return ItemStack.EMPTY;
    }

    private List<?> getSequence(SequencedAssemblyRecipe recipe) {
        try {
            Method method = recipe.getClass().getMethod("getSequence");
            Object value = method.invoke(recipe);

            if (value instanceof List<?> list) {
                return list;
            }
        } catch (ReflectiveOperationException ignored) {
        }

        return List.of();
    }

    private Object getInnerRecipe(Object sequencedRecipe) {
        try {
            Method method = sequencedRecipe.getClass().getMethod("getRecipe");
            return method.invoke(sequencedRecipe);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private List<Ingredient> getRecipeIngredients(Object recipeObject) {
        if (recipeObject instanceof Recipe<?> recipe) {
            return recipe.getIngredients();
        }

        return List.of();
    }

    @SuppressWarnings("unchecked")
    private List<FluidIngredient> getFluidIngredients(Object recipeObject) {
        try {
            Method method = recipeObject.getClass().getMethod("getFluidIngredients");
            Object value = method.invoke(recipeObject);

            if (!(value instanceof Iterable<?> iterable)) {
                return List.of();
            }

            List<FluidIngredient> fluidIngredients = new ArrayList<>();
            for (Object object : iterable) {
                if (object instanceof FluidIngredient fluidIngredient) {
                    fluidIngredients.add(fluidIngredient);
                }
            }

            return fluidIngredients;
        } catch (ReflectiveOperationException ignored) {
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private RecipeType<SequencedAssemblyRecipe> sequencedAssemblyRecipeType() {
        return (RecipeType<SequencedAssemblyRecipe>) AllRecipeTypes.SEQUENCED_ASSEMBLY.getType();
    }

    private boolean isDepot(BlockState state) {
        return DEPOT_ID.equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock())));
    }

    private record SequencedAssemblyRequirements(
            List<Ingredient> itemIngredients,
            List<FluidIngredient> fluidIngredients
    ) {
    }

    private record AvailableIngredientPool(
            List<BreakTableItemSource> sources,
            List<Integer> counts,
            Container linkedStorage
    ) {
    }
}