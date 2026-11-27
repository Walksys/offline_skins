package dev.walksys.offlineskins.mixin.client;
import dev.walksys.offlineskins.client.SkinRegistry;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {
 @Shadow public abstract GameProfile getProfile();
 @Inject(method="getSkinLocation",at=@At("RETURN"),cancellable=true) private void offlineSkins$skin(CallbackInfoReturnable<ResourceLocation> cir){cir.setReturnValue(SkinRegistry.texture(getProfile().getName(),false,cir.getReturnValue()));}
 @Inject(method="getCapeLocation",at=@At("RETURN"),cancellable=true) private void offlineSkins$cape(CallbackInfoReturnable<ResourceLocation> cir){cir.setReturnValue(SkinRegistry.texture(getProfile().getName(),true,cir.getReturnValue()));}
 @Inject(method="getModelName",at=@At("RETURN"),cancellable=true) private void offlineSkins$model(CallbackInfoReturnable<String> cir){cir.setReturnValue(SkinRegistry.model(getProfile().getName(),cir.getReturnValue()));}
}
