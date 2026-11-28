package jjk.client;

import jjk.JJKIds;
import jjk.JJKMod;
import net.fabricmc.api.ClientModInitializer;

/** Entrada do cliente. A ordem abaixo é contrato: ver CONTRATO.md. */
public final class JJKClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        step("teclas", jjk.client.input.JJKKeys::init);
        step("rede cliente", jjk.client.net.ClientNet::init);
        step("hud", jjk.client.hud.JJKHud::init);
        step("renderers", jjk.client.render.JJKRenderers::init);
        step("efeitos", jjk.client.fx.EffectRenderers::init);
        step("efeitos de tela", jjk.client.fx.ScreenFx::init);
        step("particulas cliente", jjk.client.particle.JJKParticlesClient::init);
    }

    private static void step(String name, Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "falha ao iniciar (cliente): " + name, t);
            throw new RuntimeException(JJKIds.LOG + "falha ao iniciar (cliente): " + name, t);
        }
    }
}
