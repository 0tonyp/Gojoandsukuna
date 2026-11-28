package jjk.core;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.logic.CharacterType;
import jjk.logic.Interactions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Regras de combate do sistema amaldiçoado: dano, Infinito, Amplificação, Domínio Simples, Black Flash, paralisia. */
public final class Combat {
    private Combat() {}

    public static final int MELEE = 1, TECHNIQUE = 2, IGNORE_INFINITY = 4, SURE_HIT = 8, IGNORE_SIMPLE_DOMAIN = 16,
            FORCE_BLACK_FLASH = 32, NO_KNOCKBACK = 64, FIRE = 128;

    public static final String TAG_STOPPED = "jjk_stopped";

    /** > 0 enquanto um dano do Combat está sendo aplicado (o hook ALLOW_DAMAGE não re-aplica as regras). */
    private static int depth;
    private static long tick;

    public static boolean inCombat() {
        return depth > 0;
    }

    // ------------------------------------------------------------------ dano
    public static boolean hurt(LivingEntity attacker, LivingEntity target, float amount, int flags) {
        try {
            if (target == null || !target.isAlive() || target.isRemoved() || amount <= 0f || Float.isNaN(amount)) return false;
            if (!(target.level() instanceof ServerLevel level)) return false;
            if (attacker != null && !canTarget(attacker, target)) return false;

            boolean atkAmp = attacker != null && JJKData.flag(attacker, JJKIds.FLAG_AMPLIFICATION);
            if (Interactions.infinityBlocks(JJKData.flag(target, JJKIds.FLAG_INFINITY), atkAmp, (flags & IGNORE_INFINITY) != 0)) {
                infinityBlocked(level, target, attacker == null ? null : attacker.getEyePosition());
                return false;
            }
            if ((flags & SURE_HIT) != 0 && !Interactions.sureHitLands(JJKData.flag(target, JJKIds.FLAG_SIMPLE_DOMAIN),
                    (flags & IGNORE_SIMPLE_DOMAIN) != 0)) {
                if (throttle(target, 10)) FX.particles(level, "simple_domain", center(target), 6, 0.4, 0.02);
                return false;
            }
            if ((flags & TECHNIQUE) != 0 && Interactions.techniqueNeutralized(JJKData.flag(target, JJKIds.FLAG_AMPLIFICATION), true)) {
                if (throttle(target, 10)) {
                    FX.particles(level, "amplification", center(target), 10, 0.4, 0.05);
                    FX.sound(level, target.position(), "amplification", 0.7f, 1.4f);
                }
                return false;
            }

            boolean blackFlash = (flags & FORCE_BLACK_FLASH) != 0;
            if (!blackFlash && (flags & MELEE) != 0 && attacker != null && JJKData.isJJK(attacker)) {
                float chance = Interactions.blackFlashChance(isCritical(attacker), JJKData.flag(attacker, JJKIds.FLAG_ZONE));
                blackFlash = chance > 0f && attacker.getRandom().nextFloat() < chance;
            }
            if (blackFlash) amount *= Interactions.blackFlashMultiplier();

            DamageSources ds = level.damageSources();
            DamageSource src;
            if (attacker == null) src = ds.magic();
            else if ((flags & TECHNIQUE) != 0 && (flags & MELEE) == 0) src = ds.indirectMagic(attacker, attacker);
            else if (attacker instanceof Player p) src = ds.playerAttack(p);
            else src = ds.mobAttack(attacker);

            Vec3 before = target.getDeltaMovement();
            target.invulnerableTime = 0; // técnicas multi-hit não são engolidas pelos i-frames vanilla
            boolean ok;
            depth++;
            try {
                ok = target.hurtServer(level, src, amount);
            } finally {
                depth--;
            }
            if (!ok) return false;
            if ((flags & NO_KNOCKBACK) != 0) {
                target.setDeltaMovement(before);
                target.hurtMarked = true;
            }
            if ((flags & FIRE) != 0) target.igniteForSeconds(5f);
            if (blackFlash && attacker != null) blackFlashFx(level, attacker, target);
            return true;
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "Combat.hurt falhou", t);
            return false;
        }
    }

    /** Crítico vanilla: caindo, fora do chão, sem escada/água. */
    public static boolean isCritical(LivingEntity attacker) {
        return attacker != null && attacker.fallDistance > 0 && !attacker.onGround() && !attacker.onClimbable()
                && !attacker.isInWater() && !attacker.isPassenger();
    }

    private static void blackFlashFx(ServerLevel level, LivingEntity attacker, LivingEntity target) {
        try {
            JJKData.setFlag(attacker, JJKIds.FLAG_ZONE, true);
            JJKData.addStat(attacker, JJKIds.STAT_BLACK_FLASH, 1);
            JJKData.addDomainMeter(attacker, 15f);
            Vec3 p = center(target);
            FX.effect(level, JJKIds.FX_BLACK_FLASH, p, attacker.getYRot(), 0f, 1.6f, 14, attacker);
            FX.particles(level, "black_flash", p, 40, 0.6, 0.35);
            FX.sound(level, p, "black_flash", 1.4f, 1f);
            if (attacker instanceof ServerPlayer sp) FX.screen(sp, JJKIds.SFX_BLACK_FLASH, 1f, 18);
            FX.screenNear(level, p, 14.0, JJKIds.SFX_SHAKE, 0.7f, 10);
            CharacterType c = JJKData.character(attacker);
            if (c == CharacterType.SUKUNA) {
                FX.sound(level, attacker.position(), "laugh", 1f, 1f);
                FX.quote(attacker, "quote.jjk.sukuna.black_flash");
            } else if (c == CharacterType.GOJO) {
                FX.quote(attacker, "quote.jjk.gojo.black_flash");
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "FX de Black Flash", t);
        }
    }

    // ------------------------------------------------------------------ Infinito
    private static final Map<LivingEntity, Long> THROTTLE = new WeakHashMap<>();

    private static boolean throttle(LivingEntity e, int ticks) {
        Long last = THROTTLE.get(e);
        if (last != null && tick - last < ticks) return false;
        THROTTLE.put(e, tick);
        return true;
    }

    /** Feedback do Infinito bloqueando algo (ondulação + som), com throttle por alvo. */
    public static void infinityBlocked(ServerLevel level, LivingEntity target, Vec3 from) {
        if (level == null || target == null || !throttle(target, 6)) return;
        Vec3 c = center(target);
        Vec3 pos = c;
        float yaw = target.getYRot();
        if (from != null) {
            Vec3 d = from.subtract(c);
            if (d.lengthSqr() > 1.0E-4) {
                Vec3 n = d.normalize();
                pos = c.add(n.scale(Math.min(1.2, d.length() * 0.5)));
                yaw = (float) (Math.toDegrees(Math.atan2(n.z, n.x)) - 90.0);
            }
        }
        FX.effect(level, JJKIds.FX_INFINITY_BARRIER, pos, yaw, 0f, 1.2f, 12, target);
        FX.particles(level, "infinity", pos, 8, 0.3, 0.01);
        FX.sound(level, pos, "infinity_block", 0.8f, 1f);
    }

    private static final class Stop {
        final LivingEntity owner;
        int age;

        Stop(LivingEntity owner) {
            this.owner = owner;
        }
    }

    private static final Map<Projectile, Stop> STOPPED = new WeakHashMap<>();

    /** JJKEvents: projéteis a &lt; 2.5 blocos de quem tem Infinito param no ar. */
    static void stopProjectilesNear(ServerLevel level, LivingEntity owner) {
        AABB box = owner.getBoundingBox().inflate(2.5);
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, box)) {
            if (!p.isAlive() || STOPPED.containsKey(p)) continue;
            Entity shooter = p.getOwner();
            if (shooter == owner) continue;
            if (shooter instanceof LivingEntity ls && JJKData.flag(ls, JJKIds.FLAG_AMPLIFICATION)) continue;
            p.setDeltaMovement(Vec3.ZERO);
            p.setNoGravity(true);
            p.hurtMarked = true;
            p.addTag(TAG_STOPPED);
            STOPPED.put(p, new Stop(owner));
            if (throttle(owner, 6)) {
                FX.particles(level, "infinity", p.position(), 6, 0.15, 0.01);
                FX.sound(level, p.position(), "infinity_block", 0.6f, 1.3f);
            }
        }
    }

    /** Projéteis parados pelo Infinito deste dono (para o Contra-Ataque do Infinito). */
    public static List<Projectile> stoppedProjectiles(LivingEntity owner) {
        List<Projectile> out = new ArrayList<>();
        if (owner == null) return out;
        for (Map.Entry<Projectile, Stop> en : STOPPED.entrySet()) {
            Projectile p = en.getKey();
            if (p != null && en.getValue().owner == owner && p.isAlive() && !p.isRemoved()) out.add(p);
        }
        return out;
    }

    /** Solta um projétil parado (volta a ter gravidade e deixa de ser rastreado). */
    public static void releaseProjectile(Projectile p) {
        if (p == null) return;
        if (STOPPED.remove(p) != null) {
            p.setNoGravity(false);
            p.removeTag(TAG_STOPPED);
            p.hurtMarked = true;
        }
    }

    // ------------------------------------------------------------------ alvos
    public static boolean canTarget(LivingEntity attacker, LivingEntity target) {
        if (attacker == null || target == null || attacker == target) return false;
        if (!target.isAlive() || target.isRemoved() || target.isSpectator()) return false;
        if (target.isInvulnerable()) return false;
        if (target instanceof Player tp) {
            if (tp.isCreative()) return false;
            if (attacker instanceof Player && !JJKConfig.pvp) return false;
        }
        if (target instanceof OwnableEntity pet && pet.getOwner() == attacker) return false;
        return true;
    }

    // ------------------------------------------------------------------ movimento
    public static void knockback(Entity target, Vec3 dir, double strength) {
        if (target == null || dir == null || dir.lengthSqr() < 1.0E-8 || strength == 0) return;
        double s = strength;
        if (target instanceof LivingEntity l) {
            try {
                s *= Math.max(0.0, 1.0 - l.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            } catch (Throwable ignored) {
                // entidade sem o atributo
            }
        }
        if (s == 0) return;
        Vec3 d = dir.normalize().scale(s);
        target.setDeltaMovement(target.getDeltaMovement().add(d));
        target.hurtMarked = true;
    }

    public static void pull(Entity target, Vec3 toward, double strength) {
        if (target == null || toward == null || strength == 0) return;
        Vec3 d = toward.subtract(target.position().add(0, target.getBbHeight() * 0.5, 0));
        double dist = d.length();
        if (dist < 0.25) return;
        Vec3 v = d.scale(Math.min(strength, dist) / dist);
        target.setDeltaMovement(target.getDeltaMovement().scale(0.6).add(v));
        target.fallDistance = 0;
        target.hurtMarked = true;
    }

    // ------------------------------------------------------------------ paralisia
    private static final class Para {
        WeakReference<Mob> ref;
        long until;
        final boolean original;

        Para(Mob m, long until, boolean original) {
            this.ref = new WeakReference<>(m);
            this.until = until;
            this.original = original;
        }
    }

    private static final Map<UUID, Para> PARALYZED = new HashMap<>();

    public static void paralyze(LivingEntity e, int ticks) {
        try {
            if (e == null || ticks <= 0 || !e.isAlive() || !(e.level() instanceof ServerLevel level)) return;
            long now = level.getGameTime();
            if (e instanceof ServerPlayer p) {
                JJKData.paralyzeUntil(p, now + ticks);
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 9, false, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, ticks, 9, false, false, true));
                FX.screen(p, JJKIds.SFX_VOID_OVERLOAD, 1f, ticks);
                return;
            }
            if (JJKData.isJJK(e)) JJKData.paralyzeUntil(e, now + ticks); // boss: também não usa técnicas
            if (e instanceof Mob m) {
                Para existing = PARALYZED.get(m.getUUID());
                if (existing == null) {
                    boolean original = m.isNoAi();
                    m.setAttached(JJKAttachments.NOAI_RESTORE, original);
                    PARALYZED.put(m.getUUID(), new Para(m, tick + ticks, original));
                } else {
                    existing.until = Math.max(existing.until, tick + ticks);
                    existing.ref = new WeakReference<>(m);
                }
                m.setNoAi(true);
                m.setDeltaMovement(Vec3.ZERO);
                m.hurtMarked = true;
            } else {
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 9, false, false, true));
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "Combat.paralyze falhou", t);
        }
    }

    private static void restoreMob(Mob m, boolean original) {
        try {
            m.setNoAi(original);
            m.removeAttached(JJKAttachments.NOAI_RESTORE);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "falha ao restaurar IA de mob paralisado", t);
        }
    }

    /** JJKEvents (ENTITY_LOAD): mob que foi salvo paralisado e recarregado volta ao normal. */
    static void onEntityLoad(Entity entity) {
        if (!(entity instanceof Mob m)) return;
        Boolean original = m.getAttached(JJKAttachments.NOAI_RESTORE);
        if (original == null) return;
        Para p = PARALYZED.get(m.getUUID());
        if (p == null || tick >= p.until) {
            PARALYZED.remove(m.getUUID());
            restoreMob(m, original);
        } else {
            p.ref = new WeakReference<>(m); // ainda paralisado: continua com a instância nova
        }
    }

    /** JJKEvents: restaura mobs paralisados vencidos e mantém/solta projéteis parados. */
    static void tick() {
        tick++;
        if (!PARALYZED.isEmpty()) {
            for (Iterator<Map.Entry<UUID, Para>> it = PARALYZED.entrySet().iterator(); it.hasNext(); ) {
                Para p = it.next().getValue();
                if (tick < p.until) continue;
                Mob m = p.ref.get();
                if (m != null && !m.isRemoved()) restoreMob(m, p.original);
                it.remove(); // descarregado: o attachment NOAI_RESTORE restaura no ENTITY_LOAD
            }
        }
        if (!STOPPED.isEmpty()) {
            for (Map.Entry<Projectile, Stop> en : new ArrayList<>(STOPPED.entrySet())) {
                Projectile p = en.getKey();
                Stop s = en.getValue();
                if (p == null) continue;
                try {
                    if (p.isRemoved() || !p.isAlive()) {
                        STOPPED.remove(p);
                        continue;
                    }
                    s.age++;
                    LivingEntity o = s.owner;
                    boolean hold = o != null && o.isAlive() && !o.isRemoved() && o.level() == p.level()
                            && JJKData.flag(o, JJKIds.FLAG_INFINITY) && o.distanceToSqr(p) < 64.0;
                    if (s.age > 200) {
                        STOPPED.remove(p);
                        p.discard();
                    } else if (!hold) {
                        releaseProjectile(p);
                    } else {
                        p.setDeltaMovement(Vec3.ZERO);
                    }
                } catch (Throwable t) {
                    STOPPED.remove(p);
                }
            }
        }
    }

    /** SERVER_STOPPING: devolve a IA de todos os mobs paralisados carregados antes de salvar. */
    static void restoreAll() {
        for (Para p : PARALYZED.values()) {
            Mob m = p.ref.get();
            if (m != null && !m.isRemoved()) restoreMob(m, p.original);
        }
        PARALYZED.clear();
        for (Projectile p : new ArrayList<>(STOPPED.keySet())) {
            if (p != null) releaseProjectile(p);
        }
        STOPPED.clear();
    }

    // ------------------------------------------------------------------ raycasts
    private static Vec3 center(LivingEntity e) {
        return e.position().add(0, e.getBbHeight() * 0.5, 0);
    }

    private static double blockDistance(LivingEntity from, Vec3 eye, Vec3 end, double range) {
        BlockHitResult hit = from.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, from));
        return hit.getType() == HitResult.Type.MISS ? range : Math.min(range, hit.getLocation().distanceTo(eye));
    }

    private static LivingEntity entityOnRay(LivingEntity from, Vec3 eye, Vec3 look, double max, Vec3[] hitOut) {
        Vec3 end = eye.add(look.scale(max));
        AABB box = from.getBoundingBox().expandTowards(look.scale(max)).inflate(1.5);
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (LivingEntity e : from.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (e == from || !e.isAlive() || e.isSpectator() || e == from.getVehicle()) continue;
            AABB bb = e.getBoundingBox().inflate(0.35);
            double d;
            Vec3 at;
            if (bb.contains(eye)) {
                d = 0;
                at = eye;
            } else {
                Optional<Vec3> hit = bb.clip(eye, end);
                if (hit.isEmpty()) continue;
                at = hit.get();
                d = eye.distanceToSqr(at);
            }
            if (d < bestD) {
                bestD = d;
                best = e;
                if (hitOut != null) hitOut[0] = at;
            }
        }
        return best;
    }

    public static LivingEntity raycastEntity(LivingEntity from, double range) {
        if (from == null || range <= 0) return null;
        try {
            Vec3 eye = from.getEyePosition();
            Vec3 look = from.getLookAngle();
            double max = blockDistance(from, eye, eye.add(look.scale(range)), range);
            return entityOnRay(from, eye, look, max, null);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "raycastEntity falhou", t);
            return null;
        }
    }

    public static Vec3 raycastPoint(LivingEntity from, double range) {
        Vec3 eye = from.getEyePosition();
        Vec3 look = from.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        try {
            double max = blockDistance(from, eye, end, range);
            Vec3[] hit = new Vec3[1];
            LivingEntity e = entityOnRay(from, eye, look, max, hit);
            if (e != null && hit[0] != null) return hit[0];
            return eye.add(look.scale(max));
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "raycastPoint falhou", t);
            return end;
        }
    }
}
