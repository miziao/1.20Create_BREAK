package com.mizi.create_break.recipe.create.spout;

import com.mizi.create_break.recipe.BreakTableCraftCheckResult;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSource;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSources;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;

public class SpoutFillingBreakTableRecipeOption extends BreakTableRecipeOption {
    private final BreakTableFluidSource fluidSource;

    public SpoutFillingBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<Integer> consumedSlots,
            BreakTableFluidSource fluidSource
    ) {
        super(recipe, result, consumedSlots);
        this.fluidSource = fluidSource;
    }

    @Override
    public BreakTableCraftCheckResult canCraft(Player player, CraftingContainer inputs, Container fluidOutputs) {
        BreakTableCraftCheckResult baseCheck = super.canCraft(player, inputs, fluidOutputs);
        if (!baseCheck.canCraft()) {
            return baseCheck;
        }

        return BreakTableFluidSources.canDrainAll(inputs, List.of(this.fluidSource))
                ? BreakTableCraftCheckResult.READY
                : BreakTableCraftCheckResult.BLOCKED;
    }

    @Override
    public boolean craft(Player player, CraftingContainer inputs, Container fluidOutputs, ItemStack craftedStack) {
        if (this.canCraft(player, inputs, fluidOutputs) != BreakTableCraftCheckResult.READY) {
            return false;
        }

        if (!super.craft(player, inputs, fluidOutputs, craftedStack)) {
            return false;
        }

        return BreakTableFluidSources.drain(inputs, this.fluidSource);
    }
}
