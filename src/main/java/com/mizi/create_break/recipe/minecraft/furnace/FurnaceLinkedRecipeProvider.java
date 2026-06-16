package com.mizi.create_break.recipe.minecraft.furnace;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Optional;

@BreakTableLinkedProviderEntry(
        blocks = "minecraft:furnace",
        displays = @BreakTableLinkedProviderEntry.Display(category = "minecraft:furnace"),
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "minecraft:furnace",
                recipeClass = "net.minecraft.world.item.crafting.SmeltingRecipe"
        )
)
public class FurnaceLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return context.sourceState().is(Blocks.FURNACE);
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();

        for (SmeltingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(RecipeType.SMELTING)) {
            Optional<SourceMatch> sourceMatch = findInputSource(context, linkedStorage, recipe);

            if (sourceMatch.isEmpty()) {
                continue;
            }

            SimpleContainer input = singleInput(sourceMatch.get().stack());
            ItemStack result = recipe.assemble(input, context.level().registryAccess());

            if (result.isEmpty()) {
                continue;
            }

            if (!result.isItemEnabled(context.level().enabledFeatures())) {
                continue;
            }

            recipes.add(new FurnaceBreakTableRecipeOption(
                    recipe,
                    result,
                    List.of(sourceMatch.get().source()),
                    sourceMatch.get().linkedStorage()
            ));
        }
    }

    private Optional<SourceMatch> findInputSource(
            BreakTableRecipeContext context,
            Container linkedStorage,
            SmeltingRecipe recipe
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

    private SimpleContainer singleInput(ItemStack stack) {
        ItemStack input = stack.copy();
        input.setCount(1);

        SimpleContainer container = new SimpleContainer(1);
        container.setItem(0, input);
        return container;
    }

    private record SourceMatch(
            BreakTableItemSource source,
            Container linkedStorage,
            ItemStack stack
    ) {
    }
}
