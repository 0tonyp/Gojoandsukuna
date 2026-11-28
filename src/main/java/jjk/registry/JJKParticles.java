package jjk.registry;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import jjk.JJKIds;
import jjk.JJKMod;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/** Tipos de partícula do mod: um {@code jjk:<nome>} para cada nome de {@link JJKIds#PARTICLES}. */
public final class JJKParticles {
    private JJKParticles() {}

    private static final Map<String, SimpleParticleType> BY_NAME = new LinkedHashMap<>();
    private static final Set<String> WARNED = new HashSet<>();
    private static boolean initialized;

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        for (String name : JJKIds.PARTICLES) {
            try {
                SimpleParticleType type = FabricParticleTypes.simple(true); // true = sempre visível (alwaysShow/overrideLimiter)
                Registry.register(BuiltInRegistries.PARTICLE_TYPE, JJKIds.id(name), type);
                BY_NAME.put(name, type);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "falha ao registrar a partícula '" + name + "'", t);
            }
        }
    }

    /** true se a partícula foi registrada por este mod (o cliente só registra provider para estas). */
    public static boolean registered(String name) {
        return name != null && BY_NAME.containsKey(name);
    }

    /** Nunca devolve null: nome desconhecido → loga uma vez e devolve uma partícula vanilla. */
    public static SimpleParticleType get(String name) {
        SimpleParticleType type = name == null ? null : BY_NAME.get(name);
        if (type != null) return type;
        synchronized (WARNED) {
            if (WARNED.add(String.valueOf(name))) {
                JJKMod.LOGGER.error(JJKIds.LOG + "partícula desconhecida ou não registrada: '" + name + "' (usando partícula vanilla)");
            }
        }
        return ParticleTypes.CRIT;
    }
}
