package jjk.core.net;

import jjk.JJKIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Payload de rede do mod (ver CONTRATO.md, seção 6). */
public record SetSlotC2S(int loadout, int slot, String technique) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SetSlotC2S> TYPE = new CustomPacketPayload.Type<>(JJKIds.PKT_SET_SLOT);
    public static final StreamCodec<RegistryFriendlyByteBuf, SetSlotC2S> CODEC = new StreamCodec<RegistryFriendlyByteBuf, SetSlotC2S>() {
        @Override
        public SetSlotC2S decode(RegistryFriendlyByteBuf buf) {
            return new SetSlotC2S(buf.readVarInt(), buf.readVarInt(), buf.readUtf(64));
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, SetSlotC2S p) {
            buf.writeVarInt(p.loadout()); buf.writeVarInt(p.slot()); buf.writeUtf(p.technique() == null ? "" : p.technique(), 64);
        }
    };

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
