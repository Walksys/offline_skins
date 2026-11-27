package dev.walksys.offlineskins.mixin.client;

import dev.walksys.offlineskins.client.SkinRegistry;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {
    @Shadow public abstract GameProfile getProfile();

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void offlineskins$applyLocalOrRelayedTextures(CallbackInfoReturnable<PlayerSkin> cir) {
        cir.setReturnValue(SkinRegistry.apply(getProfile().name(), cir.getReturnValue()));
    }
}
