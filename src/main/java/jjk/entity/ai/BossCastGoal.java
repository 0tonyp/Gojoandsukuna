package jjk.entity.ai;

import java.util.EnumSet;
import jjk.entity.JJKBoss;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Enquanto o boss telegrafa/canaliza/está na cinemática: fica parado encarando o alvo (interrompe melee e strafe). */
public class BossCastGoal extends Goal {
    private final JJKBoss boss;

    public BossCastGoal(JJKBoss boss) {
        this.boss = boss;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() { return boss.isCasting(); }

    @Override
    public boolean canContinueToUse() { return boss.isCasting(); }

    @Override
    public boolean isInterruptable() { return false; }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void start() { boss.getNavigation().stop(); }

    @Override
    public void tick() {
        boss.getNavigation().stop();
        LivingEntity focus = boss.focus();
        if (focus != null) boss.getLookControl().setLookAt(focus, 60.0f, 60.0f);
    }
}
