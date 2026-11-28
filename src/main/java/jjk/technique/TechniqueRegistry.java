package jjk.technique;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.FX;
import jjk.core.JJKConfig;
import jjk.core.JJKData;
import jjk.logic.CharacterType;
import jjk.logic.EnergyMath;
import jjk.logic.FingerProgression;
import jjk.logic.Specs;
import jjk.logic.TechniqueKind;
import jjk.logic.TechniqueSpec;
import jjk.logic.Variant;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Registro e pipeline das técnicas: desbloqueio, cooldown, energia (custo efetivo), stats, toggles, canais e passivas.
 * As ações (agentes B/C) só implementam a mecânica.
 */
public final class TechniqueRegistry {
    private TechniqueRegistry() {}

    /** Duração (ticks) de um canal iniciado por use()/useFree() (roda, IA de boss) — sem tecla para soltar. */
    public static final int AUTO_CHANNEL_TICKS = 60;

    private static final class ToggleEntry {
        final int flag;
        final ToggleAction action;

        ToggleEntry(int flag, ToggleAction action) {
            this.flag = flag;
            this.action = action;
        }
    }

    private static final class ToggleState {
        final TechniqueContext ctx;
        final boolean free;
        int ticks;

        ToggleState(TechniqueContext ctx, boolean free) {
            this.ctx = ctx;
            this.free = free;
        }
    }

    private static final class ChannelState {
        final String id;
        final TechniqueSpec spec;
        final ChannelAction action;
        final TechniqueContext ctx;
        final boolean free;
        final int max;
        int ticks;

        ChannelState(String id, TechniqueSpec spec, ChannelAction action, TechniqueContext ctx, boolean free, int max) {
            this.id = id;
            this.spec = spec;
            this.action = action;
            this.ctx = ctx;
            this.free = free;
            this.max = max;
        }
    }

    private static final class State {
        final Map<String, ToggleState> toggles = new LinkedHashMap<>();
        ChannelState channel;
    }

    private static final Map<String, TechniqueAction> INSTANTS = new HashMap<>();
    private static final Map<String, ChannelAction> CHANNELS = new HashMap<>();
    private static final Map<String, ToggleEntry> TOGGLES = new LinkedHashMap<>();
    private static final Map<String, PassiveAction> PASSIVES = new LinkedHashMap<>();
    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();
    private static int tickCounter;

    // ------------------------------------------------------------------ registro
    public static void instant(String id, TechniqueAction a) {
        if (id == null || a == null) return;
        if (!Specs.exists(id)) JJKMod.LOGGER.warn(JJKIds.LOG + "técnica registrada sem spec: " + id);
        INSTANTS.put(id, a);
    }

    public static void channel(String id, ChannelAction a) {
        if (id == null || a == null) return;
        if (!Specs.exists(id)) JJKMod.LOGGER.warn(JJKIds.LOG + "técnica registrada sem spec: " + id);
        CHANNELS.put(id, a);
    }

    public static void toggle(String id, int flagBit, ToggleAction a) {
        if (id == null || a == null) return;
        if (!Specs.exists(id)) JJKMod.LOGGER.warn(JJKIds.LOG + "técnica registrada sem spec: " + id);
        TOGGLES.put(id, new ToggleEntry(flagBit, a));
    }

    public static void passive(String id, PassiveAction a) {
        if (id == null || a == null) return;
        if (!Specs.exists(id)) JJKMod.LOGGER.warn(JJKIds.LOG + "técnica registrada sem spec: " + id);
        PASSIVES.put(id, a);
    }

    public static boolean has(String id) {
        return id != null && (INSTANTS.containsKey(id) || CHANNELS.containsKey(id) || TOGGLES.containsKey(id)
                || PASSIVES.containsKey(id));
    }

    public static void logMissing() {
        List<String> missing = new ArrayList<>();
        for (TechniqueSpec s : Specs.ALL) if (!has(s.id())) missing.add(s.id());
        if (missing.isEmpty()) {
            JJKMod.LOGGER.info(JJKIds.LOG + "todas as " + Specs.ALL.size() + " técnicas têm implementação.");
        } else {
            JJKMod.LOGGER.warn(JJKIds.LOG + missing.size() + " técnica(s) SEM implementação: " + missing);
        }
    }

