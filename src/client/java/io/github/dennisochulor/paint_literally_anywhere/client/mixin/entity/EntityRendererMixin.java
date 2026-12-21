package io.github.dennisochulor.paint_literally_anywhere.client.mixin.entity;

import io.github.dennisochulor.paint_literally_anywhere.ModAttachmentTypes;
import io.github.dennisochulor.paint_literally_anywhere.client.PLAModClient;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void extractQuads(T entity, S state, float partialTicks, CallbackInfo ci) {
        var data = entity.getAttached(ModAttachmentTypes.ENTITY_CANVAS_DATA);
        if (data != null) state.setData(PLAModClient.ENTITY_RENDER_DATA_KEY, data);

        state.setData(PLAModClient.ENTITY_ID, entity.getId());
    }
}
