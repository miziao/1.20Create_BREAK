package com.mizi.create_break.recipe.create.crushing;

import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.crusher.CrushingRecipe;
import com.simibubi.create.content.kinetics.millstone.MillingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

public class CrushingWheelLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final String CRUSHING_WHEEL_ID = "create:crushing_wheel";

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return isCrushingWheel(context.sourceState());
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Set<Integer> slotsWithCrushingRecipe = collectCrushingRecipes(context, recipes);

        // 粉碎轮原版逻辑：没有 CRUSHING 配方时，才回退到 MILLING 配方
        collectMillingFallbackRecipes(context, recipes, slotsWithCrushingRecipe);
    }

    private Set<Integer> collectCrushingRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Set<Integer> matchedSlots = new HashSet<>();

        for (CrushingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(crushingRecipeType())) {
            OptionalInt inputSlot = findInputSlot(context, recipe);

            if (inputSlot.isEmpty()) {
                continue;
            }

            int slot = inputSlot.getAsInt();
            matchedSlots.add(slot);

            addProcessingRecipeOption(context, recipes, recipe, slot, recipe.getRollableResults());
        }

        return matchedSlots;
    }

    private void collectMillingFallbackRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Set<Integer> slotsWithCrushingRecipe
    ) {
        for (MillingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(millingRecipeType())) {
            OptionalInt inputSlot = findInputSlot(context, recipe);

            if (inputSlot.isEmpty()) {
                continue;
            }

            int slot = inputSlot.getAsInt();

            if (slotsWithCrushingRecipe.contains(slot)) {
                continue;
            }

            addProcessingRecipeOption(context, recipes, recipe, slot, recipe.getRollableResults());
        }
    }

    private void addProcessingRecipeOption(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            net.minecraft.world.item.crafting.Recipe<?> recipe,
            int inputSlot,
            List<ProcessingOutput> outputs
    ) {
        ItemStack result = primaryResult(outputs);

        if (!result.isEmpty() && result.isItemEnabled(context.level().enabledFeatures())) {
            recipes.add(new CrushingWheelBreakTableRecipeOption(
                    recipe,
                    result,
                    List.of(inputSlot),
                    bonusOutputs(outputs)
            ));
        }
    }

    @SuppressWarnings("unchecked")
    private RecipeType<CrushingRecipe> crushingRecipeType() {
        return (RecipeType<CrushingRecipe>) AllRecipeTypes.CRUSHING.getType();
    }

    @SuppressWarnings("unchecked")
    private RecipeType<MillingRecipe> millingRecipeType() {
        return (RecipeType<MillingRecipe>) AllRecipeTypes.MILLING.getType();
    }

    private OptionalInt findInputSlot(BreakTableRecipeContext context, CrushingRecipe recipe) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (!stack.isEmpty() && recipe.matches(singleInput(stack), context.level())) {
                return OptionalInt.of(slot);
            }
        }

        return OptionalInt.empty();
    }

    private OptionalInt findInputSlot(BreakTableRecipeContext context, MillingRecipe recipe) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (!stack.isEmpty() && recipe.matches(singleInput(stack), context.level())) {
                return OptionalInt.of(slot);
            }
        }

        return OptionalInt.empty();
    }

    private RecipeWrapper singleInput(ItemStack stack) {
        ItemStack input = stack.copy();
        input.setCount(1);

        ItemStackHandler handler = new ItemStackHandler(1);
        handler.setStackInSlot(0, input);

        return new RecipeWrapper(handler);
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

    private boolean isCrushingWheel(BlockState state) {
        return CRUSHING_WHEEL_ID.equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock())));
    }
}