package dev.walksys.offlineskins.mixin.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(SkinTextureDownloader.class)
public interface SkinTextureDownloaderAccessor {
    @Invoker("processLegacySkin")
    static NativeImage offlineskins$processLegacySkin(NativeImage image, String model) {
        throw new AssertionError("Mixin invoker was not transformed");
    }
}
