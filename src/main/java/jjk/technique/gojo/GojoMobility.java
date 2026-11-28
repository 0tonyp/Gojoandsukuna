package jjk.technique.gojo;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import jjk.JJKIds;
import jjk.core.Combat;
import jjk.core.FX;
import jjk.core.JJKData;
import jjk.entity.EffectEntity;
import jjk.logic.Specs;
import jjk.technique.TechniqueContext;
import jjk.technique.TechniqueRegistry;
import jjk.technique.ToggleAction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.phys.Vec3;

/** Mobilidade do Infinito: blink, return_mark, levitation. */
final class GojoMobility {
    private GojoMobility() {}

    /** visual da Marca de Retorno por dono (recriado por keepMark se sumir) */
    private static final Map<UUID, EffectEntity> MARK_FX = new HashMap<>();

    static void register() {
        TechniqueRegistry.instant(Specs.BLINK, ctx -> GojoUtil.run("blink", ctx, GojoMobility::blink));
        TechniqueRegistry.instant(Specs.RETURN_MARK, ctx -> GojoUtil.run("return_mark", ctx, GojoMobility::returnMark));
        TechniqueRegistry.toggle(Specs.LEVITATION, JJKIds.FLAG_LEVITATION, new ToggleAction() {
            @Override
            public void set(TechniqueContext ctx, boolean on) {
                GojoUtil.safe("levitation.set", () -> levitationSet(ctx, on));
            }

            @Override
            public void tick(TechniqueContext ctx, int ticksOn) {
                GojoUtil.safe("levitation.tick", () -> levitationTick(ctx, ticksOn));
            }
        });
    }

    // ------------------------------------------------------------------ blink

    private static boolean blink(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        Vec3 eye = ctx.eye();
        Vec3 look = ctx.look();
        Vec3 from = c.position();
        double max = 12.0;
        Vec3 wall = GojoUtil.blockHit(level, c, eye, eye.add(look.scale(max)));
        double dist = wall == null ? max : Math.max(0.0, eye.distanceTo(wall) - 0.6);
        LivingEntity target = ctx.target();
        if (GojoUtil.isBoss(ctx) && target != null) { // boss: para ao lado do alvo, não atrás dele
            dist = Math.min(dist, Math.max(1.5, c.distanceTo(target) - 2.0));
        }
        double eyeH = c.getEyeHeight();
        Vec3 dest = null;
        for (double d = dist; d >= 1.5 && dest == null; d -= 1.0) {
            Vec3 base = eye.add(look.scale(d)).add(0.0, -eyeH, 0.0);
            for (double up = 0.0; up <= 2.0; up += 0.5) {
                Vec3 feet = base.add(0.0, up, 0.0);
                if (level.noCollision(c, c.getBoundingBox().move(feet.subtract(from)))) { dest = feet; break; }
            }
        }
        if (dest == null) return ctx.fail("msg.jjk.gojo.blink_blocked");
        ctx.anim(JJKIds.ANIM_FLICK);
        Vec3 mid = from.add(0.0, c.getBbHeight() * 0.5, 0.0);
        FX.sound(level, from, ctx.spec.sound(), 0.9f, 1.2f);
        FX.particles(level, "infinity", mid, 14, 0.4, 0.05);
        FX.line(level, "infinity", mid, dest.add(0.0, c.getBbHeight() * 0.5, 0.0), 0.4);
        c.teleportTo(dest.x, dest.y, dest.z);
        c.resetFallDistance();
        FX.sound(level, dest, ctx.spec.sound(), 0.9f, 1.5f);
        FX.particles(level, "infinity", dest.add(0.0, c.getBbHeight() * 0.5, 0.0), 14, 0.4, 0.05);
        GojoQuotes.pick(c, 0.25f, "blink", "too_slow");
        return true;
    }

    // ------------------------------------------------------------------ marca de retorno

