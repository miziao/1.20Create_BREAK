package com.mizi.create_break.item;

import com.mizi.create_break.CreateBreak;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ItemRegistry {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(BuiltInRegistries.ITEM, CreateBreak.MODID);


    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
