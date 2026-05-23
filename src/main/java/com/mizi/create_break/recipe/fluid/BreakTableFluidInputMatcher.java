package com.mizi.create_break.recipe.fluid;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.simibubi.create.foundation.fluid.FluidIngredient;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class BreakTableFluidInputMatcher {
    private BreakTableFluidInputMatcher() {
    }

    public static Optional<List<BreakTableFluidSource>> find(
            CraftingContainer inputs,
            List<FluidIngredient> fluidIngredients,
            List<BreakTableItemSource> itemSources
    ) {
        if (fluidIngredients.isEmpty()) {
            return Optional.of(List.of());
        }

        FluidInputPool pool = createPool(inputs, itemSources);
        List<BreakTableFluidSource> sources = new ArrayList<>();

        for (FluidIngredient fluidIngredient : fluidIngredients) {
            Optional<BreakTableFluidSource> source = reserve(fluidIngredient, pool);

            if (source.isEmpty()) {
                return Optional.empty();
            }

            sources.add(source.get());
        }

        return Optional.of(sources);
    }

    private static FluidInputPool createPool(
            CraftingContainer inputs,
            List<BreakTableItemSource> itemSources
    ) {
        List<FluidInputEntry> entries = new ArrayList<>();

        for (int slot = 0; slot < inputs.getContainerSize(); slot++) {
            if (usesCraftSlot(itemSources, slot)) {
                continue;
            }

            ItemStack stack = inputs.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }

            IFluidHandlerItem handler = stack
                    .getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM)
                    .orElse(null);

            if (handler == null) {
                continue;
            }

            for (int tank = 0; tank < handler.getTanks(); tank++) {
                FluidStack stored = handler.getFluidInTank(tank).copy();

                if (stored.isEmpty()) {
                    continue;
                }

                entries.add(new FluidInputEntry(slot, tank, stored));
            }
        }

        return new FluidInputPool(entries);
    }

    private static Optional<BreakTableFluidSource> reserve(
            FluidIngredient fluidIngredient,
            FluidInputPool pool
    ) {
        int requiredAmount = fluidIngredient.getRequiredAmount();

        for (FluidInputEntry entry : pool.entries()) {
            FluidStack available = entry.available();

            if (available.isEmpty()) {
                continue;
            }

            if (available.getAmount() < requiredAmount) {
                continue;
            }

            if (!fluidIngredient.test(available)) {
                continue;
            }

            FluidStack reserved = available.copy();
            reserved.setAmount(requiredAmount);

            available.shrink(requiredAmount);

            return Optional.of(new BreakTableFluidSource(entry.slot(), reserved));
        }

        return Optional.empty();
    }

    private static boolean usesCraftSlot(List<BreakTableItemSource> sources, int slot) {
        for (BreakTableItemSource source : sources) {
            if (source.isCraftSlot() && source.slot() == slot) {
                return true;
            }
        }

        return false;
    }

    private record FluidInputPool(List<FluidInputEntry> entries) {
    }

    private record FluidInputEntry(int slot, int tank, FluidStack available) {
    }
}