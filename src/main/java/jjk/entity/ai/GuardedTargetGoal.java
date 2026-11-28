package jjk.entity.ai;

import java.util.function.BooleanSupplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;

/** NearestAttackableTargetGoal vanilla com uma condição extra (ex.: "não ignora jogadores" / "está em duelo"). */
public class GuardedTargetGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {
    private final BooleanSupplier guard;

    public GuardedTargetGoal(Mob mob, Class<T> targetType, boolean mustSee, BooleanSupplier guard) {
        super(mob, targetType, mustSee);
        this.guard = guard;
    }

    @Override
    public boolean canUse() {
        return guard.getAsBoolean() && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return guard.getAsBoolean() && super.canContinueToUse();
    }
}
