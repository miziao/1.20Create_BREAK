package com.mizi.create_break.recipe.createaddition.rolling;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidOutputs;
import com.mizi.create_break.recipe.storage.BreakTableLinkedStorages;
import com.mrh0.createaddition.index.CARecipes;
import com.mrh0.createaddition.recipe.rolling.RollingRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class RollingMillLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final ResourceLocation ROLLING_MILL_ID = Objects.requireNonNull(
            ResourceLocation.tryBuild("createaddition", "rolling_mill")
    );

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return ROLLING_MILL_ID.equals(ForgeRegistries.BLOCKS.getKey(context.sourceState().getBlock()));
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();

        for (RollingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(rollingRecipeType())) {
            Optional<SourceMatch> sourceMatch = findInputSource(context, linkedStorage, recipe);

            if (sourceMatch.isEmpty()) {
                continue;
            }

            ItemStack result = recipe.getResultItem(context.level().registryAccess()).copy();

            if (result.isEmpty()) {
                continue;
            }

            if (!result.isItemEnabled(context.level().enabledFeatures())) {
                continue;
            }

            recipes.add(new BreakTableRecipeOption(
                    recipe,
                    result,
                    List.of(sourceMatch.get().source()),
                    sourceMatch.get().linkedStorage()
            ));
        }
    }

    @SuppressWarnings("unchecked")
    private RecipeType<RollingRecipe> rollingRecipeType() {
        return (RecipeType<RollingRecipe>) CARecipes.ROLLING_TYPE.get();
    }

    private Optional<SourceMatch> findInputSource(
            BreakTableRecipeContext context,
            Container linkedStorage,
            RollingRecipe recipe
    ) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (!canUseStack(stack)) {
                continue;
            }

            if (recipe.matches(singleInput(stack), context.level())) {
                return Optional.of(new SourceMatch(BreakTableItemSource.craft(slot), null));
            }
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);

                if (!canUseStack(stack)) {
                    continue;
                }

                if (recipe.matches(singleInput(stack), context.level())) {
                    return Optional.of(new SourceMatch(BreakTableItemSource.storage(slot), linkedStorage));
                }
            }
        }

        return Optional.empty();
    }

    private boolean canUseStack(ItemStack stack) {
        return !stack.isEmpty()
                && !BreakTableFluidOutputs.shouldIgnoreAsCraftingIngredient(stack);
    }

    private RecipeWrapper singleInput(ItemStack stack) {
        ItemStack input = stack.copy();
        input.setCount(1);

        ItemStackHandler handler = new ItemStackHandler(1);
        handler.setStackInSlot(0, input);

        return new RecipeWrapper(handler);
    }

    private record SourceMatch(BreakTableItemSource source, Container linkedStorage) {
    }
}
