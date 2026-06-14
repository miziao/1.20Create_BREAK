package com.mizi.create_break.network;

import com.mizi.create_break.CreateBreak;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FluidResultPreviewPayload(int containerId, FluidStack fluid) implements CustomPacketPayload {
    public static final Type<FluidResultPreviewPayload> TYPE = new Type<>(CreateBreak.getResource("fluid_result_preview"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidResultPreviewPayload> STREAM_CODEC =
            StreamCodec.of(FluidResultPreviewPayload::encode, FluidResultPreviewPayload::decode);

    public FluidResultPreviewPayload {
        fluid = fluid.copy();
    }

    public static void encode(RegistryFriendlyByteBuf buffer, FluidResultPreviewPayload payload) {
        buffer.writeVarInt(payload.containerId());
        FluidStack.OPTIONAL_STREAM_CODEC.encode(buffer, payload.fluid());
    }

    public static FluidResultPreviewPayload decode(RegistryFriendlyByteBuf buffer) {
        return new FluidResultPreviewPayload(
                buffer.readVarInt(),
                FluidStack.OPTIONAL_STREAM_CODEC.decode(buffer)
        );
    }

    public static void handle(FluidResultPreviewPayload payload, IPayloadContext context) {
        ClientPayloadHandler.handleFluidResultPreview(payload);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
