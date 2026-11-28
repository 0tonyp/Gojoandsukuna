package jjk.core.net;

import jjk.JJKIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Payload de rede do mod (ver CONTRATO.md, seção 6). */
public record UseDirectC2S(String technique) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<UseDirectC2S> TYPE = new CustomPacketPayload.Type<>(JJKIds.PKT_USE_DIRECT);
    public static final StreamCodec<RegistryFriendlyByteBuf, UseDirectC2S> CODEC = new StreamCodec<RegistryFriendlyByteBuf, UseDirectC2S>() {
        @Override
        public UseDirectC2S decode(RegistryFriendlyByteBuf buf) {
            return new UseDirectC2S(buf.readUtf(64));
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, UseDirectC2S p) {
            buf.writeUtf(p.technique() == null ? "" : p.technique(), 64);
        }
    };

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
