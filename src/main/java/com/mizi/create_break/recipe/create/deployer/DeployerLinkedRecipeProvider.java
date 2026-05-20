package com.mizi.create_break.recipe.create.deployer;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidOutputs;
import com.mizi.create_break.recipe.storage.BreakTableLinkedStorages;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.equipment.sandPaper.SandPaperPolishingRecipe;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DeployerLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final String DEPLOYER_ID = "create:deployer";

    private static final String SAND_PAPER_ID = "create:sand_paper";
    private static final String RED_SAND_PAPER_ID = "create:red_sand_paper";

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return isDeployer(context.sourceState());
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Optional<Container> linkedStorage = BreakTableLinkedStorages.findFirst(context.level(), context.tablePos());

        collectDeployingRecipes(context, recipes, linkedStorage.orElse(null));
        collectItemApplicationRecipes(context, recipes, linkedStorage.orElse(null));
        collectSandpaperRecipes(context, recipes, linkedStorage.orElse(null));
    }

    private void collectDeployingRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Container linkedStorage
    ) {
        for (DeployerApplicationRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(deployingRecipeType())) {
            List<Ingredient> ingredients = recipe.getIngredients().stream()
                    .filter(ingredient -> !ingredient.isEmpty())
                    .toList();

            if (ingredients.size() < 2) {
                continue;
            }

            Ingredient processedIngredient = ingredients.get(0);
            Ingredient heldIngredient = ingredients.get(1);

            Optional<SourcePair> sourcePair = findSourcePair(context, linkedStorage, processedIngredient, heldIngredient);
            if (sourcePair.isEmpty()) {
                continue;
            }

            boolean keepHeldItem = keepHeldItem(recipe);
            addTwoInputProcessingRecipe(
                    context,
                    recipes,
                    recipe,
                    sourcePair.get(),
                    linkedStorage,
                    keepHeldItem,
                    recipe.getRollableResults()
            );
        }
    }

    private void collectItemApplicationRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Container linkedStorage
    ) {
        for (ItemApplicationRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(itemApplicationRecipeType())) {
            Ingredient processedIngredient = getProcessedItem(recipe);
            Ingredient heldIngredient = getRequiredHeldItem(recipe);

            if (processedIngredient.isEmpty() || heldIngredient.isEmpty()) {
                continue;
            }

            Optional<SourcePair> sourcePair = findSourcePair(context, linkedStorage, processedIngredient, heldIngredient);
            if (sourcePair.isEmpty()) {
                continue;
            }

            boolean keepHeldItem = keepHeldItem(recipe);
            addTwoInputProcessingRecipe(
                    context,
                    recipes,
                    recipe,
                    sourcePair.get(),
                    linkedStorage,
                    keepHeldItem,
                    recipe.getRollableResults()
            );
        }
    }

    private void collectSandpaperRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Container linkedStorage
    ) {
        for (SandPaperPolishingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(sandpaperRecipeType())) {
            List<Ingredient> ingredients = recipe.getIngredients().stream()
                    .filter(ingredient -> !ingredient.isEmpty())
                    .toList();

            if (ingredients.isEmpty()) {
                continue;
            }

            Ingredient processedIngredient = ingredients.get(0);

            Optional<BreakTableItemSource> processedSource = findSource(
                    context,
                    linkedStorage,
                    processedIngredient,
                    List.of()
            );

            if (processedSource.isEmpty()) {
                continue;
            }

            Optional<BreakTableItemSource> sandpaperSource = findSandpaperSource(
                    context,
                    linkedStorage,
                    List.of(processedSource.get())
            );

            if (sandpaperSource.isEmpty()) {
                continue;
            }

            List<ProcessingOutput> outputs = recipe.getRollableResults();
            ItemStack result = primaryResult(outputs);

            if (result.isEmpty() || !result.isItemEnabled(context.level().enabledFeatures())) {
                continue;
            }

            recipes.add(new DeployerBreakTableRecipeOption(
                    recipe,
                    result,
                    List.of(processedSource.get()),
                    linkedStorage,
                    sandpaperSource.get(),
                    bonusOutputs(outputs)
            ));
        }
    }

    private void addTwoInputProcessingRecipe(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            net.minecraft.world.item.crafting.Recipe<?> recipe,
            SourcePair sourcePair,
            Container linkedStorage,
            boolean keepHeldItem,
            List<ProcessingOutput> outputs
    ) {
        ItemStack result = primaryResult(outputs);

        if (result.isEmpty() || !result.isItemEnabled(context.level().enabledFeatures())) {
            return;
        }

        List<BreakTableItemSource> consumedSources = new ArrayList<>();
        consumedSources.add(sourcePair.processedSource());

        BreakTableItemSource toolSource = null;

        if (keepHeldItem) {
            toolSource = sourcePair.heldSource();
        } else {
            consumedSources.add(sourcePair.heldSource());
        }

        recipes.add(new DeployerBreakTableRecipeOption(
                recipe,
                result,
                consumedSources,
                linkedStorage,
                toolSource,
                bonusOutputs(outputs)
        ));
    }

    private Optional<SourcePair> findSourcePair(
            BreakTableRecipeContext context,
            Container linkedStorage,
            Ingredient processedIngredient,
            Ingredient heldIngredient
    ) {
        Optional<BreakTableItemSource> processedSource = findSource(
                context,
                linkedStorage,
                processedIngredient,
                List.of()
        );

        if (processedSource.isEmpty()) {
            return Optional.empty();
        }

        Optional<BreakTableItemSource> heldSource = findSource(
                context,
                linkedStorage,
                heldIngredient,
                List.of(processedSource.get())
        );

        if (heldSource.isEmpty()) {
            return Optional.empty();
        }

        RecipeWrapper wrapper = twoInput(
                getStack(context, linkedStorage, processedSource.get()),
                getStack(context, linkedStorage, heldSource.get())
        );

        return Optional.of(new SourcePair(processedSource.get(), heldSource.get(), wrapper));
    }

    private Optional<BreakTableItemSource> findSource(
            BreakTableRecipeContext context,
            Container linkedStorage,
            Ingredient ingredient,
            List<BreakTableItemSource> alreadyUsed
    ) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            BreakTableItemSource source = BreakTableItemSource.craft(slot);

            ItemStack stack = context.inputs().getItem(slot);
            if (canUseSource(source, stack, ingredient, alreadyUsed)) {
                return Optional.of(source);
            }
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                BreakTableItemSource source = BreakTableItemSource.storage(slot);

                ItemStack stack = linkedStorage.getItem(slot);
                if (canUseSource(source, stack, ingredient, alreadyUsed)) {
                    return Optional.of(source);
                }
            }
        }

        return Optional.empty();
    }

    private Optional<BreakTableItemSource> findSandpaperSource(
            BreakTableRecipeContext context,
            Container linkedStorage,
            List<BreakTableItemSource> alreadyUsed
    ) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            BreakTableItemSource source = BreakTableItemSource.craft(slot);

            ItemStack stack = context.inputs().getItem(slot);
            if (canUseSandpaper(source, stack, alreadyUsed)) {
                return Optional.of(source);
            }
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                BreakTableItemSource source = BreakTableItemSource.storage(slot);

                ItemStack stack = linkedStorage.getItem(slot);
                if (canUseSandpaper(source, stack, alreadyUsed)) {
                    return Optional.of(source);
                }
            }
        }

        return Optional.empty();
    }

    private boolean canUseSource(
            BreakTableItemSource source,
            ItemStack stack,
            Ingredient ingredient,
            List<BreakTableItemSource> alreadyUsed
    ) {
        if (stack.isEmpty()) {
            return false;
        }

        if (BreakTableFluidOutputs.shouldIgnoreAsCraftingIngredient(stack)) {
            return false;
        }

        int usedCount = countUsed(source, alreadyUsed);
        if (stack.getCount() <= usedCount) {
            return false;
        }

        return ingredient.test(stack);
    }

    private boolean canUseSandpaper(
            BreakTableItemSource source,
            ItemStack stack,
            List<BreakTableItemSource> alreadyUsed
    ) {
        if (stack.isEmpty()) {
            return false;
        }

        int usedCount = countUsed(source, alreadyUsed);
        if (stack.getCount() <= usedCount) {
            return false;
        }

        return isSandpaper(stack);
    }

    private int countUsed(BreakTableItemSource source, List<BreakTableItemSource> alreadyUsed) {
        int count = 0;

        for (BreakTableItemSource used : alreadyUsed) {
            if (used.equals(source)) {
                count++;
            }
        }

        return count;
    }

    private RecipeWrapper twoInput(ItemStack processed, ItemStack held) {
        ItemStackHandler handler = new ItemStackHandler(2);

        ItemStack processedCopy = processed.copy();
        processedCopy.setCount(1);

        ItemStack heldCopy = held.copy();
        heldCopy.setCount(1);

        handler.setStackInSlot(0, processedCopy);
        handler.setStackInSlot(1, heldCopy);

        return new RecipeWrapper(handler);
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

    private Ingredient getProcessedItem(ItemApplicationRecipe recipe) {
        try {
            Method method = recipe.getClass().getMethod("getProcessedItem");
            Object value = method.invoke(recipe);

            if (value instanceof Ingredient ingredient) {
                return ingredient;
            }
        } catch (ReflectiveOperationException ignored) {
        }

        List<Ingredient> ingredients = recipe.getIngredients();
        return ingredients.isEmpty() ? Ingredient.EMPTY : ingredients.get(0);
    }

    private Ingredient getRequiredHeldItem(ItemApplicationRecipe recipe) {
        try {
            Method method = recipe.getClass().getMethod("getRequiredHeldItem");
            Object value = method.invoke(recipe);

            if (value instanceof Ingredient ingredient) {
                return ingredient;
            }
        } catch (ReflectiveOperationException ignored) {
        }

        List<Ingredient> ingredients = recipe.getIngredients();
        return ingredients.size() < 2 ? Ingredient.EMPTY : ingredients.get(1);
    }

    private boolean keepHeldItem(Object recipe) {
        Boolean byMethod = callBooleanMethod(recipe, "shouldKeepHeldItem");
        if (byMethod != null) {
            return byMethod;
        }

        byMethod = callBooleanMethod(recipe, "keepHeldItem");
        if (byMethod != null) {
            return byMethod;
        }

        Boolean byField = readBooleanField(recipe, "keepHeldItem");
        if (byField != null) {
            return byField;
        }

        return false;
    }

    private Boolean callBooleanMethod(Object object, String name) {
        try {
            Method method = object.getClass().getMethod(name);
            Object value = method.invoke(object);

            if (value instanceof Boolean bool) {
                return bool;
            }
        } catch (ReflectiveOperationException ignored) {
        }

        return null;
    }

    private Boolean readBooleanField(Object object, String name) {
        try {
            Field field = object.getClass().getDeclaredField(name);
            field.setAccessible(true);

            Object value = field.get(object);
            if (value instanceof Boolean bool) {
                return bool;
            }
        } catch (ReflectiveOperationException ignored) {
        }

        return null;
    }

    private boolean isSandpaper(ItemStack stack) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null) {
            return false;
        }

        String id = key.toString();
        return SAND_PAPER_ID.equals(id) || RED_SAND_PAPER_ID.equals(id);
    }

    @SuppressWarnings("unchecked")
    private RecipeType<DeployerApplicationRecipe> deployingRecipeType() {
        return (RecipeType<DeployerApplicationRecipe>) AllRecipeTypes.DEPLOYING.getType();
    }

    @SuppressWarnings("unchecked")
    private RecipeType<ItemApplicationRecipe> itemApplicationRecipeType() {
        return (RecipeType<ItemApplicationRecipe>) AllRecipeTypes.ITEM_APPLICATION.getType();
    }

    @SuppressWarnings("unchecked")
    private RecipeType<SandPaperPolishingRecipe> sandpaperRecipeType() {
        return (RecipeType<SandPaperPolishingRecipe>) AllRecipeTypes.SANDPAPER_POLISHING.getType();
    }

    private boolean isDeployer(BlockState state) {
        return DEPLOYER_ID.equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock())));
    }

    private record SourcePair(
            BreakTableItemSource processedSource,
            BreakTableItemSource heldSource,
            RecipeWrapper wrapper
    ) {
    }
}