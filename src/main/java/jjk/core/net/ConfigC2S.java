package jjk.core.net;

import jjk.JJKIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Payload de rede do mod (ver CONTRATO.md, seção 6). */
public record ConfigC2S(String json) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ConfigC2S> TYPE = new CustomPacketPayload.Type<>(JJKIds.PKT_CONFIG_C2S);
    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigC2S> CODEC = new StreamCodec<RegistryFriendlyByteBuf, ConfigC2S>() {
        @Override
        public ConfigC2S decode(RegistryFriendlyByteBuf buf) {
            return new ConfigC2S(buf.readUtf(8192));
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, ConfigC2S p) {
            buf.writeUtf(p.json() == null ? "{}" : p.json(), 8192);
        }
    };

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
