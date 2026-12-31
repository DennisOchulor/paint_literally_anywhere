package io.github.dennisochulor.paint_literally_anywhere.client.mixin.entity;

import io.github.dennisochulor.paint_literally_anywhere.client.entity.EntityModelStateCache;
import io.github.dennisochulor.paint_literally_anywhere.shape.HitResultExt;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadTemplate;
import io.github.dennisochulor.paint_literally_anywhere.shape.ShapeUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

@Mixin(ProjectileUtil.class)
abstract class ProjectileUtilMixin {
    private record Result(@Nullable EntityHitResult entityHitResult, double distance) {}

    @Inject(method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
            cancellable = true, at = @At("HEAD"))
    private static void getEntityHitResult(Entity except, Vec3 from, Vec3 to, AABB box, Predicate<Entity> matching, double maxValue, CallbackInfoReturnable<EntityHitResult> cir) {
        if (!ShapeUtil.USE_ACCURATE_SHAPE.isBound()) return;

        Result result = new Result(null, Double.MAX_VALUE);
        for (Entity entity : except.level().getEntities(except, box, matching)) {
            result = clip(entity, from.toVector3f(), to.toVector3f(), result);
        }

        //noinspection DataFlowIssue - the return value is nullable anyway
        cir.setReturnValue(result.entityHitResult());
    }

    @Inject(method = "getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;ZZ)Ljava/util/Collection;",
            cancellable = true, at = @At("HEAD"))
    private static void getManyEntityHitResult(Level level, Entity source, Vec3 from, Vec3 to, AABB targetSearchArea, Predicate<Entity> matching, float entityMargin, ClipContext.Block clipType, boolean includeFromEntity, boolean projectSurfaceHitLocation, CallbackInfoReturnable<Collection<EntityHitResult>> cir) {
        if (!ShapeUtil.USE_ACCURATE_SHAPE.isBound()) return;

        Result result = new Result(null, Double.MAX_VALUE);
        for (Entity entity : source.level().getEntities(source, targetSearchArea, matching)) {
            result = clip(entity, from.toVector3f(), to.toVector3f(), result);
        }

        cir.setReturnValue(result.entityHitResult() == null ? List.of() : List.of(result.entityHitResult()));
    }



    @Unique
    private static Result clip(Entity entity, Vector3f from, Vector3f to, Result currentResult) {
        EntityHitResult entityHitResult = null;
        HitResultExt resultExt;
        double distance = Double.MAX_VALUE;
        Set<QuadTemplate> templates = ShapeUtil.getQuadTemplates(entity);
        Map<String, Matrix4f> poseMap = EntityModelStateCache.getPoses(entity.getId());

        for (QuadTemplate quad : templates) {
            Matrix4f pose = poseMap.get(quad.name());
            if (pose == null) continue; // no pose? just assume it is not rendering so no clip as well
            QuadTemplate posedQuad = quad.pose(pose);

            if (posedQuad.clip(from, to, entity) instanceof EntityHitResult result) {
                double d = from.distanceSquared(result.getLocation().toVector3f());

                if (entityHitResult == null || d < distance) {
                    entityHitResult = result;
                    resultExt = (HitResultExt) entityHitResult;
                    resultExt.pla$setClippedQuad(quad);
                    resultExt.pla$setPosedQuad(posedQuad);
                    distance = d;
                }
                else if (d == distance) {
                    // Some entity models MIGHT have two quads in exact same positions
                    // So use direction as a tie breaker

                    Entity player = ShapeUtil.USE_ACCURATE_SHAPE.get();
                    Direction xDir = Direction.getFacingAxis(player, Direction.Axis.X).getOpposite();
                    Direction yDir = Direction.getFacingAxis(player, Direction.Axis.Y).getOpposite();
                    Direction zDir = Direction.getFacingAxis(player, Direction.Axis.Z).getOpposite();
                    Direction quadDir = quad.direction();

                    if (quadDir == xDir || quadDir == yDir || quadDir == zDir) {
                        entityHitResult = result;
                        resultExt = (HitResultExt) entityHitResult;
                        resultExt.pla$setClippedQuad(quad);
                        resultExt.pla$setPosedQuad(posedQuad);
                    }
                }
            }
        }

        return distance < currentResult.distance() ? new Result(entityHitResult, distance) : currentResult;
    }
}
