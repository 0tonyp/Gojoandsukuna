package jjk.mixin.models;

import jjk.client.render.JJKRenderData;
import jjk.client.render.JJKRenderStateExt;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Guarda os dados do mod (personagem, flags, animação...) em todo render state de entidade viva. */
@Mixin(LivingEntityRenderState.class)
public class LivingEntityRenderStateMixin implements JJKRenderStateExt {
    @Unique
    private final JJKRenderData jjk$data = new JJKRenderData();

    @Override
    public JJKRenderData jjk$renderData() {
        return this.jjk$data;
    }
}
