package jjk.entity.ai;

import java.util.EnumSet;
import jjk.entity.JJKBoss;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Duelo marcado (Shinjuku): mira o rival sempre que não há outro alvo vivo (HurtByTargetGoal tem prioridade). */
public class RivalTargetGoal extends Goal {
    private final JJKBoss boss;

    public RivalTargetGoal(JJKBoss boss) {
        this.boss = boss;
        this.setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        JJKBoss rival = boss.rival();
        if (rival == null) return false;
        LivingEntity current = boss.getTarget();
        return current == null || !current.isAlive();
    }

    @Override
    public void start() {
        JJKBoss rival = boss.rival();
        if (rival != null) boss.setTarget(rival);
    }

    @Override
    public boolean canContinueToUse() {
        JJKBoss rival = boss.rival();
        return rival != null && boss.getTarget() == rival;
    }
}
