package jjk.client.anim;

import static jjk.client.anim.BossAnimations.pos;
import static jjk.client.anim.BossAnimations.rot;
import static jjk.client.anim.BossAnimations.scale;

import jjk.JJKIds;
import net.minecraft.client.animation.AnimationDefinition;

/** Animações do boss Gojo (GojoBossModel). Partes extras: hair_up, hair_down, coat. */
public final class GojoBossAnimations {
    private GojoBossAnimations() {}

    /** Parado: respiração, cabelo e barra do casaco balançando, braços soltos. */
    public static final AnimationDefinition IDLE = AnimationDefinition.Builder.withLength(4f).looping()
            .addAnimation("torso", scale(0f, 1f, 1f, 1f, 2f, 1.015f, 1.01f, 1.03f, 4f, 1f, 1f, 1f))
            .addAnimation("head", rot(0f, 0, 0, 0, 1f, 1.5f, 0, 1.2f, 3f, -1f, 0, -1.2f, 4f, 0, 0, 0))
            .addAnimation("hair_up", rot(0f, 0, 0, 0, 1f, 2.5f, 0, 1f, 3f, -2.5f, 0, -1f, 4f, 0, 0, 0))
            .addAnimation("hair_down", rot(0f, 0, 0, 0, 1f, 1.5f, 0, 0.6f, 3f, -1.5f, 0, -0.6f, 4f, 0, 0, 0))
            .addAnimation("coat", rot(0f, 0, 0, 0, 1.3f, 3f, 0, 0, 3.2f, -2f, 0, 0, 4f, 0, 0, 0))
            .addAnimation("right_arm", rot(0f, 0, 0, 3f, 2f, 0, 0, 5f, 4f, 0, 0, 3f))
            .addAnimation("left_arm", rot(0f, 0, 0, -3f, 2f, 0, 0, -5f, 4f, 0, 0, -3f))
            .build();

    /** Andar (dirigido por applyWalk): passada confiante, mãos quase paradas. */
    public static final AnimationDefinition WALK = AnimationDefinition.Builder.withLength(1f).looping()
            .addAnimation("right_leg", rot(0f, -34, 0, 0, 0.5f, 34, 0, 0, 1f, -34, 0, 0))
            .addAnimation("left_leg", rot(0f, 34, 0, 0, 0.5f, -34, 0, 0, 1f, 34, 0, 0))
            .addAnimation("right_arm", rot(0f, 16, 0, 0, 0.5f, -16, 0, 0, 1f, 16, 0, 0))
            .addAnimation("left_arm", rot(0f, -16, 0, 0, 0.5f, 16, 0, 0, 1f, -16, 0, 0))
            .addAnimation("torso", rot(0f, 2, 3, 0, 0.5f, 2, -3, 0, 1f, 2, 3, 0))
            .addAnimation("coat", rot(0f, 6, 0, 0, 0.25f, 10, 0, 0, 0.5f, 6, 0, 0, 0.75f, 10, 0, 0, 1f, 6, 0, 0))
            .addAnimation("all", pos(0f, 0, 0, 0, 0.25f, 0, 0.5f, 0, 0.5f, 0, 0, 0, 0.75f, 0, 0.5f, 0, 1f, 0, 0, 0))
            .build();

    /** Levitação contínua (FLAG_LEVITATION): pernas relaxadas, braços levemente abertos, flutuando. */
    public static final AnimationDefinition LEVITATE_LOOP = AnimationDefinition.Builder.withLength(3f).looping()
            .addAnimation("all", pos(0f, 0, 0, 0, 1.5f, 0, 1.5f, 0, 3f, 0, 0, 0))
            .addAnimation("right_arm", rot(0f, 6, 0, 20, 1.5f, 6, 0, 24, 3f, 6, 0, 20))
            .addAnimation("left_arm", rot(0f, 6, 0, -20, 1.5f, 6, 0, -24, 3f, 6, 0, -20))
            .addAnimation("right_leg", rot(0f, 8, 0, 3, 1.5f, 11, 0, 3, 3f, 8, 0, 3))
            .addAnimation("left_leg", rot(0f, 20, 0, -3, 1.5f, 17, 0, -3, 3f, 20, 0, -3))
            .addAnimation("coat", rot(0f, 8, 0, 0, 1.5f, 13, 0, 0, 3f, 8, 0, 0))
            .build();

    /** Uma por JJKIds.ANIM_* (índice = id; 0 = null). */
    public static final AnimationDefinition[] ACTIONS = new AnimationDefinition[JJKIds.ANIM_TICKS.length];

    static {
        for (int i = 1; i < ACTIONS.length; i++) ACTIONS[i] = BossAnimations.make(i, false);
    }
}
