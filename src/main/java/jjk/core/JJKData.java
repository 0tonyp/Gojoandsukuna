package jjk.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.JJKAttachments.Profile;
import jjk.core.JJKAttachments.Vitals;
import jjk.logic.CharacterType;
import jjk.logic.EnergyMath;
import jjk.logic.FingerProgression;
import jjk.logic.Specs;
import jjk.logic.TechniqueSpec;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * API estática do modelo de dados (funciona nos dois lados; setters só no servidor).
 * Vitals "vivo" fica num cache de servidor por entidade e só vira attachment (sync) no máx. a cada 4 ticks.
 */
public final class JJKData {
    private JJKData() {}

    public static final int ZONE_TICKS = 600, SURGE_TICKS = 600, AWAKENED_TICKS = 400, EXHAUSTED_TICKS = 100;
    private static final int SYNC_INTERVAL = 4;

    /** Estado vivo de servidor (não sincronizado até o flush). */
    static final class Live {
        float energy;
        float domainMeter;
        final HashMap<String, Long> cooldowns = new HashMap<>();
        long zoneUntil, surgeUntil, awakenedUntil;
        long exhaustedUntil, paralyzedUntil;
        boolean dirty;
        long lastSync = Long.MIN_VALUE / 2;

        Live(Vitals v) {
            energy = v.energy();
            domainMeter = v.domainMeter();
            cooldowns.putAll(v.cooldowns());
            zoneUntil = v.zoneUntil();
            surgeUntil = v.surgeUntil();
            awakenedUntil = v.awakenedUntil();
        }
    }

    private static final Map<LivingEntity, Live> LIVE = new WeakHashMap<>();

    // ------------------------------------------------------------------ base
    private static boolean server(LivingEntity e) {
        return e != null && !e.level().isClientSide();
    }

    private static long now(LivingEntity e) {
        return e.level().getGameTime();
    }

    private static Profile profile(LivingEntity e) {
        if (e == null) return Profile.DEFAULT;
        Profile p = e.getAttachedOrElse(JJKAttachments.PROFILE, Profile.DEFAULT);
        return p == null ? Profile.DEFAULT : p;
    }

    private static void put(LivingEntity e, Profile p) {
        if (server(e)) e.setAttached(JJKAttachments.PROFILE, p);
    }

    private static Vitals vitals(LivingEntity e) {
        if (e == null) return Vitals.DEFAULT;
        Vitals v = e.getAttachedOrElse(JJKAttachments.VITALS, Vitals.DEFAULT);
        return v == null ? Vitals.DEFAULT : v;
    }

