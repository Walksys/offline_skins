package dev.walksys.offlineskins.mixin.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Options.class)
public interface OptionsAccessor {
    @Accessor("keyMappings")
    KeyMapping[] offlineskins$getKeyMappings();

    @Mutable
    @Accessor("keyMappings")
    void offlineskins$setKeyMappings(KeyMapping[] keyMappings);
}
