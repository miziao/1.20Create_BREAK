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

    private static int packetId = 0;
    private static int nextId() {
        return packetId++;
    }

    public static void register() {
        // 注册物品更新包（服务端 -> 客户端）
        INSTANCE.registerMessage(nextId(), ItemUpdatePayload.class,
                ItemUpdatePayload::encode, ItemUpdatePayload::decode,
                ItemUpdatePayload::handle);

        // 注册点击包（客户端 -> 服务端）
        INSTANCE.registerMessage(nextId(), ClickStoredItemPayload.class,
                ClickStoredItemPayload::encode, ClickStoredItemPayload::decode,
                ClickStoredItemPayload::handle);
    }
}