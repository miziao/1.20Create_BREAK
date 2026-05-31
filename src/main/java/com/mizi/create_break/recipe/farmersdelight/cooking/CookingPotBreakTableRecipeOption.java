package com.mizi.create_break.recipe.farmersdelight.cooking;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

import java.util.List;

public class CookingPotBreakTableRecipeOption extends BreakTableRecipeOption {
    private final CookingPotRecipe recipe;
    private final List<BreakTableItemSource> ingredientSources;
    private final BreakTableItemSource containerSource;

    public CookingPotBreakTableRecipeOption(
            CookingPotRecipe recipe,
            ItemStack result,
            List<BreakTableItemSource> ingredientSources,
            BreakTableItemSource containerSource,
            Container linkedStorage
    ) {
        super(recipe, result, mergeConsumedSources(ingredientSources, containerSource), linkedStorage);
        this.recipe = recipe;
        this.ingredientSources = List.copyOf(ingredientSources);
        this.containerSource = containerSource;
    }

    @Override
    protected boolean craftItems(Player player, CraftingContainer inputs, ItemStack craftedStack) {
        craftedStack.onCraftedBy(player.level(), player, craftedStack.getCount());
        player.awardRecipes(List.of(this.recipe));

        for (BreakTableItemSource source : this.ingredientSources) {
            if (!consumeIngredient(player, inputs, source)) {
                return false;
            }
        }

        if (this.containerSource != null && !consumeContainer(inputs, this.containerSource)) {
            return false;
        }

        return true;
    }

    @Override
    public boolean supportsBulkQuickCraft(CraftingContainer inputs) {
        return false;
    }

    @Override
    public void onCrafted(Player player, int craftedCount) {
        if (craftedCount <= 0 || this.recipe.getExperience() <= 0.0F) {
            return;
        }

        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        int totalExperience = Mth.floor(craftedCount * this.recipe.getExperience());
        float remainder = Mth.frac(craftedCount * this.recipe.getExperience());

        if (remainder > 0.0F && Math.random() < remainder) {
            totalExperience++;
        }

        ExperienceOrb.award(serverLevel, player.position(), totalExperience);
    }

    private boolean consumeIngredient(Player player, CraftingContainer inputs, BreakTableItemSource source) {
        Container container = getContainerForSource(source, inputs);

        if (container == null) {
            return false;
        }

        ItemStack stack = container.getItem(source.slot());

        if (stack.isEmpty()) {
            return false;
        }

        ItemStack remainder = ingredientRemainder(stack);
        stack.shrink(1);

        if (stack.isEmpty()) {
            container.setItem(source.slot(), ItemStack.EMPTY);
        }

        if (!remainder.isEmpty()) {
            giveOrDrop(player, remainder);
        }

        container.setChanged();
        return true;
    }

    private boolean consumeContainer(CraftingContainer inputs, BreakTableItemSource source) {
        Container container = getContainerForSource(source, inputs);

        if (container == null) {
            return false;
        }

        ItemStack stack = container.getItem(source.slot());

        if (stack.isEmpty()) {
            return false;
        }

        stack.shrink(1);

        if (stack.isEmpty()) {
            container.setItem(source.slot(), ItemStack.EMPTY);
        }

        container.setChanged();
        return true;
    }

    private ItemStack ingredientRemainder(ItemStack stack) {
        if (stack.hasCraftingRemainingItem()) {
            return stack.getCraftingRemainingItem();
        }

        Item override = CookingPotBlockEntity.INGREDIENT_REMAINDER_OVERRIDES.get(stack.getItem());
        return override == null ? ItemStack.EMPTY : override.getDefaultInstance();
    }

    private static List<BreakTableItemSource> mergeConsumedSources(
            List<BreakTableItemSource> ingredientSources,
            BreakTableItemSource containerSource
    ) {
        if (containerSource == null) {
            return List.copyOf(ingredientSources);
        }

        return java.util.stream.Stream.concat(
                ingredientSources.stream(),
                java.util.stream.Stream.of(containerSource)
        ).toList();
    }
}
