package com.mizi.create_break.recipe.fluid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import java.util.List;

public final class BreakTableFluidOutputs {
    private BreakTableFluidOutputs() {
    }

    public static boolean isFluidContainer(ItemStack stack) {
        return !stack.isEmpty() && stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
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
                || hasFluidData(tag, "Fluid");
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

    public static boolean canStore(Container outputSlots, List<FluidStack> fluids) {
        return canStore(outputSlots.getItem(0), fluids);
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

            IFluidHandlerItem fluidHandler = simulatedContainer
                    .getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM)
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
        if (fluids.isEmpty()) {
            return true;
        }

        ItemStack containerStack = outputSlots.getItem(0);
        if (containerStack.isEmpty()) {
            return false;
        }

        if (!canStore(containerStack, fluids)) {
            return false;
        }

        ItemStack updatedContainer = singleContainerCopy(containerStack);

        for (FluidStack fluid : fluids) {
            if (fluid.isEmpty()) {
                continue;
            }

            IFluidHandlerItem fluidHandler = updatedContainer
                    .getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM)
                    .orElse(null);

            if (fluidHandler == null) {
                return false;
            }

            FluidStack requested = fluid.copy();
            int filled = fluidHandler.fill(requested, IFluidHandler.FluidAction.EXECUTE);

            if (filled < requested.getAmount()) {
                return false;
            }

            updatedContainer = fluidHandler.getContainer();
        }

        outputSlots.setItem(0, updatedContainer);
        outputSlots.setChanged();
        return true;
    }

    private static ItemStack singleContainerCopy(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
    }
}