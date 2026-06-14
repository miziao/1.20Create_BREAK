package com.mizi.create_break;

import com.illusivesoulworks.polymorph.api.client.PolymorphWidgets;
import com.illusivesoulworks.polymorph.api.client.widgets.PlayerRecipesWidget;
import com.mizi.create_break.block.BlockRegistry;
import com.mizi.create_break.block.entity.BlockEntityRegistry;
import com.mizi.create_break.client.screen.BreakTableScreen;
import com.mizi.create_break.item.ItemRegistry;
import com.mizi.create_break.menu.BreakTableMenu;
import com.mizi.create_break.menu.MenuRegistry;
import com.mizi.create_break.network.PacketHandler;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.slf4j.Logger;

import java.util.Objects;

@Mod(CreateBreak.MODID)
public class CreateBreak {
    public static final String MODID = "create_break";
    private static final Logger LOGGER = LogUtils.getLogger();

    public CreateBreak(IEventBus modEventBus) {
        ItemRegistry.register(modEventBus);
        BlockRegistry.register(modEventBus);
        BlockEntityRegistry.register(modEventBus);
        MenuRegistry.register(modEventBus);
        CreativeTabRegistry.CREATIVE_MODE_TABS.register(modEventBus);

        modEventBus.addListener(PacketHandler::register);

        LOGGER.info("Create Break: initializing");
    }

    @EventBusSubscriber(
            modid = CreateBreak.MODID,
            value = Dist.CLIENT
    )
    public static class ClientModEvents {

        @SubscribeEvent
        public static void registerScreens(RegisterMenuScreensEvent event) {
            event.register(MenuRegistry.BREAK_TABLE_MENU.get(), BreakTableScreen::new);
            LOGGER.info("Create Break: BreakTableScreen registered");
        }

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                PolymorphWidgets.getInstance().registerWidget(containerScreen -> {
                    if (containerScreen instanceof BreakTableScreen screen) {
                        return new PlayerRecipesWidget(
                                screen,
                                screen.getMenu().getSlot(BreakTableMenu.RESULT_SLOT)
                        );
                    }

                    return null;
                });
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
        return Objects.requireNonNull(
                ResourceLocation.tryBuild(namespace, path),
                () -> "Invalid resource location: " + namespace + ":" + path
        );
    }
}