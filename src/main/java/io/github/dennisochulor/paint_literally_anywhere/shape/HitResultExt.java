package io.github.dennisochulor.paint_literally_anywhere.shape;

import org.jspecify.annotations.Nullable;

public interface HitResultExt {
    @Nullable QuadTemplate pla$clippedQuad();
    void pla$setClippedQuad(QuadTemplate template);
    @Nullable QuadTemplate pla$posedQuad();
    void pla$setPosedQuad(QuadTemplate template);
}