    private static Live live(LivingEntity e) {
        Live l = LIVE.get(e);
        if (l == null) {
            l = new Live(vitals(e));
            LIVE.put(e, l);
        }
        return l;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    // ------------------------------------------------------------------ personagem / dedos
    public static CharacterType character(LivingEntity e) {
        return profile(e).characterType();
    }

    public static boolean isJJK(LivingEntity e) {
        return e != null && profile(e).character() != CharacterType.NONE.ordinal() && character(e) != CharacterType.GENERAL;
    }

    public static void setCharacter(LivingEntity e, CharacterType c) {
        if (!server(e)) return;
        if (c == null || c == CharacterType.GENERAL) c = CharacterType.NONE;
        if (c == CharacterType.NONE) {
            reset(e);
            return;
        }
        cleanupRuntime(e);
        Profile old = profile(e);
        int fingers = old.fingers();
        if (c == CharacterType.SUKUNA && fingers <= 0) fingers = 1;
        List<String> slots = new ArrayList<>();
        for (String s : Specs.defaultLoadout(c)) slots.add(s);
        Profile p = new Profile(c.ordinal(), fingers, old.eyeMode(), 0, 0, slots, old.unlockAll(), old.stats(),
                old.markPos(), JJKIds.ANIM_NONE, 0L);
        put(e, p);
        Live l = live(e);
        l.energy = EnergyMath.maxEnergy(c, fingers);
        l.domainMeter = 0f;
        l.cooldowns.clear();
        l.zoneUntil = l.surgeUntil = l.awakenedUntil = l.exhaustedUntil = l.paralyzedUntil = 0L;
        l.dirty = true;
        flush(e, l);
        if (!(e instanceof Player)) JJKAttachments.track(e);
    }

    public static int fingers(LivingEntity e) {
        return profile(e).fingers();
    }

    public static void setFingers(LivingEntity e, int n) {
        if (!server(e)) return;
        n = clamp(n, 0, 20);
        Profile p = profile(e);
        if (p.fingers() == n) return;
        put(e, p.withFingers(n));
        Live l = live(e);
        float max = maxEnergy(e);
        if (l.energy > max) l.energy = max;
        l.dirty = true;
    }

    // ------------------------------------------------------------------ energia
    public static float energy(LivingEntity e) {
        if (e == null) return 0f;
        if (server(e)) {
            if (!isJJK(e)) return 0f;
            return live(e).energy;
        }
        return vitals(e).energy();
    }

    public static float maxEnergy(LivingEntity e) {
        Profile p = profile(e);
        return EnergyMath.maxEnergy(p.characterType(), p.fingers());
    }

    public static void setEnergy(LivingEntity e, float v) {
        if (!server(e) || !isJJK(e)) return;
        Live l = live(e);
        float max = maxEnergy(e);
        if (Float.isNaN(v)) v = 0f;
        v = Math.max(0f, Math.min(max, v));
        if (v == l.energy) return;
        boolean hadEnergy = l.energy > 0.0001f;
        l.energy = v;
        l.dirty = true;
        if (v <= 0.0001f && hadEnergy && !flag(e, JJKIds.FLAG_AWAKENED)) setFlag(e, JJKIds.FLAG_EXHAUSTED, true);
    }

    public static void addEnergy(LivingEntity e, float delta) {
        if (!server(e) || delta == 0f) return;
        setEnergy(e, energy(e) + delta);
    }

    public static boolean drain(LivingEntity e, float amount) {
        if (!server(e)) return false;
        if (amount <= 0f) return true;
        if (flag(e, JJKIds.FLAG_AWAKENED)) return true;
        if (!isJJK(e)) return false;
        float cur = energy(e);
        if (cur + 0.0001f < amount) return false;
        setEnergy(e, cur - amount);
        return true;
    }

    // ------------------------------------------------------------------ medidor de domínio
    public static float domainMeter(LivingEntity e) {
        if (e == null) return 0f;
        if (server(e)) {
            if (!isJJK(e)) return 0f;
            return live(e).domainMeter;
        }
        return vitals(e).domainMeter();
    }

    public static void addDomainMeter(LivingEntity e, float delta) {
        if (!server(e) || !isJJK(e) || delta == 0f || Float.isNaN(delta)) return;
        Live l = live(e);
        float v = Math.max(0f, Math.min(100f, l.domainMeter + delta));
        if (v == l.domainMeter) return;
        l.domainMeter = v;
        l.dirty = true;
    }

    // ------------------------------------------------------------------ flags
    public static boolean flag(LivingEntity e, int flagBit) {
        return e != null && (profile(e).flags() & flagBit) != 0;
    }

    public static void setFlag(LivingEntity e, int flagBit, boolean on) {
        if (!server(e) || flagBit == 0) return;
        Profile p = profile(e);
        boolean was = (p.flags() & flagBit) != 0;
        long now = now(e);
        Live l = live(e);
        if ((flagBit & JJKIds.FLAG_ZONE) != 0) { l.zoneUntil = on ? now + ZONE_TICKS : 0L; l.dirty = true; }
        if ((flagBit & JJKIds.FLAG_SURGE) != 0) { l.surgeUntil = on ? now + SURGE_TICKS : 0L; l.dirty = true; }
        if ((flagBit & JJKIds.FLAG_AWAKENED) != 0) { l.awakenedUntil = on ? now + AWAKENED_TICKS : 0L; l.dirty = true; }
        if ((flagBit & JJKIds.FLAG_EXHAUSTED) != 0) l.exhaustedUntil = on ? now + EXHAUSTED_TICKS : 0L;
        if ((flagBit & JJKIds.FLAG_PARALYZED) != 0 && !on) l.paralyzedUntil = 0L;
        if (was == on) return;
        put(e, p.withFlags(on ? (p.flags() | flagBit) : (p.flags() & ~flagBit)));
        if (on && (flagBit & JJKIds.FLAG_EXHAUSTED) != 0 && e.level() instanceof ServerLevel sl) {
            try {
                FX.sound(sl, e.position(), "exhausted", 1f, 1f);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "som de exaustão", t);
            }
        }
    }

    /** Combat.paralyze: liga FLAG_PARALYZED até o gameTime dado (o tick de timers desliga). */
    static void paralyzeUntil(LivingEntity e, long until) {
        if (!server(e)) return;
        Live l = live(e);
        l.paralyzedUntil = Math.max(l.paralyzedUntil, until);
        setFlag(e, JJKIds.FLAG_PARALYZED, true);
    }