    // ------------------------------------------------------------------ helpers
    private static State state(LivingEntity e) {
        State s = STATES.get(e);
        if (s == null) {
            s = new State();
            STATES.put(e, s);
        }
        return s;
    }

    private static boolean fail(LivingEntity caster, String key) {
        if (caster instanceof ServerPlayer p) FX.actionbar(p, Component.translatable(key));
        return false;
    }

    private static boolean innate(TechniqueSpec spec) {
        return spec.owner() == CharacterType.GOJO || spec.owner() == CharacterType.SUKUNA;
    }

    /** Multiplicador de dano do personagem agora (dedos × Zona × Surto × Despertar × Reforço × config). */
    public static float power(LivingEntity caster) {
        float p = FingerProgression.damageMultiplier(JJKData.fingers(caster));
        if (JJKData.flag(caster, JJKIds.FLAG_ZONE)) p *= 1.2f;
        if (JJKData.flag(caster, JJKIds.FLAG_SURGE)) p *= 1.3f;
        if (JJKData.flag(caster, JJKIds.FLAG_AWAKENED)) p *= 1.5f;
        if (JJKData.flag(caster, JJKIds.FLAG_REINFORCE)) p *= 1.15f;
        return p * JJKConfig.damageMultiplier;
    }

    private static float cost(LivingEntity caster, TechniqueSpec spec) {
        return EnergyMath.effectiveCost(spec, JJKData.character(caster) == CharacterType.GOJO,
                JJKData.flag(caster, JJKIds.FLAG_ZONE), JJKData.flag(caster, JJKIds.FLAG_AWAKENED));
    }

    private static boolean affordable(LivingEntity caster, float cost) {
        return cost <= 0f || JJKData.flag(caster, JJKIds.FLAG_AWAKENED) || JJKData.energy(caster) + 0.0001f >= cost;
    }

    private static void applyCooldown(LivingEntity caster, TechniqueSpec spec) {
        int cd = EnergyMath.effectiveCooldown(spec, JJKConfig.cooldownMultiplier, JJKData.flag(caster, JJKIds.FLAG_ZONE));
        if (cd > 0) JJKData.setCooldown(caster, spec.id(), cd);
    }

    private static TechniqueContext ctx(ServerLevel level, LivingEntity caster, TechniqueSpec spec, Variant v, int held) {
        return new TechniqueContext(level, caster, spec, v, held, power(caster));
    }

