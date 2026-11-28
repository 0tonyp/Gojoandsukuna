package jjk.technique.sukuna;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import jjk.JJKIds;
import jjk.core.BlockBreaker;
import jjk.core.Combat;
import jjk.core.FX;
import jjk.core.JJKData;
import jjk.logic.CharacterType;
import jjk.logic.Specs;
import jjk.logic.TechniqueSpec;
import jjk.technique.ChannelAction;
import jjk.technique.TechniqueContext;
import jjk.technique.TechniqueRegistry;
import jjk.technique.ToggleAction;
import jjk.technique.general.TechUtil;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

/** Ryomen Sukuna — o Rei das Maldições. 24 técnicas (owner SUKUNA). */
public final class SukunaTechniques {
    private SukunaTechniques() {}

    public static void register() {
        // passivas
        TechniqueRegistry.passive(Specs.KING_AURA, SukunaTechniques::kingAura);
        TechniqueRegistry.passive(Specs.SUPERIOR_REGEN, SukunaTechniques::superiorRegen);
        TechniqueRegistry.passive(Specs.FINGER_HUNGER, SukunaTechniques::fingerHunger);
        // Desmantelar
        TechniqueRegistry.instant(Specs.DISMANTLE, TechUtil.guard(Specs.DISMANTLE, SukunaSlashes::dismantle));
        TechniqueRegistry.instant(Specs.DISMANTLE_FAN, TechUtil.guard(Specs.DISMANTLE_FAN, SukunaSlashes::fan));
        TechniqueRegistry.channel(Specs.DISMANTLE_BARRAGE, SukunaSlashes.BARRAGE);
        TechniqueRegistry.instant(Specs.DISMANTLE_GRID, TechUtil.guard(Specs.DISMANTLE_GRID, SukunaSlashes::grid));
        TechniqueRegistry.instant(Specs.TERRAIN_CUT, TechUtil.guard(Specs.TERRAIN_CUT, SukunaSlashes::terrainCut));
        // Clivar
        TechniqueRegistry.instant(Specs.CLEAVE, TechUtil.guard(Specs.CLEAVE, SukunaSlashes::cleave));
        TechniqueRegistry.instant(Specs.CLEAVE_CHARGED, TechUtil.guard(Specs.CLEAVE_CHARGED, SukunaSlashes::cleaveCharged));
        TechniqueRegistry.instant(Specs.SPIDER_WEB, TechUtil.guard(Specs.SPIDER_WEB, SukunaSlashes::spiderWeb));
        // Fogo
        TechniqueRegistry.instant(Specs.FUGA, TechUtil.guard(Specs.FUGA, SukunaFire::fuga));
        TechniqueRegistry.instant(Specs.FUGA_SCATTER, TechUtil.guard(Specs.FUGA_SCATTER, SukunaFire::fugaScatter));
        TechniqueRegistry.instant(Specs.FIRE_BLADE, TechUtil.guard(Specs.FIRE_BLADE, SukunaFire::fireBlade));
        // Reversa
        TechniqueRegistry.channel(Specs.SUPERIOR_REVERSE, SUPERIOR_REVERSE);
        TechniqueRegistry.instant(Specs.TOTAL_REGEN, TechUtil.guard(Specs.TOTAL_REGEN, SukunaTechniques::totalRegen));
        // Domínio
        TechniqueRegistry.instant(Specs.MALEVOLENT_SHRINE, TechUtil.guard(Specs.MALEVOLENT_SHRINE, SukunaFire::shrine));
        TechniqueRegistry.instant(Specs.SHRINE_FUGA, TechUtil.guard(Specs.SHRINE_FUGA, SukunaFire::shrineFuga));
        // Forma Verdadeira e corpo a corpo
        TechniqueRegistry.toggle(Specs.TRUE_FORM, JJKIds.FLAG_TRUE_FORM, TRUE_FORM);
        TechniqueRegistry.instant(Specs.FOUR_ARM_COMBO, TechUtil.guard(Specs.FOUR_ARM_COMBO, SukunaTechniques::fourArmCombo));
        TechniqueRegistry.instant(Specs.WORLD_SLASH, TechUtil.guard(Specs.WORLD_SLASH, SukunaSlashes::worldSlash));
        TechniqueRegistry.instant(Specs.KING_LEAP, TechUtil.guard(Specs.KING_LEAP, SukunaTechniques::kingLeap));
        TechniqueRegistry.instant(Specs.GRAB_THROW, TechUtil.guard(Specs.GRAB_THROW, SukunaTechniques::grabThrow));
        TechniqueRegistry.instant(Specs.ROAR, TechUtil.guard(Specs.ROAR, SukunaTechniques::roar));
    }

