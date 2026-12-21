package io.github.dennisochulor.paint_literally_anywhere.client.mixin.entity;

import com.google.common.collect.ImmutableMap;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.dennisochulor.paint_literally_anywhere.client.PLAModClient;
import io.github.dennisochulor.paint_literally_anywhere.client.entity.EntityModelStateCache;
import io.github.dennisochulor.paint_literally_anywhere.entity.EntityCanvasData;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Objects;

@Mixin(ModelFeatureRenderer.class)
abstract class ModelFeatureRendererMixin {
    @WrapOperation(method = "prepareModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private <S> void setScopedValue(Model<?> instance, PoseStack poseStack, VertexConsumer buffer,
                                int lightCoords, int overlayCoords, int color, Operation<Void> original,
                                @Local(argsOnly = true, name = "submit") ModelFeatureRenderer.Submit<S> submit)
    {
        if (submit.state() instanceof EntityRenderState entityRenderState) {
            EntityCanvasData data = entityRenderState.getData(PLAModClient.ENTITY_RENDER_DATA_KEY);
            if (data != null) {
                ScopedValue.where(PLAModClient.ENTITY_CANVAS_DATA_SCOPED_VALUE, data).run(() -> {
                    original.call(instance, poseStack, buffer, lightCoords, overlayCoords, color);
                });
            }
            else original.call(instance, poseStack, buffer, lightCoords, overlayCoords, color);

            // Fill the entity pose cache
            int entityId = Objects.requireNonNull(entityRenderState.getData(PLAModClient.ENTITY_ID));
            var map = ImmutableMap.<String, PoseStack.Pose>builder();
            instance.root().visit(poseStack, (pose, partPath, _, _) -> {
                PoseStack.Pose copy = pose.copy();
                map.put(partPath, copy);
            });
            EntityModelStateCache.setPoses(entityId, map.buildKeepingLast());
        }
        else original.call(instance, poseStack, buffer, lightCoords, overlayCoords, color);
    }
}
