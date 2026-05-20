package com.mizi.create_break.recipe;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.OptionalInt;

public class FurnaceLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return context.sourceState().is(Blocks.FURNACE);
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        for (SmeltingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(RecipeType.SMELTING)) {
            OptionalInt inputSlot = findInputSlot(context, recipe);
            if (inputSlot.isEmpty()) {
                continue;
            }

            SimpleContainer input = singleInput(context.inputs().getItem(inputSlot.getAsInt()));
            ItemStack result = recipe.assemble(input, context.level().registryAccess());
            if (!result.isEmpty() && result.isItemEnabled(context.level().enabledFeatures())) {
                recipes.add(new BreakTableRecipeOption(recipe, result, List.of(inputSlot.getAsInt())));
            }
        }
    }

    private OptionalInt findInputSlot(BreakTableRecipeContext context, SmeltingRecipe recipe) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);
            if (!stack.isEmpty() && recipe.matches(singleInput(stack), context.level())) {
                return OptionalInt.of(slot);
            }
        }
        return OptionalInt.empty();
    }

    private SimpleContainer singleInput(ItemStack stack) {
        ItemStack input = stack.copy();
        input.setCount(1);
        SimpleContainer container = new SimpleContainer(1);
        container.setItem(0, input);
        return container;
    }
}
