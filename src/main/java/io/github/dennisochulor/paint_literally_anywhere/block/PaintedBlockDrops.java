package io.github.dennisochulor.paint_literally_anywhere.block;

import io.github.dennisochulor.paint_literally_anywhere.ChunkCanvasData;
import io.github.dennisochulor.paint_literally_anywhere.item.ModComponents;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadInstance;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerPickItemEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class PaintedBlockDrops {
    private PaintedBlockDrops() {}

    public record BrokenBlock(BlockState state, BlockPos pos, List<QuadInstance> quads) {}

    private static boolean init = false;
    private static final List<BrokenBlock> brokenBlocks = new ArrayList<>();

    public static void init() {
        if (init) return;
        init = true;

        lootTable();
        pickBlock();
    }

    public static void setBrokenBlock(BrokenBlock brokenBlock) {
        brokenBlocks.add(brokenBlock);
    }

    private static void pickBlock() {
        PlayerPickItemEvents.BLOCK.register(((player, pos, state, requestIncludeData) -> {
            List<QuadInstance> quads = ChunkCanvasData.getQuadInstances(player.level(), pos);

            if (!quads.isEmpty()) {
                ItemStack itemStack = state.getCloneItemStack(player.level(), pos, requestIncludeData);
                itemStack.set(ModComponents.QUAD_INSTANCES, List.copyOf(quads));
                return itemStack;
            }

            return null;
        }));
    }

    private static void lootTable() {
        LootTableEvents.MODIFY_DROPS.register((holder, context, drops) -> {
            if (brokenBlocks.isEmpty() || drops.isEmpty()) {
                return;
            }

            if (!holder.is(key -> key.identifier().getPath().startsWith("blocks/"))) {
                return;
            }

            Vec3 vec = context.getOptional(LootContextParams.ORIGIN);
            if (vec == null) {
                return;
            }

            // Only handle it if the pos matches
            BrokenBlock block = null;
            var iterator = brokenBlocks.listIterator();
            while (iterator.hasNext()) {
                BrokenBlock b = iterator.next();
                if (BlockPos.containing(vec).equals(b.pos)) {
                    block = b;
                    iterator.remove();
                    break;
                }
            }

            if (block == null) {
                return;
            }

            ItemInstance tool = context.getOptional(LootContextParams.TOOL);
            if (tool == null) {
                return;
            }

            boolean silkTouch = tool.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).keySet().stream()
                    .anyMatch(enchantmentHolder -> enchantmentHolder.is(Enchantments.SILK_TOUCH));
            if (!silkTouch) {
                return;
            }

            for (ItemStack drop : drops) {
                if (drop.is(block.state.getBlock().asItem())) {
                    drop.set(ModComponents.QUAD_INSTANCES, block.quads);
                    break;
                }
            }
        });

        // reset broken blocks at end of every tick
        ServerTickEvents.END_SERVER_TICK.register(_ -> brokenBlocks.clear());
    }
}
