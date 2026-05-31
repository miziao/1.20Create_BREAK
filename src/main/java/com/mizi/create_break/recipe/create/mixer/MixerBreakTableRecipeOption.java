package com.mizi.create_break.recipe.create.mixer;

import com.mizi.create_break.recipe.BreakTableCraftCheckResult;
import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.fluid.BreakTableFluidOutputs;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSource;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSources;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;

public class MixerBreakTableRecipeOption extends BreakTableRecipeOption {
    private final List<ProcessingOutput> bonusOutputs;
    private final List<FluidStack> fluidOutputs;
    private final List<BreakTableFluidSource> fluidSources;

    public MixerBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            List<ProcessingOutput> bonusOutputs,
            List<FluidStack> fluidOutputs,
            List<BreakTableFluidSource> fluidSources
    ) {
        super(recipe, result, consumedSources, linkedStorage);
        this.bonusOutputs = List.copyOf(bonusOutputs);
        this.fluidOutputs = fluidOutputs.stream()
                .map(FluidStack::copy)
                .toList();
        this.fluidSources = List.copyOf(fluidSources);
    }

    public MixerBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<Integer> consumedSlots,
            List<ProcessingOutput> bonusOutputs,
            List<FluidStack> fluidOutputs,
            List<BreakTableFluidSource> fluidSources
    ) {
        super(recipe, result, consumedSlots);
        this.bonusOutputs = List.copyOf(bonusOutputs);
        this.fluidOutputs = fluidOutputs.stream()
                .map(FluidStack::copy)
                .toList();
        this.fluidSources = List.copyOf(fluidSources);
    }

    @Override
    public List<FluidStack> fluidOutputs() {
        return this.fluidOutputs.stream()
                .map(FluidStack::copy)
                .toList();
    }

    @Override
    public List<BreakTableFluidSource> fluidInputSources() {
        return this.fluidSources;
    }

    @Override
    public boolean supportsBulkQuickCraft(CraftingContainer inputs) {
        return false;
    }

    @Override
    public BreakTableCraftCheckResult canCraft(Player player, CraftingContainer inputs, Container fluidOutputs) {
        if (!BreakTableFluidSources.canDrainAll(inputs, this.fluidSources)) {
            return BreakTableCraftCheckResult.BLOCKED;
        }

        if (!BreakTableFluidOutputs.canStore(fluidOutputs, this.fluidOutputs)) {
            return BreakTableCraftCheckResult.BLOCKED_BY_FLUID_OUTPUT;
        }

        return BreakTableCraftCheckResult.READY;
    }

    @Override
    public boolean craft(Player player, CraftingContainer inputs, Container fluidOutputs, ItemStack craftedStack) {
        if (!super.craft(player, inputs, fluidOutputs, craftedStack)) {
            return false;
        }

        if (!BreakTableFluidSources.drainAll(inputs, this.fluidSources)) {
            return false;
        }

        if (!BreakTableFluidOutputs.fill(fluidOutputs, this.fluidOutputs)) {
            return false;
        }

        for (ProcessingOutput output : this.bonusOutputs) {
            ItemStack rolled = output.rollOutput();

            if (rolled.isEmpty()) {
                continue;
            }

            if (!rolled.isItemEnabled(player.level().enabledFeatures())) {
                continue;
            }

            giveOrDrop(player, rolled);
        }

        return true;
    }

    @Override
    public boolean craftQuickStep(Player player, CraftingContainer inputs, ItemStack craftedStack) {
        if (!super.craftQuickStep(player, inputs, craftedStack)) {
            return false;
        }

        for (ProcessingOutput output : this.bonusOutputs) {
            ItemStack rolled = output.rollOutput();

            if (rolled.isEmpty()) {
                continue;
            }

            if (!rolled.isItemEnabled(player.level().enabledFeatures())) {
                continue;
            }

            giveOrDrop(player, rolled);
        }

        return true;
    }
}
