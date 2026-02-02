package com.mizi.create_break.menu;

import com.mizi.create_break.CreateBreak;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class MenuRegistry {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, CreateBreak.MODID);

    public static final RegistryObject<MenuType<BreakTableMenu>> BREAK_TABLE_MENU =
            MENUS.register("break_table_menu", () -> IForgeMenuType.create(BreakTableMenu::new));

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }
}