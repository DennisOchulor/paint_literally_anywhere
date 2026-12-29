package io.github.dennisochulor.paint_literally_anywhere.client.mixin.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.dennisochulor.paint_literally_anywhere.client.PLAModClient;
import io.github.dennisochulor.paint_literally_anywhere.client.entity.EntityModelStateCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {
    @Inject(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"))
    private <S extends EntityRenderState> void capturePose(S renderState, CameraRenderState camera, double x, double y, double z, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CallbackInfo ci) {
        // Capture the current pose matrix right before the specific renderers do their thing, in inverted form
        int entityId = Objects.requireNonNull(renderState.getData(PLAModClient.ENTITY_ID));
        EntityModelStateCache.setInvert(entityId, new Matrix4f(poseStack.last().pose()).invert());
    }
}
