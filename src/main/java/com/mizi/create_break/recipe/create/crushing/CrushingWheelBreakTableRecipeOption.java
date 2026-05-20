package com.mizi.create_break.recipe.create.crushing;

import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;

public class CrushingWheelBreakTableRecipeOption extends BreakTableRecipeOption {
    private final List<ProcessingOutput> bonusOutputs;

    public CrushingWheelBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<Integer> consumedSlots,
            List<ProcessingOutput> bonusOutputs
    ) {
        super(recipe, result, consumedSlots);
        this.bonusOutputs = List.copyOf(bonusOutputs);
    }

    @Override
    public boolean craft(Player player, CraftingContainer inputs, Container fluidOutputs, ItemStack craftedStack) {
        if (!super.craft(player, inputs, fluidOutputs, craftedStack)) {
            return false;
        }

        for (ProcessingOutput output : this.bonusOutputs) {
            ItemStack rolled = output.rollOutput();

            if (rolled.isEmpty()) {
                continue;
            }

            if (!rolled.isItemEnabled(player.level().enabledFeatures())) {
                continue;
            }

            giveOrDrop(player, rolled);
        }

        return true;
    }
}
