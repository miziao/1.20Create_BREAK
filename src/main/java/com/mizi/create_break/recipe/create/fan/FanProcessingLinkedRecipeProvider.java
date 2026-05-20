package com.mizi.create_break.recipe.create.fan;

import com.mizi.create_break.recipe.BreakTableLinkedRecipeProvider;
import com.mizi.create_break.recipe.BreakTableRecipeContext;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.fan.processing.HauntingRecipe;
import com.simibubi.create.content.kinetics.fan.processing.HauntingRecipe.HauntingWrapper;
import com.simibubi.create.content.kinetics.fan.processing.SplashingRecipe;
import com.simibubi.create.content.kinetics.fan.processing.SplashingRecipe.SplashingWrapper;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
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
import java.util.OptionalInt;
import java.util.Queue;
import java.util.Set;

public class FanProcessingLinkedRecipeProvider implements BreakTableLinkedRecipeProvider {
    private static final String FAN_ID = "create:encased_fan";

    private static final int MAX_LINK_DISTANCE = 12;
    private static final int MAX_LINKED_BLOCKS = 128;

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

        if (links.hasLava()) {
            collectBulkBlastingRecipes(context, recipes);
        }

        if (links.hasWater()) {
            collectSplashingRecipes(context, recipes);
        }

        if (links.hasSmokingCatalyst()) {
            collectSmokingRecipes(context, recipes);
        }

        if (links.hasHauntingCatalyst()) {
            collectHauntingRecipes(context, recipes);
        }
    }

    private void collectBulkBlastingRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }

            Optional<AbstractCookingRecipe> recipe = findCookingRecipe(context.level(), RecipeType.SMELTING, stack);
            if (recipe.isEmpty()) {
                recipe = findCookingRecipe(context.level(), RecipeType.BLASTING, stack);
            }

            if (recipe.isEmpty()) {
                continue;
            }

            ItemStack result = recipe.get().getResultItem(context.level().registryAccess()).copy();
            if (!result.isEmpty() && result.isItemEnabled(context.level().enabledFeatures())) {
                recipes.add(new BreakTableRecipeOption(recipe.get(), result, List.of(slot)));
            }
        }
    }

    private void collectSmokingRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }

            Optional<AbstractCookingRecipe> recipe = findCookingRecipe(context.level(), RecipeType.SMOKING, stack);
            if (recipe.isEmpty()) {
                continue;
            }

            ItemStack result = recipe.get().getResultItem(context.level().registryAccess()).copy();
            if (!result.isEmpty() && result.isItemEnabled(context.level().enabledFeatures())) {
                recipes.add(new BreakTableRecipeOption(recipe.get(), result, List.of(slot)));
            }
        }
    }

    private void collectSplashingRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        for (SplashingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(splashingRecipeType())) {
            OptionalInt inputSlot = findSplashingInputSlot(context, recipe);
            if (inputSlot.isEmpty()) {
                continue;
            }

            ItemStack result = primaryResult(recipe.getRollableResults());
            if (!result.isEmpty() && result.isItemEnabled(context.level().enabledFeatures())) {
                recipes.add(new FanProcessingBreakTableRecipeOption(
                        recipe,
                        result,
                        List.of(inputSlot.getAsInt()),
                        bonusOutputs(recipe.getRollableResults())
                ));
            }
        }
    }

    private void collectHauntingRecipes(BreakTableRecipeContext context, List<BreakTableRecipeOption> recipes) {
        for (HauntingRecipe recipe : context.level().getRecipeManager().getAllRecipesFor(hauntingRecipeType())) {
            OptionalInt inputSlot = findHauntingInputSlot(context, recipe);
            if (inputSlot.isEmpty()) {
                continue;
            }

            ItemStack result = primaryResult(recipe.getRollableResults());
            if (!result.isEmpty() && result.isItemEnabled(context.level().enabledFeatures())) {
                recipes.add(new FanProcessingBreakTableRecipeOption(
                        recipe,
                        result,
                        List.of(inputSlot.getAsInt()),
                        bonusOutputs(recipe.getRollableResults())
                ));
            }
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

    private OptionalInt findSplashingInputSlot(BreakTableRecipeContext context, SplashingRecipe recipe) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (!stack.isEmpty() && recipe.matches(splashingInput(stack), context.level())) {
                return OptionalInt.of(slot);
            }
        }

        return OptionalInt.empty();
    }

    private OptionalInt findHauntingInputSlot(BreakTableRecipeContext context, HauntingRecipe recipe) {
        for (int slot = 0; slot < context.inputs().getContainerSize(); slot++) {
            ItemStack stack = context.inputs().getItem(slot);

            if (!stack.isEmpty() && recipe.matches(hauntingInput(stack), context.level())) {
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

            if (!pos.equals(context.tablePos()) && pos.distManhattan(context.tablePos()) > MAX_LINK_DISTANCE) {
                continue;
            }

            BlockState state = context.level().getBlockState(pos);

            if (!pos.equals(context.tablePos()) && !isLinkBlock(context.level(), pos, state)) {
                continue;
            }

            if (isFan(state)) {
                if (firstFanPos == null || compareBlockPos(pos, firstFanPos) < 0) {
                    firstFanPos = pos;
                }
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

    private boolean isFan(BlockState state) {
        return FAN_ID.equals(String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock())));
    }

    private boolean isFullWaterSource(Level level, BlockPos pos) {
        FluidState fluidState = level.getFluidState(pos);

        return fluidState.is(FluidTags.WATER)
                && fluidState.isSource()
                && level.getBlockState(pos).is(Blocks.WATER);
    }

    private boolean isFullLavaSource(Level level, BlockPos pos) {
        FluidState fluidState = level.getFluidState(pos);

        return fluidState.is(FluidTags.LAVA)
                && fluidState.isSource()
                && level.getBlockState(pos).is(Blocks.LAVA);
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

    private record FanLinkState(
            BlockPos firstFanPos,
            boolean hasWater,
            boolean hasLava,
            boolean hasSmokingCatalyst,
            boolean hasHauntingCatalyst
    ) {
    }
}