package jjk.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Esqueleto humanoide VAZIO (head/hat/body/right_arm/left_arm/right_leg/left_leg nos pivôs vanilla, sem cubos).
 * Os modelos de camada do jogador partem daqui e penduram suas peças como filhas: assim o
 * {@code HumanoidModel.setupAnim(state)} posa tudo igual ao modelo do jogador (o render 1.21.9+ é adiado,
 * então copiar a pose do modelo-pai na hora do submit não é confiável).
 */
public final class HumanoidShell {
    private HumanoidShell() {}

    public static MeshDefinition emptyMesh() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0f, 0f, 0f));
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0f, 0f, 0f));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5f, 2f, 0f));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5f, 2f, 0f));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9f, 12f, 0f));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9f, 12f, 0f));
        return mesh;
    }

    /** Espeto: caixa w×h×d que CRESCE PARA CIMA a partir do pivô (px,py,pz), girada (rx,ry,rz) em radianos. */
    public static PartDefinition spike(PartDefinition parent, String name, int u, int v, float w, float h, float d,
                                       float px, float py, float pz, float rx, float ry, float rz, CubeDeformation def) {
        return parent.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(u, v).addBox(-w / 2f, -h, -d / 2f, w, h, d, def),
                PartPose.offsetAndRotation(px, py, pz, rx, ry, rz));
    }

    /** Mecha: caixa w×h×d que PENDE PARA BAIXO a partir do pivô (franja). */
    public static PartDefinition hang(PartDefinition parent, String name, int u, int v, float w, float h, float d,
                                      float px, float py, float pz, float rx, float ry, float rz, CubeDeformation def) {
        return parent.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(u, v).addBox(-w / 2f, 0f, -d / 2f, w, h, d, def),
                PartPose.offsetAndRotation(px, py, pz, rx, ry, rz));
    }
}
