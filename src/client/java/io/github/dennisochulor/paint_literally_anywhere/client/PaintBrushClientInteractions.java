package io.github.dennisochulor.paint_literally_anywhere.client;

import io.github.dennisochulor.paint_literally_anywhere.ChunkCanvasData;
import io.github.dennisochulor.paint_literally_anywhere.PLAMod;
import io.github.dennisochulor.paint_literally_anywhere.client.screen.PaintBrushSettingsScreen;
import io.github.dennisochulor.paint_literally_anywhere.entity.EntityCanvasData;
import io.github.dennisochulor.paint_literally_anywhere.item.ModComponents;
import io.github.dennisochulor.paint_literally_anywhere.item.ModItemIds;
import io.github.dennisochulor.paint_literally_anywhere.item.PaintBrushProperties;
import io.github.dennisochulor.paint_literally_anywhere.network.ServerboundPaintPacket;
import io.github.dennisochulor.paint_literally_anywhere.shape.HitResultExt;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadInstance;
import io.github.dennisochulor.paint_literally_anywhere.shape.QuadTemplate;
import io.github.dennisochulor.paint_literally_anywhere.shape.ShapeUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.ItemEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

public final class PaintBrushClientInteractions {
    private PaintBrushClientInteractions() {}

    private static boolean init = false;
    private static @Nullable EyedropperState eyedropperState = null;


    private record EyedropperState(PaintBrushSettingsScreen screen, ItemStack paintBrush) {}


    public static void init() {
        if (init) return;
        init = true;

        ClientPreAttackCallback.EVENT.register((_, player, _) -> {
            ItemStack itemStack = player.getMainHandItem();

            if (!itemStack.is(ModItemIds.PAINT_BRUSH)) {
                return false;
            }

            if (handleEyedropper(player, itemStack)) {
                return true;
            }

            HitResult hitResult = clipQuad(player);
            HitResultExt hitResultExt = ((HitResultExt) hitResult);
            if (hitResultExt.pla$clippedQuad() != null) {
                // clipped a quad, now tell the server with a custom packet
                ServerboundPaintPacket packet = null;
                PaintBrushProperties properties = itemStack.getOrDefault(ModComponents.PAINT_BRUSH, PaintBrushProperties.DEFAULT);

                if (hitResult instanceof BlockHitResult blockHitResult) {
                    packet = ServerboundPaintPacket.tryCreateBlock(player.level(), properties, blockHitResult);
                }
                else if (hitResult instanceof EntityHitResult entityHitResult) {
                    packet = ServerboundPaintPacket.tryCreateEntity(properties, entityHitResult);
                }

                if (packet != null) ClientPlayNetworking.send(packet);
                else {
                    PLAMod.LOGGER.warn("[CLIENT] Attempt to paint out-of-bounds index for template {}", hitResultExt.pla$clippedQuad());
                }
            }

            return true;
        });

        ItemEvents.USE.register(PaintBrushClientInteractions::onRightClick);
        ItemEvents.USE_ON.register(context -> {
            if (context.getPlayer() != null) {
                return onRightClick(context.getLevel(), context.getPlayer(), context.getHand());
            }

            return null;
        });

        AtomicInteger count = new AtomicInteger();
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            if (minecraft.player == null) return;

            ItemStack heldItem = minecraft.player.getMainHandItem();
            if (!heldItem.is(ModItemIds.PAINT_BRUSH)) {
                count.set(0);
                return;
            }

            if (eyedropperState != null) { // right clicking works too
                minecraft.player.sendOverlayMessage(Component.literal("Left click to pick color"));
                return;
            }

            if (count.getAndIncrement() == 0) {
                PaintBrushProperties properties = heldItem.getOrDefault(ModComponents.PAINT_BRUSH, PaintBrushProperties.DEFAULT);
                String text = "Size: %d   Tool: %s   Res: %d".formatted(properties.brushSize(), properties.tool().toString(), properties.resolution());
                minecraft.player.sendOverlayMessage(Component.literal(text));
            }

            if (count.get() >= 20) {
                // update every second, to give other overlay messages a chance
                count.set(0);
            }
        });
    }

    public static void useEyedropper(PaintBrushSettingsScreen settingsScreen, ItemStack paintBrush) {
        if (!paintBrush.is(ModItemIds.PAINT_BRUSH)) {
            throw new IllegalArgumentException("Passed in item stack is not a paint brush!");
        }

        eyedropperState = new EyedropperState(settingsScreen, paintBrush);
    }


    private static @Nullable InteractionResult onRightClick(Level level, Player player, InteractionHand interactionHand) {
        if (!level.isClientSide()) return null;
        if (interactionHand != InteractionHand.MAIN_HAND) return null;
        ItemStack itemStack = player.getItemInHand(interactionHand);
        if (!itemStack.is(ModItemIds.PAINT_BRUSH)) return null;

        if (handleEyedropper((LocalPlayer) player, itemStack)) return InteractionResult.CONSUME;

        Minecraft.getInstance().gui.setScreen(new PaintBrushSettingsScreen(itemStack, player));
        return InteractionResult.CONSUME;
    }

    private static boolean handleEyedropper(LocalPlayer player, ItemStack paintBrush) {
        if (eyedropperState == null) return false;
        if (eyedropperState.paintBrush() != paintBrush) {
            eyedropperState = null;
            return false;
        }

        HitResult hitResult = clipQuad(player);
        QuadTemplate template = ((HitResultExt) hitResult).pla$clippedQuad();
        if (template != null) {
            Vector3fc localHitPos;
            QuadInstance instance;
            if (hitResult instanceof BlockHitResult blockHitResult) {
                BlockPos pos = blockHitResult.getBlockPos();
                instance = ChunkCanvasData.getQuadInstance(player.level().getChunkAt(pos), pos, template);
                localHitPos = QuadTemplate.localize(hitResult.getLocation(), pos);
            }
            else if (hitResult instanceof EntityHitResult entityHitResult) {
                Entity entity = entityHitResult.getEntity();
                QuadTemplate posedTemplate = Objects.requireNonNull(((HitResultExt) hitResult).pla$posedQuad());
                localHitPos = QuadTemplate.localize(entityHitResult.getLocation(), entity);
                instance = EntityCanvasData.getQuadInstance(entity, template);

                if (instance != null) {
                    instance = new QuadInstance(posedTemplate, instance.rows(), instance.cols(), instance.resolution(), instance.pixels());
                }

            }
            else {
                throw new IllegalStateException();
            }


            int argb;
            boolean emissive;

            if (instance != null) {
                int index = instance.getHitIndex(localHitPos);
                argb = instance.pixels().getARGB(index);
                emissive = instance.pixels().isEmissive(index);
            }
            else {
                argb = PaintBrushProperties.EMPTY_COLOR;
                emissive = false;
            }

            eyedropperState.screen().setColorFromEyedropper(argb, emissive);
            eyedropperState = null;
        }

        return true;
    }

    private static HitResult clipQuad(LocalPlayer player) {
        return ScopedValue.where(ShapeUtil.USE_ACCURATE_SHAPE, player).call(() -> {
            return player.raycastHitResult(1.0F, Objects.requireNonNull(Minecraft.getInstance().getCameraEntity()));
        });
    }
}
