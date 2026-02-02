package com.mizi.create_break.block.entity;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.block.BlockRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class BlockEntityRegistry {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateBreak.MODID);

    public static final RegistryObject<BlockEntityType<BreakTableBlockEntity>> BREAK_TABLE_BE =
            BLOCK_ENTITIES.register("break_table_be",
                    () -> BlockEntityType.Builder.of(BreakTableBlockEntity::new, BlockRegistry.BREAK_TABLE.get()).build(null));

    public static final RegistryObject<BlockEntityType<CraftingExtensionBlockEntity>> CRAFTING_EXTENSION_BE =
            BLOCK_ENTITIES.register("crafting_extension_be",
                    () -> BlockEntityType.Builder.of(CraftingExtensionBlockEntity::new, BlockRegistry.CRAFTING_EXTENSION_BLOCK.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}