package com.mizi.create_break.recipe.create.deployer;

import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.create.ProcessingBonusOutputs;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

public class DeployerBreakTableRecipeOption extends BreakTableRecipeOption {
    private final Container linkedStorage;
    private final BreakTableItemSource toolSource;
    private final List<ProcessingOutput> bonusOutputs;

    public DeployerBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            BreakTableItemSource toolSource,
            List<ProcessingOutput> bonusOutputs
    ) {
        super(recipe, result, consumedSources, linkedStorage);
        this.linkedStorage = linkedStorage;
        this.toolSource = toolSource;
        this.bonusOutputs = List.copyOf(bonusOutputs);
    }

    public DeployerBreakTableRecipeOption(
            RecipeHolder<?> recipeHolder,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            BreakTableItemSource toolSource,
            List<ProcessingOutput> bonusOutputs
    ) {
        super(recipeHolder, result, consumedSources, linkedStorage);
        this.linkedStorage = linkedStorage;
        this.toolSource = toolSource;
        this.bonusOutputs = List.copyOf(bonusOutputs);
    }

    @Override
    public boolean craft(Player player, CraftingContainer inputs, Container fluidOutputs, ItemStack craftedStack) {
        if (!super.craft(player, inputs, fluidOutputs, craftedStack)) {
            return false;
        }

        damageTool(inputs);
        return true;
    }

    @Override
    public boolean craftQuickStep(Player player, CraftingContainer inputs, ItemStack craftedStack) {
        if (!super.craftQuickStep(player, inputs, craftedStack)) {
            return false;
        }

        damageTool(inputs);
        return true;
    }

    @Override
    public boolean supportsBulkQuickCraft(CraftingContainer inputs) {
        return false;
    }

    @Override
    public void onCrafted(Player player, int craftedCount) {
        ProcessingBonusOutputs.rollAndGive(player, this.bonusOutputs, craftedCount);
    }

    private void damageTool(CraftingContainer inputs) {
        if (this.toolSource == null) {
            return;
        }

        Container container = getContainer(this.toolSource, inputs);
        if (container == null) {
            return;
        }

        ItemStack tool = container.getItem(this.toolSource.slot());
        if (tool.isEmpty()) {
            return;
        }

        if (!tool.isDamageableItem()) {
            return;
        }

        tool.setDamageValue(tool.getDamageValue() + 1);

        if (tool.getDamageValue() >= tool.getMaxDamage()) {
            tool.shrink(1);
        }

        if (tool.isEmpty()) {
            container.setItem(this.toolSource.slot(), ItemStack.EMPTY);
        } else {
            container.setItem(this.toolSource.slot(), tool);
        }

        container.setChanged();
    }

    private Container getContainer(BreakTableItemSource source, CraftingContainer inputs) {
        if (source.isCraftSlot()) {
            return inputs;
        }

        if (source.isStorageSlot()) {
            return this.linkedStorage;
        }

        return null;
    }
}
