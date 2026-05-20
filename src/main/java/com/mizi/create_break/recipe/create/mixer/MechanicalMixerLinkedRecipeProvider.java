package com.mizi.create_break.recipe.create.mixer;

import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidOutputs;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSource;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.fluids.potion.PotionMixingRecipes;
import com.simibubi.create.content.kinetics.mixer.MixingRecipe;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.foundation.fluid.FluidIngredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class MechanicalMixerLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final String MIXER_ID = "create:mechanical_mixer";

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return isMechanicalMixer(context.sourceState());
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Set<String> addedRecipeIds = new HashSet<>();

        collectMixingRecipes(context, recipes, addedRecipeIds);
        collectAutoBrewingRecipes(context, recipes, addedRecipeIds);
        collectAutoShapelessRecipes(context, recipes, addedRecipeIds);
    }

    private void collectMixingRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Set<String> addedRecipeIds
    ) {
        for (MixingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(mixingRecipeType())) {
            addBasinRecipeOption(context, recipes, addedRecipeIds, recipe);
        }
    }

    private void collectAutoBrewingRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Set<String> addedRecipeIds
    ) {
        for (MixingRecipe recipe : getPotionMixingRecipes(context.level())) {
            addBasinRecipeOption(context, recipes, addedRecipeIds, recipe);
        }
    }

    private List<MixingRecipe> getPotionMixingRecipes(Level level) {
        List<MixingRecipe> result = new ArrayList<>();

        if (tryCollectSortedPotionRecipes(level, result)) {
            return result;
        }

        tryCollectCreatedPotionRecipes(level, result);
        return result;
    }

    private boolean tryCollectSortedPotionRecipes(Level level, List<MixingRecipe> result) {
        try {
            Method method = findPotionMethod("sortRecipesByItem", 1);
            if (method == null) {
                return false;
            }

            method.setAccessible(true);

            Object value;
            Class<?> parameterType = method.getParameterTypes()[0];
            if (Level.class.isAssignableFrom(parameterType)) {
                value = method.invoke(null, level);
            } else {
                return false;
            }

            if (!(value instanceof Map<?, ?> map)) {
                return false;
            }

            for (Object recipesObject : map.values()) {
                if (!(recipesObject instanceof Iterable<?> iterable)) {
                    continue;
                }

                for (Object recipeObject : iterable) {
                    addPotionRecipeObject(recipeObject, result);
                }
            }

            return !result.isEmpty();
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }

    private void tryCollectCreatedPotionRecipes(Level level, List<MixingRecipe> result) {
        try {
            Method method = findPotionMethod("createRecipes", 1);
            Object value;

            if (method != null) {
                method.setAccessible(true);
                Class<?> parameterType = method.getParameterTypes()[0];

                if (Level.class.isAssignableFrom(parameterType)) {
                    value = method.invoke(null, level);
                } else {
                    return;
                }
            } else {
                method = findPotionMethod("createRecipes", 0);
                if (method == null) {
                    return;
                }

                method.setAccessible(true);
                value = method.invoke(null);
            }

            if (!(value instanceof Iterable<?> iterable)) {
                return;
            }

            for (Object recipeObject : iterable) {
                addPotionRecipeObject(recipeObject, result);
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }

    private Method findPotionMethod(String name, int parameterCount) {
        for (Method method : PotionMixingRecipes.class.getDeclaredMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == parameterCount) {
                return method;
            }
        }

        return null;
    }

    private void addPotionRecipeObject(Object recipeObject, List<MixingRecipe> result) {
        if (recipeObject instanceof MixingRecipe recipe) {
            result.add(recipe);
            return;
        }

        try {
            Method valueMethod = recipeObject.getClass().getMethod("value");
            Object value = valueMethod.invoke(recipeObject);

            if (value instanceof MixingRecipe recipe) {
                result.add(recipe);
            }
        } catch (ReflectiveOperationException ignored) {
        }
    }

    private void collectAutoShapelessRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Set<String> addedRecipeIds
    ) {
        for (CraftingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (recipe instanceof ShapedRecipe) {
                continue;
            }

            List<Ingredient> ingredients = recipe.getIngredients().stream()
                    .filter(ingredient -> !ingredient.isEmpty())
                    .toList();

            if (ingredients.size() <= 1) {
                continue;
            }

            Optional<List<Integer>> itemSlots = findItemIngredientSlots(context, ingredients);
            if (itemSlots.isEmpty()) {
                continue;
            }

            String id = recipe.getId().toString();
            if (!addedRecipeIds.add(id)) {
                continue;
            }

            ItemStack result = recipe.getResultItem(context.level().registryAccess()).copy();
            if (result.isEmpty()) {
                result = recipe.assemble(context.inputs(), context.level().registryAccess());
            }

            if (!result.isEmpty() && result.isItemEnabled(context.level().enabledFeatures())) {
                recipes.add(new BreakTableRecipeOption(recipe, result, itemSlots.get()));
            }
        }
    }

    private void addBasinRecipeOption(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Set<String> addedRecipeIds,
            BasinRecipe recipe
    ) {
        Optional<List<Integer>> itemSlots = findItemIngredientSlots(context, recipe.getIngredients());
        if (itemSlots.isEmpty()) {
            return;
        }

        Optional<List<BreakTableFluidSource>> fluidSources = findFluidSources(context, recipe.getFluidIngredients(), itemSlots.get());
        if (fluidSources.isEmpty()) {
            return;
        }

        List<ProcessingOutput> outputs = recipe.getRollableResults();
        List<FluidStack> fluidOutputs = recipe.getFluidResults().stream()
                .filter(fluid -> !fluid.isEmpty())
                .map(FluidStack::copy)
                .toList();

        ItemStack result = primaryResult(outputs);
        List<ProcessingOutput> bonusOutputs = bonusOutputs(outputs);

        if (result.isEmpty() && fluidOutputs.isEmpty()) {
            return;
        }

        String id = recipe.getId().toString();
        if (!addedRecipeIds.add(id)) {
            return;
        }

        if (!result.isEmpty() && !result.isItemEnabled(context.level().enabledFeatures())) {
            return;
        }

        recipes.add(new MixerBreakTableRecipeOption(
                recipe,
                result,
                itemSlots.get(),
                bonusOutputs,
                fluidOutputs,
                fluidSources.get()
        ));
    }

    @SuppressWarnings("unchecked")
    private RecipeType<MixingRecipe> mixingRecipeType() {
        return (RecipeType<MixingRecipe>) AllRecipeTypes.MIXING.getType();
    }

    private Optional<List<Integer>> findItemIngredientSlots(
            BreakTableRecipeContext context,
            List<Ingredient> ingredients
    ) {
        List<Ingredient> filteredIngredients = ingredients.stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .toList();

        int[] remainingCounts = new int[context.inputs().getContainerSize()];

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);
            remainingCounts[slot] = isFluidContainer(stack) ? 0 : stack.getCount();
        }

        List<Integer> ingredientSlots = new ArrayList<>();
        for (int i = 0; i < filteredIngredients.size(); i++) {
            ingredientSlots.add(-1);
        }

        return assignIngredient(context, filteredIngredients, remainingCounts, ingredientSlots, 0)
                ? Optional.of(ingredientSlots)
                : Optional.empty();
    }

    private boolean assignIngredient(
            BreakTableRecipeContext context,
            List<Ingredient> ingredients,
            int[] remainingCounts,
            List<Integer> ingredientSlots,
            int index
    ) {
        if (index >= ingredients.size()) {
            return true;
        }

        Ingredient ingredient = ingredients.get(index);

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (isFluidContainer(stack)) {
                continue;
            }

            if (remainingCounts[slot] <= 0 || !ingredient.test(stack)) {
                continue;
            }

            remainingCounts[slot]--;
            ingredientSlots.set(index, slot);

            if (assignIngredient(context, ingredients, remainingCounts, ingredientSlots, index + 1)) {
                return true;
            }

            remainingCounts[slot]++;
            ingredientSlots.set(index, -1);
        }

        return false;
    }

    private Optional<List<BreakTableFluidSource>> findFluidSources(
            BreakTableRecipeContext context,
            List<FluidIngredient> fluidIngredients,
            List<Integer> consumedItemSlots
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
                    consumedItemSlots,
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
            List<Integer> consumedItemSlots,
            List<ItemStack> simulatedInputs
    ) {
        int requiredAmount = fluidIngredient.getRequiredAmount();

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            if (consumedItemSlots.contains(slot)) {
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

    private List<ItemStack> copyInputStacks(BreakTableRecipeContext context) {
        List<ItemStack> stacks = new ArrayList<>();

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack copy = context.inputs().getItem(slot).copy();
            copy.setCount(1);
            stacks.add(copy);
        }

        return stacks;
    }

    private boolean isFluidContainer(ItemStack stack) {
        return BreakTableFluidOutputs.shouldIgnoreAsCraftingIngredient(stack);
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

    private boolean isMechanicalMixer(BlockState state) {
        return MIXER_ID.equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock())));
    }
}