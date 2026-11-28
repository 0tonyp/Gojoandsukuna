package jjk.technique;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/** Passiva: a cada 5 ticks para quem tem a técnica liberada. */
@FunctionalInterface
public interface PassiveAction {
    void tick(ServerLevel level, LivingEntity e);
}
