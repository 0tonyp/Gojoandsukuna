package jjk.client.model;

import java.util.EnumSet;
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
 * Rosto do Gojo (camada do jogador). Texturas: gojo_face.png (sólido) e gojo_eyes.png (emissivo) — 64x32, mesmo layout.
 * Layout UV: venda 8x3x8 em 0,0 | nó 32,0 | lente larga 3x2x1 em 0,11 | lente alta 2x3x1 em 8,11 | ponte 14,11 |
 * haste 1x1x5 em 18,11 | plano dos olhos 8x8 em 0,18 | halo dos olhos 8x8 em 8,18 | rosto (cabeça inteira) em 32,16.
 * Três passes (uma instância por passe, porque a visibilidade é decidida no setupAnim adiado):
 * SOLID = rosto + venda/óculos/cílios; EYES = Seis Olhos emissivos; GLOW = halo do Despertar.
 */
public class GojoFaceModel extends HumanoidModel<HumanoidRenderState> {
    public enum Pass { SOLID, EYES, GLOW }

    private final Pass pass;
    private final ModelPart faceBase, blindfold, glasses, eyes, eyesGlow;

    public GojoFaceModel(ModelPart root, Pass pass) {
        super(root);
        this.pass = pass;
        this.faceBase = this.head.getChild("face_base");
        this.blindfold = this.head.getChild("blindfold");
        this.glasses = this.head.getChild("glasses");
        this.eyes = this.head.getChild("eyes");
        this.eyesGlow = this.head.getChild("eyes_glow");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidShell.emptyMesh();
        PartDefinition head = mesh.getRoot().getChild("head");
        head.addOrReplaceChild("face_base", CubeListBuilder.create()
                .texOffs(32, 16).addBox(-4f, -8f, -4f, 8f, 8f, 8f, new CubeDeformation(0.1f)), PartPose.ZERO);
        addCoverings(head, 0, 0);
        head.addOrReplaceChild("eyes", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-4f, -8f, -4.14f, 8f, 8f, 0f, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        head.addOrReplaceChild("eyes_glow", CubeListBuilder.create()
                .texOffs(8, 18).addBox(-4f, -8f, -4.2f, 8f, 8f, 0f, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** Venda 3D e óculos redondos pendurados em uma "head". Reusado pelo GojoBossModel (offset 64,40). */
    public static void addCoverings(PartDefinition head, int ou, int ov) {
        PartDefinition blindfold = head.addOrReplaceChild("blindfold", CubeListBuilder.create()
                .texOffs(ou, ov).addBox(-4f, -6f, -4f, 8f, 3f, 8f, new CubeDeformation(0.38f)), PartPose.ZERO);
        blindfold.addOrReplaceChild("blindfold_knot", CubeListBuilder.create()
                .texOffs(ou + 32, ov).addBox(-1f, -5.5f, 4.3f, 2f, 2f, 1f), PartPose.ZERO);

        PartDefinition glasses = head.addOrReplaceChild("glasses", CubeListBuilder.create(), PartPose.ZERO);
        // lentes "redondas": barra larga + barra alta sobrepostas (cruz arredondada)
        glasses.addOrReplaceChild("lens_right", CubeListBuilder.create()
                .texOffs(ou, ov + 11).addBox(-3.5f, -5.5f, -4.9f, 3f, 2f, 1f, new CubeDeformation(-0.05f))
                .texOffs(ou + 8, ov + 11).addBox(-3f, -6f, -4.95f, 2f, 3f, 1f, new CubeDeformation(-0.05f)), PartPose.ZERO);
        glasses.addOrReplaceChild("lens_left", CubeListBuilder.create()
                .texOffs(ou, ov + 11).mirror().addBox(0.5f, -5.5f, -4.9f, 3f, 2f, 1f, new CubeDeformation(-0.05f))
                .texOffs(ou + 8, ov + 11).addBox(1f, -6f, -4.95f, 2f, 3f, 1f, new CubeDeformation(-0.05f)).mirror(false), PartPose.ZERO);
        glasses.addOrReplaceChild("bridge", CubeListBuilder.create()
                .texOffs(ou + 14, ov + 11).addBox(-0.5f, -5.2f, -4.7f, 1f, 1f, 1f, new CubeDeformation(-0.3f)), PartPose.ZERO);
        glasses.addOrReplaceChild("temple_right", CubeListBuilder.create()
                .texOffs(ou + 18, ov + 11).addBox(-4.6f, -5.2f, -4.4f, 1f, 1f, 5f, new CubeDeformation(-0.3f)), PartPose.ZERO);
        glasses.addOrReplaceChild("temple_left", CubeListBuilder.create()
                .texOffs(ou + 18, ov + 11).mirror().addBox(3.6f, -5.2f, -4.4f, 1f, 1f, 5f, new CubeDeformation(-0.3f)).mirror(false), PartPose.ZERO);
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        JJKRenderData d = JJKRenderData.of(state);
        boolean solid = this.pass == Pass.SOLID;
        this.faceBase.visible = solid;
        this.blindfold.visible = solid && d.blindfold();
        this.glasses.visible = solid && d.glasses();
        // no passe sólido o plano "eyes" usa a região de cílios brancos da gojo_face; no emissivo, a íris da gojo_eyes
        this.eyes.visible = (solid || this.pass == Pass.EYES) && d.eyesUncovered();
        this.eyesGlow.visible = this.pass == Pass.GLOW && d.awakened;
    }
}
