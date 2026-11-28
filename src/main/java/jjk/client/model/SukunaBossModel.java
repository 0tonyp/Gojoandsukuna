package jjk.client.model;

import jjk.JJKIds;
import jjk.client.anim.SukunaBossAnimations;
import jjk.client.render.JJKBossRenderState;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Boss Ryomen Sukuna — Forma Verdadeira (4 braços, 4 olhos, máscara óssea, boca na barriga, kimono branco).
 * Texturas: sukuna_boss.png + sukuna_boss_eyes.png (emissivo, mesmo layout) — 128x128.
 * Hierarquia: all → { torso → { head → {cabelo, bone_mask}, belly_mouth, sash, skirt, right_arm, left_arm,
 * right_arm_lower, left_arm_lower }, right_leg, left_leg }.
 * Layout UV: skin padrão no canto 64x64 (cabeça 0,0 | corpo 16,16 | braços 40,16 e 32,48 | pernas 0,16 e 16,48) +
 * saia do kimono 9x10x5 em 0,32 | faixa 32,32 | braços de baixo 0,64 e 16,64 | dedos 56,16 e 60,16 |
 * cabelo (layout do SukunaHairModel) em 64,0 | máscara 64,40 / 74,40 / 84,40 | boca 96,40 (dente 110,40, língua 114,40).
 */
public class SukunaBossModel extends EntityModel<JJKBossRenderState> {
    private final ModelPart head, fingersRight, fingersLeft;
    private final KeyframeAnimation idle, idleArms, walk;
    private final KeyframeAnimation[] actions = new KeyframeAnimation[JJKIds.ANIM_TICKS.length];

    public SukunaBossModel(ModelPart root) {
        super(root);
        ModelPart torso = root.getChild("all").getChild("torso");
        this.head = torso.getChild("head");
        this.fingersRight = torso.getChild("right_arm").getChild("sign_fingers_right");
        this.fingersLeft = torso.getChild("left_arm").getChild("sign_fingers_left");
        this.idle = SukunaBossAnimations.IDLE.bake(root);
        this.idleArms = SukunaBossAnimations.IDLE_ARMS.bake(root);
        this.walk = SukunaBossAnimations.WALK.bake(root);
        for (int i = 1; i < this.actions.length; i++) this.actions[i] = SukunaBossAnimations.ACTIONS[i].bake(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition all = root.addOrReplaceChild("all", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition torso = all.addOrReplaceChild("torso", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4f, -12f, -2f, 8f, 12f, 4f, new CubeDeformation(0.2f)), PartPose.offset(0f, 12f, 0f));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4f, -8f, -4f, 8f, 8f, 8f), PartPose.offset(0f, -12f, 0f));
        SukunaHairModel.addHair(head, 64, 0);
        SukunaTrueFormModel.addBoneMask(head, 64, 40);
        SukunaTrueFormModel.addBellyMouth(torso, 96, 40, -12f);

        torso.addOrReplaceChild("sash", CubeListBuilder.create()
                .texOffs(32, 32).addBox(-4f, -2.6f, -2f, 8f, 2f, 4f, new CubeDeformation(0.55f)), PartPose.ZERO);
        torso.addOrReplaceChild("skirt", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-4.5f, 0f, -2.5f, 9f, 10f, 5f), PartPose.offset(0f, -0.8f, 0f));

        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(40, 16).addBox(-3f, -2f, -2f, 4f, 12f, 4f), PartPose.offset(-5.2f, -10f, 0f));
        PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(32, 48).addBox(-1f, -2f, -2f, 4f, 12f, 4f), PartPose.offset(5.2f, -10f, 0f));
        SukunaMarksModel.addPointingFingers(rightArm, "sign_fingers_right", 56, 16, -1f, 10f);
        SukunaMarksModel.addPointingFingers(leftArm, "sign_fingers_left", 60, 16, 1f, 10f);
        // par de baixo, logo abaixo das axilas
        torso.addOrReplaceChild("right_arm_lower", CubeListBuilder.create()
                .texOffs(0, 64).addBox(-3f, -2f, -2f, 4f, 12f, 4f, new CubeDeformation(-0.1f)), PartPose.offset(-5f, -5.5f, 0.6f));
        torso.addOrReplaceChild("left_arm_lower", CubeListBuilder.create()
                .texOffs(16, 64).addBox(-1f, -2f, -2f, 4f, 12f, 4f, new CubeDeformation(-0.1f)), PartPose.offset(5f, -5.5f, 0.6f));

        all.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2f, 0f, -2f, 4f, 12f, 4f), PartPose.offset(-1.9f, 12f, 0f));
        all.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(16, 48).addBox(-2f, 0f, -2f, 4f, 12f, 4f), PartPose.offset(1.9f, 12f, 0f));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(JJKBossRenderState state) {
        super.setupAnim(state); // resetPose
        boolean sign = state.animId == JJKIds.ANIM_SIGN_SUKUNA;
        this.fingersRight.visible = sign;
        this.fingersLeft.visible = sign;

        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;

        this.idle.apply(state.idleState, state.ageInTicks);
        this.walk.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, 1.6f, 2.5f);
        if (state.animId == JJKIds.ANIM_NONE) {
            // braços de baixo cruzados enquanto não ataca (as ANIM_* começam e terminam nessa mesma pose)
            this.idleArms.apply(state.idleState, state.ageInTicks);
        }
        for (int i = 1; i < this.actions.length; i++) {
            this.actions[i].apply(state.actionStates[i], state.ageInTicks);
        }
    }
}
