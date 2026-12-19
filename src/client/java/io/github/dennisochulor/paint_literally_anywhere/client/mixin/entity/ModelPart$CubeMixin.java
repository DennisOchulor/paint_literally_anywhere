package io.github.dennisochulor.paint_literally_anywhere.client.mixin.entity;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.dennisochulor.paint_literally_anywhere.client.PLAModClient;
import io.github.dennisochulor.paint_literally_anywhere.client.model.CanvasBlockStateModel;
import io.github.dennisochulor.paint_literally_anywhere.entity.EntityCanvasData;
import io.github.dennisochulor.paint_literally_anywhere.shape.PixelData;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadInstance;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadTemplate;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.BitSet;
import java.util.List;

@Mixin(ModelPart.Cube.class)
abstract class ModelPart$CubeMixin {
    @Inject(method = "compile", at = @At(value = "INVOKE", ordinal = 0, target = "Lorg/joml/Vector3f;x()F"))
    private void compile(PoseStack.Pose pose, VertexConsumer builder, int lightCoords, int overlayCoords,
                         int color, CallbackInfo ci,
                         @Local(name = "normal") Vector3f normal,
                         @Local(name = "polygon") ModelPart.Polygon polygon)
    {
        if (!PLAModClient.ENTITY_CANVAS_DATA_SCOPED_VALUE.isBound()) return;

        EntityCanvasData data = PLAModClient.ENTITY_CANVAS_DATA_SCOPED_VALUE.get();
        List<QuadInstance> instances = data.quads();
        QuadInstance matchingInstance = null;

        outer: for (QuadInstance instance : instances) {
            QuadTemplate template = instance.template();
            for (int i = 0; i < 4; i++) {
                ModelPart.Vertex pVertex = polygon.vertices()[i];
                if (!template.v(i).equals(pVertex.worldX(), pVertex.worldY(), pVertex.worldZ())) {
                    continue outer;
                }
            }

            matchingInstance = instance;
            break;
        }

        if (matchingInstance != null) {
            render(matchingInstance, builder, normal, pose.pose(), lightCoords, overlayCoords);
        }
    }

    @Unique
    private static void render(QuadInstance instance, VertexConsumer builder, Vector3f normal, Matrix4f matrix, int lightCoords, int overlayCoords) {
        PixelData pixels = instance.pixels();
        QuadTemplate template = instance.template();
        Direction direction = template.direction();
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
                matrix.transformPosition(refVertex, refPosVec);
                builder.addVertex(refPosVec.x(), refPosVec.y(),refPosVec.z(), argb, CanvasBlockStateModel.sprite().getU0(),
                        CanvasBlockStateModel.sprite().getV0(), overlayCoords, specificLightCoords, normal.x(), normal.y(), normal.z());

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
                matrix.transformPosition(refVertex, refPosVec);
                builder.addVertex(refPosVec.x(), refPosVec.y(),refPosVec.z(), argb, CanvasBlockStateModel.sprite().getU0(),
                        CanvasBlockStateModel.sprite().getV1(), overlayCoords, specificLightCoords, normal.x(), normal.y(), normal.z());

                // v2 - step row/col
                refVertex.add(rowMovementVec);
                matrix.transformPosition(refVertex, refPosVec);
                builder.addVertex(refPosVec.x(), refPosVec.y(),refPosVec.z(), argb, CanvasBlockStateModel.sprite().getU1(),
                        CanvasBlockStateModel.sprite().getV1(), overlayCoords, specificLightCoords, normal.x(), normal.y(), normal.z());

                // v3 - step row (by going back on col)
                refVertex.sub(colMovementVec);
                matrix.transformPosition(refVertex, refPosVec);
                builder.addVertex(refPosVec.x(), refPosVec.y(),refPosVec.z(), argb, CanvasBlockStateModel.sprite().getU1(),
                        CanvasBlockStateModel.sprite().getV0(), overlayCoords, specificLightCoords, normal.x(), normal.y(), normal.z());
            }
        }
    }
}
