package com.mizi.create_break.recipe.create;

import com.mizi.create_break.recipe.BreakTableOutputStacks;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class ProcessingBonusOutputs {
    private ProcessingBonusOutputs() {
    }

    public static void rollAndGive(Player player, List<ProcessingOutput> outputs, int craftedCount) {
        if (outputs.isEmpty() || craftedCount <= 0) {
            return;
        }

        List<ItemStack> rolledOutputs = BreakTableOutputStacks.collector();

        for (ProcessingOutput output : outputs) {
            if (output.getChance() >= 1.0F) {
                BreakTableOutputStacks.addRepeated(rolledOutputs, output.getStack(), craftedCount);
                continue;
            }

            for (int i = 0; i < craftedCount; i++) {
                BreakTableOutputStacks.add(rolledOutputs, output.rollOutput(player.getRandom()));
            }
        }

        BreakTableOutputStacks.giveOrDrop(player, rolledOutputs);
    }
}