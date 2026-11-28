package jjk.technique.sukuna;

import java.util.HashSet;
import java.util.Set;

import jjk.JJKIds;
import jjk.core.BlockBreaker;
import jjk.core.Combat;
import jjk.core.Domains;
import jjk.core.FX;
import jjk.core.JJKConfig;
import jjk.core.JJKData;
import jjk.entity.EffectEntity;
import jjk.technique.TechniqueContext;
import jjk.technique.general.TechUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Fuga (família de fogo) e o Santuário Malevolente. */
final class SukunaFire {
    private SukunaFire() {}

    private static final int FIRE = Combat.TECHNIQUE | Combat.FIRE;

    // ================================================================== explosão incendiária
    static void explode(ServerLevel level, LivingEntity caster, Vec3 pos, float radius, float damage) {
        RandomSource rnd = level.getRandom();
        FX.effect(level, JJKIds.FX_FIRE_PILLAR, pos, 0f, 0f, radius, 50, caster);
        FX.effect(level, JJKIds.FX_SHOCKWAVE, pos.add(0, 0.1, 0), 0f, 0f, radius * 1.4f, 20, caster);
        FX.sound(level, pos, "fuga_explode", 2.0f + radius * 0.2f, 0.9f);
        FX.particles(level, "fuga_flame", pos, (int) (40 + radius * 14), radius * 0.5, 0.25);
        FX.sphere(level, "fuga_flame", pos, radius, (int) (radius * 14));
        FX.screenNear(level, pos, radius * 5.0, JJKIds.SFX_SHAKE, Math.min(2.0f, 0.5f + radius * 0.12f), 24);
        FX.screenNear(level, pos, radius * 2.0, JJKIds.SFX_FLASH_WHITE, 0.6f, 6);
        for (LivingEntity e : TechUtil.near(level, caster, pos, radius)) {
            double dist = TechUtil.center(e).distanceTo(pos);
            float fall = (float) (1.0 - 0.55 * Math.min(1.0, dist / radius));
            SukunaVoice.strike(caster, e, damage * fall, FIRE);
            e.igniteForSeconds(6f);
            Vec3 away = TechUtil.center(e).subtract(pos);
            Combat.knockback(e, away.lengthSqr() < 1.0e-4 ? new Vec3(0, 1, 0) : away.normalize().add(0, 0.3, 0), 0.6 + radius * 0.08);
        }
        BlockBreaker.sphere(level, pos, radius * 0.45, 4f, false);
        int fires = (int) (radius * radius * 1.2);
        for (int i = 0; i < fires; i++) {
            double a = rnd.nextDouble() * Math.PI * 2.0;
            double r = Math.sqrt(rnd.nextDouble()) * radius;
            TechUtil.fireAt(level, pos.add(Math.cos(a) * r, 0, Math.sin(a) * r), 100 + rnd.nextInt(120));
        }
    }

    // ================================================================== flecha de fogo
    /**
     * Flecha = EffectEntity FX_FUGA_ARROW movida por velocity. NÃO assume trajetória: a cada tick lê a posição atual
     * (o Azul do Gojo pode puxá-la) e varre o segmento desde a posição anterior.
     */
    static void arrow(ServerLevel level, LivingEntity caster, Vec3 from, Vec3 dir, float scale, double speed,
                      int flight, float radius, float damage) {
        Vec3 d = dir.normalize();
        EffectEntity fx = FX.effect(level, JJKIds.FX_FUGA_ARROW, from, TechUtil.yaw(d), TechUtil.pitch(d), scale, flight + 10, caster);
        if (fx == null) {
            explode(level, caster, from.add(d.scale(8)), radius, damage);
            return;
        }
        fx.velocity(d.scale(speed));
        final Vec3[] last = {from};
        final int[] age = {0};
        final boolean[] done = {false};
        TechUtil.onTick(fx, "fuga_arrow", e -> {
            if (done[0]) return;
            Vec3 now = e.position();
            Vec3 prev = last[0];
            last[0] = now;
            age[0]++;
            FX.particles(level, "fuga_flame", now, 6, 0.25 * scale, 0.02);
            Vec3 seg = now.subtract(prev);
            double len = seg.length();
            Vec3 impact = null;
            if (len > 1.0e-4) {
                Vec3 sd = seg.scale(1.0 / len);
                int steps = Math.max(1, (int) Math.ceil(len / 0.4));
                for (int i = 1; i <= steps && impact == null; i++) {
                    Vec3 p = prev.add(seg.scale(i / (double) steps));
                    if (TechUtil.solid(level, BlockPos.containing(p))) impact = p.subtract(sd.scale(0.5));
                }
                if (impact == null) {
                    for (LivingEntity t : TechUtil.near(level, caster, prev.add(seg.scale(0.5)), len * 0.5 + 3.0)) {
                        if (TechUtil.distToSegment(TechUtil.center(t), prev, now) <= 1.1 + t.getBbWidth() * 0.5) {
                            impact = TechUtil.center(t);
                            break;
                        }
                    }
                }
            }
            if (impact == null && age[0] >= flight) impact = now;
            if (impact != null) {
                done[0] = true;
                e.discard();
                explode(level, caster, impact, radius, damage);
            }
        });
    }

