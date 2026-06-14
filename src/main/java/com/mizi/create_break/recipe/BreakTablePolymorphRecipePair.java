package com.mizi.create_break.recipe;

import com.illusivesoulworks.polymorph.api.common.base.IRecipePair;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public class BreakTablePolymorphRecipePair implements IRecipePair, Comparable<IRecipePair> {
    private final ResourceLocation id;
    private final ItemStack output;

    public BreakTablePolymorphRecipePair(ResourceLocation id, ItemStack output) {
        this.id = id;
        this.output = output.copy();
    }

    @Override
    public ItemStack getOutput() {
        return this.output.copy();
    }

    @Override
    public ResourceLocation getResourceLocation() {
        return this.id;
    }

    @Override
    public int compareTo(IRecipePair other) {
        ItemStack otherOutput = other.getOutput();

        String thisName = this.output.isEmpty() ? "" : this.output.getDescriptionId();
        String otherName = otherOutput.isEmpty() ? "" : otherOutput.getDescriptionId();

        int byOutput = thisName.compareTo(otherName);
        if (byOutput != 0) {
            return byOutput;
        }

        return this.id.toString().compareTo(other.getResourceLocation().toString());
    }
}
