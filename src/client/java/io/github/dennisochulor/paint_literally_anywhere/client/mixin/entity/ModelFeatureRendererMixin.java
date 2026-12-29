package io.github.dennisochulor.paint_literally_anywhere.client.mixin.entity;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.dennisochulor.paint_literally_anywhere.PLAMod;
import io.github.dennisochulor.paint_literally_anywhere.client.PLAModClient;
import io.github.dennisochulor.paint_literally_anywhere.client.entity.EntityModelStateCache;
import io.github.dennisochulor.paint_literally_anywhere.client.model.CanvasBlockStateModel;
import io.github.dennisochulor.paint_literally_anywhere.entity.EntityCanvasData;
import io.github.dennisochulor.paint_literally_anywhere.shape.PixelData;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadInstance;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadTemplate;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.BitSet;
import java.util.Objects;

@Mixin(ModelFeatureRenderer.class)
abstract class ModelFeatureRendererMixin<Submit extends SubmitNode> extends RenderTypeFeatureRenderer<Submit> {
    @Shadow @Final private PoseStack poseStack;

    @Unique private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucent(PLAMod.id("textures/block/canvas.png"));

    @Inject(method = "prepareModel", at = @At("TAIL"))
    private <S> void setScopedValue(ModelFeatureRenderer.Submit<S> submit, CallbackInfo ci) {
        if (submit.state() instanceof EntityRenderState entityRenderState) {
            EntityCanvasData data = entityRenderState.getData(PLAModClient.ENTITY_RENDER_DATA_KEY);
            boolean hasPaint = data != null;

            // Fill the entity pose cache
            int entityId = Objects.requireNonNull(entityRenderState.getData(PLAModClient.ENTITY_ID));
            Matrix4f invertMatrix = EntityModelStateCache.getInvert(entityId);

            var invertedMap = ImmutableMap.<String, Matrix4f>builder();
            var nonInvertedMap = ImmutableMap.<String, PoseStack.Pose>builder();
            submit.model().root().visit(this.poseStack, (pose, partPath, _, _) -> {
                if (hasPaint) nonInvertedMap.put(partPath, pose.copy());

                // Remove the camera-specific transforms
                Matrix4f copy = new Matrix4f(pose.pose());
                invertMatrix.mul(copy, copy);
                invertedMap.put(partPath, copy);
            });
            EntityModelStateCache.setPoses(entityId, invertedMap.buildKeepingLast());

            if (hasPaint) {
                var map = nonInvertedMap.buildKeepingLast();
                data.quads().forEach(quad -> {
                    PoseStack.Pose pose = map.get(quad.template().name());
                    renderPaint(quad, this.getVertexBuilder(RENDER_TYPE), submit, Objects.requireNonNull(pose));
                });
            }
        }
    }

