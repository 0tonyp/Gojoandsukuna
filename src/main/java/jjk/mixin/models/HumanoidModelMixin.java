package jjk.mixin.models;

import jjk.client.anim.PlayerPoseAnimator;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Poses do mod (ANIM_*, carregar, levitar) no fim do setupAnim de QUALQUER modelo humanoide:
 * pega o PlayerModel, as armaduras e os modelos de camada do mod (todos HumanoidModel), que assim ficam alinhados.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL"))
    private void jjk$applyPose(HumanoidRenderState state, CallbackInfo ci) {
        PlayerPoseAnimator.apply((HumanoidModel<?>) (Object) this, state); // já tem try/catch interno
    }
}
