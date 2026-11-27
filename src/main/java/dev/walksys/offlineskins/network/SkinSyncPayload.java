package dev.walksys.offlineskins.network;

import dev.walksys.offlineskins.OfflineSkinsMod;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SkinSyncPayload(String username, boolean cape, boolean slim, boolean remove, byte[] png) implements CustomPacketPayload {
    public static final int MAX_BYTES = SkinUploadPayload.MAX_BYTES;
    public static final Type<SkinSyncPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OfflineSkinsMod.MOD_ID, "skin_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SkinSyncPayload> CODEC = StreamCodec.of(
            (buf, value) -> {
                if (value.png.length > MAX_BYTES || (value.remove && value.png.length != 0) || (!value.remove && value.png.length == 0)) throw new IllegalArgumentException("Invalid skin/cape payload size");
                buf.writeUtf(value.username, 16);
                buf.writeBoolean(value.cape);
                buf.writeBoolean(value.slim);
                buf.writeBoolean(value.remove);
                buf.writeVarInt(value.png.length);
                buf.writeBytes(value.png);
            },
            buf -> {
                String username = buf.readUtf(16);
                boolean cape = buf.readBoolean();
                boolean slim = buf.readBoolean();
                boolean remove = buf.readBoolean();
                int length = buf.readVarInt();
                if (length < 0 || length > MAX_BYTES || length > buf.readableBytes() || (remove ? length != 0 : length == 0)) throw new DecoderException("Invalid skin/cape payload length");
                byte[] png = new byte[length];
                buf.readBytes(png);
                return new SkinSyncPayload(username, cape, slim, remove, png);
            });

    public SkinSyncPayload {
        if (username == null || username.length() > 16 || png == null || png.length > MAX_BYTES || (remove && png.length != 0) || (!remove && png.length == 0)) throw new IllegalArgumentException("Invalid skin/cape sync");
        png = png.clone();
    }
    @Override public byte[] png() { return png.clone(); }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
