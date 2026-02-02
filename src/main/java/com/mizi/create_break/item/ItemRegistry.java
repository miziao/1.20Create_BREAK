package com.mizi.create_break.item;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.block.BlockRegistry;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ItemRegistry {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, CreateBreak.MODID);

    public static final RegistryObject<Item> BREAK_TABLE_ITEM = ITEMS.register("break_table",
            () -> new BlockItem(BlockRegistry.BREAK_TABLE.get(), new Item.Properties()));
}