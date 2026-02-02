package com.mizi.create_break.menu;

import com.mizi.create_break.block.entity.BreakTableBlockEntity;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.millstone.MillingRecipe;
import lombok.Getter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.RecipeWrapper; // 必须导入这个
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

public class BreakTableMenu extends AbstractContainerMenu {
    @Getter
    public final BreakTableBlockEntity blockEntity;
    private final Player player;
    private final Level level;
    private final int extraSlots;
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

        layoutPlayerInventory(playerInv);
        layoutTableSlots();
    }

    public int getTotalCraftingSlots() {
        return 9 + this.extraSlots;
    }

    private void layoutTableSlots() {
        this.addSlot(new ResultSlot(player, this.craftSlots, this.resultContainer, 0, 150, 35) {
            @Override
            public void onTake(Player pPlayer, ItemStack pStack) {
                if (blockEntity.isHasMillstone()) {
                    handleMillingCraft(pPlayer);
                }
                super.onTake(pPlayer, pStack);
            }
        });

        int totalCrafting = getTotalCraftingSlots();
        for (int i = 0; i < totalCrafting; i++) {
            int row = i / 9;
            int col = i % 9;
            this.addSlot(new Slot(this.craftSlots, i, 8 + col * 18, 18 + row * 18));
        }
    }

    @Override
    public void slotsChanged(Container pContainer) {
        if (this.level.isClientSide) return;

        if (blockEntity.isHasMillstone()) {
            RecipeWrapper wrapper = new RecipeWrapper((IItemHandlerModifiable) this.craftSlots);
            Optional<MillingRecipe> recipe = AllRecipeTypes.MILLING.find(wrapper, level);

            if (recipe.isPresent()) {
                this.resultContainer.setItem(0, recipe.get().getResultItem(level.registryAccess()).copy());
                return;
            }
        }
        super.slotsChanged(pContainer);
    }

    private void handleMillingCraft(Player player) {
        RecipeWrapper wrapper = new RecipeWrapper((IItemHandlerModifiable) this.craftSlots);
        Optional<MillingRecipe> recipeOptional = AllRecipeTypes.MILLING.find(wrapper, level);

        recipeOptional.ifPresent(recipe -> {
            List<ItemStack> results = recipe.rollResults();

            if (!results.isEmpty()) {
                for (int i = 1; i < results.size(); i++) {
                    ItemStack extra = results.get(i);
                    if (!extra.isEmpty()) {
                        if (!player.getInventory().add(extra.copy())) {
                            player.drop(extra.copy(), false);
                        }
                    }
                }

                for (int i = 0; i < craftSlots.getContainerSize(); i++) {
                    ItemStack s = craftSlots.getItem(i);
                    if (!s.isEmpty()) {
                        s.shrink(1);
                        break;
                    }
                }
            }
        });
    }

    private void layoutPlayerInventory(Inventory playerInv) {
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

    public void handleStoredItemClick(int index) {
        if (this.blockEntity == null || this.level.isClientSide) return;
        this.blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            int currentPointer = 0;
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack stack = handler.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    if (currentPointer == index) {
                        ItemStack extracted = handler.extractItem(i, 64, false);
                        if (!this.player.getInventory().add(extracted)) {
                            this.player.drop(extracted, false);
                        }
                        this.blockEntity.updateNetwork();
                        this.blockEntity.syncToAllWatchingPlayers();
                        return;
                    }
                    currentPointer++;
                }
            }
        });
    }

    @Override
    public boolean stillValid(Player pPlayer) { return true; }

    @Override
    public @NotNull ItemStack quickMoveStack(Player playerIn, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();
            if (index < this.craftSlots.getContainerSize()) {
                if (!this.moveItemStackTo(itemstack1, this.craftSlots.getContainerSize(), this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(itemstack1, 0, this.craftSlots.getContainerSize(), false)) {
                return ItemStack.EMPTY;
            }
            if (itemstack1.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
        }
        return itemstack;
    }
}