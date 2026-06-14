package com.mizi.create_break.recipe;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class BreakTableOutputStacks {
    private BreakTableOutputStacks() {
    }

    public static List<ItemStack> collector() {
        return new ArrayList<>();
    }

    public static void add(List<ItemStack> outputs, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }

        for (ItemStack existing : outputs) {
            if (ItemStack.isSameItemSameComponents(existing, stack)) {
                existing.grow(stack.getCount());
                return;
            }
        }

        outputs.add(stack.copy());
    }

    public static void addRepeated(List<ItemStack> outputs, ItemStack stack, int multiplier) {
        if (stack.isEmpty() || multiplier <= 0) {
            return;
        }

        long totalCount = (long) stack.getCount() * multiplier;
        while (totalCount > 0) {
            ItemStack copy = stack.copy();
            copy.setCount((int) Math.min(Integer.MAX_VALUE, totalCount));
            add(outputs, copy);
            totalCount -= copy.getCount();
        }
    }

    public static void giveOrDrop(Player player, List<ItemStack> outputs) {
        for (ItemStack stack : outputs) {
            if (!stack.isItemEnabled(player.level().enabledFeatures())) {
                continue;
            }

            giveOrDropStacked(player, stack);
        }
    }

    public static void giveOrDropStacked(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }

        int maxStackSize = Math.max(1, stack.getMaxStackSize());
        int remainingCount = stack.getCount();

        while (remainingCount > 0) {
            ItemStack split = stack.copy();
            split.setCount(Math.min(maxStackSize, remainingCount));
            giveOrDropSingleStack(player, split);
            remainingCount -= split.getCount();
        }
    }

    private static void giveOrDropSingleStack(Player player, ItemStack stack) {
        ItemStack remaining = stack.copy();
        if (!player.getInventory().add(remaining) && !remaining.isEmpty()) {
            player.drop(remaining, false);
        }
    }
}
