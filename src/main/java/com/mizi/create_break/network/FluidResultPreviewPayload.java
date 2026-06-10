package com.mizi.create_break.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record FluidResultPreviewPayload(int containerId, FluidStack fluid) {
    public FluidResultPreviewPayload {
        fluid = fluid.copy();
    }

    public static void encode(FluidResultPreviewPayload msg, FriendlyByteBuf buffer) {
        buffer.writeVarInt(msg.containerId());
        buffer.writeNbt(msg.fluid().isEmpty() ? new CompoundTag() : msg.fluid().writeToNBT(new CompoundTag()));
    }

    public static FluidResultPreviewPayload decode(FriendlyByteBuf buffer) {
        int containerId = buffer.readVarInt();
        CompoundTag tag = buffer.readNbt();
        FluidStack fluid = tag == null || tag.isEmpty()
                ? FluidStack.EMPTY
                : FluidStack.loadFluidStackFromNBT(tag);

        return new FluidResultPreviewPayload(containerId, fluid);
    }

    public static void handle(FluidResultPreviewPayload msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> ClientPayloadHandler.handleFluidResultPreview(msg, ctx));
        });
        ctx.get().setPacketHandled(true);
    }
}
