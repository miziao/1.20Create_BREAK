package com.mizi.create_break.recipe.create.mixer;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidInputMatcher;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSource;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.fluids.potion.PotionMixingRecipes;
import com.simibubi.create.content.kinetics.mixer.MixingRecipe;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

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
        Container linkedStorage = context.linkedStorage();

        collectMixingRecipes(context, recipes, addedRecipeIds, linkedStorage);
        collectAutoBrewingRecipes(context, recipes, addedRecipeIds, linkedStorage);
        collectAutoShapelessRecipes(context, recipes, addedRecipeIds, linkedStorage);
    }

    private void collectMixingRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Set<String> addedRecipeIds,
            Container linkedStorage
    ) {
        for (RecipeHolder<MixingRecipe> recipeHolder : context.level()
                .getRecipeManager()
                .getAllRecipesFor(mixingRecipeType())) {

            addBasinRecipeOption(
                    context,
                    recipes,
                    addedRecipeIds,
                    recipeHolder,
                    recipeHolder.id().toString(),
                    recipeHolder.value(),
                    linkedStorage,
                    false
            );
        }
    }

    private void collectAutoBrewingRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Set<String> addedRecipeIds,
            Container linkedStorage
    ) {
        int index = 0;

        for (MixingRecipe recipe : getPotionMixingRecipes(context.level())) {
            addBasinRecipeOption(
                    context,
                    recipes,
                    addedRecipeIds,
                    null,
                    syntheticPotionRecipeId(recipe, index++),
                    recipe,
                    linkedStorage,
                    true
            );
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

            Class<?> parameterType = method.getParameterTypes()[0];
            if (!Level.class.isAssignableFrom(parameterType)) {
                return false;
            }

            Object value = method.invoke(null, level);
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

                if (!Level.class.isAssignableFrom(parameterType)) {
                    return;
                }

                value = method.invoke(null, level);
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
            // 当前 Create 版本如果不能读取动态酿造配方，就跳过自动酿造配方。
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
            Set<String> addedRecipeIds,
            Container linkedStorage
    ) {
        for (RecipeHolder<CraftingRecipe> recipeHolder : context.level()
                .getRecipeManager()
                .getAllRecipesFor(RecipeType.CRAFTING)) {

            CraftingRecipe recipe = recipeHolder.value();

            if (recipe instanceof ShapedRecipe) {
                continue;
            }

            List<Ingredient> ingredients = recipe.getIngredients().stream()
                    .filter(this::isUsableItemIngredient)
                    .toList();

            if (ingredients.size() <= 1) {
                continue;
            }

            Optional<List<BreakTableItemSource>> itemSources = findItemIngredientSources(
                    context,
                    ingredients,
                    linkedStorage
            );

            if (itemSources.isEmpty()) {
                continue;
            }

            String id = recipeHolder.id().toString();
            if (!addedRecipeIds.add(id)) {
                continue;
            }

            ItemStack result = recipe.getResultItem(context.level().registryAccess()).copy();

            if (result.isEmpty()) {
                result = recipe.assemble(
                        createCraftingInput(context.inputs()),
                        context.level().registryAccess()
                );
            }

            if (!result.isEmpty() && result.isItemEnabled(context.level().enabledFeatures())) {
                recipes.add(new BreakTableRecipeOption(
                        recipeHolder,
                        result,
                        itemSources.get(),
                        linkedStorage
                ));
            }
        }
    }

    private void addBasinRecipeOption(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Set<String> addedRecipeIds,
            RecipeHolder<? extends BasinRecipe> recipeHolder,
            String recipeId,
            BasinRecipe recipe,
            Container linkedStorage,
            boolean automaticBrewing
    ) {
        Optional<List<BreakTableItemSource>> itemSources = findItemIngredientSources(
                context,
                recipe.getIngredients(),
                linkedStorage
        );

        if (itemSources.isEmpty()) {
            return;
        }

        Optional<List<BreakTableFluidSource>> fluidSources = BreakTableFluidInputMatcher.find(
                context.inputs(),
                recipe.getFluidIngredients(),
                itemSources.get()
        );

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

        if (!addedRecipeIds.add(recipeId)) {
            return;
        }

        if (!result.isEmpty() && !result.isItemEnabled(context.level().enabledFeatures())) {
            return;
        }

        if (recipeHolder != null) {
            recipes.add(new MixerBreakTableRecipeOption(
                    recipeHolder,
                    result,
                    itemSources.get(),
                    linkedStorage,
                    bonusOutputs,
                    fluidOutputs,
                    fluidSources.get(),
                    automaticBrewing
            ));
        } else {
            recipes.add(new MixerBreakTableRecipeOption(
                    recipe,
                    result,
                    itemSources.get(),
                    linkedStorage,
                    bonusOutputs,
                    fluidOutputs,
                    fluidSources.get(),
                    automaticBrewing
            ));
        }
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private RecipeType<MixingRecipe> mixingRecipeType() {
        return (RecipeType<MixingRecipe>) (RecipeType) AllRecipeTypes.MIXING.getType();
    }

    private Optional<List<BreakTableItemSource>> findItemIngredientSources(
            BreakTableRecipeContext context,
            List<Ingredient> ingredients,
            Container linkedStorage
    ) {
        List<Ingredient> filteredIngredients = ingredients.stream()
                .filter(this::isUsableItemIngredient)
                .toList();

        AvailableIngredientPool pool = createAvailableIngredientPool(context, linkedStorage);

        List<BreakTableItemSource> ingredientSources = new ArrayList<>();
        for (int i = 0; i < filteredIngredients.size(); i++) {
            ingredientSources.add(null);
        }

        return assignIngredient(context, filteredIngredients, pool, ingredientSources, 0)
                ? Optional.of(ingredientSources)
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
            ItemStack stack = getStack(context, pool.linkedStorage(), source);

            if (stack.isEmpty()) {
                continue;
            }

            if (!ingredient.test(stack)) {
                continue;
            }

            pool.counts().set(i, pool.counts().get(i) - 1);
            ingredientSources.set(index, source);

            if (assignIngredient(context, ingredients, pool, ingredientSources, index + 1)) {
                return true;
            }

            pool.counts().set(i, pool.counts().get(i) + 1);
            ingredientSources.set(index, null);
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

    private boolean isUsableItemIngredient(Ingredient ingredient) {
        return ingredient != null
                && (!ingredient.isEmpty() || ingredient.getItems().length > 0);
    }

    private CraftingInput createCraftingInput(Container inputs) {
        int width = 3;
        int height = 3;

        List<ItemStack> items = new ArrayList<>(width * height);

        for (int slot = 0; slot < width * height; slot++) {
            if (slot < inputs.getContainerSize()) {
                items.add(inputs.getItem(slot).copy());
            } else {
                items.add(ItemStack.EMPTY);
            }
        }

        return CraftingInput.of(width, height, items);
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

    private String syntheticPotionRecipeId(MixingRecipe recipe, int index) {
        return "create_break:auto_potion_mixing/"
                + recipe.getClass().getName()
                + "/"
                + index
                + "/"
                + Integer.toUnsignedString(System.identityHashCode(recipe), 16);
    }

    private boolean isMechanicalMixer(BlockState state) {
        return MIXER_ID.equals(String.valueOf(BuiltInRegistries.BLOCK.getKey(state.getBlock())));
    }

    private record AvailableIngredientPool(
            List<BreakTableItemSource> sources,
            List<Integer> counts,
            Container linkedStorage
    ) {
    }
}
