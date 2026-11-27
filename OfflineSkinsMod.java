package dev.walksys.offlineskins;
import dev.walksys.offlineskins.network.SkinUploadPayload; import dev.walksys.offlineskins.server.SkinRelay; import net.fabricmc.api.ModInitializer; import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking; import net.minecraft.resources.ResourceLocation; import org.slf4j.Logger; import org.slf4j.LoggerFactory;
public final class OfflineSkinsMod implements ModInitializer {
 public static final String MOD_ID="offlineskins"; public static final Logger LOGGER=LoggerFactory.getLogger(MOD_ID);
 public static final ResourceLocation UPLOAD_ID=new ResourceLocation(MOD_ID,"skin_upload"),SYNC_ID=new ResourceLocation(MOD_ID,"skin_sync");
 public void onInitialize(){ServerPlayNetworking.registerGlobalReceiver(UPLOAD_ID,(server,player,handler,buf,responder)->{SkinUploadPayload payload=SkinUploadPayload.read(buf);server.execute(()->SkinRelay.receiveUpload(payload,player,server));});SkinRelay.registerLifecycle();LOGGER.info("Offline Skins networking initialized");}
}
