package com.mizi.create_break.block.entity;

import com.mizi.create_break.network.ItemUpdatePacket;
import com.mizi.create_break.network.PacketHandler;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class BreakTableBlockEntity extends BlockEntity {
    private LazyOptional<IItemHandler> networkInventory = LazyOptional.empty();
    @Getter
    private int extraCraftingSlots = 0;

    public BreakTableBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.BREAK_TABLE_BE.get(), pos, state);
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
        queue.add(this.worldPosition);
        visited.add(this.worldPosition);

        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            for (Direction dir : Direction.values()) {
                BlockPos neighbor = current.relative(dir);
                if (visited.contains(neighbor)) continue;

                BlockEntity be = level.getBlockEntity(neighbor);
                if (be != null) {
                    // 修改点 2: 尝试获取并强转为可修改的 Handler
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

        System.out.println("CreateBreak: 网络更新完成。连接箱子数: " + inventories.size() + "，额外合成槽: " + extraCraftingSlots);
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

        ItemUpdatePacket packet = new ItemUpdatePacket(items);

        PacketHandler.INSTANCE.send(
                net.minecraftforge.network.PacketDistributor.ALL.noArg(),
                packet
        );
    }

}