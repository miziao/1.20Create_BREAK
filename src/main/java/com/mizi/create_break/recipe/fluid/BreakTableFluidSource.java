package com.mizi.create_break.recipe.fluid;

import net.neoforged.neoforge.fluids.FluidStack;

public record BreakTableFluidSource(int slot, FluidStack fluid) {
    public BreakTableFluidSource {
        fluid = fluid.copy();
    }
}