    /** JJKEvents: expira Zona/Surto/Despertar/Exaustão/Paralisia. */
    static void tickTimers(LivingEntity e) {
        if (!server(e)) return;
        int f = profile(e).flags();
        if ((f & (JJKIds.FLAG_ZONE | JJKIds.FLAG_SURGE | JJKIds.FLAG_AWAKENED | JJKIds.FLAG_EXHAUSTED | JJKIds.FLAG_PARALYZED)) == 0) return;
        Live l = live(e);
        long now = now(e);
        if ((f & JJKIds.FLAG_ZONE) != 0 && now >= l.zoneUntil) setFlag(e, JJKIds.FLAG_ZONE, false);
        if ((f & JJKIds.FLAG_SURGE) != 0 && now >= l.surgeUntil) setFlag(e, JJKIds.FLAG_SURGE, false);
        if ((f & JJKIds.FLAG_AWAKENED) != 0 && now >= l.awakenedUntil) setFlag(e, JJKIds.FLAG_AWAKENED, false);
        if ((f & JJKIds.FLAG_EXHAUSTED) != 0 && now >= l.exhaustedUntil) setFlag(e, JJKIds.FLAG_EXHAUSTED, false);
        if ((f & JJKIds.FLAG_PARALYZED) != 0 && now >= l.paralyzedUntil) setFlag(e, JJKIds.FLAG_PARALYZED, false);
    }

    // ------------------------------------------------------------------ olhos / loadout / slots
    public static int eyeMode(LivingEntity e) {
        return profile(e).eyeMode();
    }

    public static void setEyeMode(LivingEntity e, int mode) {
        if (!server(e)) return;
        mode = clamp(mode, JJKIds.EYE_BLINDFOLD, JJKIds.EYE_UNCOVERED);
        Profile p = profile(e);
        if (p.eyeMode() != mode) put(e, p.withEyeMode(mode));
    }

    public static int loadout(LivingEntity e) {
        return clamp(profile(e).loadout(), 0, 2);
    }

    public static void setLoadout(LivingEntity e, int index) {
        if (!server(e)) return;
        index = clamp(index, 0, 2);
        Profile p = profile(e);
        if (p.loadout() != index) put(e, p.withLoadout(index));
    }

    public static String slot(LivingEntity e, int loadout, int slot) {
        if (loadout < 0 || loadout > 2 || slot < 0 || slot > 3) return "";
        List<String> s = profile(e).slots();
        int i = loadout * 4 + slot;
        String v = i < s.size() ? s.get(i) : "";
        return v == null ? "" : v;
    }

    public static void setSlot(LivingEntity e, int loadout, int slot, String id) {
        if (!server(e) || loadout < 0 || loadout > 2 || slot < 0 || slot > 3) return;
        Profile p = profile(e);
        List<String> s = new ArrayList<>(p.slots());
        while (s.size() < JJKAttachments.SLOT_COUNT) s.add("");
        s.set(loadout * 4 + slot, id == null ? "" : id);
        put(e, p.withSlots(s));
    }

    // ------------------------------------------------------------------ cooldowns
    public static int cooldownLeft(LivingEntity e, String id) {
        if (e == null || id == null) return 0;
        Long end;
        if (server(e)) {
            Live l = LIVE.get(e);
            end = l != null ? l.cooldowns.get(id) : vitals(e).cooldowns().get(id);
        } else {
            end = vitals(e).cooldowns().get(id);
        }
        if (end == null) return 0;
        long left = end - now(e);
        return left <= 0 ? 0 : (int) Math.min(Integer.MAX_VALUE, left);
    }

    public static void setCooldown(LivingEntity e, String id, int ticks) {
        if (!server(e) || id == null || id.isEmpty()) return;
        Live l = live(e);
        if (ticks <= 0) {
            if (l.cooldowns.remove(id) != null) l.dirty = true;
        } else {
            l.cooldowns.put(id, now(e) + ticks);
            l.dirty = true;
        }
    }

    // ------------------------------------------------------------------ animação
    public static int animId(LivingEntity e) {
        return profile(e).animId();
    }

    public static long animStart(LivingEntity e) {
        return profile(e).animStart();
    }

    public static void playAnim(LivingEntity e, int animId) {
        if (!server(e)) return;
        if (animId < 0 || animId >= JJKIds.ANIM_TICKS.length) animId = JJKIds.ANIM_NONE;
        put(e, profile(e).withAnim(animId, now(e)));
    }

    // ------------------------------------------------------------------ estatísticas
    public static int stat(LivingEntity e, String stat) {
        if (stat == null) return 0;
        Integer v = profile(e).stats().get(stat);
        return v == null ? 0 : v;
    }

