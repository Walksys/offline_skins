package com.example.offlineskins.network;

import com.example.offlineskins.OfflineSkinsMod;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SkinSyncPayload(String username, boolean cape, boolean slim, byte[] png) implements CustomPacketPayload {
    public static final int MAX_BYTES = SkinUploadPayload.MAX_BYTES;
    public static final Type<SkinSyncPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(OfflineSkinsMod.MOD_ID, "skin_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SkinSyncPayload> CODEC = StreamCodec.of(
            (buf, value) -> {
                if (value.png.length > MAX_BYTES) throw new IllegalArgumentException("Skin/cape exceeds payload limit");
                buf.writeUtf(value.username, 16);
                buf.writeBoolean(value.cape);
                buf.writeBoolean(value.slim);
                buf.writeVarInt(value.png.length);
                buf.writeBytes(value.png);
            },
            buf -> {
                String username = buf.readUtf(16);
                boolean cape = buf.readBoolean();
                boolean slim = buf.readBoolean();
                int length = buf.readVarInt();
                if (length < 1 || length > MAX_BYTES || length > buf.readableBytes()) throw new DecoderException("Invalid skin/cape payload length");
                byte[] png = new byte[length];
                buf.readBytes(png);
                return new SkinSyncPayload(username, cape, slim, png);
            });

    public SkinSyncPayload {
        if (username == null || username.length() > 16 || png == null || png.length > MAX_BYTES) throw new IllegalArgumentException("Invalid skin/cape sync");
        png = png.clone();
    }
    @Override public byte[] png() { return png.clone(); }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
