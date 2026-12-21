package io.github.dennisochulor.paint_literally_anywhere.network;

import io.github.dennisochulor.paint_literally_anywhere.PLAMod;
import io.github.dennisochulor.paint_literally_anywhere.shape.HitResultExt;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Objects;
import java.util.Optional;

public record ServerboundPaintPacket(QuadTemplate template, BlockPos pos, Vec3 hitPos, int entityId, Optional<QuadTemplate> posedTemplate) implements CustomPacketPayload {
    public static final int NO_ENTITY_ID = -1;
    public static final Type<ServerboundPaintPacket> TYPE = new Type<>(PLAMod.id("paint"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundPaintPacket> STREAM_CODEC = StreamCodec.composite(
            QuadTemplate.STREAM_CODEC, ServerboundPaintPacket::template,
            BlockPos.STREAM_CODEC, ServerboundPaintPacket::pos,
            Vec3.STREAM_CODEC, ServerboundPaintPacket::hitPos,
            ByteBufCodecs.INT, ServerboundPaintPacket::entityId,
            ByteBufCodecs.optional(QuadTemplate.STREAM_CODEC), ServerboundPaintPacket::posedTemplate,
            ServerboundPaintPacket::new
    );

    public ServerboundPaintPacket(BlockHitResult blockHitResult) {
        this(Objects.requireNonNull(((HitResultExt) blockHitResult).pla$clippedQuad()),
                blockHitResult.getBlockPos(), blockHitResult.getLocation(), NO_ENTITY_ID, Optional.empty());
    }

    public ServerboundPaintPacket(EntityHitResult entityHitResult) {
        HitResultExt resultExt = (HitResultExt) entityHitResult;
        this(Objects.requireNonNull(resultExt.pla$clippedQuad()), BlockPos.containing(entityHitResult.getLocation()),
                entityHitResult.getLocation(), entityHitResult.getEntity().getId(),
                Optional.of(Objects.requireNonNull(resultExt.pla$posedQuad()))
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
