package jjk.client.render;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.client.model.GojoBossModel;
import jjk.client.model.GojoFaceModel;
import jjk.client.model.GojoHairModel;
import jjk.client.model.GojoUniformModel;
import jjk.client.model.SukunaBossModel;
import jjk.client.model.SukunaHairModel;
import jjk.client.model.SukunaMarksModel;
import jjk.client.model.SukunaTrueFormModel;
import jjk.client.model.TrainingDummyModel;
import jjk.entity.JJKEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;

/** Registro de model layers, renderers de entidade e da camada do jogador (dono: D1). */
public final class JJKRenderers {
    private JJKRenderers() {}

    public static final ModelLayerLocation GOJO_HAIR = layer(JJKIds.LAYER_GOJO_HAIR, "main");
    public static final ModelLayerLocation GOJO_HAIR_AURA = layer(JJKIds.LAYER_GOJO_HAIR, "aura");
    public static final ModelLayerLocation GOJO_FACE = layer(JJKIds.LAYER_GOJO_FACE, "main");
    public static final ModelLayerLocation GOJO_UNIFORM = layer(JJKIds.LAYER_GOJO_UNIFORM, "main");
    public static final ModelLayerLocation SUKUNA_HAIR = layer(JJKIds.LAYER_SUKUNA_HAIR, "main");
    public static final ModelLayerLocation SUKUNA_MARKS = layer(JJKIds.LAYER_SUKUNA_MARKS, "main");
    public static final ModelLayerLocation SUKUNA_TRUE_ARMS = layer(JJKIds.LAYER_SUKUNA_TRUE_ARMS, "main");
    public static final ModelLayerLocation GOJO_BOSS = layer(JJKIds.LAYER_GOJO_BOSS, "main");
    public static final ModelLayerLocation SUKUNA_BOSS = layer(JJKIds.LAYER_SUKUNA_BOSS, "main");
    public static final ModelLayerLocation DUMMY = layer(JJKIds.LAYER_DUMMY, "main");

    private static ModelLayerLocation layer(String name, String part) {
        return new ModelLayerLocation(JJKIds.id(name), part);
    }

    public static void init() {
        // ---- model layers
        EntityModelLayerRegistry.registerModelLayer(GOJO_HAIR, GojoHairModel::createLayer);
        EntityModelLayerRegistry.registerModelLayer(GOJO_HAIR_AURA, GojoHairModel::createAuraLayer);
        EntityModelLayerRegistry.registerModelLayer(GOJO_FACE, GojoFaceModel::createLayer);
        EntityModelLayerRegistry.registerModelLayer(GOJO_UNIFORM, GojoUniformModel::createLayer);
        EntityModelLayerRegistry.registerModelLayer(SUKUNA_HAIR, SukunaHairModel::createLayer);
        EntityModelLayerRegistry.registerModelLayer(SUKUNA_MARKS, SukunaMarksModel::createLayer);
        EntityModelLayerRegistry.registerModelLayer(SUKUNA_TRUE_ARMS, SukunaTrueFormModel::createLayer);
        EntityModelLayerRegistry.registerModelLayer(GOJO_BOSS, GojoBossModel::createLayer);
        EntityModelLayerRegistry.registerModelLayer(SUKUNA_BOSS, SukunaBossModel::createLayer);
        EntityModelLayerRegistry.registerModelLayer(DUMMY, TrainingDummyModel::createLayer);

        // ---- renderers de entidade
        EntityRendererRegistry.register(JJKEntities.GOJO, GojoBossRenderer::new);
        EntityRendererRegistry.register(JJKEntities.SUKUNA, SukunaBossRenderer::new);
        EntityRendererRegistry.register(JJKEntities.DUMMY, TrainingDummyRenderer::new);

        // ---- camada do jogador (só no renderer de jogador/avatar)
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            try {
                if (entityRenderer instanceof AvatarRenderer<?> avatarRenderer) {
                    registrationHelper.register(new JJKPlayerLayer(avatarRenderer, context));
                }
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "falha ao registrar a camada do jogador", t);
            }
        });
    }
}
