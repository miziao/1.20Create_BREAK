package com.mizi.create_break.network;

import com.mizi.create_break.recipe.BreakTableLinkedRecipeDisplay;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record LinkedRecipeUpdatePayload(int containerId, List<BreakTableLinkedRecipeDisplay> recipes) {
    public static void encode(LinkedRecipeUpdatePayload msg, FriendlyByteBuf buffer) {
        buffer.writeVarInt(msg.containerId());
        buffer.writeVarInt(msg.recipes().size());

        for (BreakTableLinkedRecipeDisplay recipe : msg.recipes()) {
            buffer.writeResourceLocation(recipe.categoryId());
            buffer.writeItem(recipe.fallbackIcon());
            buffer.writeItem(recipe.secondaryFallbackIcon());
            buffer.writeComponent(recipe.categoryName());
        }
    }

    public static LinkedRecipeUpdatePayload decode(FriendlyByteBuf buffer) {
        int containerId = buffer.readVarInt();
        int size = buffer.readVarInt();
        List<BreakTableLinkedRecipeDisplay> recipes = new ArrayList<>(size);

        for (int index = 0; index < size; index++) {
            ResourceLocation categoryId = buffer.readResourceLocation();
            ItemStack fallbackIcon = buffer.readItem();
            ItemStack secondaryFallbackIcon = buffer.readItem();
            Component categoryName = buffer.readComponent();

            recipes.add(new BreakTableLinkedRecipeDisplay(
                    categoryId,
                    fallbackIcon,
                    secondaryFallbackIcon,
                    categoryName
            ));
        }

        return new LinkedRecipeUpdatePayload(containerId, recipes);
    }

    public static void handle(LinkedRecipeUpdatePayload msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> ClientPayloadHandler.handleLinkedRecipeUpdate(msg, ctx));
        });
        ctx.get().setPacketHandled(true);
    }
}
