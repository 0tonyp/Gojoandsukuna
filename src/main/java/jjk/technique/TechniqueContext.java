package jjk.technique;

import java.util.ArrayList;
import java.util.List;
import jjk.core.Combat;
import jjk.core.FX;
import jjk.core.JJKData;
import jjk.logic.EnergyMath;
import jjk.logic.TechniqueSpec;
import jjk.logic.Variant;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Contexto de uma execução de técnica (servidor). */
public final class TechniqueContext {
    public final ServerLevel level;
    public final LivingEntity caster;
    public final TechniqueSpec spec;
    public final Variant variant;
    public final int heldTicks;
    /** 0..1 (heldTicks/40 limitado) — 0 em toque. */
    public final float charge;
    /** Multiplicador de dano final (dedos, Zona, Surto, Despertar, Reforço, config). */
    public final float power;

    public TechniqueContext(ServerLevel level, LivingEntity caster, TechniqueSpec spec, Variant variant,
                            int heldTicks, float power) {
        this.level = level;
        this.caster = caster;
        this.spec = spec;
        this.variant = variant == null ? Variant.BASE : variant;
        this.heldTicks = Math.max(0, heldTicks);
        this.charge = Math.max(0f, Math.min(1f, EnergyMath.charge(this.heldTicks)));
        this.power = power;
    }

    /** null se o caster é boss. */
    public ServerPlayer player() {
        return caster instanceof ServerPlayer p ? p : null;
    }

    public Vec3 eye() {
        return caster.getEyePosition();
    }

    private LivingEntity mobTarget() {
        if (caster instanceof Mob m) {
            LivingEntity t = m.getTarget();
            if (t != null && t.isAlive() && !t.isRemoved()) return t;
        }
        return null;
    }

    private static Vec3 center(LivingEntity e) {
        return e.position().add(0, e.getBbHeight() * 0.5, 0);
    }

    /** Boss: olha para o alvo. */
    public Vec3 look() {
        LivingEntity t = mobTarget();
        if (t != null) {
            Vec3 d = center(t).subtract(eye());
            if (d.lengthSqr() > 1.0E-6) return d.normalize();
        }
        return caster.getLookAngle();
    }

    /** Boss: mob.getTarget(); jogador: entidade na mira (32 blocos) ou null. */
    public LivingEntity target() {
        if (caster instanceof Mob) return mobTarget();
        return Combat.raycastEntity(caster, 32.0);
    }

    /** Ponto mirado (bloco/entidade) ou eye + look * range. */
    public Vec3 aim(double range) {
        LivingEntity t = mobTarget();
        if (t != null) {
            Vec3 c = center(t);
            if (c.distanceToSqr(eye()) <= range * range) return c;
            return eye().add(look().scale(range));
        }
        if (caster instanceof Mob) return eye().add(look().scale(range));
        return Combat.raycastPoint(caster, range);
    }

    /** Vivos, != caster, Combat.canTarget, dentro do raio. */
    public List<LivingEntity> near(Vec3 center, double radius) {
        List<LivingEntity> out = new ArrayList<>();
        if (center == null || radius <= 0) return out;
        AABB box = new AABB(center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e == caster || !e.isAlive()) continue;
            double reach = radius + e.getBbWidth() * 0.5;
            if (center(e).distanceToSqr(center) > reach * reach) continue;
            if (!Combat.canTarget(caster, e)) continue;
            out.add(e);
        }
        return out;
    }

    /** Mostra a mensagem na actionbar do jogador e retorna false. */
    public boolean fail(String langKey) {
        ServerPlayer p = player();
        if (p != null && langKey != null) FX.actionbar(p, Component.translatable(langKey));
        return false;
    }

    public void anim(int animId) {
        JJKData.playAnim(caster, animId);
    }

    public void quote(String langKey) {
        FX.quote(caster, langKey);
    }
}