    // ================================================================== 1. Aura do Rei
    private static void kingAura(ServerLevel level, LivingEntity e) {
        try {
            if (!e.isAlive()) return;
            Vec3 p = e.position();
            boolean pulse = level.getGameTime() % 40 < 5;
            for (Mob m : level.getEntitiesOfClass(Mob.class, e.getBoundingBox().inflate(10.0))) {
                if (m == e || !m.isAlive() || !(m instanceof Enemy)) continue;
                if (m.distanceToSqr(e) > 100.0) continue;
                TechUtil.effect(m, MobEffects.WEAKNESS, 60, 0);
                if (m.getMaxHealth() > 30f) continue;
                if (m.getTarget() == e) m.setTarget(null);
                Vec3 away = TechUtil.flat(m.position().subtract(p));
                Vec3 to = m.position().add(away.scale(9.0));
                m.getNavigation().moveTo(to.x, to.y, to.z, 1.35);
                if (pulse) FX.particles(level, "shrine_blood", TechUtil.center(m), 2, 0.2, 0.01);
            }
            if (pulse) FX.ring(level, "shrine_blood", p.add(0, 0.1, 0), 1.2, 8);
        } catch (Throwable ex) {
            TechUtil.log("king_aura", ex);
        }
    }

    // ================================================================== 2. Regeneração Superior
    private static void superiorRegen(ServerLevel level, LivingEntity e) {
        try {
            if (!e.isAlive() || e.getHealth() >= e.getMaxHealth()) return;
            float heal = 0.1f + 0.03f * JJKData.fingers(e);
            float cost = heal * 2f;
            if (JJKData.energy(e) < cost + 5f) return;
            if (!JJKData.drain(e, cost)) return;
            e.heal(heal);
            if (level.getGameTime() % 20 < 5) FX.particles(level, "heal", TechUtil.center(e), 2, 0.3, 0.01);
        } catch (Throwable ex) {
            TechUtil.log("superior_regen", ex);
        }
    }

    // ================================================================== 3. Fome de Dedos
    private static final Map<UUID, Integer> FINGERS = new ConcurrentHashMap<>();

    private static void fingerHunger(ServerLevel level, LivingEntity e) {
        try {
            int now = JJKData.fingers(e);
            Integer old = FINGERS.put(e.getUUID(), now);
            if (old == null || now <= old) return;
            List<TechniqueSpec> fresh = new ArrayList<>();
            for (TechniqueSpec s : Specs.of(CharacterType.SUKUNA)) {
                if (s.fingers() > old && s.fingers() <= now) fresh.add(s);
            }
            Vec3 pos = e.position();
            FX.sound(level, pos, "finger_eat", 1.2f, 1.0f);
            FX.particles(level, "shrine_blood", TechUtil.center(e), 30, 0.6, 0.08);
            if (now >= 20) {
                FX.title(level, pos, 3.0, "title.jjk.true_form", "title.jjk.true_form.sub");
                FX.sound(level, pos, "laugh", 1.5f, 0.9f);
                SukunaVoice.say(e, "quote.jjk.sukuna.finger_full");
                if (e instanceof ServerPlayer sp) FX.screen(sp, JJKIds.SFX_SHAKE, 0.8f, 30);
            } else if (!fresh.isEmpty()) {
                FX.title(level, pos, 3.0, "title.jjk.finger_milestone", fresh.get(0).nameKey());
                SukunaVoice.maybe(e, 0.7f, "quote.jjk.sukuna.finger", "quote.jjk.sukuna.laugh");
            }
            if (e instanceof ServerPlayer sp) {
                for (TechniqueSpec s : fresh) {
                    sp.sendSystemMessage(Component.translatable("msg.jjk.unlocked", Component.translatable(s.nameKey())));
                }
            }
        } catch (Throwable ex) {
            TechUtil.log("finger_hunger", ex);
        }
    }

