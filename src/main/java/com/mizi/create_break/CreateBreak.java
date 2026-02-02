package com.mizi.create_break;

import com.mizi.create_break.block.BlockRegistry;
import com.mizi.create_break.block.entity.BlockEntityRegistry;
import com.mizi.create_break.client.screen.BreakTableScreen;
import com.mizi.create_break.item.ItemRegistry;
import com.mizi.create_break.menu.MenuRegistry;
import com.mojang.logging.LogUtils;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(CreateBreak.MODID)
public class CreateBreak {
    public static final String MODID = "create_break";
    private static final Logger LOGGER = LogUtils.getLogger();

    public CreateBreak() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ItemRegistry.ITEMS.register(modBus);
        BlockRegistry.BLOCKS.register(modBus);
        CreativeTabRegistry.CREATIVE_MODE_TABS.register(modBus);
        BlockEntityRegistry.BLOCK_ENTITIES.register(modBus);
        MenuRegistry.MENUS.register(modBus);

        com.mizi.create_break.network.PacketHandler.register();

        modBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(this);

        LOGGER.info("Create Break: 模组内容已加载！");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            LOGGER.info("Create Break: 通用设置已完成");
        });
    }

    @Mod.EventBusSubscriber(modid = CreateBreak.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                MenuScreens.register(MenuRegistry.BREAK_TABLE_MENU.get(), BreakTableScreen::new);
            });
        }
    }


    public static ResourceLocation getResource(String path) {
        return new ResourceLocation(MODID, path);
    }
}