    // ================================================================== 12. Fuga — "Abrir"
    static boolean fuga(TechniqueContext ctx) {
        final ServerLevel level = ctx.level;
        final LivingEntity c = ctx.caster;
        final float ch = ctx.player() == null ? Math.max(ctx.charge, 0.6f) : ctx.charge;
        final float power = ctx.power;
        ctx.anim(JJKIds.ANIM_BOW_FUGA);
        SukunaVoice.say(c, "quote.jjk.sukuna.fuga");
        FX.sound(level, c.position(), "fuga_charge", 1.4f, 1.0f);
        TechUtil.repeat(level, 12, "fuga_charge", t -> {
            if (t >= 12 || !c.isAlive()) return false;
            Vec3 hand = c.getEyePosition().add(c.getLookAngle().scale(1.0));
            FX.particles(level, "fuga_flame", hand, 4 + t, 0.3, 0.01);
            return true;
        });
        TechUtil.later(level, 12, "fuga", () -> {
            if (!c.isAlive()) return;
            Vec3 d = ctx.look().normalize();
            Vec3 from = c.getEyePosition().add(d.scale(1.5));
            SukunaVoice.say(c, "quote.jjk.sukuna.fuga_open");
            FX.sound(level, from, "fuga_fire", 1.8f, 1.0f);
            FX.screenNear(level, from, 16, JJKIds.SFX_SHAKE, 0.4f, 6);
            arrow(level, c, from, d, 1.0f + ch, 1.8 + 0.6 * ch, 60, 5f + 5f * ch, (22f + 30f * ch) * power);
        });
        return true;
    }

    // ================================================================== 13. Fuga dispersa
    static boolean fugaScatter(TechniqueContext ctx) {
        final ServerLevel level = ctx.level;
        final LivingEntity c = ctx.caster;
        final float power = ctx.power;
        ctx.anim(JJKIds.ANIM_BOW_FUGA);
        SukunaVoice.say(c, "quote.jjk.sukuna.fuga_full");
        FX.sound(level, c.position(), "fuga_charge", 1.2f, 1.3f);
        final float[] angles = {-24f, -12f, 0f, 12f, 24f};
        for (int i = 0; i < angles.length; i++) {
            final float ang = angles[i];
            TechUtil.later(level, 8 + i * 2, "fuga_scatter", () -> {
                if (!c.isAlive()) return;
                Vec3 d = TechUtil.rotY(ctx.look().normalize(), ang);
                Vec3 from = c.getEyePosition().add(d.scale(1.5));
                FX.sound(level, from, "fuga_fire", 1.2f, 1.1f + ang * 0.005f);
                FX.particles(level, "fuga_flame", from, 8, 0.3, 0.05);
                arrow(level, c, from, d, 0.8f, 2.0, 45, 3.5f, 14f * power);
            });
        }
        return true;
    }

