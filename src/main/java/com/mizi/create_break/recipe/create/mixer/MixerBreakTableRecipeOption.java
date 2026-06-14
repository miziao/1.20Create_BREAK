package com.mizi.create_break.recipe.create.mixer;

import com.mizi.create_break.recipe.BreakTableCraftCheckResult;
import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import com.mizi.create_break.recipe.create.ProcessingBonusOutputs;
import com.mizi.create_break.recipe.fluid.BreakTableFluidOutputs;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSource;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSources;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

public class MixerBreakTableRecipeOption extends BreakTableRecipeOption {
    private final List<ProcessingOutput> bonusOutputs;
    private final List<FluidStack> fluidOutputs;
    private final List<BreakTableFluidSource> fluidSources;
    private final boolean automaticBrewing;

    public MixerBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            List<ProcessingOutput> bonusOutputs,
            List<FluidStack> fluidOutputs,
            List<BreakTableFluidSource> fluidSources
    ) {
        this(recipe, result, consumedSources, linkedStorage, bonusOutputs, fluidOutputs, fluidSources, false);
    }

    public MixerBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            List<ProcessingOutput> bonusOutputs,
            List<FluidStack> fluidOutputs,
            List<BreakTableFluidSource> fluidSources,
            boolean automaticBrewing
    ) {
        super(recipe, result, consumedSources, linkedStorage);
        this.bonusOutputs = List.copyOf(bonusOutputs);
        this.fluidOutputs = fluidOutputs.stream()
                .map(FluidStack::copy)
                .toList();
        this.fluidSources = List.copyOf(fluidSources);
        this.automaticBrewing = automaticBrewing;
    }

    public MixerBreakTableRecipeOption(
            RecipeHolder<?> recipeHolder,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            List<ProcessingOutput> bonusOutputs,
            List<FluidStack> fluidOutputs,
            List<BreakTableFluidSource> fluidSources
    ) {
        this(recipeHolder, result, consumedSources, linkedStorage, bonusOutputs, fluidOutputs, fluidSources, false);
    }

    public MixerBreakTableRecipeOption(
            RecipeHolder<?> recipeHolder,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            List<ProcessingOutput> bonusOutputs,
            List<FluidStack> fluidOutputs,
            List<BreakTableFluidSource> fluidSources,
            boolean automaticBrewing
    ) {
        super(recipeHolder, result, consumedSources, linkedStorage);
        this.bonusOutputs = List.copyOf(bonusOutputs);
        this.fluidOutputs = fluidOutputs.stream()
                .map(FluidStack::copy)
                .toList();
        this.fluidSources = List.copyOf(fluidSources);
        this.automaticBrewing = automaticBrewing;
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
        this.automaticBrewing = false;
    }

    public MixerBreakTableRecipeOption(
            RecipeHolder<?> recipeHolder,
            ItemStack result,
            List<Integer> consumedSlots,
            List<ProcessingOutput> bonusOutputs,
            List<FluidStack> fluidOutputs,
            List<BreakTableFluidSource> fluidSources
    ) {
        super(recipeHolder, result, consumedSlots);
        this.bonusOutputs = List.copyOf(bonusOutputs);
        this.fluidOutputs = fluidOutputs.stream()
                .map(FluidStack::copy)
                .toList();
        this.fluidSources = List.copyOf(fluidSources);
        this.automaticBrewing = false;
    }

    public boolean isAutomaticBrewing() {
        return this.automaticBrewing;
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
        BreakTableCraftCheckResult baseCheck = super.canCraft(player, inputs, fluidOutputs);
        if (!baseCheck.canCraft()) {
            return baseCheck;
        }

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

        ProcessingBonusOutputs.rollAndGive(player, this.bonusOutputs, 1);

        return true;
    }

    @Override
    public boolean craftQuickStep(Player player, CraftingContainer inputs, ItemStack craftedStack) {
        if (!super.craftQuickStep(player, inputs, craftedStack)) {
            return false;
        }

        ProcessingBonusOutputs.rollAndGive(player, this.bonusOutputs, 1);

        return true;
    }
}