    // ================================================================== 15. Reversa Superior (canal)
    private static final ChannelAction SUPERIOR_REVERSE = new ChannelAction() {
        @Override
        public boolean tick(TechniqueContext ctx, int tick) {
            try {
                LivingEntity c = ctx.caster;
                if (!c.isAlive()) return false;
                c.heal(1.2f);
                if (tick % 10 == 0) TechUtil.removeHarmful(c);
                if (tick % 20 == 0) {
                    ctx.anim(JJKIds.ANIM_HEAL);
                    FX.sound(ctx.level, c.position(), "heal", 0.9f, 1.2f);
                    if (ctx.player() != null) FX.screen(ctx.player(), JJKIds.SFX_HEAL, 0.8f, 20);
                    FX.ring(ctx.level, "heal", c.position().add(0, 0.2, 0), 1.0, 12);
                }
                FX.particles(ctx.level, "heal", TechUtil.center(c), 4, 0.4, 0.03);
                if (tick == 20) SukunaVoice.maybe(c, 0.5f, "quote.jjk.sukuna.regen", "quote.jjk.sukuna.is_that_all");
                return true;
            } catch (Throwable ex) {
                TechUtil.log("superior_reverse", ex);
                return false;
            }
        }
    };

    // ================================================================== 16. Regeneração Total
    private static boolean totalRegen(TechniqueContext ctx) {
        LivingEntity c = ctx.caster;
        ServerLevel level = ctx.level;
        boolean hurt = c.getHealth() < c.getMaxHealth();
        int removed = TechUtil.removeHarmful(c);
        if (!hurt && removed == 0 && !c.isOnFire()) return ctx.fail("msg.jjk.full_health");
        c.setHealth(c.getMaxHealth());
        c.clearFire();
        ctx.anim(JJKIds.ANIM_HEAL);
        Vec3 mid = TechUtil.center(c);
        FX.sound(level, mid, "heal", 1.6f, 0.8f);
        FX.particles(level, "heal", mid, 60, 0.7, 0.1);
        FX.sphere(level, "heal", mid, 1.6, 40);
        FX.particles(level, "shrine_blood", mid, 20, 0.5, 0.05);
        if (ctx.player() != null) {
            FX.screen(ctx.player(), JJKIds.SFX_HEAL, 1.0f, 40);
            FX.screen(ctx.player(), JJKIds.SFX_FLASH_WHITE, 0.4f, 6);
        }
        SukunaVoice.say(c, "quote.jjk.sukuna.total_regen");
        return true;
    }

