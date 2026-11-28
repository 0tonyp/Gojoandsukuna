package jjk.client.fx;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * GERADO por tools/gen_fx_textures.py — NÃO edite à mão (edite a tabela build_shrine() e rode o script).
 * Partes do Santuário Malevolente no formato de exportação "Modded Entity" do Blockbench
 * (texOffs coerentes com assets/jjk/textures/fx/shrine.png, 256x256). Frente = -Z, chão em y = 0 (Y do modelo para baixo).
 */
public final class ShrineParts {
    private ShrineParts() {}

    public static final int TEX_SIZE = 256;
    /** Altura total do modelo em unidades (1/16 de bloco antes da escala do renderer). */
    public static final float HEIGHT_UNITS = 48F;

    @SuppressWarnings("unused")
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_base = root.addOrReplaceChild("base",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-18F, -2F, -18F, 36F, 2F, 36F)
                        .texOffs(0, 75).addBox(-15F, -4F, -15F, 30F, 2F, 30F)
                        .texOffs(146, 157).addBox(-5F, -1F, -21F, 10F, 1F, 3F),
                PartPose.ZERO);
        PartDefinition p_core = root.addOrReplaceChild("core",
                CubeListBuilder.create()
                        .texOffs(0, 108).addBox(-8F, -16F, -8F, 16F, 12F, 16F),
                PartPose.ZERO);
        PartDefinition p_pillars = root.addOrReplaceChild("pillars",
                CubeListBuilder.create()
                        .texOffs(179, 137).addBox(-11F, -16F, -11F, 3F, 12F, 3F)
                        .texOffs(179, 137).addBox(-11F, -16F, 8F, 3F, 12F, 3F)
                        .texOffs(179, 137).addBox(8F, -16F, -11F, 3F, 12F, 3F)
                        .texOffs(179, 137).addBox(8F, -16F, 8F, 3F, 12F, 3F),
                PartPose.ZERO);
        PartDefinition p_roof1 = root.addOrReplaceChild("roof1",
                CubeListBuilder.create()
                        .texOffs(0, 39).addBox(-17F, -17F, -17F, 34F, 1F, 34F)
                        .texOffs(121, 75).addBox(-14F, -19F, -14F, 28F, 2F, 28F)
                        .texOffs(170, 108).addBox(-10F, -21F, -10F, 20F, 2F, 20F),
                PartPose.ZERO);
        PartDefinition p_tier2 = root.addOrReplaceChild("tier2",
                CubeListBuilder.create()
                        .texOffs(73, 137).addBox(-6F, -27F, -6F, 12F, 6F, 12F),
                PartPose.ZERO);
        PartDefinition p_roof2 = root.addOrReplaceChild("roof2",
                CubeListBuilder.create()
                        .texOffs(65, 108).addBox(-13F, -28F, -13F, 26F, 1F, 26F)
                        .texOffs(170, 108).addBox(-10F, -30F, -10F, 20F, 2F, 20F)
                        .texOffs(122, 137).addBox(-7F, -32F, -7F, 14F, 2F, 14F),
                PartPose.ZERO);
        PartDefinition p_tier3 = root.addOrReplaceChild("tier3",
                CubeListBuilder.create()
                        .texOffs(0, 157).addBox(-4F, -37F, -4F, 8F, 5F, 8F),
                PartPose.ZERO);
        PartDefinition p_roof3 = root.addOrReplaceChild("roof3",
                CubeListBuilder.create()
                        .texOffs(0, 137).addBox(-9F, -38F, -9F, 18F, 1F, 18F)
                        .texOffs(192, 137).addBox(-6F, -40F, -6F, 12F, 2F, 12F)
                        .texOffs(47, 157).addBox(-3F, -42F, -3F, 6F, 2F, 6F),
                PartPose.ZERO);
        PartDefinition p_spire = root.addOrReplaceChild("spire",
                CubeListBuilder.create()
                        .texOffs(89, 157).addBox(-1F, -47F, -1F, 2F, 5F, 2F),
                PartPose.ZERO);
        PartDefinition p_roof_tips_north = root.addOrReplaceChild("roof_tips_north",
                CubeListBuilder.create()
                        .texOffs(173, 157).addBox(16F, -18F, 16F, 3F, 1F, 3F)
                        .texOffs(199, 157).addBox(18F, -20F, 18F, 2F, 2F, 2F)
                        .texOffs(251, 157).addBox(19F, -22F, 19F, 1F, 2F, 1F)
                        .texOffs(173, 157).addBox(12F, -29F, 12F, 3F, 1F, 3F)
                        .texOffs(199, 157).addBox(14F, -31F, 14F, 2F, 2F, 2F)
                        .texOffs(251, 157).addBox(15F, -33F, 15F, 1F, 2F, 1F)
                        .texOffs(242, 157).addBox(8F, -39F, 8F, 2F, 1F, 2F)
                        .texOffs(199, 157).addBox(9F, -41F, 9F, 2F, 2F, 2F)
                        .texOffs(251, 157).addBox(10F, -43F, 10F, 1F, 2F, 1F),
                PartPose.ZERO);
        PartDefinition p_mouth_north = root.addOrReplaceChild("mouth_north",
                CubeListBuilder.create()
                        .texOffs(213, 157).addBox(-6F, -13F, -9.2F, 12F, 1F, 2F)
                        .texOffs(213, 157).addBox(-6F, -7F, -9.2F, 12F, 1F, 2F)
                        .texOffs(98, 157).addBox(-6F, -12F, -9.2F, 1F, 5F, 2F)
                        .texOffs(98, 157).addBox(5F, -12F, -9.2F, 1F, 5F, 2F)
                        .texOffs(105, 157).addBox(-5F, -12F, -8.6F, 10F, 5F, 1F)
                        .texOffs(0, 171).addBox(-4.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-2.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-0.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(1.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(3.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-3.5F, -9F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-1.5F, -9F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(0.5F, -9F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(2.5F, -9F, -9.6F, 1F, 2F, 1F),
                PartPose.ZERO);
        PartDefinition p_skulls_north = root.addOrReplaceChild("skulls_north",
                CubeListBuilder.create()
                        .texOffs(72, 157).addBox(11F, -9F, 11F, 4F, 4F, 4F)
                        .texOffs(186, 157).addBox(11.5F, -5F, 11.5F, 3F, 1F, 3F)
                        .texOffs(128, 157).addBox(11.5F, -12F, 11.5F, 3F, 3F, 3F),
                PartPose.ZERO);
        PartDefinition p_skulls_north_horn_l = p_skulls_north.addOrReplaceChild("skulls_north_horn_l",
                CubeListBuilder.create()
                        .texOffs(208, 157).addBox(-0.5F, -3F, -0.5F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(12F, -12F, 13F, 0F, 0F, -0.5F));
        PartDefinition p_skulls_north_horn_r = p_skulls_north.addOrReplaceChild("skulls_north_horn_r",
                CubeListBuilder.create()
                        .texOffs(208, 157).addBox(-0.5F, -3F, -0.5F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(14F, -12F, 13F, 0F, 0F, 0.5F));
        PartDefinition p_roof_tips_east = root.addOrReplaceChild("roof_tips_east",
                CubeListBuilder.create()
                        .texOffs(173, 157).addBox(16F, -18F, 16F, 3F, 1F, 3F)
                        .texOffs(199, 157).addBox(18F, -20F, 18F, 2F, 2F, 2F)
                        .texOffs(251, 157).addBox(19F, -22F, 19F, 1F, 2F, 1F)
                        .texOffs(173, 157).addBox(12F, -29F, 12F, 3F, 1F, 3F)
                        .texOffs(199, 157).addBox(14F, -31F, 14F, 2F, 2F, 2F)
                        .texOffs(251, 157).addBox(15F, -33F, 15F, 1F, 2F, 1F)
                        .texOffs(242, 157).addBox(8F, -39F, 8F, 2F, 1F, 2F)
                        .texOffs(199, 157).addBox(9F, -41F, 9F, 2F, 2F, 2F)
                        .texOffs(251, 157).addBox(10F, -43F, 10F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.5708F, 0F));
        PartDefinition p_mouth_east = root.addOrReplaceChild("mouth_east",
                CubeListBuilder.create()
                        .texOffs(213, 157).addBox(-6F, -13F, -9.2F, 12F, 1F, 2F)
                        .texOffs(213, 157).addBox(-6F, -7F, -9.2F, 12F, 1F, 2F)
                        .texOffs(98, 157).addBox(-6F, -12F, -9.2F, 1F, 5F, 2F)
                        .texOffs(98, 157).addBox(5F, -12F, -9.2F, 1F, 5F, 2F)
                        .texOffs(105, 157).addBox(-5F, -12F, -8.6F, 10F, 5F, 1F)
                        .texOffs(0, 171).addBox(-4.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-2.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-0.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(1.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(3.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-3.5F, -9F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-1.5F, -9F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(0.5F, -9F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(2.5F, -9F, -9.6F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.5708F, 0F));
        PartDefinition p_skulls_east = root.addOrReplaceChild("skulls_east",
                CubeListBuilder.create()
                        .texOffs(72, 157).addBox(11F, -9F, 11F, 4F, 4F, 4F)
                        .texOffs(186, 157).addBox(11.5F, -5F, 11.5F, 3F, 1F, 3F)
                        .texOffs(128, 157).addBox(11.5F, -12F, 11.5F, 3F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.5708F, 0F));
        PartDefinition p_skulls_east_horn_l = p_skulls_east.addOrReplaceChild("skulls_east_horn_l",
                CubeListBuilder.create()
                        .texOffs(208, 157).addBox(-0.5F, -3F, -0.5F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(12F, -12F, 13F, 0F, 0F, -0.5F));
        PartDefinition p_skulls_east_horn_r = p_skulls_east.addOrReplaceChild("skulls_east_horn_r",
                CubeListBuilder.create()
                        .texOffs(208, 157).addBox(-0.5F, -3F, -0.5F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(14F, -12F, 13F, 0F, 0F, 0.5F));
        PartDefinition p_roof_tips_south = root.addOrReplaceChild("roof_tips_south",
                CubeListBuilder.create()
                        .texOffs(173, 157).addBox(16F, -18F, 16F, 3F, 1F, 3F)
                        .texOffs(199, 157).addBox(18F, -20F, 18F, 2F, 2F, 2F)
                        .texOffs(251, 157).addBox(19F, -22F, 19F, 1F, 2F, 1F)
                        .texOffs(173, 157).addBox(12F, -29F, 12F, 3F, 1F, 3F)
                        .texOffs(199, 157).addBox(14F, -31F, 14F, 2F, 2F, 2F)
                        .texOffs(251, 157).addBox(15F, -33F, 15F, 1F, 2F, 1F)
                        .texOffs(242, 157).addBox(8F, -39F, 8F, 2F, 1F, 2F)
                        .texOffs(199, 157).addBox(9F, -41F, 9F, 2F, 2F, 2F)
                        .texOffs(251, 157).addBox(10F, -43F, 10F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.1416F, 0F));
        PartDefinition p_mouth_south = root.addOrReplaceChild("mouth_south",
                CubeListBuilder.create()
                        .texOffs(213, 157).addBox(-6F, -13F, -9.2F, 12F, 1F, 2F)
                        .texOffs(213, 157).addBox(-6F, -7F, -9.2F, 12F, 1F, 2F)
                        .texOffs(98, 157).addBox(-6F, -12F, -9.2F, 1F, 5F, 2F)
                        .texOffs(98, 157).addBox(5F, -12F, -9.2F, 1F, 5F, 2F)
                        .texOffs(105, 157).addBox(-5F, -12F, -8.6F, 10F, 5F, 1F)
                        .texOffs(0, 171).addBox(-4.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-2.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-0.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(1.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(3.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-3.5F, -9F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-1.5F, -9F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(0.5F, -9F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(2.5F, -9F, -9.6F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.1416F, 0F));
        PartDefinition p_skulls_south = root.addOrReplaceChild("skulls_south",
                CubeListBuilder.create()
                        .texOffs(72, 157).addBox(11F, -9F, 11F, 4F, 4F, 4F)
                        .texOffs(186, 157).addBox(11.5F, -5F, 11.5F, 3F, 1F, 3F)
                        .texOffs(128, 157).addBox(11.5F, -12F, 11.5F, 3F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 3.1416F, 0F));
        PartDefinition p_skulls_south_horn_l = p_skulls_south.addOrReplaceChild("skulls_south_horn_l",
                CubeListBuilder.create()
                        .texOffs(208, 157).addBox(-0.5F, -3F, -0.5F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(12F, -12F, 13F, 0F, 0F, -0.5F));
        PartDefinition p_skulls_south_horn_r = p_skulls_south.addOrReplaceChild("skulls_south_horn_r",
                CubeListBuilder.create()
                        .texOffs(208, 157).addBox(-0.5F, -3F, -0.5F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(14F, -12F, 13F, 0F, 0F, 0.5F));
        PartDefinition p_roof_tips_west = root.addOrReplaceChild("roof_tips_west",
                CubeListBuilder.create()
                        .texOffs(173, 157).addBox(16F, -18F, 16F, 3F, 1F, 3F)
                        .texOffs(199, 157).addBox(18F, -20F, 18F, 2F, 2F, 2F)
                        .texOffs(251, 157).addBox(19F, -22F, 19F, 1F, 2F, 1F)
                        .texOffs(173, 157).addBox(12F, -29F, 12F, 3F, 1F, 3F)
                        .texOffs(199, 157).addBox(14F, -31F, 14F, 2F, 2F, 2F)
                        .texOffs(251, 157).addBox(15F, -33F, 15F, 1F, 2F, 1F)
                        .texOffs(242, 157).addBox(8F, -39F, 8F, 2F, 1F, 2F)
                        .texOffs(199, 157).addBox(9F, -41F, 9F, 2F, 2F, 2F)
                        .texOffs(251, 157).addBox(10F, -43F, 10F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.7124F, 0F));
        PartDefinition p_mouth_west = root.addOrReplaceChild("mouth_west",
                CubeListBuilder.create()
                        .texOffs(213, 157).addBox(-6F, -13F, -9.2F, 12F, 1F, 2F)
                        .texOffs(213, 157).addBox(-6F, -7F, -9.2F, 12F, 1F, 2F)
                        .texOffs(98, 157).addBox(-6F, -12F, -9.2F, 1F, 5F, 2F)
                        .texOffs(98, 157).addBox(5F, -12F, -9.2F, 1F, 5F, 2F)
                        .texOffs(105, 157).addBox(-5F, -12F, -8.6F, 10F, 5F, 1F)
                        .texOffs(0, 171).addBox(-4.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-2.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-0.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(1.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(3.5F, -12F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-3.5F, -9F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(-1.5F, -9F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(0.5F, -9F, -9.6F, 1F, 2F, 1F)
                        .texOffs(0, 171).addBox(2.5F, -9F, -9.6F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.7124F, 0F));
        PartDefinition p_skulls_west = root.addOrReplaceChild("skulls_west",
                CubeListBuilder.create()
                        .texOffs(72, 157).addBox(11F, -9F, 11F, 4F, 4F, 4F)
                        .texOffs(186, 157).addBox(11.5F, -5F, 11.5F, 3F, 1F, 3F)
                        .texOffs(128, 157).addBox(11.5F, -12F, 11.5F, 3F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 4.7124F, 0F));
        PartDefinition p_skulls_west_horn_l = p_skulls_west.addOrReplaceChild("skulls_west_horn_l",
                CubeListBuilder.create()
                        .texOffs(208, 157).addBox(-0.5F, -3F, -0.5F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(12F, -12F, 13F, 0F, 0F, -0.5F));
        PartDefinition p_skulls_west_horn_r = p_skulls_west.addOrReplaceChild("skulls_west_horn_r",
                CubeListBuilder.create()
                        .texOffs(208, 157).addBox(-0.5F, -3F, -0.5F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(14F, -12F, 13F, 0F, 0F, 0.5F));
        PartDefinition p_rib_left_0 = root.addOrReplaceChild("rib_left_0",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(-16.5F, -2F, -12F, 0F, 0F, 0.3F));
        PartDefinition p_rib_left_0_tip = p_rib_left_0.addOrReplaceChild("rib_left_0_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, 0.55F));
        PartDefinition p_rib_left_1 = root.addOrReplaceChild("rib_left_1",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(-16.5F, -2F, -8F, 0F, 0F, 0.3F));
        PartDefinition p_rib_left_1_tip = p_rib_left_1.addOrReplaceChild("rib_left_1_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, 0.55F));
        PartDefinition p_rib_left_2 = root.addOrReplaceChild("rib_left_2",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(-16.5F, -2F, -4F, 0F, 0F, 0.3F));
        PartDefinition p_rib_left_2_tip = p_rib_left_2.addOrReplaceChild("rib_left_2_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, 0.55F));
        PartDefinition p_rib_left_3 = root.addOrReplaceChild("rib_left_3",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(-16.5F, -2F, 0F, 0F, 0F, 0.3F));
        PartDefinition p_rib_left_3_tip = p_rib_left_3.addOrReplaceChild("rib_left_3_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, 0.55F));
        PartDefinition p_rib_left_4 = root.addOrReplaceChild("rib_left_4",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(-16.5F, -2F, 4F, 0F, 0F, 0.3F));
        PartDefinition p_rib_left_4_tip = p_rib_left_4.addOrReplaceChild("rib_left_4_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, 0.55F));
        PartDefinition p_rib_left_5 = root.addOrReplaceChild("rib_left_5",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(-16.5F, -2F, 8F, 0F, 0F, 0.3F));
        PartDefinition p_rib_left_5_tip = p_rib_left_5.addOrReplaceChild("rib_left_5_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, 0.55F));
        PartDefinition p_rib_left_6 = root.addOrReplaceChild("rib_left_6",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(-16.5F, -2F, 12F, 0F, 0F, 0.3F));
        PartDefinition p_rib_left_6_tip = p_rib_left_6.addOrReplaceChild("rib_left_6_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, 0.55F));
        PartDefinition p_rib_right_0 = root.addOrReplaceChild("rib_right_0",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(16.5F, -2F, -12F, 0F, 0F, -0.3F));
        PartDefinition p_rib_right_0_tip = p_rib_right_0.addOrReplaceChild("rib_right_0_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, -0.55F));
        PartDefinition p_rib_right_1 = root.addOrReplaceChild("rib_right_1",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(16.5F, -2F, -8F, 0F, 0F, -0.3F));
        PartDefinition p_rib_right_1_tip = p_rib_right_1.addOrReplaceChild("rib_right_1_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, -0.55F));
        PartDefinition p_rib_right_2 = root.addOrReplaceChild("rib_right_2",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(16.5F, -2F, -4F, 0F, 0F, -0.3F));
        PartDefinition p_rib_right_2_tip = p_rib_right_2.addOrReplaceChild("rib_right_2_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, -0.55F));
        PartDefinition p_rib_right_3 = root.addOrReplaceChild("rib_right_3",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(16.5F, -2F, 0F, 0F, 0F, -0.3F));
        PartDefinition p_rib_right_3_tip = p_rib_right_3.addOrReplaceChild("rib_right_3_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, -0.55F));
        PartDefinition p_rib_right_4 = root.addOrReplaceChild("rib_right_4",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(16.5F, -2F, 4F, 0F, 0F, -0.3F));
        PartDefinition p_rib_right_4_tip = p_rib_right_4.addOrReplaceChild("rib_right_4_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, -0.55F));
        PartDefinition p_rib_right_5 = root.addOrReplaceChild("rib_right_5",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(16.5F, -2F, 8F, 0F, 0F, -0.3F));
        PartDefinition p_rib_right_5_tip = p_rib_right_5.addOrReplaceChild("rib_right_5_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, -0.55F));
        PartDefinition p_rib_right_6 = root.addOrReplaceChild("rib_right_6",
                CubeListBuilder.create()
                        .texOffs(33, 157).addBox(-0.5F, -10F, -0.5F, 1F, 10F, 1F),
                PartPose.offsetAndRotation(16.5F, -2F, 12F, 0F, 0F, -0.3F));
        PartDefinition p_rib_right_6_tip = p_rib_right_6.addOrReplaceChild("rib_right_6_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -10F, 0F, 0F, 0F, -0.55F));
        PartDefinition p_top_horn_left = root.addOrReplaceChild("top_horn_left",
                CubeListBuilder.create()
                        .texOffs(38, 157).addBox(-1F, -7F, -1F, 2F, 7F, 2F),
                PartPose.offsetAndRotation(-2.5F, -41F, 0F, 0F, 0F, -0.6F));
        PartDefinition p_top_horn_left_tip = p_top_horn_left.addOrReplaceChild("top_horn_left_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -7F, 0F, 0F, 0F, 0.5F));
        PartDefinition p_top_horn_right = root.addOrReplaceChild("top_horn_right",
                CubeListBuilder.create()
                        .texOffs(38, 157).addBox(-1F, -7F, -1F, 2F, 7F, 2F),
                PartPose.offsetAndRotation(2.5F, -41F, 0F, 0F, 0F, 0.6F));
        PartDefinition p_top_horn_right_tip = p_top_horn_right.addOrReplaceChild("top_horn_right_tip",
                CubeListBuilder.create()
                        .texOffs(141, 157).addBox(-0.5F, -5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -7F, 0F, 0F, 0F, -0.5F));
        return LayerDefinition.create(mesh, TEX_SIZE, TEX_SIZE);
    }
}
