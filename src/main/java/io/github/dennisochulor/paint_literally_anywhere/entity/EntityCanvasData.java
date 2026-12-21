package io.github.dennisochulor.paint_literally_anywhere.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.dennisochulor.paint_literally_anywhere.ModAttachmentTypes;
import io.github.dennisochulor.paint_literally_anywhere.item.PaintBrushItem;
import io.github.dennisochulor.paint_literally_anywhere.item.PaintBrushProperties;
import io.github.dennisochulor.paint_literally_anywhere.network.ClientboundEntityCanvasDataUpdatePacket;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadInstance;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadTemplate;
import io.github.dennisochulor.paint_literally_anywhere.shape.ShapeUtil;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public record EntityCanvasData(
        List<QuadInstance> quads
) {
    public static final Codec<EntityCanvasData> CODEC = RecordCodecBuilder.create(
            instance ->
                    instance.group(
                            QuadInstance.CODEC.listOf().xmap(list -> (List<QuadInstance>) new ArrayList<>(list), List::copyOf)
                                    .fieldOf("quads").forGetter(EntityCanvasData::quads)
                    ).apply(instance, EntityCanvasData::new)
    );

    public static final StreamCodec<ByteBuf, EntityCanvasData> STREAM_CODEC = StreamCodec.composite(
            QuadInstance.STREAM_CODEC.apply(ByteBufCodecs.list()).map(ArrayList::new, List::copyOf),
            EntityCanvasData::quads, EntityCanvasData::new
    );



    public static PaintBrushItem.PaintResult paintServer(Entity entity, QuadTemplate template, QuadTemplate posedTemplate, Vector3fc localHitPos,
                                                         PaintBrushProperties properties, int remainingDurability, boolean shouldUseDurability) {
        if (entity.level().isClientSide()) throw new IllegalStateException("paintServer called on client!");

        List<QuadInstance> quads = entity.getAttachedOrCreate(ModAttachmentTypes.ENTITY_CANVAS_DATA, () -> new EntityCanvasData(new ArrayList<>())).quads();
        QuadInstance quad = null;
        for (QuadInstance instance : quads) {
            if (instance.template().equals(template)) {
                quad = instance;
                break;
            }
        }

        if (quad == null) {
            quad = new QuadInstance(template, properties.resolution());
            quads.add(quad);
        }

        PaintBrushItem.PaintResult result = quad.paintServer(posedTemplate, localHitPos, properties, remainingDurability, shouldUseDurability);
        if (result.pixelsPainted().length > 0) {
            int argb = properties.argb();
            boolean emissive = properties.emissive();
            if (properties.tool() == PaintBrushProperties.Tool.ERASER) {
                argb = PaintBrushProperties.EMPTY_COLOR;
                emissive = false;
            }

            var updatePacket = new ClientboundEntityCanvasDataUpdatePacket(entity.getId(), template, result.pixelsPainted(), argb, emissive, properties.resolution());
            PlayerLookup.tracking(entity).forEach(player -> ServerPlayNetworking.send(player, updatePacket));
        }

        return result;
    }

    public static void paintClient(Entity entity, ClientboundEntityCanvasDataUpdatePacket packet) {
        if (!entity.level().isClientSide()) throw new IllegalStateException("paintClient called on server!");

        List<QuadInstance> quads = entity.getAttachedOrCreate(ModAttachmentTypes.ENTITY_CANVAS_DATA, () -> new EntityCanvasData(new ArrayList<>())).quads();
        QuadInstance quad = null;
        for (QuadInstance instance : quads) {
            if (instance.template().equals(packet.template())) {
                quad = instance;
                break;
            }
        }

        if (quad == null) {
            quad = new QuadInstance(packet.template(), packet.resolution());
            quads.add(quad);
        }

        for (int index : packet.indices()) {
            quad.directPaint(index, packet.argb(), packet.emissive());
        }
    }

    public static void validate(Entity entity) {
        var data = entity.getAttached(ModAttachmentTypes.ENTITY_CANVAS_DATA);

        if (data == null) return;

        List<QuadInstance> instances = data.quads();

        if (instances == null) return;

        Set<QuadTemplate> templates = ShapeUtil.getQuadTemplates(entity);
        Iterator<QuadInstance> iterator = instances.listIterator();

        while (iterator.hasNext()) {
            QuadTemplate instanceTemplate = iterator.next().template();

            if (!templates.contains(instanceTemplate)) {
                iterator.remove();
            }
        }

        if (instances.isEmpty()) {
            entity.removeAttached(ModAttachmentTypes.ENTITY_CANVAS_DATA);
        }
    }

    public static @Nullable QuadInstance getQuadInstance(Entity entity, QuadTemplate template) {
        if (entity.getAttached(ModAttachmentTypes.ENTITY_CANVAS_DATA) instanceof EntityCanvasData data) {
            if (data.quads() instanceof List<QuadInstance> instances) {
                for (QuadInstance instance : instances) {
                    if (instance.template().equals(template)) {
                        return instance;
                    }
                }
            }
        }

        return null;
    }
}
