package jjk.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * ÚNICO ponto de contato com as partes mais voláteis da API de render 26.x (RenderType/RenderTypes,
 * SubmitNodeCollector.order/submitCustomGeometry, CameraRenderState). Se algo mudar de nome, conserte só aqui.
 */
public final class FxRenderTypes {
    private FxRenderTypes() {}

    /** Translúcido, sem culling, sem iluminação (cores escuras continuam escuras). */
    public static RenderType glow(Identifier texture) {
        return RenderTypes.entityTranslucentEmissive(texture);
    }

    /** Aditivo/brilho (mesmo tipo dos olhos de aranha/enderman). */
    public static RenderType add(Identifier texture) {
        return RenderTypes.eyes(texture);
    }

    /** Recorte opaco sem culling — usado pelo modelo do santuário. */
    public static RenderType solid(Identifier texture) {
        return RenderTypes.entityCutoutNoCull(texture);
    }

    /** Envia geometria customizada numa ordem explícita (camadas de dentro para fora). */
    public static void submit(SubmitNodeCollector collector, int order, PoseStack poseStack, RenderType type,
                              SubmitNodeCollector.CustomGeometryRenderer renderer) {
        collector.order(order).submitCustomGeometry(poseStack, type, renderer);
    }

    /** Orientação da câmera (para billboards). Cópia defensiva. */
    public static Quaternionf cameraRotation(CameraRenderState camera) {
        return new Quaternionf(camera.orientation);
    }

    /** Posição da câmera no mundo. */
    public static Vec3 cameraPos(CameraRenderState camera) {
        return camera.pos;
    }
}