    private static boolean returnMark(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        GlobalPos mark = JJKData.mark(c);
        if (mark == null) { // 1º uso: marca
            JJKData.setMark(c, GlobalPos.of(level.dimension(), c.blockPosition()));
            ctx.anim(JJKIds.ANIM_CAST_FORWARD);
            FX.sound(level, c.position(), ctx.spec.sound(), 0.8f, 0.7f);
            FX.ring(level, "infinity", c.position().add(0.0, 0.1, 0.0), 1.2, 20);
            keepMark(level, c);
            GojoUtil.actionbar(c, "msg.jjk.gojo.mark_set");
            return true;
        }
        if (!mark.dimension().equals(level.dimension())) return ctx.fail("msg.jjk.gojo.mark_dimension");
        Vec3 from = c.position().add(0.0, c.getBbHeight() * 0.5, 0.0);
        Vec3 dest = Vec3.atBottomCenterOf(mark.pos());
        ctx.anim(JJKIds.ANIM_FLICK);
        FX.sound(level, from, ctx.spec.sound(), 1f, 1f);
        FX.particles(level, "infinity", from, 20, 0.5, 0.08);
        c.teleportTo(dest.x, dest.y, dest.z);
        c.resetFallDistance();
        JJKData.setMark(c, null);
        GojoUtil.discard(MARK_FX.remove(c.getUUID()));
        FX.sound(level, dest, ctx.spec.sound(), 1f, 1.4f);
        FX.ring(level, "infinity", dest.add(0.0, 0.1, 0.0), 1.5, 24);
        FX.particles(level, "infinity", dest.add(0.0, 1.0, 0.0), 20, 0.5, 0.08);
        GojoUtil.actionbar(c, "msg.jjk.gojo.mark_return");
        GojoQuotes.maybe(c, "return", 0.5f);
        return true;
    }

    /** Mantém o FX_RETURN_MARK vivo enquanto houver marca (chamado pela passiva dos Seis Olhos, a cada 5 ticks). */
    static void keepMark(ServerLevel level, LivingEntity e) {
        GlobalPos mark = JJKData.mark(e);
        EffectEntity fx = MARK_FX.get(e.getUUID());
        if (mark == null) {
            if (fx != null) GojoUtil.discard(MARK_FX.remove(e.getUUID()));
            return;
        }
        if (!mark.dimension().equals(level.dimension()) || !level.isLoaded(mark.pos())) return;
        if (fx == null || fx.isRemoved()) {
            Vec3 p = Vec3.atBottomCenterOf(mark.pos()).add(0.0, 0.05, 0.0);
            EffectEntity made = GojoUtil.fx(level, JJKIds.FX_RETURN_MARK, p, 0f, 0f, 1f, 200, e);
            if (made != null) MARK_FX.put(e.getUUID(), made);
        }
    }

    // ------------------------------------------------------------------ levitação

    private static void levitationSet(TechniqueContext ctx, boolean on) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        ServerPlayer sp = ctx.player();
        if (on) {
            ctx.anim(JJKIds.ANIM_LEVITATE);
            FX.sound(level, c.position(), ctx.spec.sound(), 0.8f, 1.35f);
            FX.ring(level, "infinity", c.position().add(0.0, 0.1, 0.0), 1.0, 16);
            if (sp != null) grant(sp, true);
            else c.setNoGravity(true);
            if (c.onGround()) Combat.knockback(c, GojoUtil.UP, 0.4);
        } else {
            FX.sound(level, c.position(), "infinity_off", 0.7f, 1.3f);
            if (sp != null) revoke(sp);
            else c.setNoGravity(false);
            c.resetFallDistance();
            c.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, true, false, false));
        }
    }

    private static void levitationTick(TechniqueContext ctx, int ticksOn) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        ServerPlayer sp = ctx.player();
        c.resetFallDistance();
        if (sp != null) {
            grant(sp, false); // relog/respawn/troca de modo: devolve o voo
        } else {
            if (!c.isNoGravity()) c.setNoGravity(true);
            LivingEntity target = ctx.target();
            if (ticksOn % 5 == 0 && target != null) { // boss paira um pouco acima do alvo
                double dy = target.getY() + 2.5 - c.getY();
                if (Math.abs(dy) > 0.5) Combat.knockback(c, new Vec3(0.0, Math.signum(dy), 0.0), 0.12);
            }
        }
        if (c.onGround()) return;
        if (ticksOn % 3 == 0) FX.particles(level, "infinity", c.position().add(0.0, -0.1, 0.0), 2, 0.25, 0.01);
        if (ticksOn % 10 == 0) { // repete a pose só quando nenhuma outra animação está tocando
            int id = JJKData.animId(c);
            long since = level.getGameTime() - JJKData.animStart(c);
            int dur = id >= 0 && id < JJKIds.ANIM_TICKS.length ? JJKIds.ANIM_TICKS[id] : 0;
            if (id == JJKIds.ANIM_NONE || since >= dur) ctx.anim(JJKIds.ANIM_LEVITATE);
        }
    }

    private static void grant(ServerPlayer sp, boolean startFlying) {
        if (sp.isCreative() || sp.isSpectator()) return;
        Abilities a = sp.getAbilities();
        if (!a.mayfly || (startFlying && !a.flying)) {
            a.mayfly = true;
            if (startFlying) a.flying = true;
            sp.onUpdateAbilities();
        }
    }

    private static void revoke(ServerPlayer sp) {
        if (sp.isCreative() || sp.isSpectator()) return;
        Abilities a = sp.getAbilities();
        a.mayfly = false;
        a.flying = false;
        sp.onUpdateAbilities();
    }
}
