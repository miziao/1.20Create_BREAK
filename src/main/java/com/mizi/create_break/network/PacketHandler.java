package com.mizi.create_break.network;

import com.mizi.create_break.CreateBreak;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class PacketHandler {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CreateBreak.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public static void register() {
        int id = 0;
        INSTANCE.registerMessage(id++, ItemUpdatePacket.class, ItemUpdatePacket::encode, ItemUpdatePacket::decode, ItemUpdatePacket::handle);
        INSTANCE.registerMessage(id++, ClickStoredItemPacket.class, ClickStoredItemPacket::encode, ClickStoredItemPacket::decode, ClickStoredItemPacket::handle);
    }


}