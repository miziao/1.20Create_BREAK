package com.mizi.create_break.recipe.goety.ritual;

import com.mizi.create_break.recipe.BreakTableCraftCheckResult;
import com.mizi.create_break.recipe.BreakTableItemSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.crafting.Recipe;

import java.util.List;

public class GoetyMagicRitualBreakTableRecipeOption extends GoetyRitualBreakTableRecipeOption {
    private final int xpLevelCost;
    private final Enchantment enchantment;

    public GoetyMagicRitualBreakTableRecipeOption(
            Recipe<?> recipe,
            ItemStack result,
            List<BreakTableItemSource> consumedSources,
            Container linkedStorage,
            int xpLevelCost,
            Enchantment enchantment
    ) {
        super(recipe, enchantResult(result, enchantment), consumedSources, linkedStorage, GoetyRitualLinkUnlocks.MAGIC);
        this.xpLevelCost = Math.max(0, xpLevelCost);
        this.enchantment = enchantment;
    }

    public int xpLevelCost() {
        return this.xpLevelCost;
    }

    public static boolean usesMagicCraftingLogic(String craftType) {
        return GoetyRitualLinkUnlocks.MAGIC.equals(GoetyRitualLinks.normalizeCraftType(craftType));
    }

    @Override
    public BreakTableCraftCheckResult canCraft(Player player, CraftingContainer inputs, Container fluidOutputs) {
        BreakTableCraftCheckResult baseCheck = super.canCraft(player, inputs, fluidOutputs);
        if (!baseCheck.canCraft()) {
            return baseCheck;
        }

        return canSpendLevels(player, 1) ? BreakTableCraftCheckResult.READY : BreakTableCraftCheckResult.BLOCKED;
    }

    @Override
    public boolean supportsBulkQuickCraft(CraftingContainer inputs) {
        return this.xpLevelCost <= 0 && super.supportsBulkQuickCraft(inputs);
    }

    @Override
    public boolean craft(Player player, CraftingContainer inputs, Container fluidOutputs, ItemStack craftedStack) {
        if (this.canCraft(player, inputs, fluidOutputs) != BreakTableCraftCheckResult.READY) {
            return false;
        }

        if (!super.craft(player, inputs, fluidOutputs, craftedStack)) {
            return false;
        }

        applyEnchantment(craftedStack);
        spendLevels(player, 1);
        return true;
    }

    @Override
    public boolean craftQuickStep(Player player, CraftingContainer inputs, ItemStack craftedStack) {
        if (super.canCraftInputsOnly(inputs) != BreakTableCraftCheckResult.READY || !canSpendLevels(player, 1)) {
            return false;
        }

        if (!super.craftQuickStep(player, inputs, craftedStack)) {
            return false;
        }

        applyEnchantment(craftedStack);
        spendLevels(player, 1);
        return true;
    }

    @Override
    public boolean craftBulk(Player player, CraftingContainer inputs, ItemStack craftedStack, int craftedCount) {
        if (!canSpendLevels(player, craftedCount)) {
            return false;
        }

        if (!super.craftBulk(player, inputs, craftedStack, craftedCount)) {
            return false;
        }

        applyEnchantment(craftedStack);
        spendLevels(player, craftedCount);
        return true;
    }

    private void applyEnchantment(ItemStack stack) {
        if (stack.isEmpty() || this.enchantment == null || stack.isEnchanted()) {
            return;
        }

        if (stack.getItem() instanceof EnchantedBookItem) {
            EnchantedBookItem.addEnchantment(stack, new EnchantmentInstance(this.enchantment, 1));
            return;
        }

        stack.enchant(this.enchantment, 1);
    }

    private static ItemStack enchantResult(ItemStack result, Enchantment enchantment) {
        ItemStack stack = result.copy();

        if (stack.isEmpty() || enchantment == null || stack.isEnchanted()) {
            return stack;
        }

        if (stack.getItem() instanceof EnchantedBookItem) {
            EnchantedBookItem.addEnchantment(stack, new EnchantmentInstance(enchantment, 1));
            return stack;
        }

        stack.enchant(enchantment, 1);
        return stack;
    }

    private boolean canSpendLevels(Player player, int craftedCount) {
        int levels = levelsFor(craftedCount);
        return levels <= 0 || player.getAbilities().instabuild || player.experienceLevel >= levels;
    }

    private void spendLevels(Player player, int craftedCount) {
        int levels = levelsFor(craftedCount);
        if (levels > 0 && !player.getAbilities().instabuild) {
            player.giveExperienceLevels(-levels);
        }
    }

    private int levelsFor(int craftedCount) {
        if (this.xpLevelCost <= 0 || craftedCount <= 0) {
            return 0;
        }

        long levels = (long) this.xpLevelCost * craftedCount;
        return levels > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) levels;
    }
}
