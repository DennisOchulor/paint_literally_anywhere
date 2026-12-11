package io.github.dennisochulor.paint_literally_anywhere.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.math.Quadrant;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.CuboidRotation;
import net.minecraft.client.resources.model.cuboid.ItemModelGenerator;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemModelGenerator.class)
abstract class ItemModelGeneratorMixin {
    @WrapOperation(method = "bakeExtrudedSprite", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/cuboid/FaceBakery;bakeQuad(Lnet/minecraft/client/resources/model/ModelBaker$Interner;Lorg/joml/Vector3fc;Lorg/joml/Vector3fc;Lnet/minecraft/client/resources/model/cuboid/CuboidFace$UVs;Lcom/mojang/math/Quadrant;Lnet/minecraft/client/resources/model/geometry/BakedQuad$MaterialInfo;Lnet/minecraft/core/Direction;Lnet/minecraft/client/renderer/block/dispatch/ModelState;Lnet/minecraft/client/resources/model/cuboid/CuboidRotation;)Lnet/minecraft/client/resources/model/geometry/BakedQuad;"))
    private static BakedQuad applyLayerOffsets(ModelBaker.Interner interner, Vector3fc from, Vector3fc to, CuboidFace.UVs uvs, Quadrant uvRotation,
                                               BakedQuad.MaterialInfo materialInfo, Direction facing, ModelState modelState,
                                               CuboidRotation elementRotation, Operation<BakedQuad> original,
                                               @Local(name = "layerIndex", argsOnly = true) int layerIndex)
    {
        // Since 26.4, Mojang added side face offsets to item model generation code to fix z-fighting on armor trims
        // ...which causes z-fighting/model gaps on PLA item models
        // So for PLA items add front/back face offsets too
        if (materialInfo.sprite().contents().name().getNamespace().equals("paint_literally_anywhere")) {
            Vector3f from_ = new Vector3f(from);
            Vector3f to_ = new Vector3f(to);
            float layerOffset = 0.01F * layerIndex;

            from_.x -= facing.getStepX() * layerOffset;
            from_.y -= facing.getStepY() * layerOffset;
            from_.z -= layerOffset;
            to_.x -= facing.getStepX() * layerOffset;
            to_.y -= facing.getStepY() * layerOffset;
            to_.z += layerOffset;

            return original.call(interner, from_, to_, uvs, uvRotation, materialInfo, facing, modelState, elementRotation);
        }

        return original.call(interner, from, to, uvs, uvRotation, materialInfo, facing, modelState, elementRotation);
    }
}
