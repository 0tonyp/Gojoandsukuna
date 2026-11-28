package jjk.technique.gojo;

import java.util.List;

import jjk.JJKIds;
import jjk.core.Combat;
import jjk.core.Domains;
import jjk.core.FX;
import jjk.core.JJKConfig;
import jjk.core.JJKData;
import jjk.logic.Interactions;
import jjk.logic.Specs;
import jjk.technique.TechniqueContext;
import jjk.technique.TechniqueRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Expansão de Domínio: unlimited_void (Vazio Infinito) e void_02 (domínio de 0,2 segundo). */
final class GojoDomain {
    private GojoDomain() {}

    static void register() {
        TechniqueRegistry.instant(Specs.UNLIMITED_VOID, ctx -> GojoUtil.run("unlimited_void", ctx, GojoDomain::unlimitedVoid));
        TechniqueRegistry.instant(Specs.VOID_02, ctx -> GojoUtil.run("void_02", ctx, GojoDomain::void02));
    }

    private static boolean unlimitedVoid(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        float power = ctx.power;
        boolean boss = GojoUtil.isBoss(ctx);
        if (Domains.hasDomain(c)) return ctx.fail("msg.jjk.gojo.domain_active");
        if (!boss && JJKData.domainMeter(c) < 100f) return ctx.fail("msg.jjk.gojo.domain_meter");
        float radius = JJKConfig.domainRadius;
        boolean opened = Domains.open(c, JJKIds.DOMAIN_VOID, radius, 200, (d, t) -> {
            try { voidTick(d, t, power); } catch (Throwable ex) { GojoUtil.log("unlimited_void.tick", ex); }
        }, () -> GojoUtil.safe("unlimited_void.end", () -> {
            FX.sound(level, c.position(), "infinity_off", 1f, 0.6f);
            if (c.isAlive()) GojoQuotes.taunt(c, 0.6f);
        }));
        if (!opened) return ctx.fail("msg.jjk.gojo.domain_failed");
        JJKData.addDomainMeter(c, -100f);
        ctx.anim(JJKIds.ANIM_SIGN_GOJO);
        FX.sound(level, c.position(), ctx.spec.sound(), 1.5f, 1f);
        GojoQuotes.say(c, "domain");
        FX.screenNear(level, c.position(), radius + 8.0, JJKIds.SFX_FLASH_WHITE, 0.7f, 10);
        FX.sphere(level, "void_star", c.position().add(0.0, 1.0, 0.0), radius * 0.9, 80);
        return true;
    }

    /** Acerto garantido: paralisia em ciclos + sobrecarga de informação + dano psíquico leve. */
    private static void voidTick(Domains.DomainInstance d, int t, float power) {
        ServerLevel level = d.level;
        List<LivingEntity> victims = d.sureHitVictims();
        for (LivingEntity e : victims) {
            if (t % 10 == 0) Combat.paralyze(e, 14);
            if (t % 40 == 0 && e instanceof ServerPlayer sp) FX.screen(sp, JJKIds.SFX_VOID_OVERLOAD, 1f, 44);
            if (t % 20 == 10) {
                Combat.hurt(d.owner, e, 2.5f * power, Combat.TECHNIQUE | Combat.SURE_HIT | Combat.NO_KNOCKBACK);
            }
            if (t % 5 == 0) FX.particles(level, "void_star", e.getEyePosition(), 3, 0.5, 0.01);
        }
        if (t % 4 == 0) {
            FX.sphere(level, "void_star", d.center, d.radius * 0.92, 14);
            FX.particles(level, "void_star", d.center.add(0.0, d.radius * 0.3, 0.0), 8, d.radius * 0.5, 0.0);
        }
        if (t % 60 == 30) FX.sound(level, d.center, "domain_void", 0.5f, 1.4f);
    }

    private static boolean void02(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        if (!GojoUtil.isBoss(ctx) && JJKData.domainMeter(c) < 50f) return ctx.fail("msg.jjk.gojo.domain_meter_half");
        JJKData.addDomainMeter(c, -50f);
        float radius = JJKConfig.domainRadius;
        Vec3 center = c.position();
        ctx.anim(JJKIds.ANIM_SIGN_GOJO);
        FX.sound(level, center, ctx.spec.sound(), 1.3f, 1.7f);
        GojoQuotes.say(c, "void_02");
        // relâmpago: só o visual do domínio por ~8 ticks, sem Domains.open (logo, sem choque prolongado)
        GojoUtil.fx(level, JJKIds.FX_VOID_DOMAIN, center, 0f, 0f, radius, 8, c);
        FX.sphere(level, "void_star", center.add(0.0, 1.0, 0.0), radius * 0.9, 90);
        FX.screenNear(level, center, radius + 8.0, JJKIds.SFX_FLASH_WHITE, 0.6f, 6);
        int caught = 0;
        for (LivingEntity e : ctx.near(center, radius)) {
            if (!Interactions.sureHitLands(JJKData.flag(e, JJKIds.FLAG_SIMPLE_DOMAIN), false)) {
                FX.particles(level, "simple_domain", e.position(), 8, 0.5, 0.02);
                continue; // Domínio Simples anula o acerto garantido
            }
            Combat.paralyze(e, 80);
            if (e instanceof ServerPlayer sp) FX.screen(sp, JJKIds.SFX_VOID_OVERLOAD, 1f, 30);
            FX.particles(level, "void_star", e.getEyePosition(), 10, 0.5, 0.02);
            caught++;
        }
        GojoUtil.later(level, 8, "void_02.close", () -> {
            FX.sound(level, center, "infinity_off", 0.9f, 1.6f);
            FX.sphere(level, "void_star", center.add(0.0, 1.0, 0.0), radius * 0.5, 30);
        });
        if (caught > 0) GojoUtil.later(level, 30, "void_02.taunt", () -> { if (c.isAlive()) GojoQuotes.taunt(c, 0.5f); });
        return true;
    }
}