    public static void addStat(LivingEntity e, String stat, int delta) {
        if (!server(e) || stat == null || delta == 0) return;
        Profile p = profile(e);
        Map<String, Integer> m = new HashMap<>(p.stats());
        m.merge(stat, delta, (a, b) -> {
            long s = (long) a + (long) b;
            return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, s));
        });
        put(e, p.withStats(m));
    }

    // ------------------------------------------------------------------ desbloqueio
    public static boolean unlockAll(LivingEntity e) {
        return profile(e).unlockAll();
    }

    public static void setUnlockAll(LivingEntity e, boolean v) {
        if (!server(e)) return;
        Profile p = profile(e);
        if (p.unlockAll() != v) put(e, p.withUnlockAll(v));
    }

    public static boolean unlocked(LivingEntity e, String techniqueId) {
        TechniqueSpec spec = Specs.get(techniqueId);
        if (spec == null || e == null) return false;
        Profile p = profile(e);
        CharacterType c = p.characterType();
        if (c == CharacterType.NONE || c == CharacterType.GENERAL) return false;
        return FingerProgression.unlocked(spec, c, p.fingers(), p.unlockAll() || JJKConfig.unlockAll);
    }

    // ------------------------------------------------------------------ Marca de Retorno
    public static GlobalPos mark(LivingEntity e) {
        return profile(e).markPos().orElse(null);
    }

    public static void setMark(LivingEntity e, GlobalPos pos) {
        if (!server(e)) return;
        put(e, profile(e).withMark(Optional.ofNullable(pos)));
    }

    // ------------------------------------------------------------------ reset
    public static void reset(LivingEntity e) {
        if (!server(e)) return;
        cleanupRuntime(e);
        put(e, Profile.DEFAULT);
        Live l = live(e);
        l.energy = 0f;
        l.domainMeter = 0f;
        l.cooldowns.clear();
        l.zoneUntil = l.surgeUntil = l.awakenedUntil = l.exhaustedUntil = l.paralyzedUntil = 0L;
        l.dirty = true;
        flush(e, l);
        JJKAttachments.untrack(e);
    }

    private static void cleanupRuntime(LivingEntity e) {
        try {
            jjk.technique.TechniqueRegistry.clear(e);
            Domains.close(e, false);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "falha ao limpar estado de técnicas", t);
        }
    }

    // ------------------------------------------------------------------ sync / ciclo de vida (servidor)
    private static void flush(LivingEntity e, Live l) {
        long now = now(e);
        HashMap<String, Long> cds = new HashMap<>();
        for (Iterator<Map.Entry<String, Long>> it = l.cooldowns.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, Long> en = it.next();
            if (en.getValue() <= now) it.remove();
            else cds.put(en.getKey(), en.getValue());
        }
        e.setAttached(JJKAttachments.VITALS, new Vitals(l.energy, l.domainMeter, cds, l.zoneUntil, l.surgeUntil, l.awakenedUntil));
        l.dirty = false;
        l.lastSync = now;
    }

    /** Grava o estado vivo no attachment agora (morte, logout, parada do servidor). */
    public static void flush(LivingEntity e) {
        if (!server(e)) return;
        Live l = LIVE.get(e);
        if (l != null && l.dirty) flush(e, l);
    }

    /** JJKEvents: re-sincroniza Vitals sujos no máx. a cada 4 ticks. */
    static void syncTick() {
        if (LIVE.isEmpty()) return;
        List<Map.Entry<LivingEntity, Live>> entries = new ArrayList<>(LIVE.entrySet());
        for (Map.Entry<LivingEntity, Live> en : entries) {
            LivingEntity e = en.getKey();
            Live l = en.getValue();
            if (e == null || l == null) continue;
            try {
                if (e.isRemoved()) {
                    if (l.dirty) flush(e, l);
                    LIVE.remove(e);
                    continue;
                }
                if (l.dirty && now(e) - l.lastSync >= SYNC_INTERVAL) flush(e, l);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "falha no sync de Vitals", t);
            }
        }
    }

    static void flushAll() {
        for (Map.Entry<LivingEntity, Live> en : new ArrayList<>(LIVE.entrySet())) {
            try {
                if (en.getKey() != null && en.getValue() != null && en.getValue().dirty) flush(en.getKey(), en.getValue());
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "falha no flush de Vitals", t);
            }
        }
    }

    /** Todos os personagens ativos no servidor: jogadores JJK + bosses rastreados vivos. */
    public static List<LivingEntity> active(MinecraftServer server) {
        List<LivingEntity> out = new ArrayList<>();
        if (server == null) return out;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isAlive() && !p.isRemoved() && isJJK(p)) out.add(p);
        }
        for (LivingEntity e : JJKAttachments.tracked()) {
            if (!(e instanceof Player) && isJJK(e)) out.add(e);
        }
        return out;
    }
}
