package jjk.client.anim;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.client.render.JJKRenderData;
import jjk.logic.CharacterType;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Poses do JOGADOR (e de qualquer HumanoidModel desenhado com o render state dele: armadura, camadas do mod).
 * Chamado no fim de {@code HumanoidModel.setupAnim} por {@code jjk.mixin.models.HumanoidModelMixin}.
 * Tudo é uma mistura (peso 0..1) por cima da pose vanilla, com entrada/saída suaves.
 */
public final class PlayerPoseAnimator {
    private PlayerPoseAnimator() {}

    private static final float DEG = Mth.DEG_TO_RAD;
    private static boolean loggedError;

    public static void apply(HumanoidModel<?> m, Object state) {
        try {
            JJKRenderData d = JJKRenderData.of(state);
            if (d.character == CharacterType.NONE || d.character == null) return;
            // a segunda camada da skin (chapéu) atravessaria o cabelo 3D
            m.hat.visible = false;

            float age = d.ageInTicks;
            if (d.levitating) levitate(m, age, 1f);
            if (d.charging && d.animId != JJKIds.ANIM_CHARGE) charge(m, age, 0.85f);
            if (d.animId == JJKIds.ANIM_NONE) return;

            float t = d.animTime;
            float dur = JJKIds.ANIM_TICKS[d.animId];
            float w = envelope(t, dur);
            float p = d.animProgress;
            float headPitch = m.head.xRot;
            float headYaw = m.head.yRot;

            switch (d.animId) {
                case JJKIds.ANIM_CAST_FORWARD -> {
                    set(m.rightArm, w, -90f * DEG + headPitch, -6f * DEG + headYaw * 0.6f, 0f);
                    set(m.leftArm, w * 0.5f, 12f * DEG, 0f, -8f * DEG);
                    m.body.yRot = Mth.lerp(w, m.body.yRot, -10f * DEG);
                }
                case JJKIds.ANIM_CAST_BOTH -> {
                    set(m.rightArm, w, -90f * DEG + headPitch, -12f * DEG + headYaw * 0.5f, 0f);
                    set(m.leftArm, w, -90f * DEG + headPitch, 12f * DEG + headYaw * 0.5f, 0f);
                }
                case JJKIds.ANIM_CHARGE -> charge(m, age, w);
                case JJKIds.ANIM_SIGN_GOJO -> {
                    // braço direito erguido na frente do rosto (dedos cruzados no modelo do uniforme)
                    set(m.rightArm, w, -118f * DEG, -34f * DEG, 0f);
                    set(m.leftArm, w * 0.6f, 6f * DEG, 0f, -6f * DEG);
                    m.head.xRot = Mth.lerp(w, m.head.xRot, 4f * DEG);
                }
                case JJKIds.ANIM_SIGN_SUKUNA -> {
                    // mãos unidas na frente do peito
                    set(m.rightArm, w, -68f * DEG, -44f * DEG, 0f);
                    set(m.leftArm, w, -68f * DEG, 44f * DEG, 0f);
                    m.head.xRot = Mth.lerp(w, m.head.xRot, 6f * DEG);
                }
                case JJKIds.ANIM_SLASH -> {
                    float sw = smooth(p);
                    set(m.rightArm, w, Mth.lerp(sw, -165f, -25f) * DEG, Mth.lerp(sw, 28f, -40f) * DEG, 0f);
                    m.body.yRot = Mth.lerp(w, m.body.yRot, Mth.lerp(sw, 16f, -22f) * DEG);
                }
                case JJKIds.ANIM_PUNCH_COMBO -> {
                    float phase = t / 6f;            // 4 socos em 24 ticks
                    int n = (int) phase;
                    float jab = Mth.sin((phase - n) * Mth.PI);
                    boolean right = (n & 1) == 0;
                    set(right ? m.rightArm : m.leftArm, w * jab, -92f * DEG + headPitch, (right ? -10f : 10f) * DEG, 0f);
                    set(right ? m.leftArm : m.rightArm, w * 0.6f, -35f * DEG, (right ? 22f : -22f) * DEG, 0f);
                    m.body.yRot = Mth.lerp(w * jab, m.body.yRot, (right ? -16f : 16f) * DEG);
                }
                case JJKIds.ANIM_HEAL -> {
                    set(m.leftArm, w, -62f * DEG, 38f * DEG, 0f);
                    set(m.rightArm, w * 0.5f, 4f * DEG, 0f, 8f * DEG);
                    m.head.xRot = Mth.lerp(w, m.head.xRot, 12f * DEG);
                }
                case JJKIds.ANIM_LEVITATE -> levitate(m, age, w);
                case JJKIds.ANIM_SLAM -> {
                    float down = smooth(Mth.clamp((p - 0.4f) / 0.3f, 0f, 1f));
                    float x = Mth.lerp(down, -172f, -38f) * DEG;
                    set(m.rightArm, w, x, -8f * DEG, 0f);
                    set(m.leftArm, w, x, 8f * DEG, 0f);
                    m.head.xRot = Mth.lerp(w * down, m.head.xRot, 30f * DEG);
                }
                case JJKIds.ANIM_FLICK -> {
                    float snap = p > 0.6f ? Mth.sin((p - 0.6f) / 0.4f * Mth.PI) : 0f;
                    set(m.rightArm, w, (-86f - snap * 8f) * DEG + headPitch, -14f * DEG + headYaw * 0.6f, snap * 10f * DEG);
                    set(m.leftArm, w * 0.5f, 8f * DEG, 0f, -6f * DEG);
                }
                case JJKIds.ANIM_ROAR -> {
                    float shake = Mth.sin(age * 2.2f) * 2.5f;
                    set(m.rightArm, w, 26f * DEG, 0f, (42f + shake) * DEG);
                    set(m.leftArm, w, 26f * DEG, 0f, -(42f + shake) * DEG);
                    m.head.xRot = Mth.lerp(w, m.head.xRot, -32f * DEG);
                }
                case JJKIds.ANIM_EAT -> {
                    set(m.rightArm, w, -128f * DEG, -26f * DEG, 0f);
                    m.head.xRot = Mth.lerp(w, m.head.xRot, (-18f + Mth.sin(t * 0.9f) * 4f) * DEG);
                }
                case JJKIds.ANIM_BOW_FUGA -> {
                    float draw = smooth(Mth.clamp(p / 0.75f, 0f, 1f));
                    float release = p > 0.85f ? (p - 0.85f) / 0.15f : 0f;
                    set(m.leftArm, w, -90f * DEG + headPitch, 10f * DEG + headYaw, 0f);
                    set(m.rightArm, w, -90f * DEG + headPitch,
                            Mth.lerp(release, Mth.lerp(draw, -10f, -58f), -10f) * DEG + headYaw, 0f);
                    m.body.yRot = Mth.lerp(w, m.body.yRot, 14f * DEG);
                }
                default -> { }
            }
        } catch (Throwable t) {
            if (!loggedError) {
                loggedError = true;
                JJKMod.LOGGER.error(JJKIds.LOG + "falha na pose do jogador", t);
            }
        }
    }

