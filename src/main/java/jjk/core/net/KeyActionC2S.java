package jjk.core.net;

import jjk.JJKIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Payload de rede do mod (ver CONTRATO.md, seção 6). */
public record KeyActionC2S(int action, boolean pressed, int mods) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<KeyActionC2S> TYPE = new CustomPacketPayload.Type<>(JJKIds.PKT_KEY_ACTION);
    public static final StreamCodec<RegistryFriendlyByteBuf, KeyActionC2S> CODEC = new StreamCodec<RegistryFriendlyByteBuf, KeyActionC2S>() {
        @Override
        public KeyActionC2S decode(RegistryFriendlyByteBuf buf) {
            return new KeyActionC2S(buf.readByte(), buf.readBoolean(), buf.readByte());
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, KeyActionC2S p) {
            buf.writeByte(p.action()); buf.writeBoolean(p.pressed()); buf.writeByte(p.mods());
        }
    };

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
