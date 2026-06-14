package com.mizi.create_break.recipe.minecraft.furnace;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmeltingRecipe;

import java.util.List;

public class FurnaceBreakTableRecipeOption extends BreakTableRecipeOption {
    private final SmeltingRecipe recipe;

    public FurnaceBreakTableRecipeOption(
            SmeltingRecipe recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage
    ) {
        super(recipe, result, consumedSources, linkedStorage);
        this.recipe = recipe;
    }

    public FurnaceBreakTableRecipeOption(
            RecipeHolder<SmeltingRecipe> recipeHolder,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage
    ) {
        super(recipeHolder, result, consumedSources, linkedStorage);
        this.recipe = recipeHolder.value();
    }

    @Override
    public void onCrafted(Player player, int craftedCount) {
        if (craftedCount <= 0 || this.recipe.getExperience() <= 0.0F) {
            return;
        }

        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        float rawExperience = craftedCount * this.recipe.getExperience();
        int totalExperience = Mth.floor(rawExperience);
        float remainder = Mth.frac(rawExperience);

        if (remainder > 0.0F && player.getRandom().nextFloat() < remainder) {
            totalExperience++;
        }

        if (totalExperience > 0) {
            ExperienceOrb.award(serverLevel, player.position(), totalExperience);
        }
    }
}
