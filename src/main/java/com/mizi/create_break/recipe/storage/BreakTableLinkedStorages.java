package com.mizi.create_break.recipe.storage;

import com.mizi.create_break.recipe.BreakTableLinkedRecipeProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.TrappedChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

public final class BreakTableLinkedStorages {
    private static final Direction[] SEARCH_ORDER = new Direction[]{
            Direction.WEST,
            Direction.EAST,
            Direction.NORTH,
            Direction.SOUTH,
            Direction.UP,
            Direction.DOWN
    };

    private BreakTableLinkedStorages() {
    }

    public static Optional<Container> findFirst(Level level, BlockPos tablePos) {
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visitedNetwork = new HashSet<>();
        Set<BlockPos> checkedStorage = new HashSet<>();

        queue.add(tablePos);

        while (!queue.isEmpty()) {
            BlockPos currentPos = queue.remove();

            if (!visitedNetwork.add(currentPos)) {
                continue;
            }

            for (Direction direction : SEARCH_ORDER) {
                BlockPos adjacentPos = currentPos.relative(direction);

                if (!checkedStorage.add(adjacentPos)) {
                    continue;
                }

                Optional<Container> container = getSupportedContainer(level, adjacentPos);
                if (container.isPresent()) {
                    return container;
                }
            }

            for (Direction direction : SEARCH_ORDER) {
                BlockPos nextPos = currentPos.relative(direction);

                if (visitedNetwork.contains(nextPos)) {
                    continue;
                }

                BlockState nextState = level.getBlockState(nextPos);

                if (BreakTableLinkedRecipeProviders.isLinkedBlock(level, tablePos, nextPos, nextState)) {
                    queue.add(nextPos);
                }
            }
        }

        return Optional.empty();
    }

    private static Optional<Container> getSupportedContainer(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);

        if (!isSupportedStorageBlock(state)) {
            return Optional.empty();
        }

        if (state.getBlock() instanceof ChestBlock chestBlock) {
            Container chestContainer = ChestBlock.getContainer(chestBlock, state, level, pos, true);
            return Optional.ofNullable(chestContainer);
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof Container container) {
            return Optional.of(container);
        }

        return Optional.empty();
    }

    public static boolean isSupportedStorageBlock(BlockState state) {
        return state.getBlock() instanceof ChestBlock
                || state.getBlock() instanceof TrappedChestBlock
                || state.getBlock() instanceof BarrelBlock
                || state.getBlock() instanceof ShulkerBoxBlock;
    }
}