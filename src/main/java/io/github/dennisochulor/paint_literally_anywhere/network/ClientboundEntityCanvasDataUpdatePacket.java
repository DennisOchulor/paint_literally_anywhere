package io.github.dennisochulor.paint_literally_anywhere.network;

import io.github.dennisochulor.paint_literally_anywhere.OddCodecs;
import io.github.dennisochulor.paint_literally_anywhere.PLAMod;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadTemplate;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ClientboundEntityCanvasDataUpdatePacket(
        int entityId,
        QuadTemplate template,
        int[] indices,
        int argb,
        boolean emissive,
        int resolution
) implements CustomPacketPayload {
    public static final Type<ClientboundEntityCanvasDataUpdatePacket> TYPE = new Type<>(PLAMod.id("update_entity_canvas_data"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundEntityCanvasDataUpdatePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, ClientboundEntityCanvasDataUpdatePacket::entityId,
            QuadTemplate.STREAM_CODEC, ClientboundEntityCanvasDataUpdatePacket::template,
            OddCodecs.INT_ARRAY_STREAM_CODEC, ClientboundEntityCanvasDataUpdatePacket::indices,
            ByteBufCodecs.INT, ClientboundEntityCanvasDataUpdatePacket::argb,
            ByteBufCodecs.BOOL, ClientboundEntityCanvasDataUpdatePacket::emissive,
            ByteBufCodecs.VAR_INT, ClientboundEntityCanvasDataUpdatePacket::resolution,
            ClientboundEntityCanvasDataUpdatePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
