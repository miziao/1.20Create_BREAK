package com.mizi.create_break.recipe.fluid;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

import java.util.Optional;

public final class BreakTableFluidHandlers {
    private BreakTableFluidHandlers() {
    }

    public static Optional<IFluidHandlerItem> getItemFluidHandler(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }

        return FluidUtil.getFluidHandler(stack);
    }
}
