package io.github.dennisochulor.paint_literally_anywhere.client.entity;

import com.google.common.collect.ImmutableMap;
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

    public static void addPoses(int entityId, Map<String, Matrix4f> poses) {
        PARTS.compute(entityId, (_, val) -> {
            if (val == null) val = poses;
            else {
                var builder = ImmutableMap.<String, Matrix4f>builder();
                builder.putAll(val);
                builder.putAll(poses);
                val = builder.buildKeepingLast();
            }

            return val;
        });
    }

    public static Matrix4f getInvert(int entityId) {
        return INVERTS.getOrDefault(entityId, new Matrix4f());
    }

    public static void setInvert(int entityId, Matrix4f invertMatrix) {
        INVERTS.put(entityId, invertMatrix);
    }

    public static void clearAll() {
        PARTS.clear();
        INVERTS.clear();
    }
}
