package com.mizi.create_break.menu;

import com.mizi.create_break.CreateBreak;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public class MenuRegistry {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, CreateBreak.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<BreakTableMenu>> BREAK_TABLE_MENU =
            MENUS.register("break_table_menu", () -> IMenuTypeExtension.create(BreakTableMenu::new));

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }
}
