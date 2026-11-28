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
 * Cabelo branco espetado do Gojo (camada do jogador). Textura: gojo_hair.png / gojo_aura.png — 64x64.
 * Dois conjuntos: "hair_up" (com venda: espetos eretos) e "hair_down" (óculos/olhos: tufos baixos + franja).
 * Layout UV (relativo ao offset): base 0,0 | nuca 0,12 | laterais 36,0 e 46,0 | espetos 2x5x2 em 0/8/16,21 |
 * espetos 3x6x3 em 24/36,21 | franja 2x4x1 em 0/6/12,30 | tufos 3x3x3 em 20/32,30.
 */
public class GojoHairModel extends HumanoidModel<HumanoidRenderState> {
    private final ModelPart hairUp;
    private final ModelPart hairDown;

    public GojoHairModel(ModelPart root) {
        super(root);
        this.hairUp = this.head.getChild("hair_up");
        this.hairDown = this.head.getChild("hair_down");
    }

    public static LayerDefinition createLayer() {
        return createLayer(CubeDeformation.NONE);
    }

    /** Casca inflada usada na aura do Despertar. */
    public static LayerDefinition createAuraLayer() {
        return createLayer(new CubeDeformation(0.55f));
    }

    private static LayerDefinition createLayer(CubeDeformation def) {
        MeshDefinition mesh = HumanoidShell.emptyMesh();
        addHair(mesh.getRoot().getChild("head"), 0, 0, def);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Pendura o cabelo em uma parte "head" (pivô no pescoço, topo da cabeça em y=-8). Reusado pelo GojoBossModel. */
    public static void addHair(PartDefinition head, int ou, int ov, CubeDeformation def) {
        CubeDeformation cap = def.extend(0.15f);
        head.addOrReplaceChild("hair_base", CubeListBuilder.create()
                .texOffs(ou, ov).addBox(-4.5f, -8.6f, -4.5f, 9f, 3f, 9f, cap), PartPose.ZERO);
        head.addOrReplaceChild("hair_back", CubeListBuilder.create()
                .texOffs(ou, ov + 12).addBox(-4.5f, -5.6f, 0.6f, 9f, 5f, 4f, cap), PartPose.ZERO);
        head.addOrReplaceChild("hair_side_right", CubeListBuilder.create()
                .texOffs(ou + 36, ov).addBox(-4.7f, -5.6f, -3f, 1f, 4f, 4f, def), PartPose.ZERO);
        head.addOrReplaceChild("hair_side_left", CubeListBuilder.create()
                .texOffs(ou + 46, ov).addBox(3.7f, -5.6f, -3f, 1f, 4f, 4f, def), PartPose.ZERO);

        // ---- com venda: espetos altos e eretos
        PartDefinition up = head.addOrReplaceChild("hair_up", CubeListBuilder.create(), PartPose.ZERO);
        HumanoidShell.spike(up, "up_front", ou, ov + 21, 2, 5, 2, 0f, -8f, -2.8f, 0.38f, 0f, 0f, def);
        HumanoidShell.spike(up, "up_front_right", ou + 8, ov + 21, 2, 5, 2, -2.6f, -8f, -1.4f, 0.18f, 0f, -0.36f, def);
        HumanoidShell.spike(up, "up_front_left", ou + 16, ov + 21, 2, 5, 2, 2.6f, -8f, -1.4f, 0.18f, 0f, 0.36f, def);
        HumanoidShell.spike(up, "up_crown", ou + 24, ov + 21, 3, 6, 3, 0f, -8.2f, 0.4f, -0.08f, 0.2f, 0.05f, def);
        HumanoidShell.spike(up, "up_crown_right", ou + 36, ov + 21, 3, 6, 3, -1.8f, -8.1f, -0.4f, 0.12f, 0.35f, -0.16f, def);
        HumanoidShell.spike(up, "up_crown_left", ou + 24, ov + 21, 3, 6, 3, 1.8f, -8.1f, 1.0f, -0.2f, -0.3f, 0.18f, def);
        HumanoidShell.spike(up, "up_back_right", ou, ov + 21, 2, 5, 2, -2.2f, -8f, 2.6f, -0.48f, 0f, -0.26f, def);
        HumanoidShell.spike(up, "up_back_left", ou + 8, ov + 21, 2, 5, 2, 2.2f, -8f, 2.6f, -0.48f, 0f, 0.26f, def);
        HumanoidShell.spike(up, "up_back", ou + 36, ov + 21, 3, 6, 3, 0f, -7.4f, 3.6f, -0.85f, 0f, 0f, def);
        HumanoidShell.spike(up, "up_side_right", ou + 16, ov + 21, 2, 5, 2, -3.9f, -7f, 0.2f, 0f, 0f, -0.82f, def);
        HumanoidShell.spike(up, "up_side_left", ou, ov + 21, 2, 5, 2, 3.9f, -7f, 0.2f, 0f, 0f, 0.82f, def);

        // ---- sem venda: cabelo assentado, tufos baixos e franja na testa
        PartDefinition down = head.addOrReplaceChild("hair_down", CubeListBuilder.create(), PartPose.ZERO);
        HumanoidShell.spike(down, "down_tuft_front", ou + 20, ov + 30, 3, 3, 3, -1.4f, -7.9f, -1.6f, 0.55f, 0f, -0.3f, def);
        HumanoidShell.spike(down, "down_tuft_left", ou + 32, ov + 30, 3, 3, 3, 1.9f, -7.9f, 0.4f, -0.3f, 0f, 0.42f, def);
        HumanoidShell.spike(down, "down_tuft_back", ou + 20, ov + 30, 3, 3, 3, 0f, -7.8f, 2.6f, -0.75f, 0f, 0f, def);
        HumanoidShell.spike(down, "down_side_right", ou, ov + 21, 2, 5, 2, -3.2f, -7.6f, 1.0f, -0.2f, 0f, -0.95f, def);
        HumanoidShell.spike(down, "down_side_left", ou + 8, ov + 21, 2, 5, 2, 3.2f, -7.6f, -0.4f, 0.1f, 0f, 0.95f, def);
        HumanoidShell.hang(down, "fringe_right", ou, ov + 30, 2, 4, 1, -2.6f, -8.3f, -4.6f, -0.1f, 0f, 0.12f, def);
        HumanoidShell.hang(down, "fringe_middle", ou + 6, ov + 30, 2, 4, 1, 0.1f, -8.3f, -4.8f, -0.14f, 0f, -0.06f, def);
        HumanoidShell.hang(down, "fringe_left", ou + 12, ov + 30, 2, 4, 1, 2.6f, -8.3f, -4.6f, -0.1f, 0f, -0.14f, def);
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        JJKRenderData d = JJKRenderData.of(state);
        boolean up = d.blindfold();
        this.hairUp.visible = up;
        this.hairDown.visible = !up;
        // balanço leve do cabelo
        float sway = Mth.sin(d.ageInTicks * 0.09f) * 0.035f;
        this.hairUp.xRot = sway;
        this.hairDown.xRot = sway * 0.6f;
    }
}
