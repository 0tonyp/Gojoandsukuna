package jjk.client.render;

import jjk.JJKIds;
import jjk.client.model.TrainingDummyModel;
import jjk.entity.TrainingDummy;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** Boneco de treino: poste + fardo de palha; balança quando apanha. */
public class TrainingDummyRenderer extends LivingEntityRenderer<TrainingDummy, LivingEntityRenderState, TrainingDummyModel> {
    public static final Identifier TEXTURE = JJKIds.entityTex("training_dummy");

    public TrainingDummyRenderer(EntityRendererProvider.Context context) {
        super(context, new TrainingDummyModel(context.bakeLayer(JJKRenderers.DUMMY)), 0.4f);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    @Override
    protected boolean shouldShowName(TrainingDummy entity, double distanceToCameraSq) {
        // só mostra nome se alguém deu um nome com etiqueta
        return entity.hasCustomName() && super.shouldShowName(entity, distanceToCameraSq);
    }
}
