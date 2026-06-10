package com.mizi.create_break.recipe.farmersdelight.cutting;

import com.mizi.create_break.recipe.BreakTableCraftCheckResult;
import com.mizi.create_break.recipe.BreakTableItemSource;
import com.mizi.create_break.recipe.BreakTableRecipeOption;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;
import vectorwing.farmersdelight.common.crafting.ingredient.ChanceResult;

import java.util.List;

public class CuttingBoardBreakTableRecipeOption extends BreakTableRecipeOption {
    private final Container linkedStorage;
    private final BreakTableItemSource toolSource;
    private final Ingredient toolIngredient;
    private final List<ChanceResult> bonusOutputs;

    public CuttingBoardBreakTableRecipeOption(
            CuttingBoardRecipe recipe,
            ItemStack result,
            BreakTableItemSource inputSource,
            BreakTableItemSource toolSource,
            Container linkedStorage,
            Ingredient toolIngredient,
            List<ChanceResult> bonusOutputs
    ) {
        super(recipe, result, List.of(inputSource), linkedStorage);
        this.linkedStorage = linkedStorage;
        this.toolSource = toolSource;
        this.toolIngredient = toolIngredient;
        this.bonusOutputs = List.copyOf(bonusOutputs);
    }

    @Override
    public BreakTableCraftCheckResult canCraft(Player player, CraftingContainer inputs, Container fluidOutputs) {
        return canCraftInputsOnly(inputs);
    }

    @Override
    public BreakTableCraftCheckResult canCraftInputsOnly(CraftingContainer inputs) {
        BreakTableCraftCheckResult baseCheck = super.canCraftInputsOnly(inputs);
        if (!baseCheck.canCraft()) {
            return baseCheck;
        }

        return canUseTool(inputs) ? BreakTableCraftCheckResult.READY : BreakTableCraftCheckResult.BLOCKED;
    }

    @Override
    public boolean supportsBulkQuickCraft(CraftingContainer inputs) {
        return super.supportsBulkQuickCraft(inputs);
    }

    @Override
    public boolean shouldRefreshRecipeOptionsAfterBulkCraft() {
        return false;
    }

    @Override
    public int getMaxBulkCrafts(CraftingContainer inputs, int limit) {
        int maxCrafts = super.getMaxBulkCrafts(inputs, Math.min(limit, getMaxSingleStackCrafts()));

        if (maxCrafts <= 0) {
            return 0;
        }

        return Math.min(maxCrafts, getMaxToolUses(inputs));
    }

    @Override
    public boolean craftBulk(Player player, CraftingContainer inputs, ItemStack craftedStack, int craftedCount) {
        if (craftedCount <= 0 || !supportsBulkQuickCraft(inputs)) {
            return false;
        }

        if (getMaxBulkCrafts(inputs, craftedCount) < craftedCount) {
            return false;
        }

        int fortuneLevel = getFortuneLevel(inputs);

        if (!super.craftBulk(player, inputs, craftedStack, craftedCount)) {
            return false;
        }

        CuttingBoardBonusOutputs.rollAndGive(player, this.bonusOutputs, fortuneLevel, craftedCount);
        damageTool(player, inputs, craftedCount);
        return true;
    }

    @Override
    public boolean craft(Player player, CraftingContainer inputs, Container fluidOutputs, ItemStack craftedStack) {
        if (canCraftInputsOnly(inputs) != BreakTableCraftCheckResult.READY) {
            return false;
        }

        if (!super.craft(player, inputs, fluidOutputs, craftedStack)) {
            return false;
        }

        CuttingBoardBonusOutputs.rollAndGive(player, this.bonusOutputs, getFortuneLevel(inputs), 1);
        damageTool(player, inputs, 1);
        return true;
    }

    @Override
    public boolean craftQuickStep(Player player, CraftingContainer inputs, ItemStack craftedStack) {
        if (canCraftInputsOnly(inputs) != BreakTableCraftCheckResult.READY) {
            return false;
        }

        if (!super.craftQuickStep(player, inputs, craftedStack)) {
            return false;
        }

        CuttingBoardBonusOutputs.rollAndGive(player, this.bonusOutputs, getFortuneLevel(inputs), 1);
        damageTool(player, inputs, 1);
        return true;
    }

    private boolean canUseTool(CraftingContainer inputs) {
        if (this.toolSource == null || this.toolIngredient.isEmpty()) {
            return true;
        }

        ItemStack tool = getToolStack(inputs);
        return !tool.isEmpty() && this.toolIngredient.test(tool);
    }

    private int getFortuneLevel(CraftingContainer inputs) {
        ItemStack tool = getToolStack(inputs);
        if (tool.isEmpty()) {
            return 0;
        }

        return EnchantmentHelper.getTagEnchantmentLevel(Enchantments.BLOCK_FORTUNE, tool);
    }

    private int getMaxToolUses(CraftingContainer inputs) {
        if (this.toolSource == null) {
            return Integer.MAX_VALUE;
        }

        ItemStack tool = getToolStack(inputs);

        if (tool.isEmpty() || !this.toolIngredient.test(tool)) {
            return 0;
        }

        if (!tool.isDamageableItem()) {
            return Integer.MAX_VALUE;
        }

        return Math.max(0, tool.getMaxDamage() - tool.getDamageValue());
    }

    private int getMaxSingleStackCrafts() {
        ItemStack result = result();
        if (result.isEmpty() || result.getCount() <= 0) {
            return 0;
        }

        return Math.max(1, result.getMaxStackSize() / result.getCount());
    }

    private void damageTool(Player player, CraftingContainer inputs, int amount) {
        if (this.toolSource == null || amount <= 0) {
            return;
        }

        Container container = getToolContainer(inputs);
        if (container == null) {
            return;
        }

        ItemStack tool = container.getItem(this.toolSource.slot());
        if (tool.isEmpty() || !tool.isDamageableItem()) {
            return;
        }

        int unbreakingLevel = EnchantmentHelper.getTagEnchantmentLevel(Enchantments.UNBREAKING, tool);
        if (unbreakingLevel <= 0) {
            damageToolWithoutRandomRolls(container, tool, amount);
            return;
        }

        ServerPlayer serverPlayer = player instanceof ServerPlayer value ? value : null;
        if (tool.hurt(amount, player.level().random, serverPlayer)) {
            tool.shrink(1);
        }

        if (tool.isEmpty()) {
            container.setItem(this.toolSource.slot(), ItemStack.EMPTY);
        } else {
            container.setItem(this.toolSource.slot(), tool);
        }

        container.setChanged();
    }

    private void damageToolWithoutRandomRolls(Container container, ItemStack tool, int amount) {
        int damage = tool.getDamageValue() + amount;

        if (damage >= tool.getMaxDamage()) {
            tool.shrink(1);
        } else {
            tool.setDamageValue(damage);
        }

        if (tool.isEmpty()) {
            container.setItem(this.toolSource.slot(), ItemStack.EMPTY);
        } else {
            container.setItem(this.toolSource.slot(), tool);
        }

        container.setChanged();
    }

    private ItemStack getToolStack(CraftingContainer inputs) {
        Container container = getToolContainer(inputs);
        if (container == null || this.toolSource == null) {
            return ItemStack.EMPTY;
        }

        return container.getItem(this.toolSource.slot());
    }

    private Container getToolContainer(CraftingContainer inputs) {
        if (this.toolSource == null) {
            return null;
        }

        if (this.toolSource.isCraftSlot()) {
            return inputs;
        }

        if (this.toolSource.isStorageSlot()) {
            return this.linkedStorage;
        }

        return null;
    }
}
