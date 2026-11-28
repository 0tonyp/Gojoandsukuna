package jjk.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * ÚNICO ponto do pacote que toca em RenderType/SubmitNodeCollector (as APIs mais instáveis de 1.21.9+/26.x).
 * Se algum nome mudou em 26.3, o conserto é só neste arquivo.
 */
public final class RT {
    private RT() {}

    /** Luz máxima (bloco 15, céu 15) — o mesmo valor de LightTexture.FULL_BRIGHT. */
    public static final int FULL_BRIGHT = 0xF000F0;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int NO_OVERLAY = OverlayTexture.NO_OVERLAY;

    /** Opaco com recorte, sem culling (cabelo, uniforme, máscara). */
    public static RenderType solid(Identifier tex) {
        return RenderTypes.entityCutoutNoCull(tex);
    }

    /** Translúcido normal (marcas sobre a pele). */
    public static RenderType translucent(Identifier tex) {
        return RenderTypes.entityTranslucent(tex);
    }

    /** Emissivo aditivo, fullbright (Seis Olhos, olhos do Sukuna) — o mesmo das aranhas/Enderman. */
    public static RenderType emissive(Identifier tex) {
        return RenderTypes.eyes(tex);
    }

    /** Translúcido emissivo (aura do cabelo, halo dos olhos): respeita o alfa da cor. */
    public static RenderType glow(Identifier tex) {
        return RenderTypes.entityTranslucentEmissive(tex);
    }

    /** ARGB branco com alfa 0..1. */
    public static int alpha(float a) {
        int ai = Math.max(0, Math.min(255, (int) (a * 255f)));
        return (ai << 24) | 0xFFFFFF;
    }

    /** Submete um modelo inteiro (o {@code setupAnim(state)} do modelo roda na hora do desenho). */
    public static <S> void submit(SubmitNodeCollector collector, int order, Model<? super S> model, S state,
                                  PoseStack poseStack, RenderType type, int light, int overlay, int argb, int outlineColor) {
        collector.order(order).submitModel(model, state, poseStack, type, light, overlay, argb, null, outlineColor, null);
    }
}
