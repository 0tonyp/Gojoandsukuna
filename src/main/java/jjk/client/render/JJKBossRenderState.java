package jjk.client.render;

import jjk.JJKIds;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.LivingEntity;

/** Render state dos dois bosses: AnimationStates dirigidos por JJKData.animId/animStart. */
public class JJKBossRenderState extends LivingEntityRenderState {
    public final AnimationState idleState = new AnimationState();
    public final AnimationState levitateState = new AnimationState();
    /** índice = JJKIds.ANIM_*; só o da animação em andamento fica "started". */
    public final AnimationState[] actionStates = new AnimationState[JJKIds.ANIM_TICKS.length];
    public int eyeMode;
    public int animId;
    public boolean awakened;
    public boolean levitating;

    public JJKBossRenderState() {
        for (int i = 0; i < this.actionStates.length; i++) this.actionStates[i] = new AnimationState();
    }

    /** Chamar DEPOIS do super.extractRenderState (que preenche ageInTicks e o JJKRenderData via mixin). */
    public static void fill(LivingEntity entity, JJKBossRenderState s, float partialTick) {
        JJKRenderData.fill(entity, s, partialTick); // idempotente; não depende da ordem do mixin
        JJKRenderData d = JJKRenderData.of(s);
        s.eyeMode = d.eyeMode;
        s.awakened = d.awakened;
        s.levitating = d.levitating;
        s.animId = d.animId;
        s.idleState.startIfStopped(0);
        s.levitateState.startIfStopped(0);
        for (AnimationState a : s.actionStates) a.stop();
        if (d.animId > JJKIds.ANIM_NONE && d.animId < s.actionStates.length) {
            // AnimationState conta em tickCount da entidade: recua o início pelo tempo já decorrido
            s.actionStates[d.animId].start(entity.tickCount - (int) d.animTime);
        }
    }
}
