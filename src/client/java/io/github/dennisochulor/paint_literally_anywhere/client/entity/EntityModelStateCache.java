package io.github.dennisochulor.paint_literally_anywhere.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;

import java.util.HashMap;
import java.util.Map;

public final class EntityModelStateCache {
    private EntityModelStateCache() {}

    private static final Map<Integer, Map<String, PoseStack.Pose>> MAP = new HashMap<>();

    public static Map<String, PoseStack.Pose> getPoses(int entityId) {
        var map = MAP.get(entityId);
        return map != null ? map : Map.of();
    }

    public static void setPoses(int entityId, Map<String, PoseStack.Pose> poses) {
        MAP.put(entityId, poses);
    }

    public static void clearPoses(int entityId) {
        MAP.remove(entityId);
    }
}
