package com.mizi.create_break;

import com.mizi.create_break.block.BlockRegistry;
import com.mizi.create_break.block.entity.BlockEntityRegistry;
import com.mizi.create_break.client.screen.BreakTableScreen;
import com.mizi.create_break.item.ItemRegistry;
import com.mizi.create_break.menu.MenuRegistry;
import com.mizi.create_break.network.PacketHandler;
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
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ItemRegistry.register(modEventBus);
        BlockRegistry.register(modEventBus);
        BlockEntityRegistry.register(modEventBus);
        MenuRegistry.register(modEventBus);
        CreativeTabRegistry.CREATIVE_MODE_TABS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(this);

        LOGGER.info("Create Break: 初始化中...");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            PacketHandler.register();
            LOGGER.info("Create Break: 网络通道与数据包处理程序已就绪");
        });
    }

    @Mod.EventBusSubscriber(modid = CreateBreak.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                MenuScreens.register(MenuRegistry.BREAK_TABLE_MENU.get(), BreakTableScreen::new);
                LOGGER.info("Create Break: BreakTableScreen 注册成功");
            });
        }
    }


    public static ResourceLocation getResource(String path) {
        return new ResourceLocation(MODID, path);
    }
}