package com.mizi.create_break.block.entity;

import com.mizi.create_break.menu.BreakTableMenu;
import com.mizi.create_break.network.ItemUpdatePayload;
import com.mizi.create_break.network.PacketHandler;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class BreakTableBlockEntity extends BlockEntity implements MenuProvider {
    private LazyOptional<IItemHandler> networkInventory = LazyOptional.empty();

    @Getter
    private int extraCraftingSlots = 0;

    @Getter
    private boolean hasMillstone = false;

    public BreakTableBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.BREAK_TABLE_BE.get(), pos, state);
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("container.create_break.break_table");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, @NotNull Inventory playerInv, @NotNull Player player) {
        return new BreakTableMenu(containerId, playerInv, this);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return networkInventory.cast();
        }
        return super.getCapability(cap, side);
    }

    public void updateNetwork() {
        if (level == null || level.isClientSide) return;

        List<IItemHandlerModifiable> inventories = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new LinkedList<>();

        this.extraCraftingSlots = 0;
        this.hasMillstone = false;

        queue.add(this.worldPosition);
        visited.add(this.worldPosition);

        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            for (Direction dir : Direction.values()) {
                BlockPos neighbor = current.relative(dir);
                if (visited.contains(neighbor)) continue;

                BlockState state = level.getBlockState(neighbor);
                ResourceLocation blockKey = ForgeRegistries.BLOCKS.getKey(state.getBlock());
                if (blockKey != null && blockKey.toString().equals("create:millstone")) {
                    this.hasMillstone = true;
                }

                BlockEntity be = level.getBlockEntity(neighbor);
                if (be != null) {
                    be.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
                        if (handler instanceof IItemHandlerModifiable modifiable) {
                            inventories.add(modifiable);
                        }
                    });

                    if (be instanceof CraftingExtensionBlockEntity ext) {
                        this.extraCraftingSlots += ext.getAmount();
                        queue.add(neighbor);
                        visited.add(neighbor);
                    }
                }
            }
        }

        if (inventories.isEmpty()) {
            this.networkInventory = LazyOptional.empty();
        } else {
            IItemHandlerModifiable[] handlers = inventories.toArray(new IItemHandlerModifiable[0]);
            this.networkInventory = LazyOptional.of(() -> new CombinedInvWrapper(handlers));
        }
        setChanged();
    }

    public void syncToAllWatchingPlayers() {
        if (level == null || level.isClientSide) return;
        List<ItemStack> items = new ArrayList<>();
        networkInventory.ifPresent(handler -> {
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack stack = handler.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    items.add(stack.copy());
                }
            }
        });
        PacketHandler.INSTANCE.send(net.minecraftforge.network.PacketDistributor.ALL.noArg(), new ItemUpdatePayload(items));
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("ExtraSlots", this.extraCraftingSlots);
        tag.putBoolean("HasMillstone", this.hasMillstone);
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        this.extraCraftingSlots = tag.getInt("ExtraSlots");
        this.hasMillstone = tag.getBoolean("HasMillstone");
    }
}