    // ================================================================== 14. Lâmina de Fogo
    static boolean fireBlade(TechniqueContext ctx) {
        final ServerLevel level = ctx.level;
        final LivingEntity c = ctx.caster;
        final Vec3 origin = c.position();
        final Vec3 fwd = TechUtil.flat(ctx.look());
        final Vec3 look = ctx.look();
        final float power = ctx.power;
        ctx.anim(JJKIds.ANIM_SLASH);
        FX.sound(level, ctx.eye(), "fuga_fire", 1.2f, 1.3f);
        FX.sound(level, ctx.eye(), "slash", 1.0f, 0.8f);
        SukunaVoice.maybe(c, 0.5f, "quote.jjk.sukuna.fire_blade", "quote.jjk.sukuna.bored");
        EffectEntity fx = FX.effect(level, JJKIds.FX_SLASH, ctx.eye().add(look.scale(1.2)), TechUtil.yaw(look), TechUtil.pitch(look), 3.2f, 8, c);
        if (fx != null) {
            fx.setRoll((c.getRandom().nextFloat() - 0.5f) * 20f);
            fx.velocity(look.scale(0.9));
            TechUtil.onTick(fx, "fire_blade", e -> FX.particles(level, "fuga_flame", e.position(), 10, 1.2, 0.03));
        }
        final Set<Integer> hit = new HashSet<>();
        TechUtil.repeat(level, 7, "fire_blade", t -> {
            if (t >= 6) return false;
            double r = 2.0 + t * 1.0;
            for (int a = -60; a <= 60; a += 12) {
                Vec3 d = TechUtil.rotY(fwd, a);
                Vec3 p = origin.add(d.scale(r));
                FX.particles(level, "fuga_flame", p.add(0, 1.0, 0), 3, 0.3, 0.02);
                if (t % 2 == 1) TechUtil.fireAt(level, p, 70 + level.getRandom().nextInt(50));
            }
            for (LivingEntity e : TechUtil.near(level, c, origin.add(0, 1, 0), r + 1.0)) {
                if (hit.contains(e.getId())) continue;
                Vec3 to = TechUtil.flat(e.position().subtract(origin));
                if (to.dot(fwd) < 0.45) continue;
                hit.add(e.getId());
                SukunaVoice.strike(c, e, 11f * power, FIRE);
                e.igniteForSeconds(4f);
                FX.particles(level, "fuga_flame", TechUtil.center(e), 12, 0.4, 0.05);
            }
            return true;
        });
        return true;
    }

    // ================================================================== 17/18. Santuário Malevolente
    static boolean shrine(TechniqueContext ctx) { return openShrine(ctx, false); }

    static boolean shrineFuga(TechniqueContext ctx) { return openShrine(ctx, true); }

    private static final int SHRINE_TICKS = 240;

