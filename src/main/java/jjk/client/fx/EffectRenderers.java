package jjk.client.fx;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.entity.JJKEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Registro dos renderers de efeito (chamado por JJKClient). */
public final class EffectRenderers {
    private EffectRenderers() {}

    public static void init() {
        EntityModelLayerRegistry.registerModelLayer(ShrineModel.LAYER, ShrineModel::createLayer);
        EntityRendererRegistry.register(JJKEntities.EFFECT, EffectEntityRenderer::new);
        JJKMod.LOGGER.info(JJKIds.LOG + "renderers de efeito registrados");
    }
}
