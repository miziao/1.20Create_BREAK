package com.mizi.create_break.recipe.create.millstone;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.storage.BreakTableLinkedStorages;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.millstone.MillingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class MillstoneLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final ResourceLocation MILLSTONE_ID = Objects.requireNonNull(ResourceLocation.tryBuild("create", "millstone"));

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return MILLSTONE_ID.equals(BuiltInRegistries.BLOCK.getKey(context.sourceState().getBlock()));
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();

        for (RecipeHolder<MillingRecipe> recipeHolder : context.level()
                .getRecipeManager()
                .getAllRecipesFor(millingRecipeType())) {
            MillingRecipe recipe = recipeHolder.value();
            Optional<SourceMatch> sourceMatch = findInputSource(context, linkedStorage, recipe);

            if (sourceMatch.isEmpty()) {
                continue;
            }

            ItemStack result = primaryResult(recipe);

            if (result.isEmpty()) {
                continue;
            }

            if (!result.isItemEnabled(context.level().enabledFeatures())) {
                continue;
            }

            recipes.add(new MillstoneBreakTableRecipeOption(
                    recipeHolder,
                    result,
                    List.of(sourceMatch.get().source()),
                    sourceMatch.get().linkedStorage(),
                    bonusOutputs(recipe)
            ));
        }
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private RecipeType<MillingRecipe> millingRecipeType() {
        return (RecipeType<MillingRecipe>) (RecipeType) AllRecipeTypes.MILLING.getType();
    }

    private Optional<SourceMatch> findInputSource(
            BreakTableRecipeContext context,
            Container linkedStorage,
            MillingRecipe recipe
    ) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (!canUseStack(stack)) {
                continue;
            }

            if (recipe.matches(singleInput(stack), context.level())) {
                return Optional.of(new SourceMatch(
                        BreakTableItemSource.craft(slot),
                        null,
                        stack
                ));
            }
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);

                if (!canUseStack(stack)) {
                    continue;
                }

                if (recipe.matches(singleInput(stack), context.level())) {
                    return Optional.of(new SourceMatch(
                            BreakTableItemSource.storage(slot),
                            linkedStorage,
                            stack
                    ));
                }
            }
        }

        return Optional.empty();
    }

    private boolean canUseStack(ItemStack stack) {
        return !stack.isEmpty();
    }

    private RecipeWrapper singleInput(ItemStack stack) {
        ItemStack input = stack.copy();
        input.setCount(1);

        ItemStackHandler handler = new ItemStackHandler(1);
        handler.setStackInSlot(0, input);

        return new RecipeWrapper(handler);
    }

    private ItemStack primaryResult(MillingRecipe recipe) {
        List<ProcessingOutput> outputs = recipe.getRollableResults();

        if (outputs.isEmpty()) {
            return ItemStack.EMPTY;
        }

        return outputs.get(0).getStack().copy();
    }

    private List<ProcessingOutput> bonusOutputs(MillingRecipe recipe) {
        List<ProcessingOutput> outputs = recipe.getRollableResults();

        if (outputs.size() <= 1) {
            return List.of();
        }

        return List.copyOf(outputs.subList(1, outputs.size()));
    }

    private record SourceMatch(
            BreakTableItemSource source,
            Container linkedStorage,
            ItemStack stack
    ) {
    }
}
