package io.github.dennisochulor.paint_literally_anywhere.entity;

import com.google.common.collect.ImmutableSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.fish.Salmon;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.PlayerModelType;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

public final class EntityProperties {
    private EntityProperties() {}

    public static @Nullable EntityState fromModel(Identifier id) {
        String path = id.getPath();
        var properties = ImmutableSet.<String>builder();

        if (path.contains("/")) {
            String[] arr = path.split("/");
            path = arr[1] + "_"  + arr[0];
        }
        if (path.contains("baby")) {
            properties.add("baby");
            path = path.replace("_baby", "");
        }

        if (path.contains("cold")) {
            properties.add("cold");
            path = path.replace("cold_", "");
        }
        if (path.contains("warm")) {
            properties.add("warm");
            path = path.replace("warm_", "");
        }

        if (path.contains("large")) {
            properties.add("large");
            path = path.replace("_large", "");
        }
        if (path.contains("medium")) {
            properties.add("medium");
            path = path.replace("_medium", "");
        }
        if (path.contains("small")) {
            properties.add("small");
            path = path.replace("_small", "");
        }

        if (path.equals("player_slim")) {
            properties.add("slim");
            path = path.replace("_slim", "");
        }

        EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getOptional(id.withPath(path)).orElse(null);
        if (entityType != null) {
            return new EntityState(entityType, properties.build());
        }

        return null;
    }

    public static EntityState fromEntity(Entity entity) {
        var properties = ImmutableSet.<String>builder();

        if (entity instanceof AgeableMob ageableMob && ageableMob.isBaby()) {
            properties.add("baby");
        }

        if (entity instanceof Pig pig) {
            String variant = pig.getVariant().value().modelAndTexture().model().getSerializedName();
            if (!variant.equals("normal")) properties.add(variant);
        }
        else if (entity instanceof Cow cow) {
            String variant = cow.getVariant().value().modelAndTexture().model().getSerializedName();
            if (!variant.equals("normal")) properties.add(variant);
        }
        else if (entity instanceof Chicken chicken) {
            String variant = chicken.getVariant().value().modelAndTexture().model().getSerializedName();
            if (!variant.equals("normal")) properties.add(variant);
        }
        else if (entity instanceof TropicalFish fish) {
            String variant = fish.getPattern().base().name().toLowerCase(Locale.ROOT);
            properties.add(variant);
        }
        else if (entity instanceof Salmon salmon) {
            String variant = salmon.getVariant().getSerializedName();
            if (!variant.equals("medium")) properties.add(variant);
        }
        else if (entity instanceof Avatar avatar) {
            PlayerModelType modelType = ((AvatarExt) avatar).pla$modelType();
            if (modelType == PlayerModelType.SLIM) properties.add("slim");
        }

        return new EntityState(entity.getType(), properties.build());
    }

}
