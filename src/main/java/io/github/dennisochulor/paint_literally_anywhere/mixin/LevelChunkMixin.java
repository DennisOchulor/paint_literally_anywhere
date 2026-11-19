package io.github.dennisochulor.paint_literally_anywhere.mixin;

import io.github.dennisochulor.paint_literally_anywhere.ChunkCanvasData;
import io.github.dennisochulor.paint_literally_anywhere.block.PaintedBlockDrops;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(LevelChunk.class)
abstract class LevelChunkMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void validateNewBlockState(BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<@Nullable BlockState> cir) {
        BlockState oldState = cir.getReturnValue();

        if (oldState != null) {
            List<QuadInstance> removed = ChunkCanvasData.remove((LevelChunk) (Object) this, pos, state);

            if (!removed.isEmpty()) {
                PaintedBlockDrops.setBrokenBlock(new PaintedBlockDrops.BrokenBlock(oldState, pos, removed));
            }
        }
    }
}
