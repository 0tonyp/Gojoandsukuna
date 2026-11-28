package jjk.client.particle;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.registry.JJKParticles;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/** Registra um provider (com comportamento próprio) para cada partícula de {@link JJKIds#PARTICLES}. */
public final class JJKParticlesClient {
    private JJKParticlesClient() {}

    public static void init() {
        for (String particleName : JJKIds.PARTICLES) {
            final String name = particleName;
            try {
                if (!JJKParticles.registered(name)) {
                    JJKMod.LOGGER.error(JJKIds.LOG + "partícula '" + name + "' não registrada no servidor/common; provider ignorado");
                    continue;
                }
                final int kind = JJKParticle.kindOf(name);
                ParticleProviderRegistry.getInstance().register(JJKParticles.get(name), sprites -> new Provider(sprites, kind));
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "falha ao registrar provider da partícula '" + name + "'", t);
            }
        }
    }

    /** Fábrica: cria a {@link JJKParticle} do tipo certo; nunca propaga exceção para o motor de partículas. */
    private static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final int kind;

        Provider(SpriteSet sprites, int kind) {
            this.sprites = sprites;
            this.kind = kind;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd, RandomSource random) {
            try {
                return new JJKParticle(level, x, y, z, xd, yd, zd, this.sprites, this.kind);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "falha ao criar partícula (kind " + this.kind + ")", t);
                return null;
            }
        }
    }
}
