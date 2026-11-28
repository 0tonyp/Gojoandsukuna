package jjk.entity.ai;

import java.util.EnumSet;
import jjk.entity.JJKBoss;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Mantém distância de combate à distância: aproxima se longe, recua se perto e circula o alvo (strafe). */
public class BossStrafeGoal extends Goal {
    private final JJKBoss boss;
    private int flipTicks;
    private float side = 1.0f;

    public BossStrafeGoal(JJKBoss boss) {
        this.boss = boss;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = boss.getTarget();
        return target != null && target.isAlive() && boss.wantsSpacing() && !boss.isCasting();
    }

    @Override
    public boolean canContinueToUse() { return canUse(); }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void start() {
        side = boss.getRandom().nextBoolean() ? 1.0f : -1.0f;
        flipTicks = 20 + boss.getRandom().nextInt(30);
    }

    @Override
    public void stop() {
        boss.getNavigation().stop();
        boss.setZza(0.0f);
        boss.setXxa(0.0f);
    }

    @Override
    public void tick() {
        LivingEntity target = boss.getTarget();
        if (target == null) return;
        boss.getLookControl().setLookAt(target, 30.0f, 30.0f);
        double dist = boss.distanceTo(target);
        double min = boss.spacingMin();
        double max = boss.spacingMax();
        if (dist > max + 4.0) {
            // longe demais: corre até o alvo pelo pathfinding
            boss.getNavigation().moveTo(target, 1.25);
            return;
        }
        boss.getNavigation().stop();
        if (--flipTicks <= 0) {
            flipTicks = 20 + boss.getRandom().nextInt(40);
            if (boss.getRandom().nextFloat() < 0.5f) side = -side;
        }
        float forward = dist > max ? 0.7f : dist < min ? -0.7f : 0.0f;
        boss.getMoveControl().strafe(forward, side * 0.55f);
        boss.setYRot(boss.getYHeadRot());
    }
}
