package jjk.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.logic.CharacterType;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.LivingEntity;

/**
 * Attachments do mod: {@link Profile} (raro) e {@link Vitals} (throttle de 4 ticks), em qualquer LivingEntity.
 * Persistentes, sincronizados para todos e copiados na morte. Valores imutáveis.
 */
public final class JJKAttachments {
    private JJKAttachments() {}

    public static final int SLOT_COUNT = 12;

    private static List<String> emptySlots() {
        List<String> l = new ArrayList<>(SLOT_COUNT);
        for (int i = 0; i < SLOT_COUNT; i++) l.add("");
        return Collections.unmodifiableList(l);
    }

    private static List<String> normalizeSlots(List<String> in) {
        List<String> l = new ArrayList<>(SLOT_COUNT);
        for (int i = 0; i < SLOT_COUNT; i++) {
            String s = in != null && i < in.size() ? in.get(i) : null;
            l.add(s == null ? "" : s);
        }
        return Collections.unmodifiableList(l);
    }

    // ------------------------------------------------------------------ Profile
    public record Profile(int character, int fingers, int eyeMode, int flags, int loadout, List<String> slots,
                          boolean unlockAll, Map<String, Integer> stats, Optional<GlobalPos> markPos,
                          int animId, long animStart) {

        public Profile {
            slots = normalizeSlots(slots);
            stats = stats == null ? Map.of() : Collections.unmodifiableMap(new HashMap<>(stats));
            markPos = markPos == null ? Optional.empty() : markPos;
        }

        public static final Profile DEFAULT = new Profile(0, 0, 0, 0, 0, emptySlots(), false, Map.of(),
                Optional.empty(), 0, 0L);

        public CharacterType characterType() {
            CharacterType[] v = CharacterType.values();
            return character >= 0 && character < v.length ? v[character] : CharacterType.NONE;
        }

        public Profile withCharacter(int c) { return new Profile(c, fingers, eyeMode, flags, loadout, slots, unlockAll, stats, markPos, animId, animStart); }
        public Profile withFingers(int n) { return new Profile(character, n, eyeMode, flags, loadout, slots, unlockAll, stats, markPos, animId, animStart); }
        public Profile withEyeMode(int m) { return new Profile(character, fingers, m, flags, loadout, slots, unlockAll, stats, markPos, animId, animStart); }
        public Profile withFlags(int f) { return new Profile(character, fingers, eyeMode, f, loadout, slots, unlockAll, stats, markPos, animId, animStart); }
        public Profile withLoadout(int l) { return new Profile(character, fingers, eyeMode, flags, l, slots, unlockAll, stats, markPos, animId, animStart); }
        public Profile withSlots(List<String> s) { return new Profile(character, fingers, eyeMode, flags, loadout, s, unlockAll, stats, markPos, animId, animStart); }
        public Profile withUnlockAll(boolean u) { return new Profile(character, fingers, eyeMode, flags, loadout, slots, u, stats, markPos, animId, animStart); }
        public Profile withStats(Map<String, Integer> s) { return new Profile(character, fingers, eyeMode, flags, loadout, slots, unlockAll, s, markPos, animId, animStart); }
        public Profile withMark(Optional<GlobalPos> m) { return new Profile(character, fingers, eyeMode, flags, loadout, slots, unlockAll, stats, m, animId, animStart); }
        public Profile withAnim(int id, long start) { return new Profile(character, fingers, eyeMode, flags, loadout, slots, unlockAll, stats, markPos, id, start); }

        public static final Codec<Profile> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("character", 0).forGetter(Profile::character),
                Codec.INT.optionalFieldOf("fingers", 0).forGetter(Profile::fingers),
                Codec.INT.optionalFieldOf("eye_mode", 0).forGetter(Profile::eyeMode),
                Codec.INT.optionalFieldOf("flags", 0).forGetter(Profile::flags),
                Codec.INT.optionalFieldOf("loadout", 0).forGetter(Profile::loadout),
                Codec.STRING.listOf().optionalFieldOf("slots", emptySlots()).forGetter(Profile::slots),
                Codec.BOOL.optionalFieldOf("unlock_all", false).forGetter(Profile::unlockAll),
                Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("stats", Map.of()).forGetter(Profile::stats),
                GlobalPos.CODEC.optionalFieldOf("mark").forGetter(Profile::markPos),
                Codec.INT.optionalFieldOf("anim_id", 0).forGetter(Profile::animId),
                Codec.LONG.optionalFieldOf("anim_start", 0L).forGetter(Profile::animStart)
        ).apply(i, Profile::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, Profile> STREAM_CODEC = new StreamCodec<RegistryFriendlyByteBuf, Profile>() {
            @Override
            public Profile decode(RegistryFriendlyByteBuf buf) {
                int character = buf.readVarInt();
                int fingers = buf.readVarInt();
                int eyeMode = buf.readVarInt();
                int flags = buf.readVarInt();
                int loadout = buf.readVarInt();
                int n = buf.readVarInt();
                List<String> slots = new ArrayList<>(n);
                for (int k = 0; k < n; k++) slots.add(buf.readUtf(64));
                boolean unlockAll = buf.readBoolean();
                int sn = buf.readVarInt();
                Map<String, Integer> stats = new HashMap<>();
                for (int k = 0; k < sn; k++) {
                    String key = buf.readUtf(64);
                    stats.put(key, buf.readVarInt());
                }
                Optional<GlobalPos> mark = buf.readBoolean() ? Optional.of(GlobalPos.STREAM_CODEC.decode(buf)) : Optional.empty();
                int animId = buf.readVarInt();
                long animStart = buf.readLong();
                return new Profile(character, fingers, eyeMode, flags, loadout, slots, unlockAll, stats, mark, animId, animStart);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, Profile p) {
                buf.writeVarInt(p.character());
                buf.writeVarInt(p.fingers());
                buf.writeVarInt(p.eyeMode());
                buf.writeVarInt(p.flags());
                buf.writeVarInt(p.loadout());
                buf.writeVarInt(p.slots().size());
                for (String s : p.slots()) buf.writeUtf(s, 64);
                buf.writeBoolean(p.unlockAll());
                buf.writeVarInt(p.stats().size());
                for (Map.Entry<String, Integer> e : p.stats().entrySet()) {
                    buf.writeUtf(e.getKey(), 64);
                    buf.writeVarInt(e.getValue());
                }
                buf.writeBoolean(p.markPos().isPresent());
                if (p.markPos().isPresent()) GlobalPos.STREAM_CODEC.encode(buf, p.markPos().get());
                buf.writeVarInt(p.animId());
                buf.writeLong(p.animStart());
            }
        };
    }