    @Unique
    private static void renderPaint(QuadInstance instance, VertexConsumer builder, ModelFeatureRenderer.Submit<?> submit, PoseStack.Pose pose) {
        PixelData pixels = instance.pixels();
        QuadTemplate template = instance.template();
        Direction direction = template.direction();
        int lightCoords = submit.lightCoords();
        int overlayCoords = submit.overlayCoords();
        Vector3fc normal = pose.transformNormal(instance.template().direction().getUnitVec3f(), new Vector3f());

        Vector3fc offset = CanvasBlockStateModel.OFFSETS.get(direction);
        int rows = instance.rows();
        int cols = instance.cols();
        int resolution = instance.resolution();
        float step = 1.0F / resolution;

        Vector3f refVertex = new Vector3f();
        Vector3f refScalerVec = new Vector3f();
        Vector3f refScalerVec2 = new Vector3f();
        Vector3f refPosVec = new Vector3f();
        template.rowVector().normalize(step, refVertex);
        template.colVector().normalize(step, refScalerVec);
        Vector3fc rowUnitVec = new Vector3f(refVertex);
        Vector3fc colUnitVec = new Vector3f(refScalerVec);

        // To handle cases where last pixel in row/col is not a full res pixel
        float clipRowScale = step - (step * rows - template.rowVector().length());
        Vector3fc clippedRowUnitVec = new Vector3f(rowUnitVec.normalize(clipRowScale, refScalerVec));

        float clipColScale = step - (step * cols - template.colVector().length());
        Vector3fc clippedColUnitVec = new Vector3f(colUnitVec.normalize(clipColScale, refScalerVec));

        BitSet visited = new BitSet(rows * cols);

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int index = instance.index(row, col);

                if (visited.get(index)) {
                    continue;
                }

                int argb = pixels.getARGB(index);
                boolean emissive = pixels.isEmissive(index);

                // all vertices with alpha < 0.1 are discarded by vanilla anyway
                if (ARGB.alphaFloat(argb) < 0.1F) {
                    visited.set(index);
                    continue;
                }


                // find adjacent quads that are the same color/emissiveness
                int extendedRow = row;
                int extendedCol = col;

                // scan to the right of the row
                for (int c = col + 1; c < cols; c++) {
                    int testIndex = instance.index(row, c);
                    if (visited.get(testIndex) || pixels.getARGB(testIndex) != argb || pixels.isEmissive(testIndex) != emissive) {
                        break;
                    }
                    else {
                        extendedCol = c;
                    }
                }
                visited.set(index, instance.index(row, extendedCol) + 1); // +1 cause exclusive

                // scan downwards with the whole row
                outer: for (int r = row + 1; r < rows; r++) {
                    for (int c = col; c <= extendedCol; c++) {
                        int testIndex = instance.index(r, c);
                        if (visited.get(testIndex) || pixels.getARGB(testIndex) != argb || pixels.isEmissive(testIndex) != emissive) {
                            // if any one pixel in the next row cannot be merged, then abort
                            break outer;
                        }
                    }

                    extendedRow = r; // whole next row can be merged yay!
                    visited.set(instance.index(r, col), instance.index(r, extendedCol) + 1); // +1 cause exclusive
                }



                int specificLightCoords = emissive ? LightCoordsUtil.FULL_BRIGHT : lightCoords;

                // set to template v0 first and offset to prevent z-fighting
                refVertex.set(template.v0()).add(offset);

                // v0
                refVertex.add(colUnitVec.mul(col, refScalerVec));
                refVertex.add(rowUnitVec.mul(row, refScalerVec));
                pose.pose().transformPosition(refVertex, refPosVec);
                builder.addVertex(refPosVec.x(), refPosVec.y(), refPosVec.z(), argb, 0, 0, overlayCoords, specificLightCoords, normal.x(), normal.y(), normal.z());

                // calculate col movement
                Vector3f colMovementVec = refScalerVec;
                int colDistance = extendedCol - col + 1;
                if (extendedCol == cols - 1) {
                    colUnitVec.mul(colDistance - 1, colMovementVec).add(clippedColUnitVec);
                }
                else {
                    colUnitVec.mul(colDistance, colMovementVec);
                }

                // calculate row movement
                Vector3f rowMovementVec = refScalerVec2;
                int rowDistance = extendedRow - row + 1;
                if (extendedRow == rows - 1) {
                    rowUnitVec.mul(rowDistance - 1, rowMovementVec).add(clippedRowUnitVec);
                }
                else {
                    rowUnitVec.mul(rowDistance, rowMovementVec);
                }


                // v1 - step col
                refVertex.add(colMovementVec);
                pose.pose().transformPosition(refVertex, refPosVec);
                builder.addVertex(refPosVec.x(), refPosVec.y(), refPosVec.z(), argb, 0, 1, overlayCoords, specificLightCoords, normal.x(), normal.y(), normal.z());

                // v2 - step row/col
                refVertex.add(rowMovementVec);
                pose.pose().transformPosition(refVertex, refPosVec);
                builder.addVertex(refPosVec.x(), refPosVec.y(), refPosVec.z(), argb, 1, 1, overlayCoords, specificLightCoords, normal.x(), normal.y(), normal.z());

                // v3 - step row (by going back on col)
                refVertex.sub(colMovementVec);
                pose.pose().transformPosition(refVertex, refPosVec);
                builder.addVertex(refPosVec.x(), refPosVec.y(), refPosVec.z(), argb, 1, 0, overlayCoords, specificLightCoords, normal.x(), normal.y(), normal.z());
            }
        }
    }
}
