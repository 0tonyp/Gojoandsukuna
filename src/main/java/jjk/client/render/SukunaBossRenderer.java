package jjk.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import jjk.JJKIds;
import jjk.client.model.SukunaBossModel;
import jjk.entity.SukunaBoss;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Boss Sukuna Forma Verdadeira: 4 braços, 4 olhos emissivos, máscara, boca na barriga, escala 1.35. */
public class SukunaBossRenderer extends MobRenderer<SukunaBoss, JJKBossRenderState, SukunaBossModel> {
    public static final Identifier TEXTURE = JJKIds.entityTex("sukuna_boss");
    public static final Identifier EYES = JJKIds.entityTex("sukuna_boss_eyes");
    private static final float SCALE = 1.35f;

    public SukunaBossRenderer(EntityRendererProvider.Context context) {
        super(context, new SukunaBossModel(context.bakeLayer(JJKRenderers.SUKUNA_BOSS)), 0.65f);
        this.addLayer(new BossEyesLayer<>(this, EYES, false));
    }

    @Override
    public JJKBossRenderState createRenderState() {
        return new JJKBossRenderState();
    }

    @Override
    public void extractRenderState(SukunaBoss entity, JJKBossRenderState state, float partialTick) {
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
