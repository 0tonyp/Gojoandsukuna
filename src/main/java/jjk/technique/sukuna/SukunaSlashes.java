package jjk.technique.sukuna;

import java.util.HashSet;
import java.util.Set;

import jjk.JJKIds;
import jjk.core.BlockBreaker;
import jjk.core.Combat;
import jjk.core.FX;
import jjk.core.JJKData;
import jjk.entity.EffectEntity;
import jjk.technique.ChannelAction;
import jjk.technique.TechniqueContext;
import jjk.technique.general.TechUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Desmantelar (família), Clivar (família), Teia de Aranha e Corte do Mundo. */
final class SukunaSlashes {
    private SukunaSlashes() {}

    private static final int TECH = Combat.TECHNIQUE;

    // ================================================================== corte voador (base de todos os Desmantelar)
    /**
     * Corte VISÍVEL (FX_SLASH) movido por velocity. A cada tick lê a posição ATUAL do efeito (o Vermelho do Gojo pode
     * desviá-lo), varre o segmento percorrido: primeiro alvo leva o dano e o corte some; blocos frágeis são cortados;
     * bloco duro demais para o corte.
     */
    static void slash(ServerLevel level, LivingEntity caster, Vec3 from, Vec3 dir, float roll, float scale,
                      double speed, double range, float damage, float maxHardness, int flags) {
        Vec3 d = dir.normalize();
        int life = Math.max(2, (int) Math.ceil(range / speed));
        EffectEntity fx = FX.effect(level, JJKIds.FX_SLASH, from, TechUtil.yaw(d), TechUtil.pitch(d), scale, life + 3, caster);
        if (fx == null) return;
        fx.setRoll(roll);
        fx.velocity(d.scale(speed));
        final Vec3[] last = {from};
        final int[] age = {0};
        final double reach = 0.5 + scale * 0.45;
        TechUtil.onTick(fx, "slash", e -> {
            Vec3 now = e.position();
            Vec3 prev = last[0];
            last[0] = now;
            if (++age[0] > life) { e.discard(); return; }
            Vec3 seg = now.subtract(prev);
            double len = seg.length();
            if (len < 1.0e-4) return;
            Vec3 sd = seg.scale(1.0 / len);
            if (age[0] % 2 == 0) FX.particles(level, "slash", now, 2, 0.15 * scale, 0.0);

            // --- primeiro alvo no segmento
            LivingEntity hit = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity t : TechUtil.near(level, caster, prev.add(seg.scale(0.5)), len * 0.5 + reach + 1.5)) {
                if (TechUtil.distToSegment(TechUtil.center(t), prev, now) > reach + t.getBbWidth() * 0.5) continue;
                double along = TechUtil.center(t).distanceToSqr(prev);
                if (along < best) { best = along; hit = t; }
            }
            if (hit != null) {
                Vec3 c = TechUtil.center(hit);
                SukunaVoice.strike(caster, hit, damage, flags);
                FX.particles(level, "slash", c, 10, 0.4, 0.05);
                FX.particles(level, "shrine_blood", c, 6, 0.3, 0.05);
                FX.sound(level, c, "slash", 0.9f, 1.1f + level.getRandom().nextFloat() * 0.3f);
                e.discard();
                return;
            }

            // --- blocos: linha central + as duas pontas da lâmina (eixo inclinado pelo roll)
            Vec3 rightV = TechUtil.right(sd);
            Vec3 upV = rightV.cross(sd).normalize();
            double rr = Math.toRadians(roll);
            Vec3 blade = rightV.scale(Math.cos(rr)).add(upV.scale(Math.sin(rr))).scale(0.5 * scale);
            int steps = Math.max(1, (int) Math.ceil(len / 0.5));
            for (int i = 1; i <= steps; i++) {
                Vec3 p = prev.add(seg.scale(i / (double) steps));
                BlockPos bp = BlockPos.containing(p);
                if (TechUtil.fragile(level, bp, maxHardness)) {
                    BlockBreaker.queue(level, bp, maxHardness, false);
                } else if (TechUtil.solid(level, bp)) {
                    FX.particles(level, "impact", p, 6, 0.2, 0.05);
                    FX.particles(level, "slash", p, 4, 0.2, 0.02);
                    e.discard();
                    return;
                }
                BlockPos b1 = BlockPos.containing(p.add(blade));
                BlockPos b2 = BlockPos.containing(p.subtract(blade));
                if (TechUtil.fragile(level, b1, maxHardness)) BlockBreaker.queue(level, b1, maxHardness, false);
                if (TechUtil.fragile(level, b2, maxHardness)) BlockBreaker.queue(level, b2, maxHardness, false);
            }
        });
    }

    // ================================================================== 4. Desmantelar
    static boolean dismantle(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        RandomSource rnd = c.getRandom();
        Vec3 look = ctx.look();
        Vec3 from = ctx.eye().add(look.scale(1.0));
        ctx.anim(JJKIds.ANIM_SLASH);
        FX.sound(level, from, "slash", 1.0f, 0.9f + rnd.nextFloat() * 0.25f);
        FX.particles(level, "slash", from, 6, 0.3, 0.02);
        SukunaVoice.maybe(c, 0.4f, "quote.jjk.sukuna.dismantle", "quote.jjk.sukuna.slice_three", "quote.jjk.sukuna.dismantle");
        float roll = (rnd.nextFloat() - 0.5f) * 80f;
        slash(level, c, from, look, roll, 1.6f, 2.4, 24, 9f * ctx.power, 0.6f, TECH);
        return true;
    }

    // ================================================================== 5. Leque
    static boolean fan(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        RandomSource rnd = c.getRandom();
        Vec3 look = ctx.look();
        Vec3 eye = ctx.eye();
        ctx.anim(JJKIds.ANIM_SLASH);
        FX.sound(level, eye, "slash", 1.2f, 0.8f);
        SukunaVoice.maybe(c, 0.5f, "quote.jjk.sukuna.dismantle", "quote.jjk.sukuna.know_place");
        float[] angles = {-30f, -15f, 0f, 15f, 30f};
        float[] rolls = {-60f, -28f, 0f, 28f, 60f};
        for (int i = 0; i < angles.length; i++) {
            Vec3 d = TechUtil.rotY(look, angles[i]);
            float roll = rolls[i] + (rnd.nextFloat() - 0.5f) * 16f;
            Vec3 from = eye.add(d.scale(1.0));
            FX.particles(level, "slash", from, 3, 0.2, 0.02);
            slash(level, c, from, d, roll, 1.4f, 2.2, 20, 7f * ctx.power, 0.6f, TECH);
        }
        return true;
    }

    // ================================================================== 6. Rajada (canal)
    static final ChannelAction BARRAGE = new ChannelAction() {
        @Override
        public boolean tick(TechniqueContext ctx, int tick) {
            try {
                ServerLevel level = ctx.level;
                LivingEntity c = ctx.caster;
                if (!c.isAlive()) return false;
                RandomSource rnd = c.getRandom();
                if (tick % 8 == 0) ctx.anim(JJKIds.ANIM_SLASH);
                if (tick == 0) SukunaVoice.maybe(c, 0.6f, "quote.jjk.sukuna.barrage", "quote.jjk.sukuna.dismantle");
                if (tick % 3 == 0) {
                    Vec3 look = ctx.look();
                    Vec3 d = look.add((rnd.nextDouble() - 0.5) * 0.16, (rnd.nextDouble() - 0.5) * 0.12,
                            (rnd.nextDouble() - 0.5) * 0.16).normalize();
                    Vec3 side = TechUtil.right(look).scale((rnd.nextDouble() - 0.5) * 1.2);
                    Vec3 from = ctx.eye().add(look.scale(1.0)).add(side).add(0, (rnd.nextDouble() - 0.5) * 0.6, 0);
                    float roll = (rnd.nextFloat() - 0.5f) * 180f;
                    slash(level, c, from, d, roll, 1.1f + rnd.nextFloat() * 0.5f, 2.6, 22, 4.5f * ctx.power, 0.6f, TECH);
                    FX.sound(level, from, "slash", 0.7f, 1.0f + rnd.nextFloat() * 0.5f);
                    FX.particles(level, "slash", from, 2, 0.2, 0.02);
                }
                return tick < 200;
            } catch (Throwable ex) {
                TechUtil.log("dismantle_barrage", ex);
                return false;
            }
        }

        @Override
        public void end(TechniqueContext ctx, int ticks) {
            try {
                if (ticks > 30) SukunaVoice.maybe(ctx.caster, 0.6f, SukunaVoice.SCORN);
            } catch (Throwable ex) {
                TechUtil.log("dismantle_barrage.end", ex);
            }
        }
    };

    // ================================================================== 7. Grade
    static boolean grid(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        LivingEntity tgt = ctx.target();
        final Vec3 center = tgt != null ? tgt.position() : ctx.aim(24);
        final Vec3 ax = TechUtil.flat(ctx.look());
        final Vec3 az = TechUtil.right(ax);
        final float power = ctx.power;
        ctx.anim(JJKIds.ANIM_SLASH);
        FX.sound(level, center, "slash_heavy", 1.4f, 1.0f);
        SukunaVoice.maybe(c, 0.6f, "quote.jjk.sukuna.grid", "quote.jjk.sukuna.slice_three");
        FX.effect(level, JJKIds.FX_SLASH_GRID, center.add(0, 1.2, 0), TechUtil.yaw(ax), 0f, 7f, 24, c);
        TechUtil.repeat(level, 10, "dismantle_grid", t -> {
            if (t >= 10) return false;
            int i = t % 5;
            double off = -3.0 + i * 1.5;
            Vec3 a, b;
            if (t < 5) {
                a = center.add(az.scale(off)).subtract(ax.scale(3.5));
                b = center.add(az.scale(off)).add(ax.scale(3.5));
            } else {
                a = center.add(ax.scale(off)).subtract(az.scale(3.5));
                b = center.add(ax.scale(off)).add(az.scale(3.5));
            }
            a = a.add(0, 1.0, 0);
            b = b.add(0, 1.0, 0);
            Vec3 d = b.subtract(a);
            FX.line(level, "slash", a, b, 0.5);
            EffectEntity s = FX.effect(level, JJKIds.FX_SLASH, a, TechUtil.yaw(d), 0f, 2.2f, 7, c);
            if (s != null) {
                s.setRoll(t < 5 ? 80f : -80f);
                s.velocity(d.scale(1.0 / 6.0));
            }
            BlockBreaker.line(level, a, b, 0.9, 2f, false);
            BlockBreaker.line(level, a.add(0, 1.5, 0), b.add(0, 1.5, 0), 0.9, 2f, false);
            for (LivingEntity e : TechUtil.near(level, c, center.add(0, 1, 0), 7.0)) {
                if (Math.abs(e.getY() - center.y) > 4.0) continue;
                if (TechUtil.distToSegmentXZ(e.position(), a, b) > 1.1 + e.getBbWidth() * 0.5) continue;
                SukunaVoice.strike(c, e, 5f * power, TECH | Combat.NO_KNOCKBACK);
                FX.particles(level, "shrine_blood", TechUtil.center(e), 4, 0.3, 0.04);
            }
            FX.sound(level, b, "slash", 0.9f, 0.8f + i * 0.1f);
            return true;
        });
        return true;
    }

    // ================================================================== 8. Corte de Terreno
    static boolean terrainCut(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        final Vec3 dir = ctx.look();
        final Vec3 from = ctx.eye().add(0, -0.3, 0);
        final float power = ctx.power;
        ctx.anim(JJKIds.ANIM_SLASH);
        FX.sound(level, from, "slash_heavy", 1.6f, 0.8f);
        SukunaVoice.maybe(c, 0.7f, "quote.jjk.sukuna.terrain", "quote.jjk.sukuna.dismantle");
        EffectEntity fx = FX.effect(level, JJKIds.FX_SLASH, from.add(dir.scale(1.5)), TechUtil.yaw(dir), TechUtil.pitch(dir), 3.6f, 12, c);
        if (fx != null) {
            fx.setRoll(90f);
            fx.velocity(dir.scale(3.0));
        }
        FX.screenNear(level, from, 24, JJKIds.SFX_SHAKE, 0.8f, 12);
        final Set<Integer> hit = new HashSet<>();
        TechUtil.repeat(level, 10, "terrain_cut", t -> {
            if (t >= 10) return false;
            Vec3 a = from.add(dir.scale(t * 3.0 + 1.5));
            Vec3 b = from.add(dir.scale(t * 3.0 + 4.5));
            BlockBreaker.line(level, a, b, 1.5, 50f, false);
            FX.line(level, "slash", a, b, 0.6);
            FX.particles(level, "impact", b, 8, 1.0, 0.05);
            for (LivingEntity e : TechUtil.near(level, c, a.add(b).scale(0.5), 4.0)) {
                if (hit.contains(e.getId())) continue;
                if (TechUtil.distToSegment(TechUtil.center(e), a, b) > 2.2 + e.getBbWidth() * 0.5) continue;
                hit.add(e.getId());
                SukunaVoice.strike(c, e, 16f * power, TECH);
                FX.particles(level, "shrine_blood", TechUtil.center(e), 8, 0.4, 0.05);
            }
            if (t % 3 == 0) FX.sound(level, b, "slash_heavy", 1.0f, 0.7f + t * 0.03f);
            return true;
        });
        return true;
    }

    // ================================================================== alvo de contato
    static LivingEntity contactTarget(TechniqueContext ctx, double reach) {
        LivingEntity c = ctx.caster;
        LivingEntity t = ctx.target();
        if (t != null && t.isAlive() && t.distanceTo(c) <= reach + t.getBbWidth() * 0.5 + 0.5) return t;
        Vec3 eye = ctx.eye();
        Vec3 look = ctx.look();
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (LivingEntity e : ctx.near(eye.add(look.scale(reach * 0.5)), reach * 0.5 + 1.5)) {
            Vec3 to = TechUtil.center(e).subtract(eye);
            double d = to.length();
            if (d > reach + e.getBbWidth() * 0.5 + 0.5) continue;
            if (d > 0.01 && to.scale(1.0 / d).dot(look) < 0.35) continue;
            if (d < bd) { bd = d; best = e; }
        }
        return best;
    }

    // ================================================================== 9. Clivar
    static boolean cleave(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        LivingEntity t = contactTarget(ctx, 4.0);
        ctx.anim(JJKIds.ANIM_SLASH);
        if (t == null) {
            // Clivar se adapta à resistência: sem alvo vivo, fatia o bloco tocado, seja qual for a dureza (até 50).
            Vec3 p = ctx.aim(4.0);
            BlockPos bp = BlockPos.containing(p.add(ctx.look().scale(0.2)));
            if (!TechUtil.solid(level, bp)) return ctx.fail("msg.jjk.no_target");
            BlockBreaker.sphere(level, p, 1.3, 50f, false);
            FX.effect(level, JJKIds.FX_CLEAVE, p, TechUtil.yaw(ctx.look()), 0f, 1.6f, 10, c);
            FX.sound(level, p, "cleave", 1.0f, 1.1f);
            FX.particles(level, "slash", p, 12, 0.5, 0.05);
            return true;
        }
        float max = t.getMaxHealth();
        float dmg = Math.min(8f + 0.18f * max, 40f) * ctx.power;
        Vec3 tc = TechUtil.center(t);
        FX.effect(level, JJKIds.FX_CLEAVE, tc, TechUtil.yaw(ctx.look()), 0f, Math.max(1.2f, t.getBbWidth() * 1.6f), 12, c);
        FX.sound(level, tc, "cleave", 1.2f, 1.0f);
        FX.particles(level, "slash", tc, 16, 0.5, 0.06);
        FX.particles(level, "shrine_blood", tc, 10, 0.4, 0.06);
        SukunaVoice.maybe(c, 0.45f, "quote.jjk.sukuna.cleave", "quote.jjk.sukuna.cleave", "quote.jjk.sukuna.pathetic");
        SukunaVoice.strike(c, t, dmg, TECH);
        if (ctx.player() != null) FX.screen(ctx.player(), JJKIds.SFX_SHAKE, 0.3f, 5);
        return true;
    }

    // ================================================================== 10. Clivar carregado
    static boolean cleaveCharged(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        final LivingEntity t = contactTarget(ctx, 4.5);
        if (t == null) return ctx.fail("msg.jjk.no_target");
        final float ch = ctx.player() == null ? Math.max(ctx.charge, 0.6f) : ctx.charge;
        final float power = ctx.power;
        ctx.anim(JJKIds.ANIM_SLASH);
        SukunaVoice.say(c, "quote.jjk.sukuna.cleave");
        FX.sound(level, c.position(), "slash_heavy", 1.0f, 0.6f);
        FX.particles(level, "slash", TechUtil.center(t), 8, 0.6, 0.01);
        // lento: o golpe só cai 6 ticks depois — dá para escapar
        TechUtil.later(level, 6, "cleave_charged", () -> {
            if (!c.isAlive() || !t.isAlive() || t.distanceTo(c) > 6.5f + t.getBbWidth()) return;
            float max = t.getMaxHealth();
            float frac = 0.15f + 0.30f * ch;                 // até 45% da vida máx
            float raw = 10f + frac * max;
            float cap = 50f + 70f * ch;                      // limite contra bosses
            float dmg = Math.min(raw, cap) * power;
            Vec3 tc = TechUtil.center(t);
            FX.effect(level, JJKIds.FX_CLEAVE, tc, c.getYRot(), 0f, Math.max(2.0f, t.getBbWidth() * 2.4f) + ch, 18, c);
            FX.sound(level, tc, "cleave", 1.8f, 0.7f);
            FX.particles(level, "slash", tc, 40, 0.9, 0.1);
            FX.particles(level, "shrine_blood", tc, 30, 0.7, 0.1);
            FX.screenNear(level, tc, 16, JJKIds.SFX_SHAKE, 0.6f + 0.6f * ch, 10);
            Combat.paralyze(t, 10 + (int) (20 * ch));
            SukunaVoice.strike(c, t, dmg, TECH);
            Combat.knockback(t, TechUtil.flat(tc.subtract(c.position())), 0.8 + ch);
            BlockBreaker.sphere(level, t.position(), 1.5 + ch, 3f, false);
        });
        return true;
    }

    // ================================================================== 11. Teia de Aranha
    static boolean spiderWeb(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        final Vec3 center = c.position();
        final float power = ctx.power;
        final double baseAngle = Math.toRadians(c.getYRot());
        ctx.anim(JJKIds.ANIM_SLAM);
        FX.sound(level, center, "cleave", 1.6f, 0.7f);
        FX.sound(level, center, "impact", 1.4f, 0.8f);
        FX.effect(level, JJKIds.FX_WEB_CRACK, center.add(0, 0.05, 0), c.getYRot(), 0f, 9f, 60, c);
        FX.screenNear(level, center, 20, JJKIds.SFX_SHAKE, 0.9f, 14);
        SukunaVoice.maybe(c, 0.6f, "quote.jjk.sukuna.web", "quote.jjk.sukuna.kneel");
        final Set<Integer> hit = new HashSet<>();
        final double[] rings = {3.0, 6.0, 9.0};
        TechUtil.repeat(level, 7, "spider_web", t -> {
            if (t >= 6) return false;
            double r0 = 1.5 + t * 1.5;
            double r1 = r0 + 1.5;
            // 8 raios crescendo
            for (int k = 0; k < 8; k++) {
                double a = baseAngle + k * Math.PI / 4.0;
                Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                Vec3 p0 = center.add(d.scale(r0)).add(0, -0.5, 0);
                Vec3 p1 = center.add(d.scale(r1)).add(0, -0.5, 0);
                BlockBreaker.line(level, p0, p1, 0.6, 6f, false);
                FX.particles(level, "impact", p1.add(0, 0.8, 0), 3, 0.3, 0.08);
                FX.particles(level, "slash", p1.add(0, 0.8, 0), 2, 0.3, 0.02);
            }
            // 3 anéis quando a rachadura alcança o raio
            for (double ring : rings) {
                if (ring <= r0 || ring > r1) continue;
                int points = (int) (ring * 10);
                for (int i = 0; i < points; i++) {
                    double a = i * Math.PI * 2.0 / points;
                    BlockPos bp = BlockPos.containing(center.x + Math.cos(a) * ring, center.y - 0.5, center.z + Math.sin(a) * ring);
                    BlockBreaker.queue(level, bp, 6f, false);
                }
                FX.ring(level, "impact", center.add(0, 0.3, 0), ring, (int) (ring * 6));
                FX.sound(level, center, "impact", 0.9f, 1.3f - (float) ring * 0.05f);
            }
            // quem está em cima: dano + lançado para cima
            for (LivingEntity e : TechUtil.near(level, c, center, r1 + 0.5)) {
                if (hit.contains(e.getId())) continue;
                if (Math.abs(e.getY() - center.y) > 3.0) continue;
                hit.add(e.getId());
                SukunaVoice.strike(c, e, 14f * power, TECH | Combat.NO_KNOCKBACK);
                Vec3 out = TechUtil.flat(e.position().subtract(center)).scale(0.25);
                TechUtil.launch(e, new Vec3(out.x, 0.95, out.z));
                FX.particles(level, "impact", e.position(), 8, 0.4, 0.1);
            }
            return true;
        });
        return true;
    }

    // ================================================================== 21. Corte do Mundo
    static boolean worldSlash(TechniqueContext ctx) {
        final ServerLevel level = ctx.level;
        final LivingEntity c = ctx.caster;
        if (ctx.player() != null && ctx.heldTicks < 10) return ctx.fail("msg.jjk.need_charge");
        final float ch = ctx.player() == null ? 1.0f : ctx.charge;
        final float power = ctx.power;
        ctx.anim(JJKIds.ANIM_CHARGE);
        SukunaVoice.say(c, "quote.jjk.sukuna.world_slash_chant");
        FX.sound(level, c.position(), "slash_heavy", 1.0f, 0.5f);
        FX.screenNear(level, c.position(), 32, JJKIds.SFX_VIGNETTE, 0.8f, 14);
        TechUtil.repeat(level, 12, "world_slash_chant", t -> {
            if (t >= 12 || !c.isAlive()) return false;
            FX.ring(level, "slash", c.position().add(0, 0.2 + t * 0.15, 0), 1.6 - t * 0.08, 10);
            return true;
        });
        TechUtil.later(level, 12, "world_slash", () -> {
            if (!c.isAlive()) return;
            final Vec3 dir = ctx.look().normalize();
            final Vec3 from = c.getEyePosition();
            final Vec3 rightV = TechUtil.right(dir);
            final Vec3 upV = rightV.cross(dir).normalize();
            JJKData.playAnim(c, JJKIds.ANIM_SLASH);
            SukunaVoice.say(c, "quote.jjk.sukuna.world_slash");
            FX.sound(level, from, "world_slash", 3.0f, 1.0f);
            FX.screenNear(level, from, 72, JJKIds.SFX_FLASH_WHITE, 0.9f, 8);
            FX.screenNear(level, from, 72, JJKIds.SFX_SHAKE, 1.5f, 24);
            EffectEntity fx = FX.effect(level, JJKIds.FX_WORLD_SLASH, from.add(dir.scale(2.0)), TechUtil.yaw(dir), TechUtil.pitch(dir),
                    6f + 4f * ch, 22, c);
            if (fx != null) {
                fx.setRoll(84f);
                fx.velocity(dir.scale(4.0));
            }
            final Set<Integer> hit = new HashSet<>();
            final int flags = TECH | Combat.IGNORE_INFINITY | Combat.IGNORE_SIMPLE_DOMAIN;
            final float dmg = 90f * (0.75f + 0.25f * ch) * power;
            TechUtil.repeat(level, 17, "world_slash", t -> {
                if (t >= 16) return false;
                double d0 = 2.0 + t * 4.0;
                Vec3 a = from.add(dir.scale(d0));
                Vec3 b = from.add(dir.scale(d0 + 4.0));
                // plano vertical fino: 1 bloco de espessura, 11 de altura
                for (double d = d0; d < d0 + 4.0; d += 0.5) {
                    Vec3 base = from.add(dir.scale(d));
                    for (int h = -4; h <= 6; h++) {
                        BlockPos bp = BlockPos.containing(base.add(upV.scale(h)));
                        if (!level.getBlockState(bp).isAir()) BlockBreaker.queue(level, bp, 60f, false);
                    }
                }
                FX.line(level, "slash", a.add(upV.scale(-4)), b.add(upV.scale(6)), 0.7);
                FX.line(level, "slash", a.add(upV.scale(6)), b.add(upV.scale(-4)), 0.7);
                for (LivingEntity e : TechUtil.near(level, c, a.add(b).scale(0.5), 9.0)) {
                    if (hit.contains(e.getId())) continue;
                    Vec3 rel = TechUtil.center(e).subtract(a);
                    double side = Math.abs(rel.dot(rightV));
                    double along = rel.dot(dir);
                    double up = rel.dot(upV);
                    if (side > 1.6 + e.getBbWidth() * 0.5 || along < -1.0 || along > 5.0 || up < -5.0 - e.getBbHeight() || up > 7.0) continue;
                    hit.add(e.getId());
                    SukunaVoice.strike(c, e, dmg, flags);
                    FX.particles(level, "shrine_blood", TechUtil.center(e), 24, 0.6, 0.1);
                    FX.particles(level, "slash", TechUtil.center(e), 16, 0.6, 0.08);
                }
                return true;
            });
        });
        return true;
    }
}
