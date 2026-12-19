package io.github.dennisochulor.paint_literally_anywhere.network;

import io.github.dennisochulor.paint_literally_anywhere.PLAMod;
import io.github.dennisochulor.paint_literally_anywhere.entity.EntityCanvasData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ClientboundEntityCanvasDataInitialSyncPacket(int entityId, EntityCanvasData data) implements CustomPacketPayload {
    public static final Type<ClientboundEntityCanvasDataInitialSyncPacket> TYPE = new Type<>(PLAMod.id("initial_sync_entity_canvas_data"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundEntityCanvasDataInitialSyncPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, ClientboundEntityCanvasDataInitialSyncPacket::entityId,
            EntityCanvasData.STREAM_CODEC, ClientboundEntityCanvasDataInitialSyncPacket::data,
            ClientboundEntityCanvasDataInitialSyncPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
