package com.mizi.create_break.recipe.fluid;

import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

public final class BreakTableFluidSources {
    private BreakTableFluidSources() {
    }

    public static Simulation simulate(CraftingContainer inputs) {
        return new Simulation(createSimulatedTanks(inputs));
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

            IFluidHandlerItem fluidHandler = BreakTableFluidHandlers.getItemFluidHandler(tankStack)
                    .orElse(null);

            if (fluidHandler == null) {
                continue;
            }

            for (int tank = 0; tank < fluidHandler.getTanks(); tank++) {
                FluidStack stored = fluidHandler.getFluidInTank(tank).copy();

                if (stored.isEmpty()) {
                    continue;
                }

                if (stored.getAmount() < requiredAmount) {
                    continue;
                }

                if (!fluidPredicate.test(stored)) {
                    continue;
                }

                stored.setAmount(requiredAmount);
                return Optional.of(new BreakTableFluidSource(slot, stored));
            }
        }

        return Optional.empty();
    }

    public static boolean canDrain(CraftingContainer inputs, BreakTableFluidSource source) {
        return canDrainAll(inputs, List.of(source));
    }

    public static boolean canDrainAll(CraftingContainer inputs, List<BreakTableFluidSource> sources) {
        return simulate(inputs).canDrainAll(sources);
    }

    private static List<SimulatedFluidTank> createSimulatedTanks(CraftingContainer inputs) {
        List<SimulatedFluidTank> simulatedTanks = new ArrayList<>();

        for (int slot = 0; slot < inputs.getContainerSize(); slot++) {
            ItemStack tankStack = inputs.getItem(slot);

            if (tankStack.isEmpty()) {
                continue;
            }

            IFluidHandlerItem fluidHandler = BreakTableFluidHandlers.getItemFluidHandler(tankStack)
                    .orElse(null);

            if (fluidHandler == null) {
                continue;
            }

            for (int tank = 0; tank < fluidHandler.getTanks(); tank++) {
                FluidStack stored = fluidHandler.getFluidInTank(tank).copy();

                if (stored.isEmpty()) {
                    continue;
                }

                simulatedTanks.add(new SimulatedFluidTank(slot, tank, stored));
            }
        }

        return simulatedTanks;
    }

    private static boolean drainFromSimulatedTanks(
            List<SimulatedFluidTank> simulatedTanks,
            int slot,
            FluidStack requested
    ) {
        int remainingAmount = requested.getAmount();

        for (SimulatedFluidTank simulatedTank : simulatedTanks) {
            if (simulatedTank.slot() != slot) {
                continue;
            }

            FluidStack available = simulatedTank.fluid();

            if (available.isEmpty()) {
                continue;
            }

            if (!matchesFluid(available, requested)) {
                continue;
            }

            int drainedAmount = Math.min(available.getAmount(), remainingAmount);
            available.shrink(drainedAmount);
            remainingAmount -= drainedAmount;

            if (remainingAmount <= 0) {
                return true;
            }
        }

        return false;
    }

    public static boolean drain(CraftingContainer inputs, BreakTableFluidSource source) {
        ItemStack tankStack = inputs.getItem(source.slot());

        if (tankStack.isEmpty()) {
            return false;
        }

        IFluidHandlerItem fluidHandler = BreakTableFluidHandlers.getItemFluidHandler(tankStack)
                .orElse(null);

        if (fluidHandler == null) {
            return false;
        }

        FluidStack requested = source.fluid().copy();
        FluidStack simulated = fluidHandler.drain(requested, IFluidHandler.FluidAction.SIMULATE);
        if (simulated.getAmount() < requested.getAmount() || !matchesFluid(simulated, requested)) {
            return false;
        }

        FluidStack drained = fluidHandler.drain(requested, IFluidHandler.FluidAction.EXECUTE);
        if (drained.getAmount() < requested.getAmount() || !matchesFluid(drained, requested)) {
            return false;
        }

        inputs.setItem(source.slot(), fluidHandler.getContainer());
        inputs.setChanged();
        return true;
    }

    public static boolean drainAll(CraftingContainer inputs, List<BreakTableFluidSource> sources) {
        for (BreakTableFluidSource source : sources) {
            if (!drain(inputs, source)) {
                return false;
            }
        }

        return true;
    }

    private static boolean matchesFluid(FluidStack actual, FluidStack expected) {
        return !actual.isEmpty()
                && actual.isFluidEqual(expected)
                && Objects.equals(actual.getTag(), expected.getTag());
    }

    public static final class Simulation {
        private final List<SimulatedFluidTank> simulatedTanks;

        private Simulation(List<SimulatedFluidTank> simulatedTanks) {
            this.simulatedTanks = simulatedTanks;
        }

        public boolean canDrainAll(List<BreakTableFluidSource> sources) {
            List<SimulatedFluidTank> probe = copySimulatedTanks(this.simulatedTanks);

            for (BreakTableFluidSource source : sources) {
                FluidStack requested = source.fluid().copy();

                if (requested.isEmpty()) {
                    continue;
                }

                if (!drainFromSimulatedTanks(probe, source.slot(), requested)) {
                    return false;
                }
            }

            return true;
        }

        public void drainAll(List<BreakTableFluidSource> sources) {
            for (BreakTableFluidSource source : sources) {
                FluidStack requested = source.fluid().copy();

                if (requested.isEmpty()) {
                    continue;
                }

                drainFromSimulatedTanks(this.simulatedTanks, source.slot(), requested);
            }
        }
    }

    private static List<SimulatedFluidTank> copySimulatedTanks(List<SimulatedFluidTank> sourceTanks) {
        List<SimulatedFluidTank> copies = new ArrayList<>();

        for (SimulatedFluidTank tank : sourceTanks) {
            copies.add(new SimulatedFluidTank(
                    tank.slot(),
                    tank.tank(),
                    tank.fluid().copy()
            ));
        }

        return copies;
    }

    private record SimulatedFluidTank(int slot, int tank, FluidStack fluid) {
    }
}
