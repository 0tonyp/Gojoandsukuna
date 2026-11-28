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

/**
 * Uniforme preto de gola alta do Colégio Jujutsu (camada do jogador). Textura: gojo_uniform.png — 64x64.
 * Layout UV (igual a uma skin): corpo 16,16 | braço dir. 40,16 | braço esq. 32,48 | perna dir. 0,16 | perna esq. 16,48 |
 * gola alta 8x3x8 em 0,0 | botão dourado 32,0 | dedos do sinal (1x3x1) em 40,0 e 44,0.
 */
public class GojoUniformModel extends HumanoidModel<HumanoidRenderState> {
    private final ModelPart signFingers;

    public GojoUniformModel(ModelPart root) {
        super(root);
        this.signFingers = this.rightArm.getChild("sign_fingers");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidShell.emptyMesh();
        PartDefinition root = mesh.getRoot();
        CubeDeformation cloth = new CubeDeformation(0.3f);

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4f, 0f, -2f, 8f, 12f, 4f, cloth), PartPose.offset(0f, 0f, 0f));
        // gola alta 3D subindo até o queixo (fica parada no corpo enquanto a cabeça gira)
        body.addOrReplaceChild("collar", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4f, -2.6f, -4f, 8f, 3f, 8f, new CubeDeformation(0.45f)), PartPose.ZERO);
        body.addOrReplaceChild("button", CubeListBuilder.create()
                .texOffs(32, 0).addBox(1f, 1.6f, -2.9f, 2f, 2f, 1f, new CubeDeformation(-0.15f)), PartPose.ZERO);

        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(40, 16).addBox(-3f, -2f, -2f, 4f, 12f, 4f, cloth), PartPose.offset(-5f, 2f, 0f));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(32, 48).addBox(-1f, -2f, -2f, 4f, 12f, 4f, cloth), PartPose.offset(5f, 2f, 0f));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2f, 0f, -2f, 4f, 12f, 4f, cloth), PartPose.offset(-1.9f, 12f, 0f));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(16, 48).addBox(-2f, 0f, -2f, 4f, 12f, 4f, cloth), PartPose.offset(1.9f, 12f, 0f));

        // sinal do Vazio Infinito: indicador e médio cruzados na ponta do braço direito
        addCrossedFingers(rightArm, 40, 0, 10f);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Dois cubinhos cruzados na ponta de um braço (tipY = y da ponta no espaço do braço). Reusado pelo GojoBossModel. */
    public static void addCrossedFingers(PartDefinition arm, int u, int v, float tipY) {
        PartDefinition fingers = arm.addOrReplaceChild("sign_fingers", CubeListBuilder.create(), PartPose.offset(-1f, tipY, -0.5f));
        fingers.addOrReplaceChild("finger_index", CubeListBuilder.create()
                .texOffs(u, v).addBox(-0.5f, 0f, -0.5f, 1f, 3f, 1f), PartPose.offsetAndRotation(-0.7f, 0f, 0f, 0f, 0f, -0.3f));
        fingers.addOrReplaceChild("finger_middle", CubeListBuilder.create()
                .texOffs(u + 4, v).addBox(-0.5f, 0f, -0.5f, 1f, 3f, 1f), PartPose.offsetAndRotation(0.7f, 0f, -0.6f, 0f, 0f, 0.3f));
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        JJKRenderData d = JJKRenderData.of(state);
        this.signFingers.visible = d.animId == JJKIds.ANIM_SIGN_GOJO;
    }
}
