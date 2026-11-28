package jjk.client.anim;

import static jjk.client.anim.BossAnimations.pos;
import static jjk.client.anim.BossAnimations.rot;
import static jjk.client.anim.BossAnimations.scale;

import jjk.JJKIds;
import net.minecraft.client.animation.AnimationDefinition;

/** Animações do boss Sukuna Forma Verdadeira (SukunaBossModel). Partes extras: hair, skirt, belly_mouth, *_arm_lower. */
public final class SukunaBossAnimations {
    private SukunaBossAnimations() {}

    /** Parado: respiração pesada, cabelo e kimono balançando, boca da barriga abrindo e fechando. */
    public static final AnimationDefinition IDLE = AnimationDefinition.Builder.withLength(4f).looping()
            .addAnimation("torso", scale(0f, 1f, 1f, 1f, 2f, 1.02f, 1.01f, 1.04f, 4f, 1f, 1f, 1f))
            .addAnimation("head", rot(0f, 3, 0, 0, 1f, 4, 0, 1.5f, 3f, 2, 0, -1.5f, 4f, 3, 0, 0))
            .addAnimation("hair", rot(0f, 0, 0, 0, 1f, 2f, 0, 0.8f, 3f, -2f, 0, -0.8f, 4f, 0, 0, 0))
            .addAnimation("skirt", rot(0f, 0, 0, 0, 1.3f, 2.5f, 0, 0.8f, 3.2f, -1.5f, 0, -0.8f, 4f, 0, 0, 0))
            .addAnimation("belly_mouth", scale(0f, 1f, 1f, 1f, 1f, 1.05f, 1.35f, 1f, 2f, 1f, 0.9f, 1f, 3f, 1.05f, 1.3f, 1f, 4f, 1f, 1f, 1f))
            .addAnimation("right_arm", rot(0f, 0, 0, 5f, 2f, 0, 0, 7f, 4f, 0, 0, 5f))
            .addAnimation("left_arm", rot(0f, 0, 0, -5f, 2f, 0, 0, -7f, 4f, 0, 0, -5f))
            .build();

    /** Par de braços de baixo CRUZADO (aplicada só quando não há ANIM_* em andamento). */
    public static final AnimationDefinition IDLE_ARMS = AnimationDefinition.Builder.withLength(4f).looping()
            .addAnimation("right_arm_lower", rot(0f, BossAnimations.CROSS_R[0], BossAnimations.CROSS_R[1], BossAnimations.CROSS_R[2],
                    2f, BossAnimations.CROSS_R[0] - 3f, BossAnimations.CROSS_R[1], BossAnimations.CROSS_R[2],
                    4f, BossAnimations.CROSS_R[0], BossAnimations.CROSS_R[1], BossAnimations.CROSS_R[2]))
            .addAnimation("left_arm_lower", rot(0f, BossAnimations.CROSS_L[0], BossAnimations.CROSS_L[1], BossAnimations.CROSS_L[2],
                    2f, BossAnimations.CROSS_L[0] - 3f, BossAnimations.CROSS_L[1], BossAnimations.CROSS_L[2],
                    4f, BossAnimations.CROSS_L[0], BossAnimations.CROSS_L[1], BossAnimations.CROSS_L[2]))
            .build();

    /** Andar (applyWalk): passos pesados e lentos, ombros balançando. */
    public static final AnimationDefinition WALK = AnimationDefinition.Builder.withLength(1.2f).looping()
            .addAnimation("right_leg", rot(0f, -28, 0, 0, 0.6f, 28, 0, 0, 1.2f, -28, 0, 0))
            .addAnimation("left_leg", rot(0f, 28, 0, 0, 0.6f, -28, 0, 0, 1.2f, 28, 0, 0))
            .addAnimation("right_arm", rot(0f, 20, 0, 4, 0.6f, -20, 0, 4, 1.2f, 20, 0, 4))
            .addAnimation("left_arm", rot(0f, -20, 0, -4, 0.6f, 20, 0, -4, 1.2f, -20, 0, -4))
            .addAnimation("torso", rot(0f, 3, 5, 0, 0.6f, 3, -5, 0, 1.2f, 3, 5, 0))
            .addAnimation("skirt", rot(0f, 4, 0, 0, 0.3f, 8, 0, 0, 0.6f, 4, 0, 0, 0.9f, 8, 0, 0, 1.2f, 4, 0, 0))
            .addAnimation("all", pos(0f, 0, 0, 0, 0.3f, 0, 0.7f, 0, 0.6f, 0, 0, 0, 0.9f, 0, 0.7f, 0, 1.2f, 0, 0, 0))
            .build();

    /** Uma por JJKIds.ANIM_* (índice = id; 0 = null), já com os canais do par de braços de baixo. */
    public static final AnimationDefinition[] ACTIONS = new AnimationDefinition[JJKIds.ANIM_TICKS.length];

    static {
        for (int i = 1; i < ACTIONS.length; i++) ACTIONS[i] = BossAnimations.make(i, true);
    }
}
