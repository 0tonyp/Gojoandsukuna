package jjk.technique.gojo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import jjk.JJKIds;
import jjk.core.Combat;
import jjk.core.FX;
import jjk.core.JJKData;
import jjk.core.Tasks;
import jjk.logic.Specs;
import jjk.logic.TechniqueSpec;
import jjk.technique.TechniqueContext;
import jjk.technique.TechniqueRegistry;
import jjk.technique.ToggleAction;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** Infinito e dons do Gojo: infinity, six_eyes, auto_infinity, infinity_counter, teaching_time, awakening. */
final class GojoPassives {
    private GojoPassives() {}

    /** casters cujo Infinito foi ligado pelo Infinito Automático (desliga sozinho em 2s) */
    private static final Set<UUID> AUTO = new HashSet<>();
    private static final Identifier REACH_ID = JJKIds.id("six_eyes_reach");

    static void register() {
        TechniqueRegistry.toggle(Specs.INFINITY, JJKIds.FLAG_INFINITY, new ToggleAction() {
            @Override
            public void set(TechniqueContext ctx, boolean on) {
                GojoUtil.safe("infinity.set", () -> infinitySet(ctx, on));
            }

            @Override
            public void tick(TechniqueContext ctx, int ticksOn) {
                GojoUtil.safe("infinity.tick", () -> infinityTick(ctx, ticksOn));
            }
        });
        TechniqueRegistry.passive(Specs.SIX_EYES, (level, e) -> GojoUtil.safe("six_eyes", () -> sixEyes(level, e)));
        TechniqueRegistry.passive(Specs.AUTO_INFINITY, (level, e) -> GojoUtil.safe("auto_infinity", () -> autoInfinity(level, e)));
        TechniqueRegistry.instant(Specs.INFINITY_COUNTER, ctx -> GojoUtil.run("infinity_counter", ctx, GojoPassives::counter));
        TechniqueRegistry.instant(Specs.TEACHING_TIME, ctx -> GojoUtil.run("teaching_time", ctx, GojoPassives::teaching));
        TechniqueRegistry.instant(Specs.AWAKENING, ctx -> GojoUtil.run("awakening", ctx, GojoPassives::awakening));
    }

    // ------------------------------------------------------------------ infinito

