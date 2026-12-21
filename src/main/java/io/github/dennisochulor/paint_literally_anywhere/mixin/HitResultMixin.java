package io.github.dennisochulor.paint_literally_anywhere.mixin;

import io.github.dennisochulor.paint_literally_anywhere.shape.HitResultExt;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadTemplate;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(HitResult.class)
abstract class HitResultMixin implements HitResultExt {
    @Unique
    private @Nullable QuadTemplate clippedQuad;

    @Unique
    private @Nullable QuadTemplate posedQuad;

    @Override
    public @Nullable QuadTemplate pla$clippedQuad() {
        return clippedQuad;
    }

    @Override
    public void pla$setClippedQuad(QuadTemplate clippedQuad) {
        this.clippedQuad = clippedQuad;
    }

    @Override
    public @Nullable QuadTemplate pla$posedQuad() {
        return posedQuad;
    }

    @Override
    public void pla$setPosedQuad(QuadTemplate quad) {
        this.posedQuad = quad;
    }
}
