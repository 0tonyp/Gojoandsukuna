package jjk.client.net;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.client.fx.ScreenFx;
import jjk.client.hud.QuoteOverlay;
import jjk.core.JJKConfig;
import jjk.core.net.ConfigS2C;
import jjk.core.net.QuoteS2C;
import jjk.core.net.ScreenFxS2C;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Receivers S2C do cliente (os tipos são registrados por A1 em JJKNetwork.init()). */
public final class ClientNet {
    private ClientNet() {}

    /** Os handlers da Fabric já rodam na render thread (API_26_3.md §1); só blindamos com try/catch. */
    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ScreenFxS2C.TYPE, (payload, context) -> {
            try {
                ScreenFx.trigger(payload.fxType(), payload.intensity(), payload.ticks());
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro ao aplicar efeito de tela", t);
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(QuoteS2C.TYPE, (payload, context) -> {
            try {
                QuoteOverlay.push(payload.speakerId(), payload.langKey(), payload.style());
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro ao mostrar fala", t);
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(ConfigS2C.TYPE, (payload, context) -> {
            try {
                JJKConfig.fromJson(payload.json());
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro ao aplicar config do servidor", t);
            }
        });
    }
}
