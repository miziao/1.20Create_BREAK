package com.mizi.create_break.recipe.create.fan;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeProviders;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.storage.BreakTableLinkedStorages;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.fan.processing.HauntingRecipe;
import com.simibubi.create.content.kinetics.fan.processing.HauntingRecipe.HauntingWrapper;
import com.simibubi.create.content.kinetics.fan.processing.SplashingRecipe;
import com.simibubi.create.content.kinetics.fan.processing.SplashingRecipe.SplashingWrapper;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

@BreakTableLinkedProviderEntry(
        modId = "create",
        blocks = "create:encased_fan",
        jei = {
                @BreakTableLinkedProviderEntry.JeiBinding(
                        category = "create:fan_washing",
                        recipeClass = "com.simibubi.create.content.kinetics.fan.processing.SplashingRecipe"
                ),
                @BreakTableLinkedProviderEntry.JeiBinding(
                        category = "create:fan_smoking",
                        recipeClass = "net.minecraft.world.item.crafting.SmokingRecipe"
                ),
                @BreakTableLinkedProviderEntry.JeiBinding(
                        category = "create:fan_blasting",
                        recipeClass = "net.minecraft.world.item.crafting.AbstractCookingRecipe"
                ),
                @BreakTableLinkedProviderEntry.JeiBinding(
                        category = "create:fan_haunting",
                        recipeClass = "com.simibubi.create.content.kinetics.fan.processing.HauntingRecipe"
                )
        }
)
public class FanProcessingLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final String FAN_ID = "create:encased_fan";

    private static final int MAX_LINKED_BLOCKS = 512;

    @Override
    public boolean matches(BreakTableRecipeContext context) {
        return isLinkBlock(context.level(), context.sourcePos(), context.sourceState());
    }

    @Override
    public void collectRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        if (!isFan(context.sourceState())) {
            return;
        }

        FanLinkState links = scanLinks(context);

        if (!context.sourcePos().equals(links.firstFanPos())) {
            return;
        }

        Container linkedStorage = context.linkedStorage();

        if (links.hasLava()) {
            collectBulkBlastingRecipes(context, recipes, linkedStorage);
        }

        if (links.hasWater()) {
            collectSplashingRecipes(context, recipes, linkedStorage);
        }

        if (links.hasSmokingCatalyst()) {
            collectSmokingRecipes(context, recipes, linkedStorage);
        }

        if (links.hasHauntingCatalyst()) {
            collectHauntingRecipes(context, recipes, linkedStorage);
        }
    }

    private void collectBulkBlastingRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Container linkedStorage
    ) {
        forEachItemSource(context, linkedStorage, sourceMatch -> {
            Optional<AbstractCookingRecipe> recipe = findCookingRecipe(
                    context.level(),
                    RecipeType.SMELTING,
                    sourceMatch.stack()
            );

            if (recipe.isEmpty()) {
                recipe = findCookingRecipe(
                        context.level(),
                        RecipeType.BLASTING,
                        sourceMatch.stack()
                );
            }

            if (recipe.isEmpty()) {
                return;
            }

            ItemStack result = recipe.get()
                    .getResultItem(context.level().registryAccess())
                    .copy();

            if (result.isEmpty() || !result.isItemEnabled(context.level().enabledFeatures())) {
                return;
            }

            recipes.add(new BreakTableRecipeOption(
                    recipe.get(),
                    result,
                    List.of(sourceMatch.source()),
                    sourceMatch.linkedStorage()
            ));
        });
    }

    private void collectSmokingRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Container linkedStorage
    ) {
        forEachItemSource(context, linkedStorage, sourceMatch -> {
            Optional<AbstractCookingRecipe> recipe = findCookingRecipe(
                    context.level(),
                    RecipeType.SMOKING,
                    sourceMatch.stack()
            );

            if (recipe.isEmpty()) {
                return;
            }

            ItemStack result = recipe.get()
                    .getResultItem(context.level().registryAccess())
                    .copy();

            if (result.isEmpty() || !result.isItemEnabled(context.level().enabledFeatures())) {
                return;
            }

            recipes.add(new BreakTableRecipeOption(
                    recipe.get(),
                    result,
                    List.of(sourceMatch.source()),
                    sourceMatch.linkedStorage()
            ));
        });
    }

    private void collectSplashingRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Container linkedStorage
    ) {
        for (SplashingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(splashingRecipeType())) {
            Optional<SourceMatch> sourceMatch = findSplashingInputSource(context, linkedStorage, recipe);

            if (sourceMatch.isEmpty()) {
                continue;
            }

            ItemStack result = primaryResult(recipe.getRollableResults());

            if (result.isEmpty() || !result.isItemEnabled(context.level().enabledFeatures())) {
                continue;
            }

            recipes.add(new FanProcessingBreakTableRecipeOption(
                    recipe,
                    result,
                    List.of(sourceMatch.get().source()),
                    sourceMatch.get().linkedStorage(),
                    bonusOutputs(recipe.getRollableResults())
            ));
        }
    }

    private void collectHauntingRecipes(
            BreakTableRecipeContext context,
            List<BreakTableRecipeOption> recipes,
            Container linkedStorage
    ) {
        for (HauntingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(hauntingRecipeType())) {
            Optional<SourceMatch> sourceMatch = findHauntingInputSource(context, linkedStorage, recipe);

            if (sourceMatch.isEmpty()) {
                continue;
            }

            ItemStack result = primaryResult(recipe.getRollableResults());

            if (result.isEmpty() || !result.isItemEnabled(context.level().enabledFeatures())) {
                continue;
            }

            recipes.add(new FanProcessingBreakTableRecipeOption(
                    recipe,
                    result,
                    List.of(sourceMatch.get().source()),
                    sourceMatch.get().linkedStorage(),
                    bonusOutputs(recipe.getRollableResults())
            ));
        }
    }

    private void forEachItemSource(
            BreakTableRecipeContext context,
            Container linkedStorage,
            SourceConsumer consumer
    ) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (!canUseStack(stack)) {
                continue;
            }

            consumer.accept(new SourceMatch(
                    BreakTableItemSource.craft(slot),
                    null,
                    stack
            ));
        }

        if (linkedStorage == null) {
            return;
        }

        for (int slot = 0; slot < linkedStorage.getContainerSize(); slot++) {
            ItemStack stack = linkedStorage.getItem(slot);

            if (!canUseStack(stack)) {
                continue;
            }

            consumer.accept(new SourceMatch(
                    BreakTableItemSource.storage(slot),
                    linkedStorage,
                    stack
            ));
        }
    }

    @SuppressWarnings("unchecked")
    private RecipeType<SplashingRecipe> splashingRecipeType() {
        return (RecipeType<SplashingRecipe>) AllRecipeTypes.SPLASHING.getType();
    }

    @SuppressWarnings("unchecked")
    private RecipeType<HauntingRecipe> hauntingRecipeType() {
        return (RecipeType<HauntingRecipe>) AllRecipeTypes.HAUNTING.getType();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Optional<AbstractCookingRecipe> findCookingRecipe(
            Level level,
            RecipeType<? extends AbstractCookingRecipe> type,
            ItemStack stack
    ) {
        Optional recipe = level.getRecipeManager().getRecipeFor((RecipeType) type, singleInput(stack), level);

        if (recipe.isEmpty()) {
            return Optional.empty();
        }

        Object value = recipe.get();
        if (!(value instanceof AbstractCookingRecipe cookingRecipe)) {
            return Optional.empty();
        }

        if (!AllRecipeTypes.CAN_BE_AUTOMATED.test(cookingRecipe)) {
            return Optional.empty();
        }

        return Optional.of(cookingRecipe);
    }

    private Optional<SourceMatch> findSplashingInputSource(
            BreakTableRecipeContext context,
            Container linkedStorage,
            SplashingRecipe recipe
    ) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (!canUseStack(stack)) {
                continue;
            }

            if (recipe.matches(splashingInput(stack), context.level())) {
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

                if (recipe.matches(splashingInput(stack), context.level())) {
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

    private Optional<SourceMatch> findHauntingInputSource(
            BreakTableRecipeContext context,
            Container linkedStorage,
            HauntingRecipe recipe
    ) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (!canUseStack(stack)) {
                continue;
            }

            if (recipe.matches(hauntingInput(stack), context.level())) {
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

                if (recipe.matches(hauntingInput(stack), context.level())) {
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

    private RecipeWrapper singleInput(ItemStack stack) {
        ItemStack input = stack.copy();
        input.setCount(1);

        ItemStackHandler handler = new ItemStackHandler(1);
        handler.setStackInSlot(0, input);

        return new RecipeWrapper(handler);
    }

    private SplashingWrapper splashingInput(ItemStack stack) {
        ItemStack input = stack.copy();
        input.setCount(1);

        SplashingWrapper wrapper = new SplashingWrapper();
        wrapper.setItem(0, input);
        return wrapper;
    }

    private HauntingWrapper hauntingInput(ItemStack stack) {
        ItemStack input = stack.copy();
        input.setCount(1);

        HauntingWrapper wrapper = new HauntingWrapper();
        wrapper.setItem(0, input);
        return wrapper;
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

    private FanLinkState scanLinks(BreakTableRecipeContext context) {
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();

        queue.add(context.tablePos());

        BlockPos firstFanPos = null;
        boolean hasWater = false;
        boolean hasLava = false;
        boolean hasSmokingCatalyst = false;
        boolean hasHauntingCatalyst = false;

        while (!queue.isEmpty() && visited.size() < MAX_LINKED_BLOCKS) {
            BlockPos pos = queue.remove();

            if (!visited.add(pos)) {
                continue;
            }

            BlockState state = context.level().getBlockState(pos);

            if (!pos.equals(context.tablePos())
                    && !BreakTableLinkedRecipeProviders.isLinkedBlock(context.level(), context.tablePos(), pos, state)) {
                continue;
            }

            if (isFan(state)) {
                if (firstFanPos == null || compareBlockPos(pos, firstFanPos) < 0) {
                    firstFanPos = pos;
                }

                FanCatalystState adjacentCatalysts = scanAdjacentFanCatalysts(context.level(), pos);
                hasWater |= adjacentCatalysts.hasWater();
                hasLava |= adjacentCatalysts.hasLava();
                hasSmokingCatalyst |= adjacentCatalysts.hasSmokingCatalyst();
                hasHauntingCatalyst |= adjacentCatalysts.hasHauntingCatalyst();
            }

            if (isFullWaterSource(context.level(), pos)) {
                hasWater = true;
            }

            if (isFullLavaSource(context.level(), pos)) {
                hasLava = true;
            }

            if (isSmokingCatalyst(state)) {
                hasSmokingCatalyst = true;
            }

            if (isHauntingCatalyst(state)) {
                hasHauntingCatalyst = true;
            }

            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);

                if (!visited.contains(next)) {
                    queue.add(next);
                }
            }
        }

        return new FanLinkState(
                firstFanPos,
                hasWater,
                hasLava,
                hasSmokingCatalyst,
                hasHauntingCatalyst
        );
    }

    private boolean isLinkBlock(Level level, BlockPos pos, BlockState state) {
        return isFan(state)
                || isFullWaterSource(level, pos)
                || isFullLavaSource(level, pos)
                || isSmokingCatalyst(state)
                || isHauntingCatalyst(state);
    }

    private FanCatalystState scanAdjacentFanCatalysts(Level level, BlockPos fanPos) {
        boolean hasWater = false;
        boolean hasLava = false;
        boolean hasSmokingCatalyst = false;
        boolean hasHauntingCatalyst = false;

        for (Direction direction : Direction.values()) {
            BlockPos adjacentPos = fanPos.relative(direction);
            BlockState adjacentState = level.getBlockState(adjacentPos);

            hasWater |= isFullWaterSource(level, adjacentPos);
            hasLava |= isFullLavaSource(level, adjacentPos);
            hasSmokingCatalyst |= isSmokingCatalyst(adjacentState);
            hasHauntingCatalyst |= isHauntingCatalyst(adjacentState);
        }

        return new FanCatalystState(
                hasWater,
                hasLava,
                hasSmokingCatalyst,
                hasHauntingCatalyst
        );
    }

    private boolean isFan(BlockState state) {
        return FAN_ID.equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock())));
    }

    private boolean isFullWaterSource(Level level, BlockPos pos) {
        FluidState fluidState = level.getFluidState(pos);

        return fluidState.is(FluidTags.WATER)
                && fluidState.isSource();
    }

    private boolean isFullLavaSource(Level level, BlockPos pos) {
        FluidState fluidState = level.getFluidState(pos);

        return fluidState.is(FluidTags.LAVA)
                && fluidState.isSource();
    }

    private boolean isSmokingCatalyst(BlockState state) {
        return state.is(Blocks.FIRE)
                || isLitBlock(state, Blocks.CAMPFIRE);
    }

    private boolean isHauntingCatalyst(BlockState state) {
        return state.is(Blocks.SOUL_FIRE)
                || isLitBlock(state, Blocks.SOUL_CAMPFIRE);
    }

    private boolean isLitBlock(BlockState state, Block block) {
        return state.is(block)
                && state.hasProperty(CampfireBlock.LIT)
                && state.getValue(CampfireBlock.LIT);
    }

    private int compareBlockPos(BlockPos first, BlockPos second) {
        if (first.getY() != second.getY()) {
            return Integer.compare(first.getY(), second.getY());
        }

        if (first.getX() != second.getX()) {
            return Integer.compare(first.getX(), second.getX());
        }

        return Integer.compare(first.getZ(), second.getZ());
    }

    @FunctionalInterface
    private interface SourceConsumer {
        void accept(SourceMatch sourceMatch);
    }

    private record SourceMatch(
            BreakTableItemSource source,
            Container linkedStorage,
            ItemStack stack
    ) {
    }

    private record FanLinkState(
            BlockPos firstFanPos,
            boolean hasWater,
            boolean hasLava,
            boolean hasSmokingCatalyst,
            boolean hasHauntingCatalyst
    ) {
    }

    private record FanCatalystState(
            boolean hasWater,
            boolean hasLava,
            boolean hasSmokingCatalyst,
            boolean hasHauntingCatalyst
    ) {
    }
}
