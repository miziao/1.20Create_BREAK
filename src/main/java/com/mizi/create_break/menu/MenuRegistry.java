package com.mizi.create_break.menu;

import com.mizi.create_break.CreateBreak;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class MenuRegistry {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, CreateBreak.MODID);

    public static final RegistryObject<MenuType<BreakTableMenu>> BREAK_TABLE_MENU =
            MENUS.register("break_table_menu",
                    () -> IForgeMenuType.create(BreakTableMenu::new));
}