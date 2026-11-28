package jjk.client.render;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.JJKData;
import jjk.entity.JJKEntities;
import jjk.logic.CharacterType;
import jjk.logic.FingerProgression;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Dados do mod copiados para o render state (um por {@code LivingEntityRenderState}, via
 * {@code jjk.mixin.models.LivingEntityRenderStateMixin}). Preenchido em {@code extractRenderState}
 * e lido pelos modelos/camadas na hora do desenho (o render 1.21.9+ é adiado: nada de ler a entidade depois).
 */
public final class JJKRenderData {
    /** Instância neutra para estados que não são de LivingEntity. Nunca é escrita. */
    public static final JJKRenderData EMPTY = new JJKRenderData();

    public CharacterType character = CharacterType.NONE;
    public int eyeMode;
    public int fingers;
    public int marksStage;
    /** JJKIds.ANIM_* em andamento (ANIM_NONE se já terminou). */
    public int animId;
    /** ticks desde o início da animação (com partial tick). */
    public float animTime;
    /** 0..1 dentro da duração de JJKIds.ANIM_TICKS. */
    public float animProgress;
    public float ageInTicks;
    public boolean awakened, trueForm, charging, levitating, infinity;

    public static JJKRenderData of(Object state) {
        return state instanceof JJKRenderStateExt ext ? ext.jjk$renderData() : EMPTY;
    }

    public void clear() {
        character = CharacterType.NONE;
        eyeMode = 0;
        fingers = 0;
        marksStage = 0;
        animId = JJKIds.ANIM_NONE;
        animTime = 0f;
        animProgress = 0f;
        awakened = trueForm = charging = levitating = infinity = false;
    }

    /** Gojo com os olhos à mostra (modo descoberto ou Despertar). */
    public boolean eyesUncovered() {
        return awakened || eyeMode == JJKIds.EYE_UNCOVERED;
    }

    /** Venda no rosto (cabelo levantado). */
    public boolean blindfold() {
        return !awakened && eyeMode == JJKIds.EYE_BLINDFOLD;
    }

    public boolean glasses() {
        return !awakened && eyeMode == JJKIds.EYE_GLASSES;
    }

    /** Copia os dados do mod da entidade para o render state. Só jogadores e os dois bosses. */
    public static void fill(LivingEntity entity, Object state, float partialTick) {
        JJKRenderData d = of(state);
        if (d == EMPTY) return;
        try {
            boolean gojoBoss = entity.getType() == JJKEntities.GOJO;
            boolean sukunaBoss = entity.getType() == JJKEntities.SUKUNA;
            if (!(entity instanceof Player) && !gojoBoss && !sukunaBoss) {
                d.clear();
                return;
            }
            CharacterType c = JJKData.character(entity);
            if (c == null) c = CharacterType.NONE;
            if (gojoBoss) c = CharacterType.GOJO;
            if (sukunaBoss) c = CharacterType.SUKUNA;
            d.character = c;
            d.ageInTicks = entity.tickCount + partialTick;
            if (c == CharacterType.NONE) {
                d.clear();
                return;
            }
            d.eyeMode = JJKData.eyeMode(entity);
            d.fingers = JJKData.fingers(entity);
            d.awakened = JJKData.flag(entity, JJKIds.FLAG_AWAKENED);
            d.trueForm = sukunaBoss || JJKData.flag(entity, JJKIds.FLAG_TRUE_FORM);
            d.charging = JJKData.flag(entity, JJKIds.FLAG_CHARGING);
            d.levitating = JJKData.flag(entity, JJKIds.FLAG_LEVITATION);
            d.infinity = JJKData.flag(entity, JJKIds.FLAG_INFINITY);
            d.marksStage = c == CharacterType.SUKUNA
                    ? (d.trueForm ? 5 : FingerProgression.marksStage(d.fingers)) : 0;

            int anim = JJKData.animId(entity);
            float elapsed = (float) (entity.level().getGameTime() - JJKData.animStart(entity)) + partialTick;
            if (anim > JJKIds.ANIM_NONE && anim < JJKIds.ANIM_TICKS.length
                    && elapsed >= 0f && elapsed < JJKIds.ANIM_TICKS[anim]) {
                d.animId = anim;
                d.animTime = elapsed;
                d.animProgress = elapsed / JJKIds.ANIM_TICKS[anim];
            } else {
                d.animId = JJKIds.ANIM_NONE;
                d.animTime = 0f;
                d.animProgress = 0f;
            }
        } catch (Throwable t) {
            d.clear();
            if (!loggedFillError) {
                loggedFillError = true;
                JJKMod.LOGGER.error(JJKIds.LOG + "falha ao extrair dados de render", t);
            }
        }
    }

    private static boolean loggedFillError;
}
