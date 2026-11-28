package jjk.client.model;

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
 * Cabelo rosa espetado e puxado para trás do Sukuna (camada do jogador). Textura: sukuna_hair.png — 64x64.
 * Layout UV (relativo ao offset): base 9x3x9 em 0,0 | nuca 9x4x3 em 0,12 | laterais raspadas 1x3x4 em 36,0 e 46,0 |
 * espetos 2x5x2 em 0/8/16,21 | espetos 3x6x3 em 24/36,21.
 */
public class SukunaHairModel extends HumanoidModel<HumanoidRenderState> {
    private final ModelPart hair;

    public SukunaHairModel(ModelPart root) {
        super(root);
        this.hair = this.head.getChild("hair");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidShell.emptyMesh();
        addHair(mesh.getRoot().getChild("head"), 0, 0);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Pendura o cabelo em uma "head". Reusado pelo SukunaBossModel (offset 64,0). */
    public static void addHair(PartDefinition head, int ou, int ov) {
        CubeDeformation def = CubeDeformation.NONE;
        CubeDeformation cap = new CubeDeformation(0.15f);
        head.addOrReplaceChild("hair_base", CubeListBuilder.create()
                .texOffs(ou, ov).addBox(-4.5f, -8.6f, -4.5f, 9f, 3f, 9f, cap), PartPose.ZERO);
        head.addOrReplaceChild("hair_back", CubeListBuilder.create()
                .texOffs(ou, ov + 12).addBox(-4.5f, -5.6f, 1.6f, 9f, 4f, 3f, cap), PartPose.ZERO);
        head.addOrReplaceChild("hair_side_right", CubeListBuilder.create()
                .texOffs(ou + 36, ov).addBox(-4.7f, -5.6f, -2.5f, 1f, 3f, 4f, def), PartPose.ZERO);
        head.addOrReplaceChild("hair_side_left", CubeListBuilder.create()
                .texOffs(ou + 46, ov).addBox(3.7f, -5.6f, -2.5f, 1f, 3f, 4f, def), PartPose.ZERO);

        // espetos varridos para trás (xRot negativo = topo indo para as costas)
        PartDefinition hair = head.addOrReplaceChild("hair", CubeListBuilder.create(), PartPose.ZERO);
        HumanoidShell.spike(hair, "spike_front", ou + 24, ov + 21, 3, 6, 3, 0f, -8f, -3.4f, -0.5f, 0f, 0f, def);
        HumanoidShell.spike(hair, "spike_front_right", ou, ov + 21, 2, 5, 2, -2.4f, -8f, -3.1f, -0.6f, 0f, -0.22f, def);
        HumanoidShell.spike(hair, "spike_front_left", ou + 8, ov + 21, 2, 5, 2, 2.4f, -8f, -3.1f, -0.6f, 0f, 0.22f, def);
        HumanoidShell.spike(hair, "spike_crown", ou + 36, ov + 21, 3, 6, 3, 0f, -8.3f, -0.6f, -0.9f, 0f, 0f, def);
        HumanoidShell.spike(hair, "spike_crown_right", ou + 16, ov + 21, 2, 5, 2, -2.6f, -8f, -0.2f, -1.0f, 0f, -0.32f, def);
        HumanoidShell.spike(hair, "spike_crown_left", ou, ov + 21, 2, 5, 2, 2.6f, -8f, -0.2f, -1.0f, 0f, 0.32f, def);
        HumanoidShell.spike(hair, "spike_back", ou + 24, ov + 21, 3, 6, 3, 0f, -7.4f, 2.4f, -1.25f, 0f, 0f, def);
        HumanoidShell.spike(hair, "spike_back_right", ou + 8, ov + 21, 2, 5, 2, -3f, -7f, 2.4f, -1.2f, 0f, -0.42f, def);
        HumanoidShell.spike(hair, "spike_back_left", ou + 16, ov + 21, 2, 5, 2, 3f, -7f, 2.4f, -1.2f, 0f, 0.42f, def);
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        JJKRenderData d = JJKRenderData.of(state);
        this.hair.xRot = Mth.sin(d.ageInTicks * 0.085f) * 0.03f;
    }
}
