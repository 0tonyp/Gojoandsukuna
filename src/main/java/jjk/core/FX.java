package jjk.core;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.net.QuoteS2C;
import jjk.core.net.ScreenFxS2C;
import jjk.entity.EffectEntity;
import jjk.entity.JJKEntities;
import jjk.logic.CharacterType;
import jjk.registry.JJKParticles;
import jjk.registry.JJKSounds;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Efeitos visuais/sonoros disparados pelo servidor. Nada aqui lança exceção para quem chama. */
public final class FX {
    private FX() {}

    private static ParticleOptions particle(String name) {
        try {
            return JJKParticles.get(name);
        } catch (Throwable t) {
            return null;
        }
    }

    public static void particles(ServerLevel level, String particle, Vec3 pos, int count, double spread, double speed) {
        if (level == null || pos == null || count <= 0) return;
        try {
            ParticleOptions p = particle(particle);
            if (p == null) return;
            level.sendParticles(p, pos.x, pos.y, pos.z, count, spread, spread, spread, speed);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "partícula " + particle, t);
        }
    }

    public static void line(ServerLevel level, String particle, Vec3 from, Vec3 to, double step) {
        if (level == null || from == null || to == null) return;
        try {
            ParticleOptions p = particle(particle);
            if (p == null) return;
            Vec3 d = to.subtract(from);
            double len = d.length();
            if (len < 1.0E-4) {
                level.sendParticles(p, from.x, from.y, from.z, 1, 0, 0, 0, 0);
                return;
            }
            double st = Math.max(0.1, step);
            int n = (int) Math.min(400, Math.ceil(len / st));
            Vec3 inc = d.scale(1.0 / n);
            for (int i = 0; i <= n; i++) {
                level.sendParticles(p, from.x + inc.x * i, from.y + inc.y * i, from.z + inc.z * i, 1, 0, 0, 0, 0);
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "linha de partícula " + particle, t);
        }
    }

    public static void ring(ServerLevel level, String particle, Vec3 center, double radius, int points) {
        if (level == null || center == null || points <= 0) return;
        try {
            ParticleOptions p = particle(particle);
            if (p == null) return;
            int n = Math.min(400, points);
            for (int i = 0; i < n; i++) {
                double a = (Math.PI * 2.0 * i) / n;
                level.sendParticles(p, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "anel de partícula " + particle, t);
        }
    }

    public static void sphere(ServerLevel level, String particle, Vec3 center, double radius, int points) {
        if (level == null || center == null || points <= 0) return;
        try {
            ParticleOptions p = particle(particle);
            if (p == null) return;
            int n = Math.min(600, points);
            double golden = Math.PI * (3.0 - Math.sqrt(5.0));
            for (int i = 0; i < n; i++) {
                double y = 1.0 - (2.0 * (i + 0.5)) / n;
                double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
                double a = golden * i;
                level.sendParticles(p, center.x + Math.cos(a) * r * radius, center.y + y * radius,
                        center.z + Math.sin(a) * r * radius, 1, 0, 0, 0, 0);
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "esfera de partícula " + particle, t);
        }
    }

    public static void sound(ServerLevel level, Vec3 pos, String sound, float volume, float pitch) {
        if (level == null || pos == null || sound == null) return;
        try {
            SoundEvent ev = JJKSounds.get(sound);
            if (ev == null) return;
            level.playSound(null, pos.x, pos.y, pos.z, ev, SoundSource.PLAYERS, volume, pitch);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "som " + sound, t);
        }
    }

    public static void screen(ServerPlayer p, int sfxType, float intensity, int ticks) {
        if (p == null || ticks <= 0) return;
        try {
            ServerPlayNetworking.send(p, new ScreenFxS2C(sfxType, intensity, ticks));
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "screen fx", t);
        }
    }

    public static void screenNear(ServerLevel level, Vec3 pos, double radius, int sfxType, float intensity, int ticks) {
        if (level == null || pos == null) return;
        double r2 = radius * radius;
        for (ServerPlayer p : level.players()) {
            if (p.position().distanceToSqr(pos) <= r2) screen(p, sfxType, intensity, ticks);
        }
    }

    public static void quote(LivingEntity speaker, String langKey) {
        if (speaker == null || langKey == null || !(speaker.level() instanceof ServerLevel level)) return;
        try {
            CharacterType c = JJKData.character(speaker);
            int style = c == CharacterType.GOJO ? 1 : c == CharacterType.SUKUNA ? 2 : 0;
            QuoteS2C pkt = new QuoteS2C(speaker.getId(), langKey, style);
            double r2 = 48.0 * 48.0;
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(speaker) <= r2) ServerPlayNetworking.send(p, pkt);
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "quote " + langKey, t);
        }
    }

    public static void title(ServerLevel level, Vec3 pos, double radius, String titleKey, String subtitleKey) {
        if (level == null || pos == null) return;
        double r2 = radius * radius;
        for (ServerPlayer p : level.players()) {
            if (p.position().distanceToSqr(pos) <= r2) titleTo(p, titleKey, subtitleKey);
        }
    }

    /** Título vanilla para um jogador só (chaves de tradução; null/vazio = sem). */
    public static void titleTo(ServerPlayer p, String titleKey, String subtitleKey) {
        if (p == null || p.connection == null) return;
        try {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 16));
            if (subtitleKey != null && !subtitleKey.isEmpty()) {
                p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(subtitleKey)));
            }
            p.connection.send(new ClientboundSetTitleTextPacket(
                    titleKey == null || titleKey.isEmpty() ? Component.empty() : Component.translatable(titleKey)));
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "título " + titleKey, t);
        }
    }

    /** Mensagem na actionbar de um jogador. */
    public static void actionbar(ServerPlayer p, Component msg) {
        if (p == null || p.connection == null || msg == null) return;
        try {
            p.connection.send(new ClientboundSetActionBarTextPacket(msg));
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "actionbar", t);
        }
    }

    public static EffectEntity effect(ServerLevel level, int kind, Vec3 pos, float yaw, float pitch, float scale,
                                      int lifeTicks, LivingEntity owner) {
        EffectEntity e = new EffectEntity(JJKEntities.EFFECT, level);
        e.setup(kind, scale, lifeTicks, owner);
        e.setPos(pos.x, pos.y, pos.z);
        e.setYRot(yaw);
        e.setXRot(pitch);
        e.yRotO = yaw;
        e.xRotO = pitch;
        try {
            level.addFreshEntity(e);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "falha ao criar efeito " + kind, t);
        }
        return e;
    }
}
