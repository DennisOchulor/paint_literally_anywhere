package io.github.dennisochulor.paint_literally_anywhere.client;

import io.github.dennisochulor.paint_literally_anywhere.ChunkCanvasData;
import io.github.dennisochulor.paint_literally_anywhere.ModAttachmentTypes;
import io.github.dennisochulor.paint_literally_anywhere.entity.EntityCanvasData;
import io.github.dennisochulor.paint_literally_anywhere.network.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.Objects;

public final class ModClientNetworking {
    private ModClientNetworking() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ClientboundChunkCanvasDataUpdatePacket.TYPE,
                (payload, context) -> {
                    LevelChunk chunk = Objects.requireNonNull(context.client().level).getChunkAt(payload.pos());
                    ChunkCanvasData.paintClient(chunk, payload);
                }
        );

        ClientPlayNetworking.registerGlobalReceiver(ClientboundChunkCanvasDataAddPacket.TYPE,
                ((payload, context) -> {
                    LevelChunk chunk = Objects.requireNonNull(context.client().level).getChunkAt(payload.pos());
                    ChunkCanvasData.addClient(chunk, payload);
                })
        );

        ClientPlayNetworking.registerGlobalReceiver(ClientboundChunkCanvasDataInitialSyncPacket.TYPE,
                (payload, context) -> {
                    LevelChunk chunk = Objects.requireNonNull(context.client().level).getChunk(payload.pos().x(), payload.pos().z());
                    chunk.setAttached(ModAttachmentTypes.CHUNK_CANVAS_DATA, payload.data());
                }
        );




        ClientPlayNetworking.registerGlobalReceiver(ClientboundEntityCanvasDataInitialSyncPacket.TYPE,
                (payload, context) -> {
                    Entity entity = Objects.requireNonNull(context.client().level).getEntity(payload.entityId());
                    if (entity != null) entity.setAttached(ModAttachmentTypes.ENTITY_CANVAS_DATA, payload.data());
                }
        );

        ClientPlayNetworking.registerGlobalReceiver(ClientboundEntityCanvasDataUpdatePacket.TYPE,
                (payload, context) -> {
                    Entity entity = Objects.requireNonNull(context.client().level).getEntity(payload.entityId());
                    if (entity != null) EntityCanvasData.paintClient(entity, payload);
                }
        );
    }
}
