package jjk.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.entity.EffectEntity;
import jjk.logic.CharacterType;
import jjk.logic.DomainClash;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Expansões de Domínio: uma instância por dono, tick, choque de domínios e estilhaço. */
public final class Domains {
    private Domains() {}

    public static final int CLASH_TICKS = 60;

    public interface DomainTick {
        void tick(DomainInstance d, int t);
    }

    public static final class DomainInstance {
        public final LivingEntity owner;
        public final ServerLevel level;
        public final Vec3 center;
        public final float radius;
        public final int type;
        public final EffectEntity visual;

        private final int duration;
        private final DomainTick tick;
        private final Runnable onEnd;
        private int t;
        private DomainInstance clashWith;
        private int clashLeft;

        private DomainInstance(LivingEntity owner, ServerLevel level, Vec3 center, float radius, int type,
                               EffectEntity visual, int duration, DomainTick tick, Runnable onEnd) {
            this.owner = owner;
            this.level = level;
            this.center = center;
            this.radius = radius;
            this.type = type;
            this.visual = visual;
            this.duration = duration;
            this.tick = tick;
            this.onEnd = onEnd;
        }

        /** true enquanto este domínio disputa um choque (sem acerto garantido). */
        public boolean clashing() {
            return clashWith != null;
        }

        public int ticks() {
            return t;
        }

        public boolean contains(Vec3 pos) {
            return pos != null && pos.distanceToSqr(center) <= (double) radius * radius;
        }

        /** Dentro do raio, canTarget. */
        public List<LivingEntity> victims() {
            List<LivingEntity> out = new ArrayList<>();
            AABB box = new AABB(center.x - radius, center.y - radius, center.z - radius,
                    center.x + radius, center.y + radius, center.z + radius);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (e == owner || !e.isAlive()) continue;
                if (!contains(e.position().add(0, e.getBbHeight() * 0.5, 0))) continue;
                if (!Combat.canTarget(owner, e)) continue;
                out.add(e);
            }
            return out;
        }

