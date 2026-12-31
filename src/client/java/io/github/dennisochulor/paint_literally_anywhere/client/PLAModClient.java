package io.github.dennisochulor.paint_literally_anywhere.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.dennisochulor.paint_literally_anywhere.PLAMod;
import io.github.dennisochulor.paint_literally_anywhere.client.datagen.ModModelProvider;
import io.github.dennisochulor.paint_literally_anywhere.client.datagen.PaintBrushPredicates;
import io.github.dennisochulor.paint_literally_anywhere.client.debug.QuadsDebugRenderer;
import io.github.dennisochulor.paint_literally_anywhere.client.entity.EntityModelStateCache;
import io.github.dennisochulor.paint_literally_anywhere.client.model.ModModelLoadingPlugin;
import io.github.dennisochulor.paint_literally_anywhere.entity.EntityCanvasData;
import io.github.dennisochulor.paint_literally_anywhere.shape.BlockStateBaseExt;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.debug.v1.renderer.DebugRendererRegistry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public class PLAModClient implements ClientModInitializer {
    public static final RenderStateDataKey<EntityCanvasData> ENTITY_RENDER_DATA_KEY = RenderStateDataKey.create(() -> "pla:entity_render_data_key");
    public static final RenderStateDataKey<Integer> ENTITY_ID = RenderStateDataKey.create(() -> "pla:entity_id");
    public static final ScopedValue<ModelPart> MODEL_PART_SCOPED_VALUE = ScopedValue.newInstance();

    @Override
    public void onInitializeClient() {
        ModelLoadingPlugin.register(new ModModelLoadingPlugin());
        Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, RGBColorTintSource.ID, RGBColorTintSource.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, PLAMod.id("paint_opacity"), ModModelProvider.PaintOpacity.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, PLAMod.id("paint_brush_predicates"), PaintBrushPredicates.MAP_CODEC);

        ModClientNetworking.init();
        PaintBrushClientInteractions.init();

        // I hate this, necessary since diff servers may need diff cached quads
        // See ModAttachmentTypes.INACCURATE_NAMESPACES
        ClientPlayConnectionEvents.DISCONNECT.register((_, _) ->
            BuiltInRegistries.BLOCK.forEach(block ->
                    block.getStateDefinition().getPossibleStates().forEach(state ->
                            ((BlockStateBaseExt) state).pla$clearCache()
                    )
            )
        );

        // Some entities render multiple models per frame, so model poses are accumulated for one frame
        // Poses must be cleared every frame after all ticking and gizmo rendering, but before submission
        // Thus right after all extraction works
        LevelExtractionEvents.END_EXTRACTION.register(_ -> EntityModelStateCache.clearAll());

        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            DebugRendererRegistry.register(QuadsDebugRenderer.DUMMY, QuadsDebugRenderer::new);

            KeyMapping debugKey = new KeyMapping("PLA Toggle Quad Render Mode", InputConstants.KEY_N, KeyMapping.Category.DEBUG);
            KeyMappingHelper.registerKeyMapping(debugKey);

            ClientTickEvents.END_LEVEL_TICK.register(_ -> {
                if (debugKey.consumeClick()) {
                    // noinspection all - consume all additional clicks within the tick
                    while (debugKey.consumeClick()) {}
                    QuadsDebugRenderer.toggleRenderMode();
                }
            });
        }
    }
}
