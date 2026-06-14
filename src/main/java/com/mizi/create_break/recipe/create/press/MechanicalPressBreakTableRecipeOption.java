package com.mizi.create_break.recipe.create.press;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.create.ProcessingBonusOutputs;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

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

    public MechanicalPressBreakTableRecipeOption(
            RecipeHolder<?> recipeHolder,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            List<ProcessingOutput> bonusOutputs
    ) {
        super(recipeHolder, result, consumedSources, linkedStorage);
        this.bonusOutputs = List.copyOf(bonusOutputs);
    }

    @Override
    public void onCrafted(Player player, int craftedCount) {
        ProcessingBonusOutputs.rollAndGive(player, this.bonusOutputs, craftedCount);
    }
}
