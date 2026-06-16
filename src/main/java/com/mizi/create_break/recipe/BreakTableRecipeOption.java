package com.mizi.create_break.recipe;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fluids.FluidStack;
import com.mizi.create_break.recipe.fluid.BreakTableFluidSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BreakTableRecipeOption {
    private final Recipe<?> recipe;
    private final ItemStack result;
    private final List<Integer> consumedSlots;
    private final List<BreakTableItemSource> consumedSources;
    private final Container linkedStorage;

    public BreakTableRecipeOption(Recipe<?> recipe, ItemStack result, List<Integer> consumedSlots) {
        this.recipe = recipe;
        this.result = result.copy();
        this.consumedSlots = List.copyOf(consumedSlots);
        this.consumedSources = consumedSlots.stream()
                .map(BreakTableItemSource::craft)
                .toList();
        this.linkedStorage = null;
    }

    public BreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage
    ) {
        this.recipe = recipe;
        this.result = result.copy();
        this.consumedSources = List.copyOf(consumedSources);
        this.linkedStorage = linkedStorage;
        this.consumedSlots = consumedSources.stream()
                .filter(BreakTableItemSource::isCraftSlot)
                .map(BreakTableItemSource::slot)
                .toList();
    }

    public Recipe<?> recipe() {
        return this.recipe;
    }

    public ItemStack result() {
        return this.result.copy();
    }

    public List<Integer> consumedSlots() {
        return this.consumedSlots;
    }

    public List<BreakTableItemSource> consumedSources() {
        return this.consumedSources;
    }

    public Container linkedStorage() {
        return this.linkedStorage;
    }

    public ResourceLocation categoryId() {
        return BreakTableRecipeCategories.categoryId(this);
    }

    public Component categoryName() {
        return BreakTableRecipeCategories.name(categoryId());
    }

    public List<FluidStack> fluidOutputs() {
        return List.of();
    }

    public List<BreakTableFluidSource> fluidInputSources() {
        return List.of();
    }

    public boolean hasFluidOutput() {
        return this.fluidOutputs().stream().anyMatch(fluid -> !fluid.isEmpty());
    }

    public boolean isFluidOnlyResult() {
        return this.result().isEmpty() && this.hasFluidOutput();
    }

    public BreakTableCraftCheckResult canCraft(Player player, CraftingContainer inputs, Container fluidOutputs) {
        return canCraftInputs(inputs);
    }

    public BreakTableCraftCheckResult canCraftInputsOnly(CraftingContainer inputs) {
        return canCraftInputs(inputs);
    }

    protected BreakTableCraftCheckResult canCraftInputs(CraftingContainer inputs) {
        Map<BreakTableItemSource, Integer> requiredCounts = new HashMap<>();

        for (BreakTableItemSource source : this.consumedSources) {
            requiredCounts.merge(source, 1, Integer::sum);
        }

        for (Map.Entry<BreakTableItemSource, Integer> entry : requiredCounts.entrySet()) {
            Container container = getContainerForSource(entry.getKey(), inputs);

            if (container == null) {
                return BreakTableCraftCheckResult.BLOCKED;
            }

            ItemStack stack = container.getItem(entry.getKey().slot());
            if (stack.isEmpty() || stack.getCount() < entry.getValue()) {
                return BreakTableCraftCheckResult.BLOCKED;
            }
        }

        return BreakTableCraftCheckResult.READY;
    }

    public boolean craft(Player player, CraftingContainer inputs, Container fluidOutputs, ItemStack craftedStack) {
        if (this.canCraftInputs(inputs) != BreakTableCraftCheckResult.READY) {
            return false;
        }

        boolean crafted = craftItems(player, inputs, craftedStack);

        if (crafted) {
            onCrafted(player, 1);
        }

        return crafted;
    }

    public boolean craftQuickStep(Player player, CraftingContainer inputs, ItemStack craftedStack) {
        if (this.canCraftInputs(inputs) != BreakTableCraftCheckResult.READY) {
            return false;
        }

        return craftItems(player, inputs, craftedStack);
    }

    public boolean supportsBulkQuickCraft(CraftingContainer inputs) {
        ItemStack result = this.result();

        if (result.isEmpty()
                || result.getMaxStackSize() <= 1
                || this.hasFluidOutput()
                || !this.fluidInputSources().isEmpty()) {
            return false;
        }

        if (hasSourceRemainders(inputs)) {
            return false;
        }

        List<ItemStack> remainingItems = getRemainingItems(inputs);
        for (BreakTableItemSource source : this.consumedSources) {
            if (source.isCraftSlot()
                    && source.slot() >= 0
                    && source.slot() < remainingItems.size()
                    && !remainingItems.get(source.slot()).isEmpty()) {
                return false;
            }
        }

        return true;
    }

    public boolean shouldRefreshRecipeOptionsAfterBulkCraft() {
        return true;
    }

    private boolean hasSourceRemainders(CraftingContainer inputs) {
        for (BreakTableItemSource source : this.consumedSources) {
            Container container = getContainerForSource(source, inputs);

            if (container == null) {
                return true;
            }

            ItemStack stack = container.getItem(source.slot());
            if (!stack.isEmpty() && stack.hasCraftingRemainingItem()) {
                return true;
            }
        }

        return false;
    }

    public int getMaxBulkCrafts(CraftingContainer inputs, int limit) {
        if (limit <= 0) {
            return 0;
        }

        Map<BreakTableItemSource, Integer> consumeCounts = getConsumeCounts();
        int maxCrafts = limit;

        for (Map.Entry<BreakTableItemSource, Integer> entry : consumeCounts.entrySet()) {
            Container container = getContainerForSource(entry.getKey(), inputs);

            if (container == null) {
                return 0;
            }

            ItemStack stack = container.getItem(entry.getKey().slot());
            if (stack.isEmpty()) {
                return 0;
            }

            maxCrafts = Math.min(maxCrafts, stack.getCount() / entry.getValue());
        }

        return maxCrafts;
    }

    public boolean craftBulk(Player player, CraftingContainer inputs, ItemStack craftedStack, int craftedCount) {
        if (craftedCount <= 0 || !supportsBulkQuickCraft(inputs)) {
            return false;
        }

        if (getMaxBulkCrafts(inputs, craftedCount) < craftedCount) {
            return false;
        }

        craftedStack.onCraftedBy(player.level(), player, craftedStack.getCount());
        player.awardRecipes(List.of(this.recipe));

        Map<BreakTableItemSource, Integer> consumeCounts = getConsumeCounts();
        for (Map.Entry<BreakTableItemSource, Integer> entry : consumeCounts.entrySet()) {
            BreakTableItemSource source = entry.getKey();
            Container container = getContainerForSource(source, inputs);

            if (container == null) {
                return false;
            }

            ItemStack input = container.getItem(source.slot());
            int amount = entry.getValue() * craftedCount;

            if (input.isEmpty() || input.getCount() < amount) {
                return false;
            }

            input.shrink(amount);

            if (input.isEmpty()) {
                container.setItem(source.slot(), ItemStack.EMPTY);
            }

            container.setChanged();
        }

        return true;
    }

    protected boolean craftItems(Player player, CraftingContainer inputs, ItemStack craftedStack) {
        craftedStack.onCraftedBy(player.level(), player, craftedStack.getCount());
        player.awardRecipes(List.of(this.recipe));

        List<ItemStack> remainingItems = getRemainingItems(inputs);

        Map<BreakTableItemSource, Integer> consumeCounts = getConsumeCounts();

        for (Map.Entry<BreakTableItemSource, Integer> entry : consumeCounts.entrySet()) {
            BreakTableItemSource source = entry.getKey();
            int count = entry.getValue();

            Container container = getContainerForSource(source, inputs);
            if (container == null) {
                return false;
            }

            int slot = source.slot();
            ItemStack input = container.getItem(slot);

            if (input.isEmpty()) {
                continue;
            }

            ItemStack remainder = ItemStack.EMPTY;

            if (source.isCraftSlot() && slot >= 0 && slot < remainingItems.size()) {
                remainder = remainingItems.get(slot).copy();
            }

            input.shrink(count);

            if (input.isEmpty()) {
                container.setItem(slot, remainder);
            } else if (!remainder.isEmpty()) {
                giveOrDrop(player, remainder);
            }

            container.setChanged();
        }

        return true;
    }

    protected Container getContainerForSource(BreakTableItemSource source, CraftingContainer inputs) {
        if (source.isCraftSlot()) {
            return inputs;
        }

        if (source.isStorageSlot()) {
            return this.linkedStorage;
        }

        return null;
    }

    public void onCrafted(Player player, int craftedCount) {
    }

    protected Map<BreakTableItemSource, Integer> getConsumeCounts() {
        Map<BreakTableItemSource, Integer> consumeCounts = new HashMap<>();

        for (BreakTableItemSource source : this.consumedSources) {
            consumeCounts.merge(source, 1, Integer::sum);
        }

        return consumeCounts;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    protected List<ItemStack> getRemainingItems(CraftingContainer inputs) {
        return ((Recipe) this.recipe).getRemainingItems(inputs);
    }

    public ItemStack polymorphOutput() {
        ItemStack result = this.result();

        if (!result.isEmpty()) {
            return result;
        }

        List<FluidStack> fluids = this.fluidOutputs();
        if (fluids.isEmpty() || fluids.get(0).isEmpty()) {
            return ItemStack.EMPTY;
        }

        FluidStack fluid = fluids.get(0);
        ItemStack display = new ItemStack(fluid.getFluid().getBucket());

        if (display.isEmpty()) {
            display = new ItemStack(Items.BUCKET);
        }

        display.setHoverName(fluid.getDisplayName());
        return display;
    }

    protected void giveOrDrop(Player player, ItemStack stack) {
        ItemStack remaining = stack.copy();
        if (!player.getInventory().add(remaining) && !remaining.isEmpty()) {
            player.drop(remaining, false);
        }
    }
}
