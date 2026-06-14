package com.mizi.create_break.recipe;

public enum BreakTableCraftCheckResult {
    READY,
    BLOCKED,
    BLOCKED_BY_FLUID_OUTPUT;

    public boolean canCraft() {
        return this == READY;
    }

    public boolean shouldFlashFluidOutputSlot() {
        return this == BLOCKED_BY_FLUID_OUTPUT;
    }
}