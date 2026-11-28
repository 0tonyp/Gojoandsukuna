package jjk.core.net;

import jjk.JJKIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Payload de rede do mod (ver CONTRATO.md, seção 6). */
public record ConfigS2C(String json) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ConfigS2C> TYPE = new CustomPacketPayload.Type<>(JJKIds.PKT_CONFIG_S2C);
    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigS2C> CODEC = new StreamCodec<RegistryFriendlyByteBuf, ConfigS2C>() {
        @Override
        public ConfigS2C decode(RegistryFriendlyByteBuf buf) {
            return new ConfigS2C(buf.readUtf(8192));
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, ConfigS2C p) {
            buf.writeUtf(p.json() == null ? "{}" : p.json(), 8192);
        }
    };

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
