package jjk.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/**
 * Boneco de treino de palha. Textura: training_dummy.png — 64x64.
 * Layout UV: poste 2x12x2 em 0,0 | cabeça 7x7x7 em 8,0 | tronco 8x12x5 em 0,16 | travessa dos braços 18x2x2 em 0,34 |
 * base 8x1x8 em 0,40.
 */
public class TrainingDummyModel extends EntityModel<LivingEntityRenderState> {
    private final ModelPart upper;

    public TrainingDummyModel(ModelPart root) {
        super(root);
        this.upper = root.getChild("upper");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("base", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-4f, 23f, -4f, 8f, 1f, 8f), PartPose.ZERO);
        root.addOrReplaceChild("post", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1f, 11f, -1f, 2f, 12f, 2f), PartPose.ZERO);
        // tudo acima do poste balança junto quando apanha (pivô no topo do poste)
        PartDefinition upper = root.addOrReplaceChild("upper", CubeListBuilder.create(), PartPose.offset(0f, 12f, 0f));
        upper.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-4f, -12f, -2.5f, 8f, 12f, 5f), PartPose.ZERO);
        upper.addOrReplaceChild("arms", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-9f, -10f, -1f, 18f, 2f, 2f), PartPose.ZERO);
        upper.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(8, 0).addBox(-3.5f, -19f, -3.5f, 7f, 7f, 7f), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state); // resetPose
        float idle = Mth.sin(state.ageInTicks * 0.05f) * 0.012f;
        if (state.hasRedOverlay) {
            // apanhou: balança forte
            this.upper.zRot = Mth.sin(state.ageInTicks * 1.4f) * 0.22f;
            this.upper.xRot = Mth.cos(state.ageInTicks * 1.1f) * 0.12f;
        } else {
            this.upper.zRot = idle;
        }
    }
}
