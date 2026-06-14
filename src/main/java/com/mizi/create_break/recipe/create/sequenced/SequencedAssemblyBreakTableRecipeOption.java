package com.mizi.create_break.recipe.create.sequenced;

import com.mizi.create_break.recipe.BreakTableCraftCheckResult;
import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSource;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSources;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

public class SequencedAssemblyBreakTableRecipeOption extends BreakTableRecipeOption {
    private final List<BreakTableFluidSource> fluidSources;
    private final List<ProcessingOutput> resultPool;

    public SequencedAssemblyBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack displayResult,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            List<BreakTableFluidSource> fluidSources,
            List<ProcessingOutput> resultPool
    ) {
        super(recipe, displayResult, consumedSources, linkedStorage);
        this.fluidSources = List.copyOf(fluidSources);
        this.resultPool = List.copyOf(resultPool);
    }

    public SequencedAssemblyBreakTableRecipeOption(
            RecipeHolder<?> recipeHolder,
            ItemStack displayResult,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            List<BreakTableFluidSource> fluidSources,
            List<ProcessingOutput> resultPool
    ) {
        super(recipeHolder, displayResult, consumedSources, linkedStorage);
        this.fluidSources = List.copyOf(fluidSources);
        this.resultPool = List.copyOf(resultPool);
    }

    @Override
    public List<BreakTableFluidSource> fluidInputSources() {
        return this.fluidSources;
    }

    @Override
    public BreakTableCraftCheckResult canCraft(Player player, CraftingContainer inputs, Container fluidOutputs) {
        BreakTableCraftCheckResult baseCheck = super.canCraft(player, inputs, fluidOutputs);
        if (!baseCheck.canCraft()) {
            return baseCheck;
        }

        return BreakTableFluidSources.canDrainAll(inputs, this.fluidSources)
                ? BreakTableCraftCheckResult.READY
                : BreakTableCraftCheckResult.BLOCKED;
    }

    @Override
    public boolean supportsBulkQuickCraft(CraftingContainer inputs) {
        return false;
    }

    @Override
    public boolean craft(Player player, CraftingContainer inputs, Container fluidOutputs, ItemStack craftedStack) {
        if (!super.craft(player, inputs, fluidOutputs, craftedStack)) {
            return false;
        }

        if (!BreakTableFluidSources.drainAll(inputs, this.fluidSources)) {
            return false;
        }

        ItemStack rolledResult = rollResult(player.level().random);

        if (rolledResult.isEmpty()) {
            craftedStack.setCount(0);
            return true;
        }

        if (!ItemStack.isSameItemSameComponents(rolledResult, this.result())
                || rolledResult.getCount() != this.result().getCount()) {
            craftedStack.setCount(0);
            giveOrDrop(player, rolledResult);
        }

        return true;
    }

    @Override
    public boolean craftQuickStep(Player player, CraftingContainer inputs, ItemStack craftedStack) {
        if (!super.craftQuickStep(player, inputs, craftedStack)) {
            return false;
        }

        ItemStack rolledResult = rollResult(player.level().random);

        if (rolledResult.isEmpty()) {
            craftedStack.setCount(0);
            return true;
        }

        if (!ItemStack.isSameItemSameComponents(rolledResult, this.result())
                || rolledResult.getCount() != this.result().getCount()) {
            craftedStack.setCount(0);
            giveOrDrop(player, rolledResult);
        }

        return true;
    }

    private ItemStack rollResult(RandomSource random) {
        float totalWeight = 0.0F;

        for (ProcessingOutput output : this.resultPool) {
            totalWeight += output.getChance();
        }

        if (totalWeight <= 0.0F) {
            return ItemStack.EMPTY;
        }

        float number = random.nextFloat() * totalWeight;

        for (ProcessingOutput output : this.resultPool) {
            number -= output.getChance();

            if (number < 0.0F) {
                return output.getStack().copy();
            }
        }

        return ItemStack.EMPTY;
    }
}
