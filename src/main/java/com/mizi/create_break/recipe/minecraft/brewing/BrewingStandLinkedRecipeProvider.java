package com.mizi.create_break.recipe.minecraft.brewing;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@BreakTableLinkedProviderEntry(
        blocks = "minecraft:brewing_stand",
        displays = @BreakTableLinkedProviderEntry.Display(category = "minecraft:brewing"),
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "minecraft:brewing",
                recipeClass = "mezz.jei.library.plugins.vanilla.brewing.BrewingRecipe"
        )
)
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

            if (!canUseBrewingInput(brewingInput)) {
                continue;
            }

            for (BreakTableItemSource ingredientSource : sources) {
                ItemStack ingredient = getStack(context, linkedStorage, ingredientSource);

                if (!canUseIngredient(ingredient) || !canUseSourcePair(inputSource, ingredientSource, brewingInput)) {
                    continue;
                }

                ItemStack result = mixBrewingRecipe(brewingInput, ingredient);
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

    private boolean canUseBrewingInput(ItemStack stack) {
        return canUseStack(stack) && BrewingRecipeRegistry.isValidInput(singleItem(stack));
    }

    private boolean canUseIngredient(ItemStack stack) {
        return canUseStack(stack) && BrewingRecipeRegistry.isValidIngredient(singleItem(stack));
    }

    private boolean canUseSourcePair(
            BreakTableItemSource inputSource,
            BreakTableItemSource ingredientSource,
            ItemStack brewingInput
    ) {
        return !inputSource.equals(ingredientSource) || brewingInput.getCount() >= 2;
    }

    private ItemStack mixBrewingRecipe(ItemStack brewingInput, ItemStack ingredient) {
        ItemStack singleBrewingInput = singleItem(brewingInput);
        ItemStack singleIngredient = singleItem(ingredient);

        ItemStack mixed = BrewingRecipeRegistry.getOutput(singleBrewingInput, singleIngredient);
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
        String signature = ForgeRegistries.ITEMS.getKey(brewingInput.getItem())
                + "|" + brewingInput.getTag()
                + "|" + ForgeRegistries.ITEMS.getKey(ingredient.getItem())
                + "|" + ingredient.getTag()
                + "|" + ForgeRegistries.ITEMS.getKey(result.getItem())
                + "|" + result.getTag();

        return Objects.requireNonNull(ResourceLocation.tryBuild(
                "create_break",
                "brewing/" + Integer.toUnsignedString(signature.hashCode(), 16)
        ));
    }

    private static class SyntheticBrewingRecipe implements Recipe<CraftingContainer> {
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
        public boolean matches(CraftingContainer container, Level level) {
            return false;
        }

        @Override
        public ItemStack assemble(CraftingContainer container, RegistryAccess registryAccess) {
            return this.result.copy();
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return true;
        }

        @Override
        public ItemStack getResultItem(RegistryAccess registryAccess) {
            return this.result.copy();
        }

        @Override
        public NonNullList<Ingredient> getIngredients() {
            return NonNullList.of(Ingredient.EMPTY, this.brewingInput, this.ingredient);
        }

        @Override
        public ResourceLocation getId() {
            return this.id;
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
