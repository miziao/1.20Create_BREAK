package com.mizi.create_break.recipe.create.crushing;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.storage.BreakTableLinkedStorages;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.crusher.CrushingRecipe;
import com.simibubi.create.content.kinetics.millstone.MillingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@BreakTableLinkedProviderEntry(
        modId = "create",
        blocks = "create:crushing_wheel",
        displays = @BreakTableLinkedProviderEntry.Display(category = "create:crushing"),
        jei = @BreakTableLinkedProviderEntry.JeiBinding(
                category = "create:crushing",
                recipeClass = "com.simibubi.create.content.kinetics.crusher.AbstractCrushingRecipe"
        )
)
public class CrushingWheelLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final String CRUSHING_WHEEL_ID = "create:crushing_wheel";

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return isCrushingWheel(context.sourceState());
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        Container linkedStorage = context.linkedStorage();

        Set<BreakTableItemSource> sourcesWithCrushingRecipe = collectCrushingRecipes(
                context,
                recipes,
                linkedStorage
        );

        collectMillingFallbackRecipes(
                context,
                recipes,
                linkedStorage,
                sourcesWithCrushingRecipe
        );
    }

    private Set<BreakTableItemSource> collectCrushingRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Container linkedStorage
    ) {
        Set<BreakTableItemSource> matchedSources = new HashSet<>();

        for (CrushingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(crushingRecipeType())) {
            Optional<SourceMatch> sourceMatch = findInputSource(context, linkedStorage, recipe);

            if (sourceMatch.isEmpty()) {
                continue;
            }

            BreakTableItemSource source = sourceMatch.get().source();
            matchedSources.add(source);

            addProcessingRecipeOption(
                    context,
                    recipes,
                    recipe,
                    source,
                    sourceMatch.get().linkedStorage(),
                    recipe.getRollableResults()
            );
        }

        return matchedSources;
    }

    private void collectMillingFallbackRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Container linkedStorage,
            Set<BreakTableItemSource> sourcesWithCrushingRecipe
    ) {
        for (MillingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(millingRecipeType())) {
            Optional<SourceMatch> sourceMatch = findInputSource(context, linkedStorage, recipe);

            if (sourceMatch.isEmpty()) {
                continue;
            }

            BreakTableItemSource source = sourceMatch.get().source();

            if (sourcesWithCrushingRecipe.contains(source)) {
                continue;
            }

            addProcessingRecipeOption(
                    context,
                    recipes,
                    recipe,
                    source,
                    sourceMatch.get().linkedStorage(),
                    recipe.getRollableResults()
            );
        }
    }

    private void addProcessingRecipeOption(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            net.minecraft.world.item.crafting.Recipe<?> recipe,
            BreakTableItemSource source,
            Container linkedStorage,
            List<ProcessingOutput> outputs
    ) {
        ItemStack result = primaryResult(outputs);

        if (result.isEmpty()) {
            return;
        }

        if (!result.isItemEnabled(context.level().enabledFeatures())) {
            return;
        }

        recipes.add(new CrushingWheelBreakTableRecipeOption(
                recipe,
                result,
                List.of(source),
                linkedStorage,
                bonusOutputs(outputs)
        ));
    }

    private Optional<SourceMatch> findInputSource(
            BreakTableRecipeContext context,
            Container linkedStorage,
            CrushingRecipe recipe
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
        return !stack.isEmpty();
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

    @SuppressWarnings("unchecked")
    private RecipeType<CrushingRecipe> crushingRecipeType() {
        return (RecipeType<CrushingRecipe>) AllRecipeTypes.CRUSHING.getType();
    }

    @SuppressWarnings("unchecked")
    private RecipeType<MillingRecipe> millingRecipeType() {
        return (RecipeType<MillingRecipe>) AllRecipeTypes.MILLING.getType();
    }

    private boolean isCrushingWheel(BlockState state) {
        return CRUSHING_WHEEL_ID.equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock())));
    }

    private record SourceMatch(BreakTableItemSource source, Container linkedStorage) {
    }
}
