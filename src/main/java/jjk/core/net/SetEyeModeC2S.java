package jjk.core.net;

import jjk.JJKIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Payload de rede do mod (ver CONTRATO.md, seção 6). */
public record SetEyeModeC2S(int mode) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SetEyeModeC2S> TYPE = new CustomPacketPayload.Type<>(JJKIds.PKT_SET_EYE_MODE);
    public static final StreamCodec<RegistryFriendlyByteBuf, SetEyeModeC2S> CODEC = new StreamCodec<RegistryFriendlyByteBuf, SetEyeModeC2S>() {
        @Override
        public SetEyeModeC2S decode(RegistryFriendlyByteBuf buf) {
            return new SetEyeModeC2S(buf.readVarInt());
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, SetEyeModeC2S p) {
            buf.writeVarInt(p.mode());
        }
    };

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