        /** victims() sem quem está com Domínio Simples ativo. Vazio durante um choque. */
        public List<LivingEntity> sureHitVictims() {
            List<LivingEntity> out = new ArrayList<>();
            if (clashing()) return out;
            for (LivingEntity e : victims()) {
                if (!JJKData.flag(e, JJKIds.FLAG_SIMPLE_DOMAIN)) out.add(e);
            }
            return out;
        }
    }

    private static final Map<LivingEntity, DomainInstance> ACTIVE = new LinkedHashMap<>();

    public static boolean hasDomain(LivingEntity caster) {
        return caster != null && ACTIVE.containsKey(caster);
    }

    /** Instância do dono (ou null). */
    public static DomainInstance of(LivingEntity caster) {
        return caster == null ? null : ACTIVE.get(caster);
    }

    public static DomainInstance at(ServerLevel level, Vec3 pos) {
        if (level == null || pos == null) return null;
        for (DomainInstance d : ACTIVE.values()) {
            if (d.level == level && d.contains(pos)) return d;
        }
        return null;
    }

    public static boolean open(LivingEntity caster, int domainType, float radius, int durationTicks, DomainTick tick,
                               Runnable onEnd) {
        try {
            if (caster == null || !caster.isAlive() || !(caster.level() instanceof ServerLevel level)) return false;
            if (hasDomain(caster)) return false;
            float r = radius > 0f ? radius : JJKConfig.domainRadius;
            int duration = Math.max(20, durationTicks);
            Vec3 center = caster.position();

            DomainInstance enemy = null;
            for (DomainInstance d : ACTIVE.values()) {
                if (d.level == level && d.owner != caster && !d.clashing() && d.contains(center)) {
                    enemy = d;
                    break;
                }
            }

            boolean isVoid = domainType == JJKIds.DOMAIN_VOID;
            EffectEntity visual = FX.effect(level, isVoid ? JJKIds.FX_VOID_DOMAIN : JJKIds.FX_SHRINE_DOMAIN, center,
                    caster.getYRot(), 0f, r, duration + CLASH_TICKS, caster);
            DomainInstance inst = new DomainInstance(caster, level, center, r, domainType, visual, duration, tick, onEnd);
            ACTIVE.put(caster, inst);
            JJKData.setFlag(caster, JJKIds.FLAG_DOMAIN, true);
            JJKData.addStat(caster, JJKIds.STAT_DOMAINS, 1);
            FX.sound(level, center, isVoid ? "domain_void" : "domain_shrine", 3f, 1f);

            if (enemy != null) {
                inst.clashWith = enemy;
                enemy.clashWith = inst;
                inst.clashLeft = CLASH_TICKS;
                enemy.clashLeft = CLASH_TICKS;
                double reach = Math.max(r, enemy.radius) + 8.0;
                FX.title(level, center, reach, "title.jjk.clash", "title.jjk.clash.sub");
                FX.sound(level, center, "domain_clash", 3f, 1f);
                FX.screenNear(level, center, reach, JJKIds.SFX_CLASH, 1f, CLASH_TICKS);
            } else {
                String key = isVoid ? "title.jjk.domain.void" : "title.jjk.domain.shrine";
                FX.title(level, center, r, key, key + ".sub");
            }
            return true;
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "Domains.open falhou", t);
            return false;
        }
    }

    public static void close(LivingEntity caster, boolean shattered) {
        if (caster == null) return;
        DomainInstance d = ACTIVE.remove(caster);
        if (d == null) return;
        try {
            if (d.clashWith != null) { // o outro lado volta ao normal
                d.clashWith.clashWith = null;
                d.clashWith.clashLeft = 0;
                d.clashWith = null;
            }
            JJKData.setFlag(caster, JJKIds.FLAG_DOMAIN, false);
            if (d.visual != null && !d.visual.isRemoved()) d.visual.discard();
            if (shattered) {
                FX.effect(d.level, JJKIds.FX_DOMAIN_SHATTER, d.center, 0f, 0f, d.radius, 40, caster);
                FX.screenNear(d.level, d.center, d.radius + 8.0, JJKIds.SFX_SHATTER, 1f, 30);
                FX.sound(d.level, d.center, "domain_shatter", 3f, 1f);
                if (caster instanceof ServerPlayer sp) FX.titleTo(sp, "title.jjk.clash.lose", "title.jjk.clash.lose.sub");
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "Domains.close falhou", t);
        }
        if (d.onEnd != null) {
            try {
                d.onEnd.run();
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "onEnd de domínio falhou", t);
            }
        }
    }

    private static float refinement(LivingEntity e) {
        CharacterType c = JJKData.character(e);
        if (c == CharacterType.GOJO) {
            int eye = JJKData.eyeMode(e);
            return 1.0f + (eye == JJKIds.EYE_UNCOVERED ? 0.5f : eye == JJKIds.EYE_GLASSES ? 0.25f : 0.1f);
        }
        if (c == CharacterType.SUKUNA) return 0.5f + JJKData.fingers(e) * 0.03f;
        return 0.5f;
    }

    private static void resolveClash(DomainInstance a, DomainInstance b) {
        int result = DomainClash.resolve(new DomainClash.Side(JJKData.energy(a.owner), refinement(a.owner)),
                new DomainClash.Side(JJKData.energy(b.owner), refinement(b.owner)));
        a.clashWith = null;
        b.clashWith = null;
        a.clashLeft = 0;
        b.clashLeft = 0;
        if (result < 0) {
            win(a);
            close(b.owner, true);
        } else if (result > 0) {
            win(b);
            close(a.owner, true);
        } else {
            close(a.owner, true);
            close(b.owner, true);
        }
    }

    private static void win(DomainInstance d) {
        JJKData.addStat(d.owner, JJKIds.STAT_CLASH_WINS, 1);
        if (d.owner instanceof ServerPlayer sp) FX.titleTo(sp, "title.jjk.clash.win", "title.jjk.clash.win.sub");
    }

    /** JJKEvents: um passo por tick de servidor. */
    static void tick() {
        if (ACTIVE.isEmpty()) return;
        for (DomainInstance d : new ArrayList<>(ACTIVE.values())) {
            if (ACTIVE.get(d.owner) != d) continue; // fechado neste tick
            try {
                LivingEntity o = d.owner;
                if (!o.isAlive() || o.isRemoved() || o.level() != d.level) {
                    close(o, false);
                    continue;
                }
                // domínio drena 1 de energia por tick do dono; sem energia, fecha
                if (!JJKData.drain(o, 1f) || JJKData.flag(o, JJKIds.FLAG_EXHAUSTED)) {
                    close(o, d.clashing());
                    continue;
                }
                if (d.clashing()) {
                    DomainInstance other = d.clashWith;
                    if (ACTIVE.get(other.owner) != other) { // o outro sumiu sem avisar
                        d.clashWith = null;
                        d.clashLeft = 0;
                        continue;
                    }
                    if (d.clashLeft % 20 == 0) {
                        JJKData.addEnergy(o, -DomainClash.drainPerSecond(d.radius));
                        FX.particles(d.level, d.type == JJKIds.DOMAIN_VOID ? "void_star" : "shrine_slash",
                                d.center.add(0, 1.5, 0), 30, d.radius * 0.4, 0.05);
                    }
                    d.clashLeft--;
                    if (d.clashLeft <= 0 && other.clashLeft <= 0) resolveClash(d, other);
                    continue; // durante o choque nenhum domínio aplica seu efeito
                }
                if (d.tick != null) {
                    try {
                        d.tick.tick(d, d.t);
                    } catch (Throwable t) {
                        JJKMod.LOGGER.error(JJKIds.LOG + "tick de domínio falhou (fechando)", t);
                        close(o, false);
                        continue;
                    }
                }
                d.t++;
                if (d.t >= d.duration) close(o, false);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "Domains.tick falhou", t);
            }
        }
    }

    /** SERVER_STOPPING. */
    static void closeAll() {
        for (LivingEntity o : new ArrayList<>(ACTIVE.keySet())) close(o, false);
        ACTIVE.clear();
    }
}
