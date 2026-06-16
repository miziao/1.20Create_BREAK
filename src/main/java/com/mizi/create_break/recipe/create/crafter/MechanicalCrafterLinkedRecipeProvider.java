package com.mizi.create_break.recipe.create.crafter;

import com.mizi.create_break.recipe.BreakTableLinkedProviderEntry;
import com.mizi.create_break.recipe.SimpleBreakTableLinkedRecipeProvider;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.RecipeType;

@BreakTableLinkedProviderEntry(
        modId = "create",
        blocks = "create:mechanical_crafter",
        displays = @BreakTableLinkedProviderEntry.Display(category = "create:mechanical_crafting"),
        jei = {
                @BreakTableLinkedProviderEntry.JeiBinding(
                        category = "create:automatic_shaped",
                        recipeClass = "net.minecraft.world.item.crafting.CraftingRecipe"
                ),
                @BreakTableLinkedProviderEntry.JeiBinding(
                        category = "create:mechanical_crafting",
                        recipeClass = "net.minecraft.world.item.crafting.CraftingRecipe"
                )
        }
)
public class MechanicalCrafterLinkedRecipeProvider
        extends SimpleBreakTableLinkedRecipeProvider<CraftingContainer, MechanicalCraftingRecipe> {
    @Override
    @SuppressWarnings("unchecked")
    protected RecipeType<MechanicalCraftingRecipe> recipeType() {
        return (RecipeType<MechanicalCraftingRecipe>) AllRecipeTypes.MECHANICAL_CRAFTING.getType();
    }
}
