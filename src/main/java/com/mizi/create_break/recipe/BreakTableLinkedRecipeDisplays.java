package com.mizi.create_break.recipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

public final class BreakTableLinkedRecipeDisplays {
    private static final int MAX_LINKED_RECIPE_CATEGORY_SCAN = 512;
    private static final ResourceLocation FAN_BLOCK_ID = BreakTableRecipeCategories.id("create", "encased_fan");

    private BreakTableLinkedRecipeDisplays() {
    }

    public static List<BreakTableLinkedRecipeDisplay> create(Level level, BlockPos tablePos) {
        BreakTableLinkedRecipeDisplayCollector displays = new BreakTableLinkedRecipeDisplayCollector();
        List<BreakTableLinkedRecipeProvider> providers = BreakTableLinkedRecipeProviders.providers();
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        boolean linkedFanFound = false;
        boolean waterCatalystFound = false;
        boolean lavaCatalystFound = false;
        boolean smokingCatalystFound = false;
        boolean hauntingCatalystFound = false;
        ItemStack fanDisplayStack = ItemStack.EMPTY;

        visited.add(tablePos);
        for (Direction direction : Direction.values()) {
            queue.add(tablePos.relative(direction));
        }

        while (!queue.isEmpty() && visited.size() < MAX_LINKED_RECIPE_CATEGORY_SCAN) {
            BlockPos sourcePos = queue.remove();

            if (!visited.add(sourcePos)) {
                continue;
            }

            BlockState sourceState = level.getBlockState(sourcePos);
            if (!BreakTableLinkedRecipeProviders.isLinkedBlock(level, tablePos, sourcePos, sourceState)) {
                continue;
            }

            addLinkedBlockRecipeDisplays(displays, providers, level, tablePos, sourcePos, sourceState);

            if (isLinkedFan(sourceState)) {
                linkedFanFound = true;
                fanDisplayStack = linkedBlockDisplayStack(sourceState);
            }

            waterCatalystFound |= isFullWaterSource(level, sourcePos);
            lavaCatalystFound |= isFullLavaSource(level, sourcePos);
            smokingCatalystFound |= isSmokingFanCatalyst(sourceState);
            hauntingCatalystFound |= isHauntingFanCatalyst(sourceState);

            for (Direction direction : Direction.values()) {
                BlockPos nextPos = sourcePos.relative(direction);

                if (!visited.contains(nextPos)) {
                    queue.add(nextPos);
                }
            }
        }

        if (linkedFanFound) {
            if (waterCatalystFound) {
                displays.add(BreakTableRecipeCategories.FAN_WASHING, fanDisplayStack);
            }

            if (lavaCatalystFound) {
                displays.add(BreakTableRecipeCategories.FAN_BLASTING, fanDisplayStack);
            }

            if (smokingCatalystFound) {
                displays.add(BreakTableRecipeCategories.FAN_SMOKING, fanDisplayStack);
            }

            if (hauntingCatalystFound) {
                displays.add(BreakTableRecipeCategories.FAN_HAUNTING, fanDisplayStack);
            }
        }

        return displays.toList();
    }

    private static void addLinkedBlockRecipeDisplays(
            BreakTableLinkedRecipeDisplayCollector displays,
            List<BreakTableLinkedRecipeProvider> providers,
            Level level,
            BlockPos tablePos,
            BlockPos pos,
            BlockState state
    ) {
        BreakTableRecipeContext context = new BreakTableRecipeContext(level, tablePos, pos, state, null);

        for (BreakTableLinkedRecipeProvider provider : providers) {
            if (provider.matches(context)) {
                provider.collectLinkedRecipeDisplays(context, displays);
            }
        }
    }

    private static ItemStack linkedBlockDisplayStack(BlockState state) {
        return new ItemStack(state.getBlock().asItem());
    }

    private static boolean isLinkedFan(BlockState state) {
        return FAN_BLOCK_ID.equals(ForgeRegistries.BLOCKS.getKey(state.getBlock()));
    }

    private static boolean isFullWaterSource(Level level, BlockPos pos) {
        FluidState fluidState = level.getFluidState(pos);
        return fluidState.is(FluidTags.WATER) && fluidState.isSource();
    }

    private static boolean isFullLavaSource(Level level, BlockPos pos) {
        FluidState fluidState = level.getFluidState(pos);
        return fluidState.is(FluidTags.LAVA) && fluidState.isSource();
    }

    private static boolean isSmokingFanCatalyst(BlockState state) {
        return state.is(Blocks.FIRE)
                || isLitCampfire(state, Blocks.CAMPFIRE);
    }

    private static boolean isHauntingFanCatalyst(BlockState state) {
        return state.is(Blocks.SOUL_FIRE)
                || isLitCampfire(state, Blocks.SOUL_CAMPFIRE);
    }

    private static boolean isLitCampfire(BlockState state, net.minecraft.world.level.block.Block block) {
        return state.is(block)
                && state.hasProperty(CampfireBlock.LIT)
                && state.getValue(CampfireBlock.LIT);
    }
}
