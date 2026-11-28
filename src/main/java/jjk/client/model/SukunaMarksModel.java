package jjk.client.model;

import java.util.EnumSet;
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
import net.minecraft.core.Direction;

/**
 * Marcas do Sukuna sobre a pele do jogador (casca levemente inflada). Texturas: sukuna_marks_1..5.png (sólido/translúcido)
 * e sukuna_eyes.png (emissivo) — 64x64, layout de skin: cabeça 0,0 | corpo 16,16 | braço dir. 40,16 | braço esq. 32,48 |
 * perna dir. 0,16 | perna esq. 16,48 | plano do par extra de olhos 8x8 em 32,0 | dedos do sinal (1x3x1) em 48,0 e 52,0.
 * Passes: MARKS (marcas + dedos do sinal) e EYES (olhos vermelhos + par extra no estágio 5 / Forma Verdadeira).
 */
public class SukunaMarksModel extends HumanoidModel<HumanoidRenderState> {
    public enum Pass { MARKS, EYES }

    private final Pass pass;
    private final ModelPart extraEyes, fingersRight, fingersLeft;
    private final ModelPart headMarks, bodyMarks, rightArmMarks, leftArmMarks, rightLegMarks, leftLegMarks;

    public SukunaMarksModel(ModelPart root, Pass pass) {
        super(root);
        this.pass = pass;
        this.headMarks = this.head.getChild("head_marks");
        this.extraEyes = this.head.getChild("extra_eyes");
        this.bodyMarks = this.body.getChild("body_marks");
        this.rightArmMarks = this.rightArm.getChild("right_arm_marks");
        this.leftArmMarks = this.leftArm.getChild("left_arm_marks");
        this.rightLegMarks = this.rightLeg.getChild("right_leg_marks");
        this.leftLegMarks = this.leftLeg.getChild("left_leg_marks");
        this.fingersRight = this.rightArm.getChild("sign_fingers_right");
        this.fingersLeft = this.leftArm.getChild("sign_fingers_left");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidShell.emptyMesh();
        PartDefinition root = mesh.getRoot();
        CubeDeformation skin = new CubeDeformation(0.12f);

        PartDefinition head = root.getChild("head");
        head.addOrReplaceChild("head_marks", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4f, -8f, -4f, 8f, 8f, 8f, skin), PartPose.ZERO);
        head.addOrReplaceChild("extra_eyes", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-4f, -8f, -4.16f, 8f, 8f, 0f, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        root.getChild("body").addOrReplaceChild("body_marks", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4f, 0f, -2f, 8f, 12f, 4f, skin), PartPose.ZERO);
        PartDefinition rightArm = root.getChild("right_arm");
        rightArm.addOrReplaceChild("right_arm_marks", CubeListBuilder.create()
                .texOffs(40, 16).addBox(-3f, -2f, -2f, 4f, 12f, 4f, skin), PartPose.ZERO);
        PartDefinition leftArm = root.getChild("left_arm");
        leftArm.addOrReplaceChild("left_arm_marks", CubeListBuilder.create()
                .texOffs(32, 48).addBox(-1f, -2f, -2f, 4f, 12f, 4f, skin), PartPose.ZERO);
        root.getChild("right_leg").addOrReplaceChild("right_leg_marks", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2f, 0f, -2f, 4f, 12f, 4f, skin), PartPose.ZERO);
        root.getChild("left_leg").addOrReplaceChild("left_leg_marks", CubeListBuilder.create()
                .texOffs(16, 48).addBox(-2f, 0f, -2f, 4f, 12f, 4f, skin), PartPose.ZERO);

        addPointingFingers(rightArm, "sign_fingers_right", 48, 0, -1f, 10f);
        addPointingFingers(leftArm, "sign_fingers_left", 52, 0, 1f, 10f);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Dedos estendidos e entrelaçados na ponta do braço (sinal do Santuário). Reusado pelo SukunaBossModel. */
    public static void addPointingFingers(PartDefinition arm, String name, int u, int v, float x, float tipY) {
        PartDefinition f = arm.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offset(x, tipY, -0.5f));
        f.addOrReplaceChild(name + "_a", CubeListBuilder.create()
                .texOffs(u, v).addBox(-0.5f, 0f, -0.5f, 1f, 3f, 1f), PartPose.offsetAndRotation(-0.8f, 0f, 0f, -0.25f, 0f, 0.12f));
        f.addOrReplaceChild(name + "_b", CubeListBuilder.create()
                .texOffs(u, v).addBox(-0.5f, 0f, -0.5f, 1f, 3f, 1f), PartPose.offsetAndRotation(0.8f, 0f, 0f, -0.25f, 0f, -0.12f));
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        JJKRenderData d = JJKRenderData.of(state);
        boolean marks = this.pass == Pass.MARKS;
        boolean show = marks ? d.marksStage > 0 : true;
        this.headMarks.visible = show;
        this.bodyMarks.visible = show && marks;
        this.rightArmMarks.visible = show && marks;
        this.leftArmMarks.visible = show && marks;
        this.rightLegMarks.visible = show && marks;
        this.leftLegMarks.visible = show && marks;
        this.extraEyes.visible = !marks && (d.marksStage >= 5 || d.trueForm);
        boolean sign = marks && d.animId == JJKIds.ANIM_SIGN_SUKUNA;
        this.fingersRight.visible = sign;
        this.fingersLeft.visible = sign;
    }
}
