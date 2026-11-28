package jjk.core.net;

import jjk.JJKIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Payload de rede do mod (ver CONTRATO.md, seção 6). */
public record ScreenFxS2C(int fxType, float intensity, int ticks) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ScreenFxS2C> TYPE = new CustomPacketPayload.Type<>(JJKIds.PKT_SCREEN_FX);
    public static final StreamCodec<RegistryFriendlyByteBuf, ScreenFxS2C> CODEC = new StreamCodec<RegistryFriendlyByteBuf, ScreenFxS2C>() {
        @Override
        public ScreenFxS2C decode(RegistryFriendlyByteBuf buf) {
            return new ScreenFxS2C(buf.readVarInt(), buf.readFloat(), buf.readVarInt());
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, ScreenFxS2C p) {
            buf.writeVarInt(p.fxType()); buf.writeFloat(p.intensity()); buf.writeVarInt(p.ticks());
        }
    };

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
