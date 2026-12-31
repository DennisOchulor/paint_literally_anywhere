package io.github.dennisochulor.paint_literally_anywhere.client.mixin.entity;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.dennisochulor.paint_literally_anywhere.PLAMod;
import io.github.dennisochulor.paint_literally_anywhere.client.PLAModClient;
import io.github.dennisochulor.paint_literally_anywhere.client.entity.EntityCanvasRenderer;
import io.github.dennisochulor.paint_literally_anywhere.client.entity.EntityModelStateCache;
import io.github.dennisochulor.paint_literally_anywhere.entity.EntityCanvasData;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

@Mixin(ModelFeatureRenderer.class)
abstract class ModelFeatureRendererMixin<Submit extends SubmitNode> extends RenderTypeFeatureRenderer<Submit> {
    @Shadow @Final
    private PoseStack poseStack;

    @Unique
    private static final RenderType RENDER_TYPE = RenderType.create("pla:entity_paint",
            RenderSetup.builder(stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.TRANSLUCENT_CULL, stage)))
                .withTexture("Sampler0", PLAMod.id("textures/block/canvas.png"))
                .useLightmap()
                .useOverlay()
                .affectsCrumbling()
                .sortOnUpload()
                .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                .createRenderSetup()
        );

    @Inject(method = "prepareModel", at = @At("TAIL"))
    private <S> void collectPosesAndRender(ModelFeatureRenderer.Submit<S> submit, CallbackInfo ci) {
        if (submit.state() instanceof EntityRenderState entityRenderState) {
            EntityCanvasData data = entityRenderState.getData(PLAModClient.ENTITY_RENDER_DATA_KEY);
            boolean hasPaint = data != null;

            // Fill the entity pose cache
            int entityId = Objects.requireNonNull(entityRenderState.getData(PLAModClient.ENTITY_ID));
            Matrix4f invertMatrix = EntityModelStateCache.getInvert(entityId);

            var invertedMap = ImmutableMap.<String, Matrix4f>builder();
            var nonInvertedMap = ImmutableMap.<String, PoseStack.Pose>builder();
            submit.model().root().visit(this.poseStack, (pose, partPath, _, _) -> {
                ModelPart modelPart = PLAModClient.MODEL_PART_SCOPED_VALUE.get();

                if (!modelPart.visible || modelPart.skipDraw) return;
                if (hasPaint) nonInvertedMap.put(partPath, pose.copy());

                // Remove the camera-specific transforms
                Matrix4f copy = new Matrix4f(pose.pose());
                invertMatrix.mul(copy, copy);
                invertedMap.put(partPath, copy);
            });
            EntityModelStateCache.addPoses(entityId, invertedMap.buildKeepingLast());

            if (hasPaint) {
                var map = nonInvertedMap.buildKeepingLast();
                data.quads().forEach(quad -> {
                    PoseStack.Pose pose = map.get(quad.template().name());
                    // if pose == null, then the model does not have this quad
                    // can happen on PlayerCapeModel
                    if (pose != null) {
                        EntityCanvasRenderer.renderPaint(quad, this.getVertexBuilder(RENDER_TYPE), submit, pose);
                    }
                });
            }
        }
    }
}
