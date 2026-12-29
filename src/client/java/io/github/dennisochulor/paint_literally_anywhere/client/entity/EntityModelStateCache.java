package io.github.dennisochulor.paint_literally_anywhere.client.entity;

import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

public final class EntityModelStateCache {
    private EntityModelStateCache() {}

    private static final Map<Integer, Map<String, Matrix4f>> PARTS = new HashMap<>();
    private static final Map<Integer, Matrix4f> INVERTS = new HashMap<>();

    public static Map<String, Matrix4f> getPoses(int entityId) {
        var map = PARTS.get(entityId);
        return map != null ? map : Map.of();
    }

    public static void setPoses(int entityId, Map<String, Matrix4f> poses) {
        PARTS.put(entityId, poses);
    }

    public static Matrix4f getInvert(int entityId) {
        return INVERTS.getOrDefault(entityId, new Matrix4f());
    }

    public static void setInvert(int entityId, Matrix4f invertMatrix) {
        INVERTS.put(entityId, invertMatrix);
    }

    public static void clear(int entityId) {
        PARTS.remove(entityId);
        INVERTS.remove(entityId);
    }
}
