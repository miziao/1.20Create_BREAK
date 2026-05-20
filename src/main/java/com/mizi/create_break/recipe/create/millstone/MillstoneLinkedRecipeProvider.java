package com.mizi.create_break.recipe.create.millstone;

import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.millstone.MillingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

public class MillstoneLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final ResourceLocation MILLSTONE_ID = Objects.requireNonNull(ResourceLocation.tryBuild("create", "millstone"));

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return MILLSTONE_ID.equals(ForgeRegistries.BLOCKS.getKey(context.sourceState().getBlock()));
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        for (MillingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(millingRecipeType())) {
            OptionalInt inputSlot = findInputSlot(context, recipe);
            if (inputSlot.isEmpty()) {
                continue;
            }

            ItemStack result = primaryResult(recipe);
            if (!result.isEmpty() && result.isItemEnabled(context.level().enabledFeatures())) {
                recipes.add(new MillstoneBreakTableRecipeOption(
                        recipe,
                        result,
                        List.of(inputSlot.getAsInt()),
                        bonusOutputs(recipe)
                ));
            }
        }
    }

    @SuppressWarnings("unchecked")
    private RecipeType<MillingRecipe> millingRecipeType() {
        return (RecipeType<MillingRecipe>) AllRecipeTypes.MILLING.getType();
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
}
