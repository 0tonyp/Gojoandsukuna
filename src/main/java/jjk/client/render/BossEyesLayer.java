package jjk.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Olhos EMISSIVOS dos bosses: redesenha o próprio modelo com a textura *_eyes (transparente fora dos olhos)
 * no RenderType de olhos, fullbright — igual à EyesLayer vanilla (aranha/Enderman).
 */
public class BossEyesLayer<M extends EntityModel<JJKBossRenderState>> extends RenderLayer<JJKBossRenderState, M> {
    private final Identifier texture;
    /** true = Gojo: só brilha com os olhos descobertos (modo UNCOVERED ou Despertar). */
    private final boolean needsUncovered;

    public BossEyesLayer(RenderLayerParent<JJKBossRenderState, M> parent, Identifier texture, boolean needsUncovered) {
        super(parent);
        this.texture = texture;
        this.needsUncovered = needsUncovered;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight, JJKBossRenderState state,
                       float yRot, float xRot) {
        if (state.isInvisible) return;
        if (this.needsUncovered && !state.awakened && state.eyeMode != jjk.JJKIds.EYE_UNCOVERED) return;
        RT.submit(collector, 1, this.getParentModel(), state, poseStack, RT.emissive(this.texture),
                RT.FULL_BRIGHT, RT.NO_OVERLAY, RT.WHITE, state.outlineColor);
        if (state.awakened) {
            // Despertar: segunda passada pulsante por cima = brilho mais forte
            float pulse = 0.55f + 0.45f * Mth.sin(state.ageInTicks * 0.35f);
            RT.submit(collector, 2, this.getParentModel(), state, poseStack, RT.emissive(this.texture),
                    RT.FULL_BRIGHT, RT.NO_OVERLAY, RT.alpha(pulse), state.outlineColor);
        }
    }
}
