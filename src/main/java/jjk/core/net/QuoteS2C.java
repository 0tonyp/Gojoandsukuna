package jjk.core.net;

import jjk.JJKIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Payload de rede do mod (ver CONTRATO.md, seção 6). */
public record QuoteS2C(int speakerId, String langKey, int style) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<QuoteS2C> TYPE = new CustomPacketPayload.Type<>(JJKIds.PKT_QUOTE);
    public static final StreamCodec<RegistryFriendlyByteBuf, QuoteS2C> CODEC = new StreamCodec<RegistryFriendlyByteBuf, QuoteS2C>() {
        @Override
        public QuoteS2C decode(RegistryFriendlyByteBuf buf) {
            return new QuoteS2C(buf.readVarInt(), buf.readUtf(128), buf.readVarInt());
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, QuoteS2C p) {
            buf.writeVarInt(p.speakerId()); buf.writeUtf(p.langKey() == null ? "" : p.langKey(), 128); buf.writeVarInt(p.style());
        }
    };

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
