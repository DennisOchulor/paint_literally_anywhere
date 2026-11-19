package io.github.dennisochulor.paint_literally_anywhere.mixin;

import io.github.dennisochulor.paint_literally_anywhere.ChunkCanvasData;
import io.github.dennisochulor.paint_literally_anywhere.item.ModComponents;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(BlockItem.class)
abstract class BlockItemMixin {

    /*
     * Can't use ItemEvents.USE_ON because if another handler returns a non-null InteractionResult,
     * then the block may not actually be placed.
     *
     * And there are no BEFORE/AFTER block place events in FAPI :(
     */
    @Inject(method = "place", at = @At("RETURN"))
    private void placePaintOnBlock(BlockPlaceContext placeContext, CallbackInfoReturnable<InteractionResult> cir) {
        if (!placeContext.getLevel().isClientSide() && cir.getReturnValue() == InteractionResult.SUCCESS) {
            ItemStack itemStack = placeContext.getItemInHand();
            BlockPos pos = placeContext.getClickedPos();

            // For some reason, ItemStack.isEmpty() can be true while the quad component is there
            // So force count to non-zero value to bypass that weirdness, then set it back
            int count = itemStack.getCount();
            itemStack.setCount(1);
            if (placeContext.getItemInHand().get(ModComponents.QUAD_INSTANCES) instanceof List<QuadInstance> quads) {
                ChunkCanvasData.addServer(placeContext.getLevel().getChunkAt(pos), pos, quads);
            }
            itemStack.setCount(count);
        }
    }
}
