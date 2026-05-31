package com.mizi.create_break.recipe.create.press;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;

public class MechanicalPressBreakTableRecipeOption extends BreakTableRecipeOption {
    private final List<ProcessingOutput> bonusOutputs;

    public MechanicalPressBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            List<ProcessingOutput> bonusOutputs
    ) {
        super(recipe, result, consumedSources, linkedStorage);
        this.bonusOutputs = List.copyOf(bonusOutputs);
    }

    @Override
    public void onCrafted(Player player, int craftedCount) {
        for (int i = 0; i < craftedCount; i++) {
            rollBonusOutputs(player);
        }
    }

    private void rollBonusOutputs(Player player) {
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
    }
}
