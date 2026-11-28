package jjk.client.model;

import jjk.JJKIds;
import jjk.client.render.JJKRenderData;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;

/**
 * Forma Verdadeira do Sukuna no JOGADOR (layer JJKIds.LAYER_SUKUNA_TRUE_ARMS). Textura: sukuna_true_form.png — 64x64.
 * Peças: par extra de braços (animado), placa óssea na metade DIREITA do rosto, boca na barriga com dentes,
 * kimono branco (corpo + pernas) com faixa escura.
 * Layout UV: máscara frente 4x7x1 em 0,0 | máscara lateral 1x6x4 em 10,0 | crista 2x1x2 em 20,0 | boca 6x3x1 em 32,0 |
 * dente 1x1x1 em 46,0 | língua 2x1x1 em 50,0 | kimono corpo 16,16 | pernas 0,16 e 16,48 | braços extras 40,16 e 32,48 |
 * faixa 8x2x4 em 0,36.
 */
public class SukunaTrueFormModel extends HumanoidModel<HumanoidRenderState> {
    private final ModelPart extraRightArm, extraLeftArm, bellyMouth;

    public SukunaTrueFormModel(ModelPart root) {
        super(root);
        this.extraRightArm = this.body.getChild("extra_right_arm");
        this.extraLeftArm = this.body.getChild("extra_left_arm");
        this.bellyMouth = this.body.getChild("belly_mouth");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidShell.emptyMesh();
        PartDefinition root = mesh.getRoot();
        CubeDeformation cloth = new CubeDeformation(0.32f);

        addBoneMask(root.getChild("head"), 0, 0);

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4f, 0f, -2f, 8f, 12f, 4f, cloth), PartPose.offset(0f, 0f, 0f));
        body.addOrReplaceChild("sash", CubeListBuilder.create()
                .texOffs(0, 36).addBox(-4f, 9.6f, -2f, 8f, 2f, 4f, new CubeDeformation(0.5f)), PartPose.ZERO);
        addBellyMouth(body, 32, 0, 0f);
        body.addOrReplaceChild("extra_right_arm", CubeListBuilder.create()
                .texOffs(40, 16).addBox(-3f, -2f, -2f, 4f, 12f, 4f), PartPose.offset(-5f, 6.5f, 0.6f));
        body.addOrReplaceChild("extra_left_arm", CubeListBuilder.create()
                .texOffs(32, 48).addBox(-1f, -2f, -2f, 4f, 12f, 4f), PartPose.offset(5f, 6.5f, 0.6f));

        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2f, 0f, -2f, 4f, 12f, 4f, cloth), PartPose.offset(-1.9f, 12f, 0f));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(16, 48).addBox(-2f, 0f, -2f, 4f, 12f, 4f, cloth), PartPose.offset(1.9f, 12f, 0f));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Placa óssea 3D na metade direita do rosto (lado -x). Reusado pelo SukunaBossModel (offset 64,40). */
    public static void addBoneMask(PartDefinition head, int ou, int ov) {
        PartDefinition mask = head.addOrReplaceChild("bone_mask", CubeListBuilder.create()
                .texOffs(ou, ov).addBox(-4.3f, -8.2f, -4.7f, 4f, 7f, 1f, new CubeDeformation(0.05f)), PartPose.ZERO);
        mask.addOrReplaceChild("bone_mask_side", CubeListBuilder.create()
                .texOffs(ou + 10, ov).addBox(-4.8f, -8.2f, -4f, 1f, 6f, 4f), PartPose.ZERO);
        mask.addOrReplaceChild("bone_mask_ridge", CubeListBuilder.create()
                .texOffs(ou + 20, ov).addBox(-4.2f, -9.1f, -4.6f, 2f, 1f, 2f), PartPose.ZERO);
    }

    /**
     * Boca na barriga com dentes (u,v = canto da região da boca; dente em u+14, língua em u+18).
     * oy = y do topo do tronco no espaço do pai.
     */
    public static void addBellyMouth(PartDefinition parent, int u, int v, float oy) {
        PartDefinition mouth = parent.addOrReplaceChild("belly_mouth", CubeListBuilder.create()
                .texOffs(u, v).addBox(-3f, -1.5f, -0.5f, 6f, 3f, 1f), PartPose.offset(0f, oy + 7f, -2.4f));
        CubeListBuilder teeth = CubeListBuilder.create();
        for (int i = 0; i < 4; i++) {
            float x = -2.75f + i * 1.5f;
            teeth.texOffs(u + 14, v).addBox(x, -1.7f, -1.1f, 1f, 1f, 1f, new CubeDeformation(-0.12f));
            teeth.texOffs(u + 14, v).addBox(x + 0.4f, 0.7f, -1.1f, 1f, 1f, 1f, new CubeDeformation(-0.12f));
        }
        mouth.addOrReplaceChild("belly_teeth", teeth, PartPose.ZERO);
        mouth.addOrReplaceChild("belly_tongue", CubeListBuilder.create()
                .texOffs(u + 18, v).addBox(-1f, -0.3f, -1.3f, 2f, 1f, 1f, new CubeDeformation(-0.1f)), PartPose.ZERO);
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        JJKRenderData d = JJKRenderData.of(state);
        float breathe = Mth.sin(d.ageInTicks * 0.07f);
        // a boca "respira"
        this.bellyMouth.yScale = 1f + 0.12f * breathe + (d.animId == JJKIds.ANIM_ROAR ? 0.5f : 0f);

        if (d.animId == JJKIds.ANIM_NONE) {
            // idle: braços de baixo cruzados na frente da barriga
            this.extraRightArm.xRot = (-52f + breathe * 2f) * Mth.DEG_TO_RAD;
            this.extraRightArm.yRot = -48f * Mth.DEG_TO_RAD;
            this.extraRightArm.zRot = 0f;
            this.extraLeftArm.xRot = (-46f + breathe * 2f) * Mth.DEG_TO_RAD;
            this.extraLeftArm.yRot = 48f * Mth.DEG_TO_RAD;
            this.extraLeftArm.zRot = 0f;
        } else if (d.animId == JJKIds.ANIM_SIGN_SUKUNA) {
            // o par de cima faz o sinal; o de baixo abre para os lados
            this.extraRightArm.xRot = -20f * Mth.DEG_TO_RAD;
            this.extraRightArm.yRot = 0f;
            this.extraRightArm.zRot = 55f * Mth.DEG_TO_RAD;
            this.extraLeftArm.xRot = -20f * Mth.DEG_TO_RAD;
            this.extraLeftArm.yRot = 0f;
            this.extraLeftArm.zRot = -55f * Mth.DEG_TO_RAD;
        } else {
            // acompanha o par principal com atraso/amplitude menor
            this.extraRightArm.xRot = this.rightArm.xRot * 0.65f - 0.2f;
            this.extraRightArm.yRot = this.rightArm.yRot * 0.65f;
            this.extraRightArm.zRot = this.rightArm.zRot * 0.65f + 0.25f;
            this.extraLeftArm.xRot = this.leftArm.xRot * 0.65f - 0.2f;
            this.extraLeftArm.yRot = this.leftArm.yRot * 0.65f;
            this.extraLeftArm.zRot = this.leftArm.zRot * 0.65f - 0.25f;
        }
    }
}
