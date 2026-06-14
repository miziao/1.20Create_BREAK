package com.mizi.create_break;

import com.mizi.create_break.block.BlockRegistry;
import com.mizi.create_break.item.ItemRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public class CreativeTabRegistry {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateBreak.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CREATE_BREAK_TAB = CREATIVE_MODE_TABS.register("create_break_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.create_break_tab"))
                    .icon(() -> new ItemStack(BlockRegistry.BREAK_TABLE.get()))
                    .displayItems((parameters, output) -> {
                        ItemRegistry.ITEMS.getEntries().forEach(entry -> output.accept(entry.get()));
                    })
                    .build());
}
