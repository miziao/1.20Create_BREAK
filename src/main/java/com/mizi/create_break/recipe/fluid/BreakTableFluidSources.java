package com.mizi.create_break.recipe.fluid;

import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import java.util.Optional;
import java.util.function.Predicate;

public final class BreakTableFluidSources {
    private BreakTableFluidSources() {
    }

    public static Optional<BreakTableFluidSource> find(
            CraftingContainer inputs,
            int excludedSlot,
            int requiredAmount,
            Predicate<FluidStack> fluidPredicate
    ) {
        for (int slot = 0; slot < inputs.getContainerSize(); slot++) {
            if (slot == excludedSlot) {
                continue;
            }

            ItemStack tankStack = inputs.getItem(slot);
            if (tankStack.isEmpty()) {
                continue;
            }

            IFluidHandlerItem fluidHandler = tankStack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
            if (fluidHandler == null) {
                continue;
            }

            for (int tank = 0; tank < fluidHandler.getTanks(); tank++) {
                FluidStack stored = fluidHandler.getFluidInTank(tank).copy();
                if (stored.isEmpty() || stored.getAmount() < requiredAmount || !fluidPredicate.test(stored)) {
                    continue;
                }

                stored.setAmount(requiredAmount);
                return Optional.of(new BreakTableFluidSource(slot, stored));
            }
        }

        return Optional.empty();
    }

    public static boolean drain(CraftingContainer inputs, BreakTableFluidSource source) {
        ItemStack tankStack = inputs.getItem(source.slot());
        if (tankStack.isEmpty()) {
            return false;
        }

        IFluidHandlerItem fluidHandler = tankStack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);

        FluidStack requested = source.fluid().copy();
        FluidStack simulated = fluidHandler.drain(requested, IFluidHandler.FluidAction.SIMULATE);
        if (simulated.getAmount() < requested.getAmount()) {
            return false;
        }

        FluidStack drained = fluidHandler.drain(requested, IFluidHandler.FluidAction.EXECUTE);
        if (drained.getAmount() < requested.getAmount()) {
            return false;
        }

        inputs.setItem(source.slot(), fluidHandler.getContainer());
        inputs.setChanged();
        return true;
    }

    public static boolean canDrain(CraftingContainer inputs, BreakTableFluidSource source) {
        ItemStack tankStack = inputs.getItem(source.slot());
        if (tankStack.isEmpty()) {
            return false;
        }

        IFluidHandlerItem fluidHandler = tankStack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);

        FluidStack requested = source.fluid().copy();
        FluidStack simulated = fluidHandler.drain(requested, IFluidHandler.FluidAction.SIMULATE);
        return simulated.getAmount() >= requested.getAmount();
    }
}
