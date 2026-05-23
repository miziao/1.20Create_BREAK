package com.mizi.create_break.recipe;

import com.mizi.create_break.recipe.fluid.BreakTableFluidOutputs;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;

public class FluidOutputBreakTableRecipeOption extends BreakTableRecipeOption {
    private final List<FluidStack> fluidOutputs;
    @Override
    public List<FluidStack> fluidOutputs() {
        return this.fluidOutputs.stream()
                .map(FluidStack::copy)
                .toList();
    }

    public FluidOutputBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<Integer> consumedSlots,
            List<FluidStack> fluidOutputs
    ) {
        super(recipe, result, consumedSlots);
        this.fluidOutputs = fluidOutputs.stream()
                .map(FluidStack::copy)
                .toList();
    }



    @Override
    public BreakTableCraftCheckResult canCraft(Player player, CraftingContainer inputs, Container fluidOutputs) {
        BreakTableCraftCheckResult baseCheck = super.canCraft(player, inputs, fluidOutputs);
        if (!baseCheck.canCraft()) {
            return baseCheck;
        }

        return BreakTableFluidOutputs.canStore(fluidOutputs, this.fluidOutputs)
                ? BreakTableCraftCheckResult.READY
                : BreakTableCraftCheckResult.BLOCKED_BY_FLUID_OUTPUT;
    }

    @Override
    public boolean craft(Player player, CraftingContainer inputs, Container fluidOutputs, ItemStack craftedStack) {
        if (this.canCraft(player, inputs, fluidOutputs) != BreakTableCraftCheckResult.READY) {
            return false;
        }

        if (!super.craft(player, inputs, fluidOutputs, craftedStack)) {
            return false;
        }

        return BreakTableFluidOutputs.fill(fluidOutputs, this.fluidOutputs);
    }
}
