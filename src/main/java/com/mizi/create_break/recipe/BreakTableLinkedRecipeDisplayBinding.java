package com.mizi.create_break.recipe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Objects;

public record BreakTableLinkedRecipeDisplayBinding(
        ResourceLocation categoryId,
        ResourceLocation secondaryDisplayBlockId
) {
    public BreakTableLinkedRecipeDisplayBinding {
        categoryId = Objects.requireNonNull(categoryId);
    }

    public ItemStack secondaryDisplayStack() {
        if (secondaryDisplayBlockId == null) {
            return ItemStack.EMPTY;
        }

        Block block = ForgeRegistries.BLOCKS.getValue(secondaryDisplayBlockId);
        return block == null ? ItemStack.EMPTY : new ItemStack(block.asItem());
    }
}
