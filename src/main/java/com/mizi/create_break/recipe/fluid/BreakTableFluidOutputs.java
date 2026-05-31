package com.mizi.create_break.recipe.fluid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class BreakTableFluidOutputs {
    private BreakTableFluidOutputs() {
    }

    public static Simulation simulate(Container outputSlots) {
        return new Simulation(copyContainerContents(outputSlots));
    }

    public static boolean isFluidContainer(ItemStack stack) {
        return !stack.isEmpty()
                && BreakTableFluidHandlers.getItemFluidHandler(stack).isPresent();
    }

    public static boolean shouldIgnoreAsCraftingIngredient(ItemStack stack) {
        return isFluidContainer(stack) || hasFluidTankTag(stack);
    }

    private static boolean hasFluidTankTag(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) {
            return false;
        }

        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return false;
        }

        return hasFluidData(tag, "tank")
                || hasFluidData(tag, "Tank")
                || hasFluidData(tag, "fluid")
                || hasFluidData(tag, "Fluid")
                || hasMekanismFluidData(tag);
    }

    private static boolean hasFluidData(CompoundTag root, String key) {
        if (!root.contains(key, Tag.TAG_COMPOUND)) {
            return false;
        }

        CompoundTag tank = root.getCompound(key);

        return tank.contains("FluidName")
                || tank.contains("Fluid")
                || tank.contains("id")
                || tank.contains("Amount");
    }

    private static boolean hasMekanismFluidData(CompoundTag root) {
        if (!root.contains("mekData", Tag.TAG_COMPOUND)) {
            return false;
        }

        CompoundTag mekData = root.getCompound("mekData");
        return mekData.contains("FluidTanks", Tag.TAG_LIST);
    }

    public static boolean canStore(Container outputSlots, List<FluidStack> fluids) {
        return simulate(outputSlots).planFill(fluids).isPresent();
    }

    public static boolean canStore(ItemStack containerStack, List<FluidStack> fluids) {
        if (fluids.isEmpty()) {
            return true;
        }

        if (containerStack.isEmpty()) {
            return false;
        }

        ItemStack simulatedContainer = singleContainerCopy(containerStack);

        for (FluidStack fluid : fluids) {
            if (fluid.isEmpty()) {
                continue;
            }

            IFluidHandlerItem fluidHandler = BreakTableFluidHandlers.getItemFluidHandler(simulatedContainer)
                    .orElse(null);

            if (fluidHandler == null) {
                return false;
            }

            FluidStack requested = fluid.copy();
            int filled = fluidHandler.fill(requested, IFluidHandler.FluidAction.EXECUTE);

            if (filled < requested.getAmount()) {
                return false;
            }

            simulatedContainer = fluidHandler.getContainer();
        }

        return true;
    }

    public static boolean fill(Container outputSlots, List<FluidStack> fluids) {
        Optional<FillPlan> fillPlan = simulate(outputSlots).planFill(fluids);
        if (fillPlan.isEmpty()) {
            return false;
        }

        for (int slot = 0; slot < outputSlots.getContainerSize(); slot++) {
            outputSlots.setItem(slot, fillPlan.get().updatedStacks().get(slot));
        }

        outputSlots.setChanged();
        return true;
    }

    private static Optional<List<ItemStack>> simulateFill(Container outputSlots, List<FluidStack> fluids) {
        return simulateFill(copyContainerContents(outputSlots), fluids);
    }

    private static Optional<List<ItemStack>> simulateFill(List<ItemStack> simulatedStacks, List<FluidStack> fluids) {
        List<ItemStack> workingStacks = copyItemStacks(simulatedStacks);

        for (FluidStack fluid : fluids) {
            if (fluid.isEmpty()) {
                continue;
            }

            boolean stored = false;

            for (int slot = 0; slot < workingStacks.size(); slot++) {
                Optional<ItemStack> updatedStack = fillSingleContainer(workingStacks.get(slot), fluid);
                if (updatedStack.isEmpty()) {
                    continue;
                }

                workingStacks.set(slot, updatedStack.get());
                stored = true;
                break;
            }

            if (!stored) {
                return Optional.empty();
            }
        }

        return Optional.of(workingStacks);
    }

    private static List<ItemStack> copyContainerContents(Container outputSlots) {
        List<ItemStack> copies = new ArrayList<>();

        for (int slot = 0; slot < outputSlots.getContainerSize(); slot++) {
            copies.add(outputSlots.getItem(slot).copy());
        }

        return copies;
    }

    private static Optional<ItemStack> fillSingleContainer(ItemStack containerStack, FluidStack fluid) {
        if (containerStack.isEmpty() || containerStack.getCount() != 1) {
            return Optional.empty();
        }

        ItemStack updatedContainer = singleContainerCopy(containerStack);
        IFluidHandlerItem fluidHandler = BreakTableFluidHandlers.getItemFluidHandler(updatedContainer)
                .orElse(null);

        if (fluidHandler == null) {
            return Optional.empty();
        }

        FluidStack requested = fluid.copy();
        int filled = fluidHandler.fill(requested, IFluidHandler.FluidAction.EXECUTE);

        if (filled < requested.getAmount()) {
            return Optional.empty();
        }

        return Optional.of(fluidHandler.getContainer());
    }

    private static List<ItemStack> copyItemStacks(List<ItemStack> stacks) {
        List<ItemStack> copies = new ArrayList<>();

        for (ItemStack stack : stacks) {
            copies.add(stack.copy());
        }

        return copies;
    }

    private static ItemStack singleContainerCopy(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
    }

    public static final class Simulation {
        private List<ItemStack> stacks;

        private Simulation(List<ItemStack> stacks) {
            this.stacks = stacks;
        }

        public Optional<FillPlan> planFill(List<FluidStack> fluids) {
            return simulateFill(this.stacks, fluids)
                    .map(FillPlan::new);
        }

        public void apply(FillPlan plan) {
            this.stacks = copyItemStacks(plan.updatedStacks());
        }

        public void commitTo(Container outputSlots) {
            for (int slot = 0; slot < outputSlots.getContainerSize(); slot++) {
                outputSlots.setItem(slot, this.stacks.get(slot).copy());
            }

            outputSlots.setChanged();
        }
    }

    public record FillPlan(List<ItemStack> updatedStacks) {
    }
}
