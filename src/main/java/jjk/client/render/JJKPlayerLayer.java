package jjk.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import jjk.JJKIds;
import jjk.client.model.GojoFaceModel;
import jjk.client.model.GojoHairModel;
import jjk.client.model.GojoUniformModel;
import jjk.client.model.SukunaHairModel;
import jjk.client.model.SukunaMarksModel;
import jjk.client.model.SukunaTrueFormModel;
import jjk.logic.CharacterType;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * ÚNICA camada adicionada ao renderer do jogador: desenha todas as peças de Gojo/Sukuna conforme o
 * {@link JJKRenderData} guardado no render state. Cada peça é um HumanoidModel próprio (pose idêntica à do jogador).
 */
public class JJKPlayerLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier GOJO_HAIR = JJKIds.entityTex("gojo_hair");
    private static final Identifier GOJO_AURA = JJKIds.entityTex("gojo_aura");
    private static final Identifier GOJO_FACE = JJKIds.entityTex("gojo_face");
    private static final Identifier GOJO_EYES = JJKIds.entityTex("gojo_eyes");
    private static final Identifier GOJO_UNIFORM = JJKIds.entityTex("gojo_uniform");
    private static final Identifier SUKUNA_HAIR = JJKIds.entityTex("sukuna_hair");
    private static final Identifier SUKUNA_EYES = JJKIds.entityTex("sukuna_eyes");
    private static final Identifier SUKUNA_TRUE_FORM = JJKIds.entityTex("sukuna_true_form");
    private static final Identifier[] SUKUNA_MARKS = {
            JJKIds.entityTex("sukuna_marks_1"), JJKIds.entityTex("sukuna_marks_1"), JJKIds.entityTex("sukuna_marks_2"),
            JJKIds.entityTex("sukuna_marks_3"), JJKIds.entityTex("sukuna_marks_4"), JJKIds.entityTex("sukuna_marks_5")};

    private final GojoHairModel gojoHair, gojoHairAura;
    private final GojoFaceModel gojoFace, gojoEyes, gojoEyesGlow;
    private final GojoUniformModel gojoUniform;
    private final SukunaHairModel sukunaHair;
    private final SukunaMarksModel sukunaMarks, sukunaEyes;
    private final SukunaTrueFormModel sukunaTrueForm;

    public JJKPlayerLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityRendererProvider.Context context) {
        super(parent);
        this.gojoHair = new GojoHairModel(context.bakeLayer(JJKRenderers.GOJO_HAIR));
        this.gojoHairAura = new GojoHairModel(context.bakeLayer(JJKRenderers.GOJO_HAIR_AURA));
        this.gojoFace = new GojoFaceModel(context.bakeLayer(JJKRenderers.GOJO_FACE), GojoFaceModel.Pass.SOLID);
        this.gojoEyes = new GojoFaceModel(context.bakeLayer(JJKRenderers.GOJO_FACE), GojoFaceModel.Pass.EYES);
        this.gojoEyesGlow = new GojoFaceModel(context.bakeLayer(JJKRenderers.GOJO_FACE), GojoFaceModel.Pass.GLOW);
        this.gojoUniform = new GojoUniformModel(context.bakeLayer(JJKRenderers.GOJO_UNIFORM));
        this.sukunaHair = new SukunaHairModel(context.bakeLayer(JJKRenderers.SUKUNA_HAIR));
        this.sukunaMarks = new SukunaMarksModel(context.bakeLayer(JJKRenderers.SUKUNA_MARKS), SukunaMarksModel.Pass.MARKS);
        this.sukunaEyes = new SukunaMarksModel(context.bakeLayer(JJKRenderers.SUKUNA_MARKS), SukunaMarksModel.Pass.EYES);
        this.sukunaTrueForm = new SukunaTrueFormModel(context.bakeLayer(JJKRenderers.SUKUNA_TRUE_ARMS));
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight, AvatarRenderState state,
                       float yRot, float xRot) {
        JJKRenderData d = JJKRenderData.of(state);
        if (d.character == CharacterType.NONE || d.character == null || state.isInvisible) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0f);
        int outline = state.outlineColor;

        if (d.character == CharacterType.GOJO) {
            RT.submit(collector, 0, this.gojoUniform, state, poseStack, RT.solid(GOJO_UNIFORM), packedLight, overlay, RT.WHITE, outline);
            RT.submit(collector, 0, this.gojoFace, state, poseStack, RT.solid(GOJO_FACE), packedLight, overlay, RT.WHITE, outline);
            RT.submit(collector, 0, this.gojoHair, state, poseStack, RT.solid(GOJO_HAIR), packedLight, overlay, RT.WHITE, outline);
            if (d.eyesUncovered()) {
                // Seis Olhos: emissivo, brilha no escuro
                RT.submit(collector, 1, this.gojoEyes, state, poseStack, RT.emissive(GOJO_EYES),
                        RT.FULL_BRIGHT, RT.NO_OVERLAY, RT.WHITE, outline);
            }
            if (d.awakened) {
                float pulse = 0.5f + 0.5f * Mth.sin(d.ageInTicks * 0.35f);
                RT.submit(collector, 2, this.gojoEyesGlow, state, poseStack, RT.emissive(GOJO_EYES),
                        RT.FULL_BRIGHT, RT.NO_OVERLAY, RT.alpha(0.55f + 0.45f * pulse), outline);
                RT.submit(collector, 2, this.gojoHairAura, state, poseStack, RT.glow(GOJO_AURA),
                        RT.FULL_BRIGHT, RT.NO_OVERLAY, RT.alpha(0.3f + 0.2f * pulse), outline);
            }
        } else if (d.character == CharacterType.SUKUNA) {
            RT.submit(collector, 0, this.sukunaHair, state, poseStack, RT.solid(SUKUNA_HAIR), packedLight, overlay, RT.WHITE, outline);
            if (d.marksStage > 0 || d.animId == JJKIds.ANIM_SIGN_SUKUNA) {
                Identifier marks = SUKUNA_MARKS[Mth.clamp(d.marksStage, 0, 5)];
                RT.submit(collector, 0, this.sukunaMarks, state, poseStack, RT.solid(marks), packedLight, overlay, RT.WHITE, outline);
            }
            if (d.trueForm) {
                RT.submit(collector, 0, this.sukunaTrueForm, state, poseStack, RT.solid(SUKUNA_TRUE_FORM), packedLight, overlay, RT.WHITE, outline);
            }
            // olhos vermelhos (+ par extra no estágio 5 / Forma Verdadeira): emissivo
            RT.submit(collector, 1, this.sukunaEyes, state, poseStack, RT.emissive(SUKUNA_EYES),
                    RT.FULL_BRIGHT, RT.NO_OVERLAY, RT.WHITE, outline);
        }
    }
}
