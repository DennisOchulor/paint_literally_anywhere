package io.github.dennisochulor.paint_literally_anywhere.mixin.entity;

import com.mojang.authlib.services.ProfileResult;
import io.github.dennisochulor.paint_literally_anywhere.entity.AvatarExt;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.PlayerModelType;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.Objects;

@Mixin(Avatar.class)
// Dedicated server only mixin
abstract class AvatarDedicatedServerMixin implements AvatarExt {
    @Unique
    private @Nullable PlayerModelType playerModelType = null;

    @Override
    public PlayerModelType pla$modelType() {
        if (playerModelType != null) return playerModelType;
        else {
            Util.nonCriticalIoPool().execute(() -> {
                Avatar avatar = (Avatar) (Object) this;
                MinecraftServer server = Objects.requireNonNull(avatar.level().getServer());
                ProfileResult profileResult = server.services().sessionService().fetchProfile(avatar.getUUID(), false);
                if (profileResult == null) {
                    playerModelType = PlayerModelType.WIDE;
                    return;
                }

                var textures = server.services().sessionService().getTextures(profileResult.profile());
                if (textures.skin() == null) {
                    playerModelType = PlayerModelType.WIDE;
                    return;
                }

                playerModelType = PlayerModelType.byLegacyServicesName(textures.skin().getMetadata("model"));
            });

            // while we don't have an answer yet...
            return PlayerModelType.WIDE;
        }
    }
}
