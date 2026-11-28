package jjk.client.model;

import jjk.JJKIds;
import jjk.client.anim.GojoBossAnimations;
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
 * Boss Gojo Satoru. Texturas: gojo_boss.png + gojo_boss_eyes.png (emissivo, mesmo layout) — 128x128.
 * Hierarquia: all → { torso → { head → {cabelo, venda, óculos}, collar, button, coat, right_arm → sign_fingers, left_arm },
 * right_leg, left_leg }.
 * Layout UV: skin padrão no canto 64x64 (cabeça 0,0 | corpo 16,16 | braços 40,16 e 32,48 | pernas 0,16 e 16,48) +
 * gola 32,0 | casaco 0,32 | botão 24,32 | dedos 56,16 e 60,16 | cabelo (layout do GojoHairModel) em 64,0 |
 * venda/óculos (layout do GojoFaceModel) em 64,40.
 */
public class GojoBossModel extends EntityModel<JJKBossRenderState> {
    private final ModelPart head, hairUp, hairDown, blindfold, glasses, signFingers;
    private final KeyframeAnimation idle, walk, levitate;
    private final KeyframeAnimation[] actions = new KeyframeAnimation[JJKIds.ANIM_TICKS.length];

    public GojoBossModel(ModelPart root) {
        super(root);
        ModelPart torso = root.getChild("all").getChild("torso");
        this.head = torso.getChild("head");
        this.hairUp = this.head.getChild("hair_up");
        this.hairDown = this.head.getChild("hair_down");
        this.blindfold = this.head.getChild("blindfold");
        this.glasses = this.head.getChild("glasses");
        this.signFingers = torso.getChild("right_arm").getChild("sign_fingers");
        this.idle = GojoBossAnimations.IDLE.bake(root);
        this.walk = GojoBossAnimations.WALK.bake(root);
        this.levitate = GojoBossAnimations.LEVITATE_LOOP.bake(root);
        for (int i = 1; i < this.actions.length; i++) this.actions[i] = GojoBossAnimations.ACTIONS[i].bake(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition all = root.addOrReplaceChild("all", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition torso = all.addOrReplaceChild("torso", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4f, -12f, -2f, 8f, 12f, 4f, new CubeDeformation(0.1f)), PartPose.offset(0f, 12f, 0f));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4f, -8f, -4f, 8f, 8f, 8f), PartPose.offset(0f, -12f, 0f));
        GojoHairModel.addHair(head, 64, 0, CubeDeformation.NONE);
        GojoFaceModel.addCoverings(head, 64, 40);

        torso.addOrReplaceChild("collar", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-4f, -14.6f, -4f, 8f, 3f, 8f, new CubeDeformation(0.45f)), PartPose.ZERO);
        torso.addOrReplaceChild("button", CubeListBuilder.create()
                .texOffs(24, 32).addBox(1f, -10.4f, -2.75f, 2f, 2f, 1f, new CubeDeformation(-0.15f)), PartPose.ZERO);
        torso.addOrReplaceChild("coat", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-4f, 0f, -2f, 8f, 4f, 4f, new CubeDeformation(0.38f)), PartPose.offset(0f, -0.5f, 0f));

        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(40, 16).addBox(-3f, -2f, -2f, 4f, 12f, 4f), PartPose.offset(-5f, -10f, 0f));
        GojoUniformModel.addCrossedFingers(rightArm, 56, 16, 10f);
        torso.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(32, 48).addBox(-1f, -2f, -2f, 4f, 12f, 4f), PartPose.offset(5f, -10f, 0f));

        all.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2f, 0f, -2f, 4f, 12f, 4f), PartPose.offset(-1.9f, 12f, 0f));
        all.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(16, 48).addBox(-2f, 0f, -2f, 4f, 12f, 4f), PartPose.offset(1.9f, 12f, 0f));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(JJKBossRenderState state) {
        super.setupAnim(state); // resetPose
        boolean uncovered = state.awakened || state.eyeMode == JJKIds.EYE_UNCOVERED;
        boolean blind = !uncovered && state.eyeMode == JJKIds.EYE_BLINDFOLD;
        this.blindfold.visible = blind;
        this.glasses.visible = !uncovered && state.eyeMode == JJKIds.EYE_GLASSES;
        this.hairUp.visible = blind;
        this.hairDown.visible = !blind;
        this.signFingers.visible = state.animId == JJKIds.ANIM_SIGN_GOJO;

        this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
        this.head.xRot = state.xRot * Mth.DEG_TO_RAD;

        this.idle.apply(state.idleState, state.ageInTicks);
        if (state.levitating) {
            this.levitate.apply(state.levitateState, state.ageInTicks);
        } else {
            this.walk.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, 2f, 2.5f);
        }
        for (int i = 1; i < this.actions.length; i++) {
            this.actions[i].apply(state.actionStates[i], state.ageInTicks);
        }
    }
}
