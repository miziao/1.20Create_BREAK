package com.mizi.create_break.recipe.fluid;

import net.minecraftforge.fluids.FluidStack;

public record BreakTableFluidSource(int slot, FluidStack fluid) {
    public BreakTableFluidSource {
        fluid = fluid.copy();
    }
}
