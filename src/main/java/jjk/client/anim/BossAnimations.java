package jjk.client.anim;

import jjk.JJKIds;
import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

/**
 * Animações vanilla (AnimationDefinition) compartilhadas pelos dois bosses, uma por JJKIds.ANIM_*.
 * Nomes de partes esperados no modelo: all, torso, head, right_arm, left_arm, right_leg, left_leg
 * (+ right_arm_lower, left_arm_lower quando fourArms). Ângulos em graus, tempos em segundos —
 * o mesmo formato que o Blockbench exporta em "Export Animations to Java".
 */
public final class BossAnimations {
    private BossAnimations() {}

    /** Pose de braços cruzados do par de baixo do Sukuna (direito / esquerdo). */
    static final float[] CROSS_R = {-50f, -46f, 0f};
    static final float[] CROSS_L = {-44f, 46f, 0f};

    /** Canal de rotação: grupos de (tempo, x, y, z) em graus, interpolação suave. */
    public static AnimationChannel rot(float... k) {
        Keyframe[] frames = new Keyframe[k.length / 4];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = new Keyframe(k[i * 4], KeyframeAnimations.degreeVec(k[i * 4 + 1], k[i * 4 + 2], k[i * 4 + 3]),
                    AnimationChannel.Interpolations.CATMULLROM);
        }
        return new AnimationChannel(AnimationChannel.Targets.ROTATION, frames);
    }

    /** Canal de posição: grupos de (tempo, x, y, z) em pixels (y para cima). */
    public static AnimationChannel pos(float... k) {
        Keyframe[] frames = new Keyframe[k.length / 4];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = new Keyframe(k[i * 4], KeyframeAnimations.posVec(k[i * 4 + 1], k[i * 4 + 2], k[i * 4 + 3]),
                    AnimationChannel.Interpolations.CATMULLROM);
        }
        return new AnimationChannel(AnimationChannel.Targets.POSITION, frames);
    }

    /** Canal de escala: grupos de (tempo, x, y, z). */
    public static AnimationChannel scale(float... k) {
        Keyframe[] frames = new Keyframe[k.length / 4];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = new Keyframe(k[i * 4], KeyframeAnimations.scaleVec(k[i * 4 + 1], k[i * 4 + 2], k[i * 4 + 3]),
                    AnimationChannel.Interpolations.CATMULLROM);
        }
        return new AnimationChannel(AnimationChannel.Targets.SCALE, frames);
    }

    /** Par de baixo: sai dos braços cruzados, vai para (x,y,z) espelhado, e volta a cruzar no fim. */
    private static void lower(AnimationDefinition.Builder b, boolean fourArms, float len, float x, float y, float z) {
        if (!fourArms) return;
        float a = len * 0.25f, h = len * 0.8f;
        b.addAnimation("right_arm_lower", rot(0f, CROSS_R[0], CROSS_R[1], CROSS_R[2], a, x, y, z, h, x, y, z,
                len, CROSS_R[0], CROSS_R[1], CROSS_R[2]));
        b.addAnimation("left_arm_lower", rot(0f, CROSS_L[0], CROSS_L[1], CROSS_L[2], a, x, -y, -z, h, x, -y, -z,
                len, CROSS_L[0], CROSS_L[1], CROSS_L[2]));
    }

    /** Par de baixo fica cruzado a animação inteira. */
    private static void lowerHold(AnimationDefinition.Builder b, boolean fourArms, float len) {
        if (!fourArms) return;
        b.addAnimation("right_arm_lower", rot(0f, CROSS_R[0], CROSS_R[1], CROSS_R[2], len, CROSS_R[0], CROSS_R[1], CROSS_R[2]));
        b.addAnimation("left_arm_lower", rot(0f, CROSS_L[0], CROSS_L[1], CROSS_L[2], len, CROSS_L[0], CROSS_L[1], CROSS_L[2]));
    }

    /** Constrói a animação de um JJKIds.ANIM_* (nunca null para ids válidos &gt; 0). */
    public static AnimationDefinition make(int animId, boolean fourArms) {
        float len = JJKIds.ANIM_TICKS[animId] / 20f;
        AnimationDefinition.Builder b = AnimationDefinition.Builder.withLength(len);
        switch (animId) {
            case JJKIds.ANIM_CAST_FORWARD -> {
                b.addAnimation("right_arm", rot(0f, 0, 0, 0, 0.15f, -96, -6, 0, 0.38f, -90, -6, 0, len, 0, 0, 0));
                b.addAnimation("left_arm", rot(0f, 0, 0, 0, 0.15f, 14, 0, -8, len, 0, 0, 0));
                b.addAnimation("torso", rot(0f, 0, 0, 0, 0.15f, 2, -12, 0, 0.38f, 0, -10, 0, len, 0, 0, 0));
                lowerHold(b, fourArms, len);
            }
            case JJKIds.ANIM_CAST_BOTH -> {
                b.addAnimation("right_arm", rot(0f, 0, 0, 0, 0.18f, -94, -12, 0, 0.45f, -90, -12, 0, len, 0, 0, 0));
                b.addAnimation("left_arm", rot(0f, 0, 0, 0, 0.18f, -94, 12, 0, 0.45f, -90, 12, 0, len, 0, 0, 0));
                b.addAnimation("torso", rot(0f, 0, 0, 0, 0.18f, 6, 0, 0, len, 0, 0, 0));
                lower(b, fourArms, len, -70, -18, 0);
            }
            case JJKIds.ANIM_CHARGE -> {
                b.addAnimation("right_arm", rot(0f, 0, 0, 0, 0.3f, -160, 0, 10, 0.6f, -156, 0, 12, 0.9f, -162, 0, 9,
                        1.2f, -157, 0, 11, len, 0, 0, 0));
                b.addAnimation("left_arm", rot(0f, 0, 0, 0, 0.3f, -18, 0, -10, 1.2f, -18, 0, -10, len, 0, 0, 0));
                b.addAnimation("head", rot(0f, 0, 0, 0, 0.3f, -10, 0, 0, 1.2f, -10, 0, 0, len, 0, 0, 0));
                lower(b, fourArms, len, -10, 0, 30);
            }
            case JJKIds.ANIM_SIGN_GOJO -> {
                b.addAnimation("right_arm", rot(0f, 0, 0, 0, 0.35f, -118, -34, 0, 1.7f, -118, -34, 0, len, 0, 0, 0));
                b.addAnimation("left_arm", rot(0f, 0, 0, 0, 0.35f, 6, 0, -6, 1.7f, 6, 0, -6, len, 0, 0, 0));
                b.addAnimation("head", rot(0f, 0, 0, 0, 0.35f, 5, 0, 0, 1.7f, 3, 0, 0, len, 0, 0, 0));
                b.addAnimation("torso", rot(0f, 0, 0, 0, 0.35f, -2, 0, 0, 1.7f, -2, 0, 0, len, 0, 0, 0));
                lowerHold(b, fourArms, len);
            }
            case JJKIds.ANIM_SIGN_SUKUNA -> {
                b.addAnimation("right_arm", rot(0f, 0, 0, 0, 0.35f, -68, -44, 0, 1.7f, -68, -44, 0, len, 0, 0, 0));
                b.addAnimation("left_arm", rot(0f, 0, 0, 0, 0.35f, -68, 44, 0, 1.7f, -68, 44, 0, len, 0, 0, 0));
                b.addAnimation("head", rot(0f, 0, 0, 0, 0.35f, 8, 0, 0, 1.7f, 8, 0, 0, len, 0, 0, 0));
                lower(b, fourArms, len, -20, 0, 55);
            }
            case JJKIds.ANIM_SLASH -> {
                b.addAnimation("right_arm", rot(0f, -165, 28, 0, 0.2f, -60, -36, 0, len, 0, 0, 0));
                b.addAnimation("torso", rot(0f, 0, 16, 0, 0.2f, 4, -22, 0, len, 0, 0, 0));
                b.addAnimation("left_arm", rot(0f, 10, 0, -10, len, 0, 0, 0));
                lower(b, fourArms, len, -30, 0, 35);
            }
            case JJKIds.ANIM_PUNCH_COMBO -> {
                b.addAnimation("right_arm", rot(0f, 0, 0, 0, 0.12f, -92, -10, 0, 0.3f, -30, -20, 0, 0.6f, -30, -20, 0,
                        0.72f, -96, -10, 0, 0.9f, -30, -20, 0, len, 0, 0, 0));
                b.addAnimation("left_arm", rot(0f, -30, 20, 0, 0.3f, -30, 20, 0, 0.42f, -92, 10, 0, 0.6f, -30, 20, 0,
                        0.9f, -30, 20, 0, 1.02f, -96, 10, 0, len, 0, 0, 0));
                b.addAnimation("torso", rot(0f, 0, 0, 0, 0.12f, 4, -16, 0, 0.42f, 4, 16, 0, 0.72f, 4, -16, 0,
                        1.02f, 4, 16, 0, len, 0, 0, 0));
                lower(b, fourArms, len, -60, -25, 0);
            }
            case JJKIds.ANIM_HEAL -> {
                b.addAnimation("left_arm", rot(0f, 0, 0, 0, 0.25f, -62, 38, 0, 0.8f, -62, 38, 0, len, 0, 0, 0));
                b.addAnimation("head", rot(0f, 0, 0, 0, 0.25f, 12, 0, 0, 0.8f, 12, 0, 0, len, 0, 0, 0));
                b.addAnimation("torso", rot(0f, 0, 0, 0, 0.25f, 3, 0, 0, 0.8f, 3, 0, 0, len, 0, 0, 0));
                lowerHold(b, fourArms, len);
            }
            case JJKIds.ANIM_LEVITATE -> {
                b.addAnimation("right_arm", rot(0f, 0, 0, 0, 0.3f, 6, 0, 22, 0.8f, 6, 0, 22, len, 0, 0, 0));
                b.addAnimation("left_arm", rot(0f, 0, 0, 0, 0.3f, 6, 0, -22, 0.8f, 6, 0, -22, len, 0, 0, 0));
                b.addAnimation("right_leg", rot(0f, 0, 0, 0, 0.3f, 8, 0, 3, 0.8f, 8, 0, 3, len, 0, 0, 0));
                b.addAnimation("left_leg", rot(0f, 0, 0, 0, 0.3f, 20, 0, -3, 0.8f, 20, 0, -3, len, 0, 0, 0));
                b.addAnimation("all", pos(0f, 0, 0, 0, 0.5f, 0, 1.5f, 0, len, 0, 0, 0));
                lowerHold(b, fourArms, len);
            }
            case JJKIds.ANIM_SLAM -> {
                b.addAnimation("right_arm", rot(0f, 0, 0, 0, 0.22f, -172, -8, 0, 0.4f, -38, -8, 0, len, 0, 0, 0));
                b.addAnimation("left_arm", rot(0f, 0, 0, 0, 0.22f, -172, 8, 0, 0.4f, -38, 8, 0, len, 0, 0, 0));
                b.addAnimation("torso", rot(0f, 0, 0, 0, 0.22f, -10, 0, 0, 0.4f, 34, 0, 0, len, 0, 0, 0));
                b.addAnimation("all", pos(0f, 0, 0, 0, 0.22f, 0, 2.5f, 0, 0.4f, 0, -2f, 0, len, 0, 0, 0));
                b.addAnimation("right_leg", rot(0f, 0, 0, 0, 0.4f, -24, 0, 0, len, 0, 0, 0));
                b.addAnimation("left_leg", rot(0f, 0, 0, 0, 0.4f, 16, 0, 0, len, 0, 0, 0));
                lower(b, fourArms, len, -40, 0, 30);
            }
            case JJKIds.ANIM_FLICK -> {
                b.addAnimation("right_arm", rot(0f, 0, 0, 0, 0.15f, -86, -14, 0, 0.3f, -86, -14, 0, 0.36f, -95, -14, 10,
                        0.42f, -86, -14, 0, len, 0, 0, 0));
                b.addAnimation("left_arm", rot(0f, 0, 0, 0, 0.15f, 8, 0, -6, len, 0, 0, 0));
                b.addAnimation("head", rot(0f, 0, 0, 0, 0.15f, 0, 0, 6, 0.4f, 0, 0, 6, len, 0, 0, 0));
                lowerHold(b, fourArms, len);
            }
            case JJKIds.ANIM_ROAR -> {
                b.addAnimation("head", rot(0f, 0, 0, 0, 0.25f, -32, 0, 0, 0.6f, -30, 3, 0, 0.9f, -33, -3, 0, 1.2f, -30, 0, 0, len, 0, 0, 0));
                b.addAnimation("right_arm", rot(0f, 0, 0, 0, 0.25f, 26, 0, 42, 0.7f, 28, 0, 46, 1.2f, 26, 0, 42, len, 0, 0, 0));
                b.addAnimation("left_arm", rot(0f, 0, 0, 0, 0.25f, 26, 0, -42, 0.7f, 28, 0, -46, 1.2f, 26, 0, -42, len, 0, 0, 0));
                b.addAnimation("torso", rot(0f, 0, 0, 0, 0.25f, -10, 0, 0, 1.2f, -10, 0, 0, len, 0, 0, 0));
                lower(b, fourArms, len, 10, 0, 50);
            }
            case JJKIds.ANIM_EAT -> {
                b.addAnimation("right_arm", rot(0f, 0, 0, 0, 0.3f, -128, -26, 0, 0.9f, -128, -26, 0, len, 0, 0, 0));
                b.addAnimation("head", rot(0f, 0, 0, 0, 0.35f, -20, 0, 0, 0.55f, -14, 0, 0, 0.75f, -20, 0, 0, 0.9f, -14, 0, 0, len, 0, 0, 0));
                lowerHold(b, fourArms, len);
            }
            case JJKIds.ANIM_BOW_FUGA -> {
                b.addAnimation("left_arm", rot(0f, 0, 0, 0, 0.3f, -90, 10, 0, 1.3f, -90, 10, 0, len, 0, 0, 0));
                b.addAnimation("right_arm", rot(0f, 0, 0, 0, 0.3f, -90, -10, 0, 1.15f, -90, -58, 0, 1.3f, -90, -8, 0, len, 0, 0, 0));
                b.addAnimation("torso", rot(0f, 0, 0, 0, 0.3f, 0, 14, 0, 1.3f, 0, 14, 0, len, 0, 0, 0));
                lower(b, fourArms, len, -35, 0, 40);
            }
            default -> { }
        }
        return b.build();
    }
}
