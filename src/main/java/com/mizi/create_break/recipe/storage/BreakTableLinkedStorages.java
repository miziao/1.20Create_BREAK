package com.mizi.create_break.recipe.storage;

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

import java.util.Optional;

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
        for (Direction direction : SEARCH_ORDER) {
            BlockPos storagePos = tablePos.relative(direction);
            Optional<Container> container = getSupportedContainer(level, storagePos);

            if (container.isPresent()) {
                return container;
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

    private static boolean isSupportedStorageBlock(BlockState state) {
        return state.getBlock() instanceof ChestBlock
                || state.getBlock() instanceof TrappedChestBlock
                || state.getBlock() instanceof BarrelBlock
                || state.getBlock() instanceof ShulkerBoxBlock;
    }
}