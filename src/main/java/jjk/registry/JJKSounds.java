package jjk.registry;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import jjk.JJKIds;
import jjk.JJKMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Eventos de som do mod: um {@code jjk:<nome>} para cada nome de {@link JJKIds#SOUNDS}. */
public final class JJKSounds {
    private JJKSounds() {}

    private static final Map<String, SoundEvent> BY_NAME = new LinkedHashMap<>();
    private static final Set<String> WARNED = new HashSet<>();
    private static boolean initialized;

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        for (String name : JJKIds.SOUNDS) {
            try {
                Identifier id = JJKIds.id(name);
                SoundEvent event = Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
                BY_NAME.put(name, event);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "falha ao registrar o som '" + name + "'", t);
            }
        }
    }

    /** true se o som foi registrado por este mod. */
    public static boolean registered(String name) {
        return name != null && BY_NAME.containsKey(name);
    }

    /** Nunca devolve null: nome desconhecido → loga uma vez e devolve um som vanilla. */
    public static SoundEvent get(String name) {
        SoundEvent event = name == null ? null : BY_NAME.get(name);
        if (event != null) return event;
        synchronized (WARNED) {
            if (WARNED.add(String.valueOf(name))) {
                JJKMod.LOGGER.error(JJKIds.LOG + "som desconhecido ou não registrado: '" + name + "' (usando som vanilla)");
            }
        }
        return SoundEvents.EXPERIENCE_ORB_PICKUP;
    }
}
