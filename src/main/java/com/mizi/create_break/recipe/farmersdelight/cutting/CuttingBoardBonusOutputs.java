package com.mizi.create_break.recipe.farmersdelight.cutting;

import com.mizi.create_break.recipe.BreakTableOutputStacks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import vectorwing.farmersdelight.common.crafting.ingredient.ChanceResult;

import java.util.List;

public final class CuttingBoardBonusOutputs {
    private CuttingBoardBonusOutputs() {
    }

    public static void rollAndGive(
            Player player,
            List<ChanceResult> outputs,
            int fortuneLevel,
            int craftedCount
    ) {
        if (outputs.isEmpty() || craftedCount <= 0) {
            return;
        }

        List<ItemStack> rolledOutputs = BreakTableOutputStacks.collector();

        for (ChanceResult output : outputs) {
            if (output.getChance() >= 1.0F) {
                BreakTableOutputStacks.addRepeated(rolledOutputs, output.getStack(), craftedCount);
                continue;
            }

            for (int i = 0; i < craftedCount; i++) {
                BreakTableOutputStacks.add(
                        rolledOutputs,
                        output.rollOutput(player.level().random, fortuneLevel)
                );
            }
        }

        BreakTableOutputStacks.giveOrDrop(player, rolledOutputs);
    }
}
