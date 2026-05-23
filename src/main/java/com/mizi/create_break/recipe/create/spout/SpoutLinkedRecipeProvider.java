package com.mizi.create_break.recipe.create.spout;

import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSource;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSources;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.fluids.transfer.FillingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.foundation.fluid.FluidIngredient;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class SpoutLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final ResourceLocation SPOUT_ID = Objects.requireNonNull(ResourceLocation.tryBuild("create", "spout"));

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return SPOUT_ID.equals(ForgeRegistries.BLOCKS.getKey(context.sourceState().getBlock()));
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        for (FillingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(fillingRecipeType())) {
            for (int itemSlot = 0; itemSlot < context.inputs().getContainerSize(); itemSlot++) {
                ItemStack input = context.inputs().getItem(itemSlot);

                if (input.isEmpty()) {
                    continue;
                }

                if (!recipe.matches(singleInput(input), context.level())) {
                    continue;
                }

                Optional<BreakTableFluidSource> fluidSource = findFluidSource(
                        context,
                        itemSlot,
                        recipe.getRequiredFluid()
                );

                if (fluidSource.isEmpty()) {
                    continue;
                }

                ItemStack result = primaryResult(recipe.getRollableResults());

                if (result.isEmpty()) {
                    result = recipe.getResultItem(context.level().registryAccess()).copy();
                }

                if (result.isEmpty()) {
                    continue;
                }

                if (!result.isItemEnabled(context.level().enabledFeatures())) {
                    continue;
                }

                recipes.add(new SpoutFillingBreakTableRecipeOption(
                        recipe,
                        result,
                        List.of(itemSlot),
                        fluidSource.get()
                ));
            }
        }
    }

    @SuppressWarnings("unchecked")
    private RecipeType<FillingRecipe> fillingRecipeType() {
        return (RecipeType<FillingRecipe>) AllRecipeTypes.FILLING.getType();
    }

    private Optional<BreakTableFluidSource> findFluidSource(
            BreakTableRecipeContext context,
            int itemSlot,
            FluidIngredient fluidIngredient
    ) {
        return BreakTableFluidSources.find(
                context.inputs(),
                itemSlot,
                fluidIngredient.getRequiredAmount(),
                fluidIngredient::test
        );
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
}