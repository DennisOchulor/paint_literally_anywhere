package io.github.dennisochulor.paint_literally_anywhere.client.debug;

import io.github.dennisochulor.paint_literally_anywhere.ModAttachmentTypes;
import io.github.dennisochulor.paint_literally_anywhere.client.entity.EntityModelStateCache;
import io.github.dennisochulor.paint_literally_anywhere.shape.BlockStateBaseExt;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadTemplate;
import io.github.dennisochulor.paint_literally_anywhere.shape.ShapeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.Unit;
import net.minecraft.util.debug.DebugSubscription;
import net.minecraft.util.debug.DebugValueAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

import java.awt.Color;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class QuadsDebugRenderer implements DebugRenderer.SimpleDebugRenderer {
    public static final DebugSubscription<Unit> DUMMY = new DebugSubscription<>(Unit.STREAM_CODEC);
    private static final int[] RAINBOW = new int[]{Color.RED.getRGB(), Color.YELLOW.getRGB(),
            Color.GREEN.getRGB(), Color.CYAN.getRGB(), Color.BLUE.getRGB(), Color.MAGENTA.getRGB()};
    private static final boolean ENABLED = true;
    private static boolean shouldRender = false;

    private final Minecraft minecraft;

    public QuadsDebugRenderer(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    public static void toggleRenderMode() {
        shouldRender = !shouldRender;
    }

    @Override
    public void emitGizmos(double camX, double camY, double camZ, DebugValueAccess debugValues, Frustum frustum, float partialTicks) {
        if (!ENABLED ||
                !shouldRender ||
                minecraft.player == null ||
                minecraft.level == null ||
                // else pla$quads() may explode
                !minecraft.level.globalAttachments().hasAttached(ModAttachmentTypes.INACCURATE_NAMESPACES)
        ) {
            return;
        }

        Set<QuadTemplate> templates = Set.of();
        Set<String> redColorQuads = new HashSet<>(); // for quads with no pose
        Function<Vector3fc, Vec3> unlocalizer = null;
        if (minecraft.hitResult instanceof BlockHitResult blockHitResult) {
            BlockPos blockPos = blockHitResult.getBlockPos();
            unlocalizer = v -> new Vec3(QuadTemplate.unlocalize(v, blockPos));
            templates = ((BlockStateBaseExt) minecraft.level.getBlockState(blockPos)).pla$quads(minecraft.level, blockPos);
        }
        else if (minecraft.hitResult instanceof EntityHitResult entityHitResult) {
            Entity entity = entityHitResult.getEntity();
            unlocalizer = v -> new Vec3(QuadTemplate.unlocalize(v, entity));
            templates = ShapeUtil.getQuadTemplates(entity);
            templates = templates.stream().map(t -> {
                Matrix4f pose = EntityModelStateCache.getPoses(entity.getId()).get(t.name());
                if (pose != null) return t.pose(pose); // haha t-pose
                else {
                    redColorQuads.add(t.name());
                    return t;
                }
            }).collect(Collectors.toSet());
        }

        int i = 0;
        for (QuadTemplate template : templates) {
            Gizmos.rect(
                    unlocalizer.apply(template.v0()),
                    unlocalizer.apply(template.v1()),
                    unlocalizer.apply(template.v2()),
                    unlocalizer.apply(template.v3()),
                    // change to RAINBOW[i] to check for z-fighting quads
                    GizmoStyle.stroke(redColorQuads.contains(template.name()) ? Color.RED.getRGB() : Color.CYAN.getRGB())
            ).setAlwaysOnTop();

            i = (i + 1) % RAINBOW.length;
        }

        minecraft.gameRenderer.gameRenderState().levelRenderState.blockOutlineRenderState = null;
    }
}
