package com.mizi.create_break.recipe;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public record BreakTableRecipeContext(
        Level level,
        BlockPos tablePos,
        BlockPos sourcePos,
        BlockState sourceState,
        CraftingContainer inputs,
        Container linkedStorage
) {
    public BreakTableRecipeContext(
            Level level,
            BlockPos tablePos,
            BlockPos sourcePos,
            BlockState sourceState,
            CraftingContainer inputs
    ) {
        this(level, tablePos, sourcePos, sourceState, inputs, null);
    }
}
