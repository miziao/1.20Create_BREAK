package com.mizi.create_break.network;

import com.mizi.create_break.CreateBreak;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class PacketHandler {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            CreateBreak.getResource("main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    private static int nextId() {
        return packetId++;
    }

    public static void register() {
        INSTANCE.registerMessage(nextId(), ItemUpdatePayload.class,
                ItemUpdatePayload::encode, ItemUpdatePayload::decode,
                ItemUpdatePayload::handle);

        INSTANCE.registerMessage(nextId(), ClickStoredItemPayload.class,
                ClickStoredItemPayload::encode, ClickStoredItemPayload::decode,
                ClickStoredItemPayload::handle);

        INSTANCE.registerMessage(nextId(), RememberJeiTransferRecipePayload.class,
                RememberJeiTransferRecipePayload::encode, RememberJeiTransferRecipePayload::decode,
                RememberJeiTransferRecipePayload::handle);

        INSTANCE.registerMessage(nextId(), LinkedRecipeUpdatePayload.class,
                LinkedRecipeUpdatePayload::encode, LinkedRecipeUpdatePayload::decode,
                LinkedRecipeUpdatePayload::handle);

        INSTANCE.registerMessage(nextId(), FluidResultPreviewPayload.class,
                FluidResultPreviewPayload::encode, FluidResultPreviewPayload::decode,
                FluidResultPreviewPayload::handle);

        INSTANCE.registerMessage(nextId(), RequestLinkedRecipesPayload.class,
                RequestLinkedRecipesPayload::encode, RequestLinkedRecipesPayload::decode,
                RequestLinkedRecipesPayload::handle);
    }
}
