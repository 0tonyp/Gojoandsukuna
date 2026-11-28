package jjk.core;

import java.util.List;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.logic.CharacterType;
import jjk.logic.EnergyMath;
import jjk.logic.Interactions;
import jjk.technique.TechniqueRegistry;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** Eventos de servidor: tick geral (regen, timers, técnicas, fila de blocos, domínios, sync) e hooks de dano. */
public final class JJKEvents {
    private JJKEvents() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(JJKEvents::tick);

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            try {
                return allowDamage(entity, source, amount);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "hook ALLOW_DAMAGE falhou", t);
                return true;
            }
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            try {
                afterDamage(entity, source, damageTaken);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "hook AFTER_DAMAGE falhou", t);
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            try {
                afterDeath(entity, source);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "hook AFTER_DEATH falhou", t);
            }
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            try {
                Combat.onEntityLoad(entity);
                if (entity instanceof LivingEntity l && JJKData.isJJK(l)) {
                    if (!(l instanceof Player)) JJKAttachments.track(l);
                    TechniqueRegistry.cleanupStale(l); // toggles que ficaram ligados sem estado (relog/respawn/reload)
                    if (JJKData.flag(l, JJKIds.FLAG_DOMAIN) && !Domains.hasDomain(l)) JJKData.setFlag(l, JJKIds.FLAG_DOMAIN, false);
                }
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "hook ENTITY_LOAD falhou", t);
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            try {
                ServerPlayer p = handler.getPlayer();
                TechniqueRegistry.clear(p);
                Domains.close(p, false);
                JJKData.flush(p);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "hook DISCONNECT falhou", t);
            }
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            safe("parar domínios", Domains::closeAll);
            safe("restaurar blocos", BlockBreaker::restoreAll);
            safe("restaurar mobs", Combat::restoreAll);
            safe("limpar técnicas", () -> {
                for (LivingEntity e : JJKData.active(server)) TechniqueRegistry.clear(e);
            });
            safe("gravar vitals", JJKData::flushAll);
            safe("limpar tasks", Tasks::clear);
        });
    }

    private static void safe(String what, Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "tick '" + what + "' falhou", t);
        }
    }

    // ------------------------------------------------------------------ tick
    private static void tick(MinecraftServer server) {
        safe("tasks", Tasks::tick);
        safe("personagens", () -> {
            List<LivingEntity> active = JJKData.active(server);
            for (LivingEntity e : active) {
                try {
                    tickEntity(e);
                } catch (Throwable t) {
                    JJKMod.LOGGER.error(JJKIds.LOG + "tick de personagem falhou", t);
                }
            }
        });
        safe("teclas", () -> JJKNetwork.tick(server));
        safe("técnicas", () -> TechniqueRegistry.tick(server));
        safe("combate", Combat::tick);
        safe("blocos", BlockBreaker::tick);
        safe("domínios", Domains::tick);
        safe("sync", JJKData::syncTick);
    }

    private static void tickEntity(LivingEntity e) {
        if (!(e.level() instanceof ServerLevel level)) return;
        JJKData.tickTimers(e);

        // regeneração de energia amaldiçoada (o medidor de domínio NUNCA enche passivamente)
        CharacterType c = JJKData.character(e);
        float max = JJKData.maxEnergy(e);
        float cur = JJKData.energy(e);
        if (cur < max) {
            float regen = EnergyMath.regenPerTick(c, JJKData.fingers(e), JJKData.flag(e, JJKIds.FLAG_EXHAUSTED));
            if (regen > 0f) JJKData.setEnergy(e, cur + regen);
        } else if (cur > max) {
            JJKData.setEnergy(e, max);
        }

        if (JJKData.flag(e, JJKIds.FLAG_INFINITY)) {
            Combat.stopProjectilesNear(level, e);
            slowHostilesNear(level, e);
        }
    }

    /** Mobs hostis a &lt; 3 blocos de quem tem Infinito desaceleram até parar (zera o movimento na direção do dono). */
    private static void slowHostilesNear(ServerLevel level, LivingEntity owner) {
        for (Mob m : level.getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(3.0))) {
            if (m == owner || !m.isAlive() || !(m instanceof Enemy)) continue;
            if (JJKData.flag(m, JJKIds.FLAG_AMPLIFICATION)) continue;
            Vec3 to = owner.position().subtract(m.position());
            double d = to.length();
            if (d < 1.0E-3 || d > 3.5) continue;
            Vec3 dir = to.scale(1.0 / d);
            Vec3 v = m.getDeltaMovement();
            double toward = v.x * dir.x + v.y * dir.y + v.z * dir.z;
            if (toward <= 0) continue;
            double keep = Math.max(0.0, Math.min(1.0, (d - 1.2) / 1.8)); // quanto mais perto, mais lento; < 1.2 = parado
            m.setDeltaMovement(v.subtract(dir.scale(toward * (1.0 - keep))));
            if (keep <= 0.0) m.getNavigation().stop();
        }
    }

    // ------------------------------------------------------------------ dano
    private static boolean allowDamage(LivingEntity target, DamageSource source, float amount) {
        if (Combat.inCombat()) return true; // já passou pelas regras do Combat
        if (!(target.level() instanceof ServerLevel level)) return true;
        Entity attackerEntity = source.getEntity();
        Entity direct = source.getDirectEntity();
        LivingEntity attacker = attackerEntity instanceof LivingEntity l ? l : null;

        if (JJKData.flag(target, JJKIds.FLAG_INFINITY) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            boolean external = attackerEntity != null || direct != null || direct instanceof Projectile
                    || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FALL)
                    || source.is(DamageTypeTags.IS_PROJECTILE);
            boolean amp = attacker != null && JJKData.flag(attacker, JJKIds.FLAG_AMPLIFICATION);
            if (external && attackerEntity != target && Interactions.infinityBlocks(true, amp, false)) {
                Vec3 from = direct != null ? direct.position() : attackerEntity != null ? attackerEntity.position() : source.getSourcePosition();
                Combat.infinityBlocked(level, target, from);
                return false;
            }
        }

        // golpe corpo-a-corpo vanilla de jogador JJK: chance de Black Flash (aplicado via Combat)
        if (attackerEntity instanceof ServerPlayer p && direct == p && p != target && JJKData.isJJK(p)) {
            float chance = Interactions.blackFlashChance(Combat.isCritical(p), JJKData.flag(p, JJKIds.FLAG_ZONE));
            if (chance > 0f && p.getRandom().nextFloat() < chance) {
                boolean done = Combat.hurt(p, target, amount, Combat.MELEE | Combat.FORCE_BLACK_FLASH | Combat.IGNORE_INFINITY);
                if (done) return false; // o dano (x2.5) já entrou pelo Combat; cancela o golpe vanilla original
            }
        }
        return true;
    }

    private static void afterDamage(LivingEntity target, DamageSource source, float taken) {
        if (taken <= 0f || Float.isNaN(taken)) return;
        // medidor de domínio: só enche lutando
        if (JJKData.isJJK(target)) JJKData.addDomainMeter(target, taken * 0.4f);
        if (source.getEntity() instanceof LivingEntity attacker && attacker != target && JJKData.isJJK(attacker)) {
            JJKData.addDomainMeter(attacker, taken * 0.6f);
            JJKData.addStat(attacker, JJKIds.STAT_DAMAGE, Math.max(1, Math.round(taken)));
        }
    }

    private static void afterDeath(LivingEntity dead, DamageSource source) {
        if (source != null && source.getEntity() instanceof LivingEntity killer && killer != dead && JJKData.isJJK(killer)) {
            JJKData.addStat(killer, JJKIds.STAT_KILLS, 1);
            JJKData.addDomainMeter(killer, 10f);
        }
        if (JJKData.isJJK(dead)) {
            TechniqueRegistry.clear(dead);
            Domains.close(dead, false);
            for (int bit : new int[] {JJKIds.FLAG_CHARGING, JJKIds.FLAG_PARALYZED, JJKIds.FLAG_EXHAUSTED}) {
                if (JJKData.flag(dead, bit)) JJKData.setFlag(dead, bit, false);
            }
            JJKData.flush(dead); // antes do copyOnDeath para o novo jogador
        }
    }
}