    // ================================================================== 19. Forma Verdadeira (toggle)
    private static void mod(LivingEntity e, Holder<Attribute> attr, String name, double amount,
                            AttributeModifier.Operation op, boolean on) {
        AttributeInstance inst = e.getAttribute(attr);
        if (inst == null) return;
        Identifier id = JJKIds.id("true_form_" + name);
        if (on) inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, op));
        else inst.removeModifier(id);
    }

    private static void trueFormAttributes(LivingEntity e, boolean on) {
        mod(e, Attributes.MAX_HEALTH, "health", 20.0, AttributeModifier.Operation.ADD_VALUE, on);
        mod(e, Attributes.ATTACK_DAMAGE, "damage", 6.0, AttributeModifier.Operation.ADD_VALUE, on);
        mod(e, Attributes.MOVEMENT_SPEED, "speed", 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, on);
        mod(e, Attributes.ENTITY_INTERACTION_RANGE, "reach", 1.5, AttributeModifier.Operation.ADD_VALUE, on);
        mod(e, Attributes.BLOCK_INTERACTION_RANGE, "block_reach", 1.5, AttributeModifier.Operation.ADD_VALUE, on);
        mod(e, Attributes.SCALE, "scale", 0.3, AttributeModifier.Operation.ADD_VALUE, on);
        mod(e, Attributes.STEP_HEIGHT, "step", 0.5, AttributeModifier.Operation.ADD_VALUE, on);
    }

    private static final ToggleAction TRUE_FORM = new ToggleAction() {
        @Override
        public void set(TechniqueContext ctx, boolean on) {
            try {
                LivingEntity c = ctx.caster;
                ServerLevel level = ctx.level;
                Vec3 pos = c.position();
                trueFormAttributes(c, on);
                if (on) {
                    c.heal(20f);
                    ctx.anim(JJKIds.ANIM_ROAR);
                    SukunaVoice.say(c, "quote.jjk.sukuna.true_form");
                    FX.sound(level, pos, "roar", 2.0f, 0.7f);
                    FX.effect(level, JJKIds.FX_SHOCKWAVE, pos.add(0, 0.1, 0), 0f, 0f, 8f, 20, c);
                    FX.particles(level, "shrine_blood", TechUtil.center(c), 80, 1.0, 0.2);
                    FX.sphere(level, "black_flash", TechUtil.center(c), 2.5, 40);
                    FX.screenNear(level, pos, 24, JJKIds.SFX_SHAKE, 1.2f, 24);
                    for (LivingEntity e : ctx.near(pos, 7.0)) {
                        Combat.hurt(c, e, 6f * ctx.power, Combat.TECHNIQUE);
                        Vec3 away = TechUtil.flat(e.position().subtract(pos));
                        Combat.knockback(e, away.add(0, 0.35, 0), 1.6);
                    }
                } else {
                    if (c.getHealth() > c.getMaxHealth()) c.setHealth(c.getMaxHealth());
                    FX.sound(level, pos, "roar", 0.8f, 1.3f);
                    FX.particles(level, "shrine_blood", TechUtil.center(c), 20, 0.6, 0.05);
                    SukunaVoice.maybe(c, 0.5f, "quote.jjk.sukuna.true_form_off", "quote.jjk.sukuna.bored");
                }
            } catch (Throwable ex) {
                TechUtil.log("true_form.set", ex);
            }
        }

        @Override
        public void tick(TechniqueContext ctx, int ticksOn) {
            try {
                LivingEntity c = ctx.caster;
                // modificadores são transientes: reaplica (idempotente) para sobreviver a relog/dimensão
                if (ticksOn % 40 == 0) trueFormAttributes(c, true);
                if (ticksOn % 8 == 0) FX.particles(ctx.level, "shrine_blood", TechUtil.center(c), 2, 0.5, 0.02);
            } catch (Throwable ex) {
                TechUtil.log("true_form.tick", ex);
            }
        }
    };

    // ================================================================== 20. Combo de Quatro Braços
    private static boolean fourArmCombo(TechniqueContext ctx) {
        final ServerLevel level = ctx.level;
        final LivingEntity c = ctx.caster;
        final LivingEntity t = SukunaSlashes.contactTarget(ctx, 5.0);
        if (t == null) return ctx.fail("msg.jjk.no_target");
        final float power = ctx.power;
        ctx.anim(JJKIds.ANIM_PUNCH_COMBO);
        SukunaVoice.maybe(c, 0.6f, "quote.jjk.sukuna.combo", "quote.jjk.sukuna.entertain");
        TechUtil.repeat(level, 18, "four_arm_combo", tick -> {
            if (tick > 15 || !c.isAlive() || !t.isAlive()) return false;
            if (tick % 5 != 0) return true;
            int n = tick / 5;                                  // 0..3
            Vec3 tc = TechUtil.center(t);
            Vec3 toT = tc.subtract(c.getEyePosition());
            double dist = toT.length();
            if (dist > 9.0) return false;
            if (dist > 3.0) {
                // cola no alvo entre os socos
                Vec3 step = TechUtil.flat(toT).scale(Math.min(1.2, (dist - 2.0) * 0.5));
                TechUtil.launch(c, new Vec3(step.x, c.getDeltaMovement().y, step.z));
            }
            boolean last = n == 3;
            int flags = Combat.MELEE | (last ? Combat.FORCE_BLACK_FLASH : Combat.NO_KNOCKBACK);
            Vec3 side = TechUtil.right(TechUtil.flat(toT)).scale((n % 2 == 0 ? 0.5 : -0.5));
            Vec3 fist = tc.add(side).add(0, (n < 2 ? 0.3 : -0.2), 0);
            FX.sound(level, fist, "punch", 1.0f, 0.9f + n * 0.12f);
            FX.particles(level, "impact", fist, 6, 0.2, 0.08);
            if (last) {
                FX.particles(level, "black_flash", tc, 20, 0.5, 0.15);
                FX.screenNear(level, tc, 12, JJKIds.SFX_SHAKE, 0.8f, 10);
            }
            SukunaVoice.strike(c, t, (last ? 10f : 6f) * power, flags);
            if (last) Combat.knockback(t, TechUtil.flat(toT).add(0, 0.25, 0), 1.6);
            return !last;
        });
        return true;
    }

    // ================================================================== 22. Salto do Rei
    private static boolean kingLeap(TechniqueContext ctx) {
        final ServerLevel level = ctx.level;
        final LivingEntity c = ctx.caster;
        final float power = ctx.power;
        Vec3 look = ctx.look();
        Vec3 v = new Vec3(look.x * 1.7, Math.max(0.9, look.y * 1.4 + 0.9), look.z * 1.7);
        TechUtil.launch(c, v);
        c.resetFallDistance();
        FX.sound(level, c.position(), "leap", 1.3f, 0.8f);
        FX.effect(level, JJKIds.FX_SHOCKWAVE, c.position().add(0, 0.1, 0), 0f, 0f, 2.5f, 10, c);
        FX.particles(level, "impact", c.position(), 12, 0.5, 0.1);
        SukunaVoice.maybe(c, 0.4f, "quote.jjk.sukuna.leap", "quote.jjk.sukuna.know_place");
        TechUtil.repeat(level, 120, "king_leap", t -> {
            if (!c.isAlive()) return false;
            c.resetFallDistance();
            if (t % 2 == 0) FX.particles(level, "shrine_blood", c.position(), 2, 0.2, 0.01);
            if (t < 5) return true;
            if (!c.onGround() && !c.isInWater() && t < 118) return true;
            Vec3 pos = c.position();
            JJKData.playAnim(c, JJKIds.ANIM_SLAM);
            BlockBreaker.sphere(level, pos.add(0, -0.5, 0), 3.5, 5f, false);
            FX.effect(level, JJKIds.FX_SHOCKWAVE, pos.add(0, 0.1, 0), 0f, 0f, 7f, 20, c);
            FX.sound(level, pos, "impact", 2.0f, 0.7f);
            FX.particles(level, "impact", pos, 50, 2.0, 0.2);
            FX.screenNear(level, pos, 20, JJKIds.SFX_SHAKE, 1.0f, 14);
            for (LivingEntity e : TechUtil.near(level, c, pos, 6.0)) {
                SukunaVoice.strike(c, e, 16f * power, Combat.TECHNIQUE);
                Vec3 away = TechUtil.flat(e.position().subtract(pos));
                Combat.knockback(e, away.add(0, 0.5, 0), 1.2);
            }
            return false;
        });
        return true;
    }

    // ================================================================== 23. Agarrar e Arremessar
    private static boolean grabThrow(TechniqueContext ctx) {
        final ServerLevel level = ctx.level;
        final LivingEntity c = ctx.caster;
        final LivingEntity t = SukunaSlashes.contactTarget(ctx, 5.0);
        if (t == null) return ctx.fail("msg.jjk.no_target");
        final float power = ctx.power;
        ctx.anim(JJKIds.ANIM_CAST_FORWARD);
        FX.sound(level, c.position(), "punch", 1.0f, 0.6f);
        SukunaVoice.maybe(c, 0.6f, "quote.jjk.sukuna.grab", "quote.jjk.sukuna.insect");
        final boolean[] thrown = {false};
        final int[] flown = {0};
        TechUtil.repeat(level, 60, "grab_throw", tick -> {
            if (!c.isAlive() || !t.isAlive()) return false;
            if (!thrown[0]) {
                if (tick < 10) {
                    // preso na mão do Rei
                    Vec3 hold = c.getEyePosition().add(c.getLookAngle().scale(1.6)).add(0, -t.getBbHeight() * 0.5, 0);
                    t.teleportTo(hold.x, hold.y, hold.z);
                    t.setDeltaMovement(Vec3.ZERO);
                    t.resetFallDistance();
                    if (tick % 3 == 0) FX.particles(level, "impact", TechUtil.center(t), 2, 0.2, 0.01);
                    return true;
                }
                thrown[0] = true;
                Vec3 dir = c.getLookAngle();
                JJKData.playAnim(c, JJKIds.ANIM_SLASH);
                TechUtil.launch(t, new Vec3(dir.x * 2.3, dir.y * 2.3 + 0.25, dir.z * 2.3));
                FX.sound(level, c.position(), "dash", 1.0f, 0.7f);
                SukunaVoice.maybe(c, 0.5f, "quote.jjk.sukuna.throw", "quote.jjk.sukuna.pathetic");
                return true;
            }
            flown[0]++;
            FX.particles(level, "impact", TechUtil.center(t), 2, 0.2, 0.02);
            boolean other = false;
            for (LivingEntity o : TechUtil.near(level, c, TechUtil.center(t), 1.6)) {
                if (o == t) continue;
                other = true;
                SukunaVoice.strike(c, o, 8f * power, Combat.MELEE);
            }
            boolean collided = flown[0] > 2 && (t.horizontalCollision || t.onGround() || other);
            if (!collided && flown[0] < 40) return true;
            Vec3 pos = t.position();
            SukunaVoice.strike(c, t, 12f * power, Combat.MELEE | Combat.NO_KNOCKBACK);
            BlockBreaker.sphere(level, pos, 1.6, 2f, false);
            FX.effect(level, JJKIds.FX_SHOCKWAVE, pos.add(0, 0.1, 0), 0f, 0f, 3f, 12, c);
            FX.sound(level, pos, "impact", 1.4f, 1.0f);
            FX.particles(level, "impact", pos, 20, 0.8, 0.15);
            FX.screenNear(level, pos, 10, JJKIds.SFX_SHAKE, 0.5f, 8);
            return false;
        });
        return true;
    }

    // ================================================================== 24. Rugido
    private static boolean roar(TechniqueContext ctx) {
        final ServerLevel level = ctx.level;
        final LivingEntity c = ctx.caster;
        Vec3 pos = c.position();
        ctx.anim(JJKIds.ANIM_ROAR);
        FX.sound(level, pos, "roar", 3.0f, 0.8f);
        FX.screenNear(level, pos, 20, JJKIds.SFX_SHAKE, 1.0f, 30);
        FX.effect(level, JJKIds.FX_SHOCKWAVE, pos.add(0, 0.1, 0), 0f, 0f, 14f, 24, c);
        FX.ring(level, "shrine_blood", pos.add(0, 0.6, 0), 3.0, 30);
        FX.ring(level, "shrine_blood", pos.add(0, 0.6, 0), 7.0, 50);
        SukunaVoice.say(c, "quote.jjk.sukuna.roar");
        final Set<Mob> feared = new HashSet<>();
        for (LivingEntity e : ctx.near(pos, 14.0)) {
            TechUtil.effect(e, MobEffects.SLOWNESS, 160, 2);
            TechUtil.effect(e, MobEffects.WEAKNESS, 160, 1);
            FX.particles(level, "shrine_blood", TechUtil.center(e), 6, 0.3, 0.02);
            if (e instanceof ServerPlayer sp) FX.screen(sp, JJKIds.SFX_VIGNETTE, 1.0f, 60);
            if (e instanceof Mob m) {
                m.setTarget(null);
                feared.add(m);
            }
        }
        // 8s sem atacar: o alvo é limpo repetidamente
        TechUtil.repeat(level, 160, "roar", t -> {
            if (t >= 160) return false;
            if (t % 5 != 0) return true;
            for (Mob m : feared) {
                if (!m.isAlive()) continue;
                m.setTarget(null);
                if (t % 20 == 0 && m.getMaxHealth() <= 40f && c.isAlive()) {
                    Vec3 away = TechUtil.flat(m.position().subtract(c.position()));
                    Vec3 to = m.position().add(away.scale(8.0));
                    m.getNavigation().moveTo(to.x, to.y, to.z, 1.3);
                }
            }
            return true;
        });
        return true;
    }
}
