package com.mizi.create_break;

import com.illusivesoulworks.polymorph.api.PolymorphApi;
import com.illusivesoulworks.polymorph.client.recipe.widget.PlayerRecipesWidget;
import com.mizi.create_break.block.BlockRegistry;
import com.mizi.create_break.block.entity.BlockEntityRegistry;
import com.mizi.create_break.client.screen.BreakTableScreen;
import com.mizi.create_break.item.ItemRegistry;
import com.mizi.create_break.menu.BreakTableMenu;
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

import java.util.Objects;

@Mod(CreateBreak.MODID)
public class CreateBreak {
    public static final String MODID = "create_break";
    private static final Logger LOGGER = LogUtils.getLogger();

    public CreateBreak(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();

        ItemRegistry.register(modEventBus);
        BlockRegistry.register(modEventBus);
        BlockEntityRegistry.register(modEventBus);
        MenuRegistry.register(modEventBus);
        CreativeTabRegistry.CREATIVE_MODE_TABS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(this);

        LOGGER.info("Create Break: initializing");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            PacketHandler.register();
            LOGGER.info("Create Break: network channel registered");
        });
    }

    @Mod.EventBusSubscriber(modid = CreateBreak.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                MenuScreens.register(MenuRegistry.BREAK_TABLE_MENU.get(), BreakTableScreen::new);
                PolymorphApi.client().registerWidget(screen -> {
                    if (screen instanceof BreakTableScreen) {
                        return new PlayerRecipesWidget(screen, screen.getMenu().getSlot(BreakTableMenu.RESULT_SLOT));
                    }
                    return null;
                });
                LOGGER.info("Create Break: BreakTableScreen registered");
            });
        }
    }

    public static ResourceLocation getResource(String path) {
        return resource(MODID, path);
    }

    public static ResourceLocation getMinecraftResource(String path) {
        return resource(ResourceLocation.DEFAULT_NAMESPACE, path);
    }

    private static ResourceLocation resource(String namespace, String path) {
        return Objects.requireNonNull(ResourceLocation.tryBuild(namespace, path),
                () -> "Invalid resource location: " + namespace + ":" + path);
    }
}
