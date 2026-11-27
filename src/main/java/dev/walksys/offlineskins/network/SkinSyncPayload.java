package dev.walksys.offlineskins.network;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
public record SkinSyncPayload(String username, boolean cape, boolean slim, boolean remove, byte[] png) {
 public static final int MAX_BYTES=64*1024;
 public SkinSyncPayload {
  if(username==null||username.length()>16||png==null||png.length>MAX_BYTES||(remove&&png.length!=0)||(!remove&&png.length==0)) throw new IllegalArgumentException("Invalid skin/cape payload"); png=png.clone();
 }
 @Override public byte[] png(){return png.clone();}
 public static void write(FriendlyByteBuf b,SkinSyncPayload v){b.writeUtf(v.username,16);b.writeBoolean(v.cape);b.writeBoolean(v.slim);b.writeBoolean(v.remove);b.writeVarInt(v.png.length);b.writeBytes(v.png);}
 public static SkinSyncPayload read(FriendlyByteBuf b){String u=b.readUtf(16);boolean c=b.readBoolean(),s=b.readBoolean(),r=b.readBoolean();int n=b.readVarInt();if(n<0||n>MAX_BYTES||n>b.readableBytes()||(r?n!=0:n==0))throw new DecoderException("Invalid skin/cape payload length");byte[] p=new byte[n];b.readBytes(p);return new SkinSyncPayload(u,c,s,r,p);}
}