    // ------------------------------------------------------------------ Vitals
    public record Vitals(float energy, float domainMeter, Map<String, Long> cooldowns, long zoneUntil,
                         long surgeUntil, long awakenedUntil) {

        public Vitals {
            cooldowns = cooldowns == null ? Map.of() : Collections.unmodifiableMap(new HashMap<>(cooldowns));
        }

        public static final Vitals DEFAULT = new Vitals(0f, 0f, Map.of(), 0L, 0L, 0L);

        public static final Codec<Vitals> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("energy", 0f).forGetter(Vitals::energy),
                Codec.FLOAT.optionalFieldOf("domain_meter", 0f).forGetter(Vitals::domainMeter),
                Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("cooldowns", Map.of()).forGetter(Vitals::cooldowns),
                Codec.LONG.optionalFieldOf("zone_until", 0L).forGetter(Vitals::zoneUntil),
                Codec.LONG.optionalFieldOf("surge_until", 0L).forGetter(Vitals::surgeUntil),
                Codec.LONG.optionalFieldOf("awakened_until", 0L).forGetter(Vitals::awakenedUntil)
        ).apply(i, Vitals::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, Vitals> STREAM_CODEC = new StreamCodec<RegistryFriendlyByteBuf, Vitals>() {
            @Override
            public Vitals decode(RegistryFriendlyByteBuf buf) {
                float energy = buf.readFloat();
                float meter = buf.readFloat();
                int n = buf.readVarInt();
                Map<String, Long> cds = new HashMap<>();
                for (int k = 0; k < n; k++) {
                    String key = buf.readUtf(64);
                    cds.put(key, buf.readLong());
                }
                long zone = buf.readLong();
                long surge = buf.readLong();
                long awakened = buf.readLong();
                return new Vitals(energy, meter, cds, zone, surge, awakened);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, Vitals v) {
                buf.writeFloat(v.energy());
                buf.writeFloat(v.domainMeter());
                buf.writeVarInt(v.cooldowns().size());
                for (Map.Entry<String, Long> e : v.cooldowns().entrySet()) {
                    buf.writeUtf(e.getKey(), 64);
                    buf.writeLong(e.getValue());
                }
                buf.writeLong(v.zoneUntil());
                buf.writeLong(v.surgeUntil());
                buf.writeLong(v.awakenedUntil());
            }
        };
    }

    // ------------------------------------------------------------------ tipos
    public static final AttachmentType<Profile> PROFILE = AttachmentRegistry.<Profile>create(JJKIds.ATT_PROFILE, b -> b
            .initializer(() -> Profile.DEFAULT)
            .persistent(Profile.CODEC)
            .syncWith(Profile.STREAM_CODEC, AttachmentSyncPredicate.all())
            .copyOnDeath());

    public static final AttachmentType<Vitals> VITALS = AttachmentRegistry.<Vitals>create(JJKIds.ATT_VITALS, b -> b
            .initializer(() -> Vitals.DEFAULT)
            .persistent(Vitals.CODEC)
            .syncWith(Vitals.STREAM_CODEC, AttachmentSyncPredicate.all())
            .copyOnDeath());

    /** Valor original de NoAI de um mob paralisado (para restaurar mesmo após descarregar/recarregar). Só servidor. */
    public static final AttachmentType<Boolean> NOAI_RESTORE =
            AttachmentRegistry.createPersistent(JJKIds.id("noai_restore"), Codec.BOOL);

    // ------------------------------------------------------------------ rastreados (não-jogadores com personagem)
    private static final Set<LivingEntity> TRACKED = Collections.newSetFromMap(new WeakHashMap<>());

    /** Marca uma entidade não-jogador (boss) para receber ticks de regen/toggles/passivas. */
    public static void track(LivingEntity e) {
        if (e != null && !e.level().isClientSide()) TRACKED.add(e);
    }

    public static void untrack(LivingEntity e) {
        if (e != null) TRACKED.remove(e);
    }

    /** Cópia da lista de rastreados vivos (remove os mortos/descartados). */
    public static List<LivingEntity> tracked() {
        List<LivingEntity> out = new ArrayList<>();
        List<LivingEntity> dead = null;
        for (LivingEntity e : TRACKED) {
            if (e == null) continue;
            if (e.isRemoved() || !e.isAlive()) {
                if (dead == null) dead = new ArrayList<>();
                dead.add(e);
            } else {
                out.add(e);
            }
        }
        if (dead != null) TRACKED.removeAll(dead);
        return out;
    }

    public static void init() {
        JJKMod.LOGGER.info(JJKIds.LOG + "attachments registrados: " + PROFILE.identifier() + ", " + VITALS.identifier());
    }
}
