package com.mizi.create_break.recipe.goety.witchcauldron;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;

public class GoetyWitchCauldronBreakTableRecipeOption extends BreakTableRecipeOption {
    public GoetyWitchCauldronBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage
    ) {
        super(recipe, result, consumedSources, linkedStorage);
    }
}
