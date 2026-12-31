package io.github.dennisochulor.paint_literally_anywhere.client.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.dennisochulor.paint_literally_anywhere.client.PLAModClient;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ModelPart.class)
abstract class ModelPartMixin {
    @WrapOperation(method = "visit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/model/geom/ModelPart$Visitor;Ljava/lang/String;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/ModelPart$Visitor;visit(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Ljava/lang/String;ILnet/minecraft/client/model/geom/ModelPart$Cube;)V"))
    private void wrapVisitWithScopedValue(ModelPart.Visitor instance, PoseStack.Pose pose, String s, int i, ModelPart.Cube cube, Operation<Void> original) {
        ScopedValue.where(PLAModClient.MODEL_PART_SCOPED_VALUE, (ModelPart) (Object) this)
                .run(() -> original.call(instance, pose, s, i, cube));
    }
}
