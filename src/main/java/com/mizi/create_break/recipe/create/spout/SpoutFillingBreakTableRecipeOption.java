package com.mizi.create_break.recipe.create.spout;

import com.mizi.create_break.recipe.BreakTableCraftCheckResult;
import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSource;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSources;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SpoutFillingBreakTableRecipeOption extends BreakTableRecipeOption {
    private final BreakTableFluidSource fluidSource;

    public SpoutFillingBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<Integer> consumedSlots,
            BreakTableFluidSource fluidSource
    ) {
        super(recipe, result, consumedSlots);
        this.fluidSource = fluidSource;
    }

    public SpoutFillingBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            BreakTableFluidSource fluidSource
    ) {
        super(recipe, result, consumedSources, linkedStorage);
        this.fluidSource = fluidSource;
    }

    public SpoutFillingBreakTableRecipeOption(
            ResourceLocation recipeId,
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            BreakTableFluidSource fluidSource
    ) {
        super(recipeId, recipe, result, consumedSources, linkedStorage);
        this.fluidSource = fluidSource;
    }

    @Override
    public List<BreakTableFluidSource> fluidInputSources() {
        return List.of(this.fluidSource);
    }

    @Override
    public BreakTableCraftCheckResult canCraft(Player player, CraftingContainer inputs, Container fluidOutputs) {
        BreakTableCraftCheckResult baseCheck = super.canCraft(player, inputs, fluidOutputs);
        if (!baseCheck.canCraft()) {
            return baseCheck;
        }

        return BreakTableFluidSources.canDrainAll(inputs, List.of(this.fluidSource))
                ? BreakTableCraftCheckResult.READY
                : BreakTableCraftCheckResult.BLOCKED;
    }

    @Override
    public boolean supportsBulkQuickCraft(CraftingContainer inputs) {
        return false;
    }

    @Override
    public boolean craft(Player player, CraftingContainer inputs, Container fluidOutputs, ItemStack craftedStack) {
        if (!BreakTableFluidSources.canDrainAll(inputs, List.of(this.fluidSource))) {
            return false;
        }

        if (!craftSpoutItem(player, inputs, craftedStack)) {
            return false;
        }

        return BreakTableFluidSources.drain(inputs, this.fluidSource);
    }

    @Override
    public boolean craftQuickStep(Player player, CraftingContainer inputs, ItemStack craftedStack) {
        return craftSpoutItem(player, inputs, craftedStack);
    }

    private boolean craftSpoutItem(Player player, CraftingContainer inputs, ItemStack craftedStack) {
        if (this.canCraftInputs(inputs) != BreakTableCraftCheckResult.READY) {
            return false;
        }

        craftedStack.onCraftedBy(player.level(), player, craftedStack.getCount());

        Map<BreakTableItemSource, Integer> consumeCounts = new HashMap<>();
        for (BreakTableItemSource source : this.consumedSources()) {
            consumeCounts.merge(source, 1, Integer::sum);
        }

        for (Map.Entry<BreakTableItemSource, Integer> entry : consumeCounts.entrySet()) {
            BreakTableItemSource source = entry.getKey();
            Container container = getContainerForSource(source, inputs);

            if (container == null) {
                return false;
            }

            ItemStack input = container.getItem(source.slot());
            if (input.isEmpty() || input.getCount() < entry.getValue()) {
                return false;
            }
        }

        for (Map.Entry<BreakTableItemSource, Integer> entry : consumeCounts.entrySet()) {
            BreakTableItemSource source = entry.getKey();
            Container container = getContainerForSource(source, inputs);

            if (container == null) {
                return false;
            }

            ItemStack input = container.getItem(source.slot());
            input.shrink(entry.getValue());

            if (input.isEmpty()) {
                container.setItem(source.slot(), ItemStack.EMPTY);
            }

            container.setChanged();
        }

        return true;
    }
}
