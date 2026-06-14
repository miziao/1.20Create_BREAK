package com.mizi.create_break.network;

import com.mizi.create_break.CreateBreak;
import com.mizi.create_break.recipe.BreakTableLinkedRecipeDisplay;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record LinkedRecipeUpdatePayload(int containerId, List<BreakTableLinkedRecipeDisplay> recipes) implements CustomPacketPayload {
    public static final Type<LinkedRecipeUpdatePayload> TYPE = new Type<>(CreateBreak.getResource("linked_recipe_update"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LinkedRecipeUpdatePayload> STREAM_CODEC =
            StreamCodec.of(LinkedRecipeUpdatePayload::encode, LinkedRecipeUpdatePayload::decode);

    public static void encode(RegistryFriendlyByteBuf buffer, LinkedRecipeUpdatePayload payload) {
        buffer.writeVarInt(payload.containerId());
        buffer.writeVarInt(payload.recipes().size());

        for (BreakTableLinkedRecipeDisplay recipe : payload.recipes()) {
            buffer.writeResourceLocation(recipe.categoryId());
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.fallbackIcon());
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.secondaryFallbackIcon());
            ComponentSerialization.STREAM_CODEC.encode(buffer, recipe.categoryName());
        }
    }

    public static LinkedRecipeUpdatePayload decode(RegistryFriendlyByteBuf buffer) {
        int containerId = buffer.readVarInt();
        int size = buffer.readVarInt();
        List<BreakTableLinkedRecipeDisplay> recipes = new ArrayList<>(size);

        for (int index = 0; index < size; index++) {
            ResourceLocation categoryId = buffer.readResourceLocation();
            ItemStack fallbackIcon = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
            ItemStack secondaryFallbackIcon = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
            Component categoryName = ComponentSerialization.STREAM_CODEC.decode(buffer);

            recipes.add(new BreakTableLinkedRecipeDisplay(
                    categoryId,
                    fallbackIcon,
                    secondaryFallbackIcon,
                    categoryName
            ));
        }

        return new LinkedRecipeUpdatePayload(containerId, recipes);
    }

    public static void handle(LinkedRecipeUpdatePayload payload, IPayloadContext context) {
        ClientPayloadHandler.handleLinkedRecipeUpdate(payload);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
