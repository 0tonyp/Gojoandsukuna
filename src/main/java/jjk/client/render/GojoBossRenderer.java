package jjk.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import jjk.JJKIds;
import jjk.client.model.GojoBossModel;
import jjk.entity.GojoBoss;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Boss Gojo: humanoide alto (escala 1.1), cabelo/venda/óculos conforme JJKData.eyeMode, Seis Olhos emissivos. */
public class GojoBossRenderer extends MobRenderer<GojoBoss, JJKBossRenderState, GojoBossModel> {
    public static final Identifier TEXTURE = JJKIds.entityTex("gojo_boss");
    public static final Identifier EYES = JJKIds.entityTex("gojo_boss_eyes");
    private static final float SCALE = 1.1f;

    public GojoBossRenderer(EntityRendererProvider.Context context) {
        super(context, new GojoBossModel(context.bakeLayer(JJKRenderers.GOJO_BOSS)), 0.5f);
        this.addLayer(new BossEyesLayer<>(this, EYES, true));
    }

    @Override
    public JJKBossRenderState createRenderState() {
        return new JJKBossRenderState();
    }

    @Override
    public void extractRenderState(GojoBoss entity, JJKBossRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        JJKBossRenderState.fill(entity, state, partialTick);
    }

    @Override
    public Identifier getTextureLocation(JJKBossRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(JJKBossRenderState state, PoseStack poseStack) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }
}
