package com.example.offlineskins;

import com.example.offlineskins.network.SkinSyncPayload;
import com.example.offlineskins.network.SkinUploadPayload;
import com.example.offlineskins.server.SkinRelay;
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
        PayloadTypeRegistry.playC2S().register(SkinUploadPayload.TYPE, SkinUploadPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SkinSyncPayload.TYPE, SkinSyncPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SkinUploadPayload.TYPE, SkinRelay::receiveUpload);
        SkinRelay.registerLifecycle();
        LOGGER.info("Offline Skins common networking initialized");
    }
}
