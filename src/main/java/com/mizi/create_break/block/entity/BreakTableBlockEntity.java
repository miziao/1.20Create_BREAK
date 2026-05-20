package com.mizi.create_break.block.entity;

import com.mizi.create_break.menu.BreakTableMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BreakTableBlockEntity extends BlockEntity implements MenuProvider {
    public BreakTableBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.BREAK_TABLE_BE.get(), pos, state);
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("container.create_break.break_table");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, @NotNull Inventory playerInventory, @NotNull Player player) {
        return new BreakTableMenu(containerId, playerInventory, this);
    }
}
