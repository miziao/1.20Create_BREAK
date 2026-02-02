package com.mizi.create_break.menu;

import com.mizi.create_break.block.entity.BreakTableBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class BreakTableMenu extends AbstractContainerMenu {
    private final BreakTableBlockEntity blockEntity;
    private final Player player;
    private final int extraSlots;
    private final Level level;
    private final ResultContainer resultContainer = new ResultContainer();
    private final CraftingContainer craftSlots;

    public BreakTableMenu(int containerId, Inventory playerInv, FriendlyByteBuf extraData) {
        this(containerId, playerInv, playerInv.player.level().getBlockEntity(extraData.readBlockPos()));
    }

    public BreakTableMenu(int containerId, Inventory playerInv, BlockEntity be) {
        super(MenuRegistry.BREAK_TABLE_MENU.get(), containerId);
        this.blockEntity = (BreakTableBlockEntity) be;
        this.player = playerInv.player;
        this.level = player.level();

        if (this.blockEntity != null && !this.level.isClientSide) {
            this.blockEntity.updateNetwork();
            this.blockEntity.syncToAllWatchingPlayers();
        }

        this.extraSlots = blockEntity != null ? blockEntity.getExtraCraftingSlots() : 0;
        int totalCrafting = 9 + extraSlots;

        this.craftSlots = new TransientCraftingContainer(this, 9, (totalCrafting + 8) / 9);

        this.addSlot(new ResultSlot(player, this.craftSlots, this.resultContainer, 0, 150, 35));

        for (int i = 0; i < totalCrafting; i++) {
            int row = i / 9;
            int col = i % 9;
            this.addSlot(new Slot(this.craftSlots, i, 8 + col * 18, 18 + row * 18));
        }

        addPlayerInventory(playerInv);
    }

    private void addPlayerInventory(Inventory playerInv) {
        int startY = 140;
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, startY + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, startY + 58));
        }
    }

    @Override
    public void slotsChanged(@NotNull Container container) {
        if (!this.level.isClientSide) {
            Optional<CraftingRecipe> optional = this.level.getRecipeManager()
                    .getRecipeFor(RecipeType.CRAFTING, this.craftSlots, this.level);
            if (optional.isPresent()) {
                this.resultContainer.setItem(0, optional.get().assemble(this.craftSlots, this.level.registryAccess()));
            } else {
                this.resultContainer.setItem(0, ItemStack.EMPTY);
            }
        }
    }

    @Override
    public @NotNull ItemStack quickMoveStack(Player playerIn, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        int craftingEnd = 1 + 9 + extraSlots;

        if (slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();

            if (index == 0) {
                if (!this.moveItemStackTo(itemstack1, craftingEnd, craftingEnd + 36, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(itemstack1, itemstack);
            } else if (index < craftingEnd) {
                if (!this.moveItemStackTo(itemstack1, craftingEnd, craftingEnd + 36, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.moveItemStackTo(itemstack1, 1, craftingEnd, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (itemstack1.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (itemstack1.getCount() == itemstack.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(playerIn, itemstack1);
        }

        return itemstack;
    }

    public int getTotalCraftingSlots() {
        return 9 + extraSlots;
    }

    @Override
    public boolean stillValid(Player playerIn) {
        return true;
    }

    public void handleStoredItemClick(int index) {
        if (this.blockEntity == null) return;

        this.blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            int count = 0;
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack stack = handler.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    if (count == index) {
                        ItemStack extracted = handler.extractItem(i, 64, false);

                        if (!this.player.getInventory().add(extracted)) {
                            this.player.drop(extracted, false);
                        }

                        this.blockEntity.updateNetwork();
                        return;
                    }
                    count++;
                }
            }
        });
    }
}