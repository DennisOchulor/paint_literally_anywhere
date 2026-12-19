package io.github.dennisochulor.paint_literally_anywhere.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.EntityType;

import java.util.List;
import java.util.Set;

/// Kinda like BlockState, but extremely crude and highly questionable
public record EntityState(EntityType<?> type, Set<String> properties) {
    public static final Codec<EntityState> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    EntityType.CODEC.fieldOf("id").forGetter(EntityState::type),
                    Codec.STRING.listOf().xmap(Set::copyOf, List::copyOf).fieldOf("properties").forGetter(EntityState::properties)
            ).apply(instance, EntityState::new)
    );
}
