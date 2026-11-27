package dev.walksys.offlineskins;

import dev.walksys.offlineskins.network.SkinSyncPayload;
import dev.walksys.offlineskins.network.SkinUploadPayload;
import dev.walksys.offlineskins.server.SkinRelay;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OfflineSkinsMod implements ModInitializer {
    public static final String MOD_ID = "offlineskins";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(SkinUploadPayload.TYPE, SkinUploadPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SkinSyncPayload.TYPE, SkinSyncPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SkinUploadPayload.TYPE, SkinRelay::receiveUpload);
        SkinRelay.registerLifecycle();
        LOGGER.info("Offline Skins common networking initialized");
    }
}