    private static void infinitySet(TechniqueContext ctx, boolean on) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        Vec3 p = c.position().add(0.0, c.getBbHeight() * 0.5, 0.0);
        if (on) {
            FX.sound(level, p, "infinity_on", 0.9f, 1f);
            FX.sphere(level, "infinity", p, 1.4, 24);
            GojoUtil.fx(level, JJKIds.FX_INFINITY_BARRIER, p, c.getYRot(), 0f, 1.2f, 10, c);
            if (!AUTO.contains(c.getUUID())) GojoQuotes.pick(c, 0.35f, "infinity_on", "touch");
        } else {
            AUTO.remove(c.getUUID());
            FX.sound(level, p, "infinity_off", 0.8f, 1f);
            FX.ring(level, "infinity", c.position().add(0.0, 0.1, 0.0), 1.2, 16);
        }
    }

    private static void infinityTick(TechniqueContext ctx, int ticksOn) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        Vec3 p = c.position().add(0.0, c.getBbHeight() * 0.5, 0.0);
        if (ticksOn % 6 == 0) FX.particles(level, "infinity", p, 2, 0.7, 0.01);
        if (AUTO.contains(c.getUUID())) c.resetFallDistance();
        // quem encosta é empurrado de leve para fora (o bloqueio de dano em si é do núcleo)
        for (LivingEntity m : ctx.near(p, 1.5)) {
            if (!hostile(m, c)) continue;
            Vec3 away = new Vec3(m.getX() - c.getX(), 0.0, m.getZ() - c.getZ());
            if (away.lengthSqr() < 1.0E-4) {
                Vec3 look = ctx.look();
                away = new Vec3(look.x, 0.0, look.z);
            }
            if (away.lengthSqr() < 1.0E-4) continue;
            Combat.knockback(m, away.normalize(), 0.18);
            if (ticksOn % 10 == 0) FX.particles(level, "infinity", GojoUtil.center(m), 1, 0.2, 0.0);
        }
    }

    private static boolean hostile(LivingEntity m, LivingEntity caster) {
        if (m instanceof Enemy) return true;
        return m instanceof Mob mob && mob.getTarget() == caster;
    }

    // ------------------------------------------------------------------ seis olhos

    private static void sixEyes(ServerLevel level, LivingEntity e) {
        MobEffectInstance cur = e.getEffect(MobEffects.NIGHT_VISION);
        if (cur == null || (!cur.isInfiniteDuration() && cur.getDuration() < 260)) {
            // > 200 ticks para a visão noturna nunca piscar; sem partículas e sem ícone
            e.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 420, 0, true, false, false));
        }
        boolean uncovered = JJKData.eyeMode(e) == JJKIds.EYE_UNCOVERED;
        reach(e, Attributes.ENTITY_INTERACTION_RANGE, uncovered);
        reach(e, Attributes.BLOCK_INTERACTION_RANGE, uncovered);
        GojoMobility.keepMark(level, e);
    }

    /** Olhos descobertos: +1,5 bloco de alcance de interação (modificador transitório). */
    private static void reach(LivingEntity e, Holder<Attribute> attribute, boolean on) {
        AttributeInstance inst = e.getAttribute(attribute);
        if (inst == null) return;
        boolean has = inst.hasModifier(REACH_ID);
        if (on && !has) {
            inst.addTransientModifier(new AttributeModifier(REACH_ID, 1.5, AttributeModifier.Operation.ADD_VALUE));
        } else if (!on && has) {
            inst.removeModifier(REACH_ID);
        }
    }

    // ------------------------------------------------------------------ infinito automático

    private static void autoInfinity(ServerLevel level, LivingEntity e) {
        if (!e.isAlive() || JJKData.flag(e, JJKIds.FLAG_INFINITY)) return;
        if (JJKData.cooldownLeft(e, Specs.AUTO_INFINITY) > 0) return;
        if (JJKData.energy(e) <= JJKData.maxEnergy(e) * 0.5f) return;
        boolean falling = !e.onGround() && e.fallDistance > 4.0;
        boolean danger = falling;
        if (!danger) {
            danger = !level.getEntitiesOfClass(PrimedTnt.class, GojoUtil.box(e.position(), 4.0), t -> t.getFuse() <= 20).isEmpty();
        }
        if (!danger) {
            danger = !level.getEntitiesOfClass(Creeper.class, GojoUtil.box(e.position(), 4.0), cr -> cr.getSwellDir() > 0).isEmpty();
        }
        if (!danger) return;
        TechniqueSpec spec = Specs.get(Specs.AUTO_INFINITY);
        float cost = spec == null ? 30f : spec.cost();
        int cooldown = spec == null ? 40 : spec.cooldown();
        if (!JJKData.drain(e, cost)) return;
        UUID id = e.getUUID();
        e.resetFallDistance();
        AUTO.add(id);
        TechniqueRegistry.setToggle(e, Specs.INFINITY, true);
        JJKData.setCooldown(e, Specs.AUTO_INFINITY, cooldown);
        Vec3 p = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0);
        FX.sound(level, p, "infinity_block", 1f, 1.2f);
        GojoUtil.fx(level, JJKIds.FX_INFINITY_BARRIER, p, e.getYRot(), 0f, 1.6f, 12, e);
        FX.sphere(level, "infinity", p, 1.6, 30);
        GojoQuotes.maybe(e, "auto_infinity", 0.3f);
        GojoUtil.later(level, 40, "auto_infinity.off", () -> {
            if (!AUTO.remove(id)) return; // já foi desligado (ou religado) à mão
            if (JJKData.flag(e, JJKIds.FLAG_INFINITY)) TechniqueRegistry.setToggle(e, Specs.INFINITY, false);
        });
    }

    // ------------------------------------------------------------------ contra-ataque do infinito

    private static boolean counter(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        List<Projectile> stopped = Combat.stoppedProjectiles(c);
        if (stopped == null || stopped.isEmpty()) return ctx.fail("msg.jjk.gojo.no_projectiles");
        List<Projectile> list = new ArrayList<>(stopped);
        int sent = 0;
        for (Projectile p : list) {
            if (p == null || p.isRemoved()) continue;
            Entity shooter = p.getOwner();
            Vec3 dir = shooter != null && shooter.isAlive() && shooter != c
                    ? GojoUtil.dir(p.position(), GojoUtil.center(shooter))
                    : ctx.look();
            p.setNoGravity(false);
            p.setOwner(c); // agora é do Gojo: acerta quem atirou e o Infinito não o para de novo
            p.shoot(dir.x, dir.y, dir.z, 3.2f, 0f); // ~2x a velocidade de uma flecha
            FX.line(level, "infinity", p.position(), p.position().add(dir.scale(3.0)), 0.5);
            sent++;
        }
        if (sent == 0) return ctx.fail("msg.jjk.gojo.no_projectiles");
        Vec3 mid = c.position().add(0.0, c.getBbHeight() * 0.5, 0.0);
        ctx.anim(JJKIds.ANIM_CAST_FORWARD);
        FX.sound(level, mid, ctx.spec.sound(), 1f, 0.8f);
        FX.sound(level, mid, "dash", 0.8f, 1.5f);
        GojoUtil.fx(level, JJKIds.FX_INFINITY_BARRIER, mid, c.getYRot(), 0f, 2.0f, 10, c);
        FX.sphere(level, "infinity", mid, 2.0, 30);
        ServerPlayer sp = ctx.player();
        if (sp != null) FX.screen(sp, JJKIds.SFX_SHAKE, 0.3f, 5);
        GojoQuotes.maybe(c, "infinity_counter", 0.7f);
        return true;
    }

    // ------------------------------------------------------------------ hora da aula

    private static boolean teaching(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        LivingEntity foe = ctx.target();
        List<LivingEntity> allies = level.getEntitiesOfClass(LivingEntity.class, GojoUtil.box(c.position(), 12.0), a ->
                a != c && a != foe && a.isAlive() && a.distanceTo(c) <= 12.0f && !(a instanceof ServerPlayer sp && sp.isSpectator())
                        && !hostile(a, c));
        if (allies.isEmpty()) return ctx.fail("msg.jjk.gojo.no_allies");
        Vec3 mid = c.position().add(0.0, c.getBbHeight() * 0.6, 0.0);
        ctx.anim(JJKIds.ANIM_CAST_BOTH);
        FX.sound(level, mid, ctx.spec.sound(), 1f, 1.3f);
        FX.ring(level, "energy", c.position().add(0.0, 0.2, 0.0), 12.0, 60);
        for (LivingEntity a : allies) {
            a.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 1200, 1));
            a.addEffect(new MobEffectInstance(MobEffects.SPEED, 1200, 1));
            Vec3 at = GojoUtil.center(a);
            FX.line(level, "energy", mid, at, 0.6);
            FX.particles(level, "energy", at, 14, 0.5, 0.06);
            FX.sound(level, at, "reinforce", 0.7f, 1.3f);
        }
        GojoQuotes.say(c, c.getRandom().nextBoolean() ? "teaching_1" : "teaching_2");
        return true;
    }

    // ------------------------------------------------------------------ despertar

    private static boolean awakening(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        boolean lowHealth = c.getHealth() <= c.getMaxHealth() * 0.35f;
        boolean energy = GojoUtil.isBoss(ctx) || JJKData.energy(c) >= JJKData.maxEnergy(c) * 0.9f;
        if (!lowHealth || !energy) return ctx.fail("msg.jjk.gojo.awakening_req");
        JJKData.setFlag(c, JJKIds.FLAG_AWAKENED, true);
        JJKData.setEyeMode(c, JJKIds.EYE_UNCOVERED);
        c.heal(c.getMaxHealth() * 0.3f);
        Vec3 mid = c.position().add(0.0, c.getBbHeight() * 0.5, 0.0);
        ctx.anim(JJKIds.ANIM_LEVITATE);
        FX.sound(level, mid, ctx.spec.sound(), 1.5f, 1f);
        FX.screenNear(level, mid, 32.0, JJKIds.SFX_FLASH_WHITE, 1f, 20);
        FX.screenNear(level, mid, 24.0, JJKIds.SFX_SHAKE, 0.6f, 20);
        GojoUtil.fx(level, JJKIds.FX_SHOCKWAVE, c.position().add(0.0, 0.1, 0.0), 0f, 0f, 6f, 16, c);
        FX.sphere(level, "awaken", mid, 2.5, 60);
        for (LivingEntity e : ctx.near(mid, 6.0)) { // a onda do despertar afasta quem está perto
            Combat.knockback(e, GojoUtil.dir(mid, GojoUtil.center(e)).add(0.0, 0.25, 0.0).normalize(), 1.4);
        }
        GojoQuotes.say(c, "awakening");
        // aura por 20s; o custo zero de energia é do núcleo (flag). Aqui só garantimos o fim da flag.
        Tasks.repeat(level, 400, t -> {
            try {
                if (!c.isAlive() || !JJKData.flag(c, JJKIds.FLAG_AWAKENED)) return false;
                if (t % 4 == 0) {
                    Vec3 at = c.position().add(0.0, c.getBbHeight() * 0.5, 0.0);
                    FX.particles(level, "awaken", at, 3, 0.5, 0.04);
                }
                if (t % 20 == 0) FX.ring(level, "awaken", c.position().add(0.0, 0.1, 0.0), 1.2, 12);
                return true;
            } catch (Throwable ex) {
                GojoUtil.log("awakening.aura", ex);
                return false;
            }
        });
        GojoUtil.later(level, 400, "awakening.end", () -> {
            JJKData.setFlag(c, JJKIds.FLAG_AWAKENED, false);
            if (c.isAlive()) FX.sound(level, c.position(), "infinity_off", 0.8f, 0.8f);
        });
        return true;
    }
}
