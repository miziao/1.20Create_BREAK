package com.mizi.create_break.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class PacketHandler {
    private static final String PROTOCOL_VERSION = "1";

    private PacketHandler() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        registrar.playToClient(ItemUpdatePayload.TYPE, ItemUpdatePayload.STREAM_CODEC, ItemUpdatePayload::handle);
        registrar.playToClient(LinkedRecipeUpdatePayload.TYPE, LinkedRecipeUpdatePayload.STREAM_CODEC, LinkedRecipeUpdatePayload::handle);
        registrar.playToClient(FluidResultPreviewPayload.TYPE, FluidResultPreviewPayload.STREAM_CODEC, FluidResultPreviewPayload::handle);

        registrar.playToServer(ClickStoredItemPayload.TYPE, ClickStoredItemPayload.STREAM_CODEC, ClickStoredItemPayload::handle);
        registrar.playToServer(RememberJeiTransferRecipePayload.TYPE, RememberJeiTransferRecipePayload.STREAM_CODEC, RememberJeiTransferRecipePayload::handle);
        registrar.playToServer(RequestLinkedRecipesPayload.TYPE, RequestLinkedRecipesPayload.STREAM_CODEC, RequestLinkedRecipesPayload::handle);
    }
}
