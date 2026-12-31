package io.github.dennisochulor.paint_literally_anywhere.client.mixin.entity;

import io.github.dennisochulor.paint_literally_anywhere.entity.AvatarExt;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.PlayerModelType;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Avatar.class)
abstract class AvatarClientMixin implements AvatarExt {
    @Override
    public PlayerModelType pla$modelType() {
        Avatar avatar = (Avatar) (Object) this;

        if (avatar instanceof ClientAvatarEntity entity) {
            return entity.getSkin().model();
        }

        return PlayerModelType.WIDE;
    }
}
