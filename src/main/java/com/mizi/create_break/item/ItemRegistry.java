package com.mizi.create_break.item;

import com.mizi.create_break.CreateBreak;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class ItemRegistry {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, CreateBreak.MODID);


    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}