    private static boolean openShrine(TechniqueContext ctx, boolean finalFuga) {
        final ServerLevel level = ctx.level;
        final LivingEntity c = ctx.caster;
        if (JJKData.domainMeter(c) < 100f) return ctx.fail("msg.jjk.domain_meter");
        if (Domains.hasDomain(c)) return ctx.fail("msg.jjk.domain_active");
        final float radius = JJKConfig.domainRadius * 1.6f;
        final float power = ctx.power;
        final Vec3 center = c.position();
        final int[] lastT = {0};
        final int[] n = {0};
        final int sure = Combat.TECHNIQUE | Combat.SURE_HIT | Combat.NO_KNOCKBACK;

        Domains.DomainTick tick = (d, t) -> {
            try {
                int k = n[0]++;
                lastT[0] = k;
                RandomSource rnd = level.getRandom();
                Vec3 mid = d.center;
                float r = d.radius;
                // --- acerto garantido a cada 5 ticks
                if (k % 5 == 0) {
                    for (LivingEntity v : d.sureHitVictims()) {
                        Vec3 vc = TechUtil.center(v);
                        if (JJKData.isJJK(v)) {
                            // Clivar: adapta-se a quem tem energia amaldiçoada
                            float dmg = Math.min(3f + 0.04f * v.getMaxHealth(), 12f) * power;
                            FX.effect(level, JJKIds.FX_CLEAVE, vc, rnd.nextFloat() * 360f, 0f, Math.max(1.0f, v.getBbWidth() * 1.5f), 6, d.owner);
                            SukunaVoice.strike(d.owner, v, dmg, sure);
                        } else {
                            // Desmantelar: tudo o que não tem energia
                            EffectEntity s = FX.effect(level, JJKIds.FX_SLASH, vc, rnd.nextFloat() * 360f, (rnd.nextFloat() - 0.5f) * 60f, 1.4f, 5, d.owner);
                            if (s != null) s.setRoll((rnd.nextFloat() - 0.5f) * 180f);
                            SukunaVoice.strike(d.owner, v, 5f * power, sure);
                        }
                        FX.particles(level, "shrine_slash", vc, 6, 0.4, 0.05);
                        FX.particles(level, "shrine_blood", vc, 4, 0.3, 0.05);
                    }
                }
                // --- cortes visíveis pelo ar
                for (int i = 0; i < 3; i++) {
                    Vec3 p = randomIn(rnd, mid, r);
                    Vec3 dir = new Vec3(rnd.nextDouble() - 0.5, (rnd.nextDouble() - 0.5) * 0.5, rnd.nextDouble() - 0.5);
                    if (dir.lengthSqr() < 1.0e-4) dir = new Vec3(1, 0, 0);
                    dir = dir.normalize();
                    EffectEntity s = FX.effect(level, JJKIds.FX_SLASH, p, TechUtil.yaw(dir), TechUtil.pitch(dir), 1.4f + rnd.nextFloat() * 1.8f, 6, d.owner);
                    if (s != null) {
                        s.setRoll((rnd.nextFloat() - 0.5f) * 180f);
                        s.velocity(dir.scale(1.5));
                    }
                    FX.particles(level, "shrine_slash", p, 2, 0.5, 0.02);
                }
                if (k % 4 == 0) FX.sound(level, randomIn(rnd, mid, r * 0.7f), "slash", 0.8f, 0.8f + rnd.nextFloat() * 0.6f);
                // --- o terreno frágil vira pó (amostragem)
                for (int i = 0; i < 28; i++) {
                    BlockPos bp = BlockPos.containing(randomIn(rnd, mid, r));
                    if (TechUtil.fragile(level, bp, 0.6f)) BlockBreaker.queue(level, bp, 0.6f, false);
                }
                if (k % 20 == 0) FX.screenNear(level, mid, r, JJKIds.SFX_SHRINE_TINT, 1.0f, 30);
                if (finalFuga && k == SHRINE_TICKS - 40) {
                    SukunaVoice.say(d.owner, "quote.jjk.sukuna.fuga");
                    FX.sound(level, mid, "fuga_charge", 3.0f, 0.8f);
                }
                if (finalFuga && k >= SHRINE_TICKS - 40) FX.particles(level, "fuga_flame", mid.add(0, 1.5, 0), 12, r * 0.3, 0.05);
            } catch (Throwable ex) {
                TechUtil.log("malevolent_shrine.tick", ex);
            }
        };
        Runnable onEnd = () -> {
            try {
                boolean natural = lastT[0] >= SHRINE_TICKS - 12;
                if (finalFuga && natural && c.isAlive()) {
                    SukunaVoice.say(c, "quote.jjk.sukuna.fuga_open");
                    FX.sound(level, center, "fuga_fire", 3.0f, 0.7f);
                    explode(level, c, center.add(0, 1.0, 0), radius * 0.8f, 45f * power);
                    // anel externo de pilares
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4.0;
                        Vec3 p = center.add(Math.cos(a) * radius * 0.55, 0, Math.sin(a) * radius * 0.55);
                        FX.effect(level, JJKIds.FX_FIRE_PILLAR, p, 0f, 0f, radius * 0.3f, 50, c);
                    }
                    TechUtil.later(level, 30, "shrine_fuga", () -> SukunaVoice.say(c, "quote.jjk.sukuna.shrine_fuga"));
                } else if (natural && c.isAlive()) {
                    SukunaVoice.say(c, "quote.jjk.sukuna.shrine_end");
                }
            } catch (Throwable ex) {
                TechUtil.log("malevolent_shrine.end", ex);
            }
        };

        if (!Domains.open(c, JJKIds.DOMAIN_SHRINE, radius, SHRINE_TICKS, tick, onEnd)) return ctx.fail("msg.jjk.domain_failed");
        JJKData.addDomainMeter(c, -100f);
        ctx.anim(JJKIds.ANIM_SIGN_SUKUNA);
        SukunaVoice.say(c, "quote.jjk.sukuna.domain");
        FX.sound(level, center, "domain_shrine", 3.0f, 1.0f);
        FX.screenNear(level, center, radius, JJKIds.SFX_SHRINE_TINT, 1.0f, 40);
        FX.screenNear(level, center, radius * 1.5, JJKIds.SFX_SHAKE, 0.8f, 20);
        FX.ring(level, "shrine_blood", center.add(0, 0.1, 0), 3.0, 40);
        return true;
    }

    private static Vec3 randomIn(RandomSource rnd, Vec3 mid, float r) {
        double a = rnd.nextDouble() * Math.PI * 2.0;
        double h = Math.sqrt(rnd.nextDouble()) * r;
        double y = (rnd.nextDouble() * 0.55 - 0.1) * r;
        return mid.add(Math.cos(a) * h, Math.max(-2.0, y), Math.sin(a) * h);
    }
}
