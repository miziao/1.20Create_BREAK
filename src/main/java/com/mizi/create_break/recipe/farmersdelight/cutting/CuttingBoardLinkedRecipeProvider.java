package com.mizi.create_break.recipe.farmersdelight.cutting;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import net.minecraftforge.registries.ForgeRegistries;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;
import vectorwing.farmersdelight.common.crafting.ingredient.ChanceResult;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@BreakTableLinkedProviderEntry(
        modId = "farmersdelight",
        blocks = "farmersdelight:cutting_board",
        displays = @BreakTableLinkedProviderEntry.Display(category = "farmersdelight:cutting"),
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "farmersdelight:cutting",
                recipeClass = "vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe"
        )
)
public class CuttingBoardLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final ResourceLocation CUTTING_BOARD_ID = Objects.requireNonNull(
            ResourceLocation.tryBuild("farmersdelight", "cutting_board")
    );

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return CUTTING_BOARD_ID.equals(ForgeRegistries.BLOCKS.getKey(context.sourceState().getBlock()));
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();

        for (CuttingBoardRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(cuttingRecipeType())) {
            Optional<SourcePair> sourcePair = findSources(context, linkedStorage, recipe);

            if (sourcePair.isEmpty()) {
                continue;
            }

            ItemStack result = primaryResult(recipe.getRollableResults());

            if (result.isEmpty()) {
                continue;
            }

            if (!result.isItemEnabled(context.level().enabledFeatures())) {
                continue;
            }

            recipes.add(new CuttingBoardBreakTableRecipeOption(
                    recipe,
                    result,
                    sourcePair.get().inputSource(),
                    sourcePair.get().toolSource(),
                    linkedStorage,
                    recipe.getTool(),
                    bonusOutputs(recipe.getRollableResults())
            ));
        }
    }

    @SuppressWarnings("unchecked")
    private RecipeType<CuttingBoardRecipe> cuttingRecipeType() {
        return (RecipeType<CuttingBoardRecipe>) ModRecipeTypes.CUTTING.get();
    }

    private Optional<SourcePair> findSources(
            BreakTableRecipeContext context,
            Container linkedStorage,
            CuttingBoardRecipe recipe
    ) {
        Ingredient inputIngredient = recipe.getIngredients().stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .findFirst()
                .orElse(Ingredient.EMPTY);

        if (inputIngredient.isEmpty()) {
            return Optional.empty();
        }

        Optional<BreakTableItemSource> inputSource = findSource(
                context,
                linkedStorage,
                inputIngredient,
                List.of()
        );

        if (inputSource.isEmpty()) {
            return Optional.empty();
        }

        ItemStack inputStack = getStack(context, linkedStorage, inputSource.get());
        if (!recipe.matches(singleInput(inputStack), context.level())) {
            return Optional.empty();
        }

        Ingredient toolIngredient = recipe.getTool();
        BreakTableItemSource toolSource = null;

        if (!toolIngredient.isEmpty()) {
            Optional<BreakTableItemSource> matchedToolSource = findSource(
                    context,
                    linkedStorage,
                    toolIngredient,
                    List.of(inputSource.get())
            );

            if (matchedToolSource.isEmpty()) {
                return Optional.empty();
            }

            toolSource = matchedToolSource.get();
        }

        return Optional.of(new SourcePair(inputSource.get(), toolSource));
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

    private boolean canUseSource(
            BreakTableItemSource source,
            ItemStack stack,
            Ingredient ingredient,
            List<BreakTableItemSource> alreadyUsed
    ) {
        if (stack.isEmpty()) {
            return false;
        }

        int usedCount = countUsed(source, alreadyUsed);
        if (stack.getCount() <= usedCount) {
            return false;
        }

        return ingredient.test(stack);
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

    private RecipeWrapper singleInput(ItemStack stack) {
        ItemStack input = stack.copy();
        input.setCount(1);

        ItemStackHandler handler = new ItemStackHandler(1);
        handler.setStackInSlot(0, input);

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

    private ItemStack primaryResult(List<ChanceResult> outputs) {
        if (outputs.isEmpty()) {
            return ItemStack.EMPTY;
        }

        return outputs.get(0).getStack().copy();
    }

    private List<ChanceResult> bonusOutputs(List<ChanceResult> outputs) {
        if (outputs.size() <= 1) {
            return List.of();
        }

        return List.copyOf(outputs.subList(1, outputs.size()));
    }

    private record SourcePair(
            BreakTableItemSource inputSource,
            BreakTableItemSource toolSource
    ) {
    }
}
