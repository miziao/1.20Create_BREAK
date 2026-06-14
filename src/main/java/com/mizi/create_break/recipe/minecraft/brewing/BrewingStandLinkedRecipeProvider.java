package com.mizi.create_break.recipe.minecraft.brewing;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class BrewingStandLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return context.sourceState().is(Blocks.BREWING_STAND);
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();
        List<BreakTableItemSource> sources = collectInputSources(context, linkedStorage);
        Set<ResourceLocation> addedRecipeIds = new HashSet<>();

        for (BreakTableItemSource inputSource : sources) {
            ItemStack brewingInput = getStack(context, linkedStorage, inputSource);

            if (!canUseBrewingInput(context.level(), brewingInput)) {
                continue;
            }

            for (BreakTableItemSource ingredientSource : sources) {
                ItemStack ingredient = getStack(context, linkedStorage, ingredientSource);

                if (!canUseIngredient(context.level(), ingredient) || !canUseSourcePair(inputSource, ingredientSource, brewingInput)) {
                    continue;
                }

                ItemStack result = mixBrewingRecipe(context.level(), brewingInput, ingredient);
                if (result.isEmpty() || !result.isItemEnabled(context.level().enabledFeatures())) {
                    continue;
                }

                ResourceLocation recipeId = syntheticRecipeId(brewingInput, ingredient, result);
                if (!addedRecipeIds.add(recipeId)) {
                    continue;
                }

                Recipe<?> recipe = new SyntheticBrewingRecipe(
                        recipeId,
                        brewingInput,
                        ingredient,
                        result
                );

                recipes.add(new BrewingStandBreakTableRecipeOption(
                        recipeId,
                        recipe,
                        result,
                        List.of(inputSource, ingredientSource),
                        linkedStorage
                ));
            }
        }
    }

    private List<BreakTableItemSource> collectInputSources(
            BreakTableRecipeContext context,
            Container linkedStorage
    ) {
        List<BreakTableItemSource> sources = new ArrayList<>();

        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);
            if (!stack.isEmpty()) {
                sources.add(BreakTableItemSource.craft(slot));
            }
        }

        if (linkedStorage != null) {
            for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
                ItemStack stack = linkedStorage.getItem(slot);
                if (!stack.isEmpty()) {
                    sources.add(BreakTableItemSource.storage(slot));
                }
            }
        }

        return sources;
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

    private boolean canUseStack(ItemStack stack) {
        return !stack.isEmpty();
    }

    private boolean canUseBrewingInput(Level level, ItemStack stack) {
        return canUseStack(stack) && level.potionBrewing().isInput(singleItem(stack));
    }

    private boolean canUseIngredient(Level level, ItemStack stack) {
        return canUseStack(stack) && level.potionBrewing().isIngredient(singleItem(stack));
    }

    private boolean canUseSourcePair(
            BreakTableItemSource inputSource,
            BreakTableItemSource ingredientSource,
            ItemStack brewingInput
    ) {
        return !inputSource.equals(ingredientSource) || brewingInput.getCount() >= 2;
    }

    private ItemStack mixBrewingRecipe(Level level, ItemStack brewingInput, ItemStack ingredient) {
        ItemStack singleBrewingInput = singleItem(brewingInput);
        ItemStack singleIngredient = singleItem(ingredient);

        ItemStack mixed = level.potionBrewing().mix(singleIngredient, singleBrewingInput);
        if (mixed.isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemStack result = mixed.copy();
        result.setCount(1);
        return result;
    }

    private ItemStack singleItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemStack input = stack.copy();
        input.setCount(1);
        return input;
    }

    private ResourceLocation syntheticRecipeId(
            ItemStack brewingInput,
            ItemStack ingredient,
            ItemStack result
    ) {
        String signature = BuiltInRegistries.ITEM.getKey(brewingInput.getItem())
                + "|" + brewingInput.getComponents()
                + "|" + BuiltInRegistries.ITEM.getKey(ingredient.getItem())
                + "|" + ingredient.getComponents()
                + "|" + BuiltInRegistries.ITEM.getKey(result.getItem())
                + "|" + result.getComponents();

        return Objects.requireNonNull(ResourceLocation.tryBuild(
                "create_break",
                "brewing/" + Integer.toUnsignedString(signature.hashCode(), 16)
        ));
    }

    private static class SyntheticBrewingRecipe implements Recipe<CraftingInput> {
        private final ResourceLocation id;
        private final Ingredient brewingInput;
        private final Ingredient ingredient;
        private final ItemStack result;

        private SyntheticBrewingRecipe(
                ResourceLocation id,
                ItemStack brewingInput,
                ItemStack ingredient,
                ItemStack result
        ) {
            this.id = id;
            this.brewingInput = Ingredient.of(brewingInput);
            this.ingredient = Ingredient.of(ingredient);
            this.result = result.copy();
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            return false;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            return this.result.copy();
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return true;
        }

        @Override
        public ItemStack getResultItem(HolderLookup.Provider registries) {
            return this.result.copy();
        }

        @Override
        public NonNullList<Ingredient> getIngredients() {
            return NonNullList.of(Ingredient.EMPTY, this.brewingInput, this.ingredient);
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return RecipeSerializer.SHAPELESS_RECIPE;
        }

        @Override
        public RecipeType<?> getType() {
            return RecipeType.CRAFTING;
        }

        @Override
        public boolean isSpecial() {
            return true;
        }
    }
}
