package io.github.dennisochulor.paint_literally_anywhere.network;

import io.github.dennisochulor.paint_literally_anywhere.ChunkCanvasData;
import io.github.dennisochulor.paint_literally_anywhere.PLAMod;
import io.github.dennisochulor.paint_literally_anywhere.entity.EntityCanvasData;
import io.github.dennisochulor.paint_literally_anywhere.item.PaintBrushProperties;
import io.github.dennisochulor.paint_literally_anywhere.shape.HitResultExt;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadInstance;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public record ServerboundPaintPacket(QuadTemplate template, int index, BlockPos pos, int entityId) implements CustomPacketPayload {
    public static final int NO_ENTITY_ID = -1;
    public static final Type<ServerboundPaintPacket> TYPE = new Type<>(PLAMod.id("paint"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundPaintPacket> STREAM_CODEC = StreamCodec.composite(
            QuadTemplate.STREAM_CODEC, ServerboundPaintPacket::template,
            ByteBufCodecs.INT, ServerboundPaintPacket::index,
            BlockPos.STREAM_CODEC, ServerboundPaintPacket::pos,
            ByteBufCodecs.INT, ServerboundPaintPacket::entityId,
            ServerboundPaintPacket::new
    );

    public static @Nullable ServerboundPaintPacket tryCreateBlock(Level level, PaintBrushProperties properties, BlockHitResult blockHitResult) {
        HitResultExt hitResultExt = ((HitResultExt) blockHitResult);
        QuadTemplate template = Objects.requireNonNull(hitResultExt.pla$clippedQuad());
        BlockPos blockPos = blockHitResult.getBlockPos();
        Vector3fc hitPos = QuadTemplate.localize(blockHitResult.getLocation(), blockPos);

        QuadInstance instance = ChunkCanvasData.getQuadInstance(level.getChunkAt(blockPos), blockPos, template);
        int index;
        if (instance != null) {
            index = instance.getHitIndex(hitPos);
        }
        else {
            QuadInstance dummyInstance = new QuadInstance(template, properties.resolution(), false);
            index = dummyInstance.getHitIndex(hitPos);
        }

        if (index == -1) return null;
        else return new ServerboundPaintPacket(template, index, blockPos, NO_ENTITY_ID);
    }

    public static @Nullable ServerboundPaintPacket tryCreateEntity(PaintBrushProperties properties, EntityHitResult entityHitResult) {
        HitResultExt hitResultExt = ((HitResultExt) entityHitResult);
        QuadTemplate template = Objects.requireNonNull(hitResultExt.pla$clippedQuad());
        QuadTemplate posedTemplate = Objects.requireNonNull(hitResultExt.pla$posedQuad());
        Entity entity = entityHitResult.getEntity();
        Vector3fc hitPos = QuadTemplate.localize(entityHitResult.getLocation(), entity);

        QuadInstance instance = EntityCanvasData.getQuadInstance(entity, template);
        QuadInstance dummyInstance = new QuadInstance(posedTemplate, instance != null ? instance.resolution() : properties.resolution(), false);
        int index = dummyInstance.getHitIndex(hitPos);

        if (index == -1) return null;
        else return new ServerboundPaintPacket(template, index, BlockPos.containing(entityHitResult.getLocation()), entity.getId());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
