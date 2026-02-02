package com.mizi.create_break.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class CraftingExtensionBlockEntity extends BlockEntity {
    public CraftingExtensionBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.CRAFTING_EXTENSION_BE.get(), pos, state);
    }

    public int getAmount() {
        return 9; // 假设每个扩展方块提供9个额外槽位
    }
}