    /** Checagens comuns (paralisia, exaustão, amplificação, cooldown). */
    private static boolean precheck(LivingEntity caster, TechniqueSpec spec, boolean free) {
        if (JJKData.flag(caster, JJKIds.FLAG_PARALYZED)) return fail(caster, "msg.jjk.paralyzed");
        if (!free && JJKData.flag(caster, JJKIds.FLAG_EXHAUSTED)) return fail(caster, "msg.jjk.exhausted");
        if (innate(spec) && JJKData.flag(caster, JJKIds.FLAG_AMPLIFICATION)) return fail(caster, "msg.jjk.amplification_blocks");
        int cd = JJKData.cooldownLeft(caster, spec.id());
        if (cd > 0) {
            if (caster instanceof ServerPlayer p) {
                FX.actionbar(p, Component.translatable("msg.jjk.cooldown", String.format(java.util.Locale.ROOT, "%.1f", cd / 20f)));
            }
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ uso
    public static boolean use(LivingEntity caster, String id, int heldTicks, Variant variant) {
        return useInternal(caster, id, heldTicks, variant == null ? Variant.BASE : variant, false);
    }

    public static boolean useFree(LivingEntity caster, String id) {
        TechniqueSpec s = Specs.get(id);
        int held = s != null && s.kind() == TechniqueKind.CHARGE ? 40 : 0;
        return useInternal(caster, id, held, Variant.BASE, true);
    }

    private static boolean useInternal(LivingEntity caster, String id, int held, Variant variant, boolean free) {
        try {
            if (caster == null || !caster.isAlive() || !(caster.level() instanceof ServerLevel level)) return false;
            TechniqueSpec spec = Specs.get(id);
            if (spec == null) return false;
            if (!free) {
                if (!JJKData.isJJK(caster)) return false;
                if (!JJKData.unlocked(caster, id)) return fail(caster, "msg.jjk.locked");
            }
            if (TOGGLES.containsKey(id)) {
                ToggleEntry te = TOGGLES.get(id);
                if (isOn(caster, id, te)) { // desligar é sempre permitido
                    setToggleInternal(caster, id, false, free);
                    applyCooldown(caster, spec);
                    return true;
                }
                if (!precheck(caster, spec, free)) return false;
                if (!free && !affordable(caster, cost(caster, spec) / 20f)) return fail(caster, "msg.jjk.no_energy");
                setToggleInternal(caster, id, true, free);
                JJKData.addStat(caster, JJKIds.STAT_TECHNIQUES, 1);
                return true;
            }
            if (CHANNELS.containsKey(id)) {
                return startChannelInternal(caster, id, free, AUTO_CHANNEL_TICKS);
            }
            TechniqueAction action = INSTANTS.get(id);
            if (action == null) return false; // passiva ou sem implementação
            if (!precheck(caster, spec, free)) return false;
            float cost = free ? 0f : cost(caster, spec);
            if (!free && !affordable(caster, cost)) return fail(caster, "msg.jjk.no_energy");
            TechniqueContext ctx = ctx(level, caster, spec, variant, held);
            if (!action.run(ctx)) return false;
            if (!free) JJKData.drain(caster, Math.min(cost, JJKData.energy(caster)));
            applyCooldown(caster, spec);
            JJKData.addStat(caster, JJKIds.STAT_TECHNIQUES, 1);
            return true;
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "técnica '" + id + "' falhou", t);
            return false;
        }
    }

    // ------------------------------------------------------------------ toggles
    private static boolean isOn(LivingEntity caster, String id, ToggleEntry te) {
        State s = STATES.get(caster);
        return (s != null && s.toggles.containsKey(id)) || (te.flag != 0 && JJKData.flag(caster, te.flag));
    }

    /** true se o toggle está ligado para a entidade. */
    public static boolean toggled(LivingEntity caster, String id) {
        ToggleEntry te = TOGGLES.get(id);
        return te != null && caster != null && isOn(caster, id, te);
    }

    public static void setToggle(LivingEntity caster, String id, boolean on) {
        if (caster == null) return;
        setToggleInternal(caster, id, on, !(caster instanceof Player));
    }

    private static void setToggleInternal(LivingEntity caster, String id, boolean on, boolean free) {
        ToggleEntry te = TOGGLES.get(id);
        TechniqueSpec spec = Specs.get(id);
        if (te == null || spec == null || !(caster.level() instanceof ServerLevel level)) return;
        State st = state(caster);
        boolean tracked = st.toggles.containsKey(id);
        boolean flagOn = te.flag == 0 ? tracked : JJKData.flag(caster, te.flag);
        if (on) {
            if (tracked && flagOn) return;
            TechniqueContext c = ctx(level, caster, spec, Variant.BASE, 0);
            st.toggles.put(id, new ToggleState(c, free));
            if (te.flag != 0) JJKData.setFlag(caster, te.flag, true);
            try {
                te.action.set(c, true);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "toggle '" + id + "' set(true) falhou", t);
            }
            if (Specs.DOMAIN_AMPLIFICATION.equals(id)) { // amplificação desliga as técnicas inatas ativas
                for (String other : new ArrayList<>(st.toggles.keySet())) {
                    TechniqueSpec os = Specs.get(other);
                    if (os != null && innate(os) && !Specs.TRUE_FORM.equals(other)) {
                        setToggleInternal(caster, other, false, free);
                    }
                }
            }
        } else {
            if (!tracked && !flagOn) return;
            ToggleState ts = st.toggles.remove(id);
            TechniqueContext c = ts != null ? ts.ctx : ctx(level, caster, spec, Variant.BASE, 0);
            if (te.flag != 0) JJKData.setFlag(caster, te.flag, false);
            try {
                te.action.set(c, false);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "toggle '" + id + "' set(false) falhou", t);
            }
        }
    }

    // ------------------------------------------------------------------ canais
    /** Começa um canal até {@link #stopChannel} (tecla segurada). Faz todas as checagens do pipeline. */
    public static boolean startChannel(LivingEntity caster, String id) {
        try {
            return startChannelInternal(caster, id, false, 0);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "canal '" + id + "' falhou ao iniciar", t);
            return false;
        }
    }

    private static boolean startChannelInternal(LivingEntity caster, String id, boolean free, int maxTicks) {
        if (caster == null || !caster.isAlive() || !(caster.level() instanceof ServerLevel level)) return false;
        TechniqueSpec spec = Specs.get(id);
        ChannelAction action = CHANNELS.get(id);
        if (spec == null || action == null) return false;
        if (!free) {
            if (!JJKData.isJJK(caster)) return false;
            if (!JJKData.unlocked(caster, id)) return fail(caster, "msg.jjk.locked");
        }
        if (!precheck(caster, spec, free)) return false;
        if (!free && !affordable(caster, cost(caster, spec) / 20f)) return fail(caster, "msg.jjk.no_energy");
        State st = state(caster);
        if (st.channel != null) stopChannel(caster);
        st.channel = new ChannelState(id, spec, action, ctx(level, caster, spec, Variant.BASE, 0), free, maxTicks);
        return true;
    }

    /** Id do canal ativo da entidade, ou null. */
    public static String channeling(LivingEntity caster) {
        State s = caster == null ? null : STATES.get(caster);
        return s == null || s.channel == null ? null : s.channel.id;
    }

    /** Encerra o canal ativo (chama end, aplica cooldown e stat). */
    public static void stopChannel(LivingEntity caster) {
        State s = caster == null ? null : STATES.get(caster);
        if (s == null || s.channel == null) return;
        ChannelState c = s.channel;
        s.channel = null;
        try {
            c.action.end(c.ctx, c.ticks);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "canal '" + c.id + "' end falhou", t);
        }
        try {
            applyCooldown(caster, c.spec);
            if (c.ticks > 0) JJKData.addStat(caster, JJKIds.STAT_TECHNIQUES, 1);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "canal '" + c.id + "' pós-processamento falhou", t);
        }
    }

    // ------------------------------------------------------------------ ciclo de vida
    /** Desliga todos os toggles (chamando set(false)) e o canal da entidade. Morte, reset, logout. */
    public static void clear(LivingEntity e) {
        if (e == null) return;
        State s = STATES.get(e);
        if (s != null) {
            try {
                stopChannel(e);
                for (String id : new ArrayList<>(s.toggles.keySet())) {
                    ToggleState ts = s.toggles.get(id);
                    setToggleInternal(e, id, false, ts != null && ts.free);
                }
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "falha ao limpar técnicas ativas", t);
            }
            STATES.remove(e);
        }
        cleanupStale(e);
    }

    /** Flags de toggle que ficaram ligadas sem estado (relog/respawn/reload): desliga chamando set(false). */
    public static void cleanupStale(LivingEntity e) {
        if (e == null || !(e.level() instanceof ServerLevel)) return;
        State s = STATES.get(e);
        for (Map.Entry<String, ToggleEntry> en : TOGGLES.entrySet()) {
            ToggleEntry te = en.getValue();
            if (te.flag == 0 || !JJKData.flag(e, te.flag)) continue;
            if (s != null && s.toggles.containsKey(en.getKey())) continue;
            try {
                setToggleInternal(e, en.getKey(), false, true);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "falha ao limpar toggle órfão " + en.getKey(), t);
            }
        }
        if (JJKData.flag(e, JJKIds.FLAG_CHARGING)) JJKData.setFlag(e, JJKIds.FLAG_CHARGING, false);
    }

    /** JJKEvents: toggles e canais todo tick; passivas a cada 5 ticks. */
    public static void tick(MinecraftServer server) {
        tickCounter++;
        if (!STATES.isEmpty()) {
            for (Map.Entry<LivingEntity, State> en : new ArrayList<>(STATES.entrySet())) {
                LivingEntity e = en.getKey();
                State st = en.getValue();
                if (e == null || st == null) continue;
                try {
                    if (!e.isAlive() || e.isRemoved()) {
                        clear(e);
                        continue;
                    }
                    tickToggles(e, st);
                    tickChannel(e, st);
                } catch (Throwable t) {
                    JJKMod.LOGGER.error(JJKIds.LOG + "tick de técnicas ativas falhou", t);
                }
            }
        }
        if (tickCounter % 5 == 0 && !PASSIVES.isEmpty()) {
            for (LivingEntity e : JJKData.active(server)) {
                if (!(e.level() instanceof ServerLevel level)) continue;
                for (Map.Entry<String, PassiveAction> en : PASSIVES.entrySet()) {
                    try {
                        TechniqueSpec spec = Specs.get(en.getKey());
                        if (spec == null) continue;
                        if (spec.owner() != CharacterType.GENERAL && !JJKData.unlocked(e, spec.id())) continue;
                        en.getValue().tick(level, e);
                    } catch (Throwable t) {
                        JJKMod.LOGGER.error(JJKIds.LOG + "passiva '" + en.getKey() + "' falhou", t);
                    }
                }
            }
        }
    }

    private static void tickToggles(LivingEntity e, State st) {
        if (st.toggles.isEmpty()) return;
        for (Map.Entry<String, ToggleState> en : new ArrayList<>(st.toggles.entrySet())) {
            String id = en.getKey();
            ToggleState ts = en.getValue();
            ToggleEntry te = TOGGLES.get(id);
            TechniqueSpec spec = Specs.get(id);
            if (te == null || spec == null) {
                st.toggles.remove(id);
                continue;
            }
            if (!st.toggles.containsKey(id)) continue; // desligado por outro toggle neste tick
            if (te.flag != 0 && !JJKData.flag(e, te.flag)) { // flag derrubada por fora → trata como desligado
                st.toggles.remove(id);
                try {
                    te.action.set(ts.ctx, false);
                } catch (Throwable t) {
                    JJKMod.LOGGER.error(JJKIds.LOG + "toggle '" + id + "' set(false) falhou", t);
                }
                continue;
            }
            if (!ts.free) {
                boolean out = JJKData.flag(e, JJKIds.FLAG_EXHAUSTED) || !JJKData.drain(e, cost(e, spec) / 20f);
                if (out) {
                    setToggleInternal(e, id, false, false);
                    applyCooldown(e, spec);
                    fail(e, "msg.jjk.no_energy");
                    continue;
                }
            }
            try {
                te.action.tick(ts.ctx, ts.ticks);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "toggle '" + id + "' tick falhou (desligado)", t);
                setToggleInternal(e, id, false, ts.free);
            }
            ts.ticks++;
        }
    }

    private static void tickChannel(LivingEntity e, State st) {
        ChannelState c = st.channel;
        if (c == null) return;
        boolean go = !JJKData.flag(e, JJKIds.FLAG_PARALYZED);
        if (go && !c.free) {
            if (JJKData.flag(e, JJKIds.FLAG_EXHAUSTED) || !JJKData.drain(e, cost(e, c.spec) / 20f)) {
                go = false;
                fail(e, "msg.jjk.no_energy");
            }
        }
        if (go) {
            try {
                go = c.action.tick(c.ctx, c.ticks);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "canal '" + c.id + "' tick falhou (parado)", t);
                go = false;
            }
            c.ticks++;
        }
        if (st.channel != c) return; // a própria ação encerrou/trocou o canal
        if (!go || (c.max > 0 && c.ticks >= c.max)) stopChannel(e);
    }
}
