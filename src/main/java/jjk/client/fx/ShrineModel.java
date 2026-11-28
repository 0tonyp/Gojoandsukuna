package jjk.client.fx;

import jjk.JJKIds;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.Identifier;

/**
 * Modelo GRANDE do Santuário Malevolente (base, núcleo com bocas dentadas nas 4 faces, pilares, três telhados
 * de pagode com pontas curvas, crânios com chifres, costelas e chifres do topo).
 * As partes/texOffs ficam em {@link ShrineParts} (gerado por tools/gen_fx_textures.py, mesmo layout de
 * exportação "Modded Entity" do Blockbench). Textura: assets/jjk/textures/fx/shrine.png.
 */
public class ShrineModel extends Model<EffectRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(JJKIds.id(JJKIds.LAYER_SHRINE), "main");
    public static final Identifier TEXTURE = JJKIds.fxTex("shrine");

    public ShrineModel(ModelPart root) {
        super(root, FxRenderTypes::solid);
    }

    public static LayerDefinition createLayer() {
        return ShrineParts.createLayer();
    }

    /** Altura do modelo em blocos para uma dada escala do PoseStack. */
    public static float heightBlocks(float poseScale) {
        return ShrineParts.HEIGHT_UNITS / 16f * poseScale;
    }
}
