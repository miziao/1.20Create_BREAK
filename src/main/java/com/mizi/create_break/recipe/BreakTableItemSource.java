package com.mizi.create_break.recipe;

public record BreakTableItemSource(Type type, int slot) {
    public enum Type {
        CRAFT,
        STORAGE
    }

    public static BreakTableItemSource craft(int slot) {
        return new BreakTableItemSource(Type.CRAFT, slot);
    }

    public static BreakTableItemSource storage(int slot) {
        return new BreakTableItemSource(Type.STORAGE, slot);
    }

    public boolean isCraftSlot() {
        return this.type == Type.CRAFT;
    }

    public boolean isStorageSlot() {
        return this.type == Type.STORAGE;
    }
}