    /** Braço direito erguido segurando a esfera, tremendo de leve. */
    private static void charge(HumanoidModel<?> m, float age, float w) {
        float shake = Mth.sin(age * 1.7f) * 2f;
        set(m.rightArm, w, (-158f + shake) * DEG, 0f, 10f * DEG);
        set(m.leftArm, w * 0.7f, -18f * DEG, 0f, -10f * DEG);
        m.head.xRot = Mth.lerp(w * 0.5f, m.head.xRot, -8f * DEG);
    }

    /** Levitação: pernas relaxadas (uma levemente dobrada), braços levemente abertos, balanço lento. */
    private static void levitate(HumanoidModel<?> m, float age, float w) {
        float bob = Mth.sin(age * 0.08f);
        set(m.rightArm, w, 6f * DEG, 0f, (20f + bob * 3f) * DEG);
        set(m.leftArm, w, 6f * DEG, 0f, -(20f + bob * 3f) * DEG);
        set(m.rightLeg, w, (8f + bob * 2f) * DEG, 0f, 3f * DEG);
        set(m.leftLeg, w, (20f - bob * 2f) * DEG, 0f, -3f * DEG);
    }

    private static void set(ModelPart part, float w, float x, float y, float z) {
        w = Mth.clamp(w, 0f, 1f);
        part.xRot = Mth.lerp(w, part.xRot, x);
        part.yRot = Mth.lerp(w, part.yRot, y);
        part.zRot = Mth.lerp(w, part.zRot, z);
    }

    /** Entrada e saída suaves de 3 ticks. */
    private static float envelope(float t, float dur) {
        float in = Mth.clamp(t / 3f, 0f, 1f);
        float out = Mth.clamp((dur - t) / 3f, 0f, 1f);
        return smooth(in) * smooth(out);
    }

    private static float smooth(float v) {
        return v * v * (3f - 2f * v);
    }
}
