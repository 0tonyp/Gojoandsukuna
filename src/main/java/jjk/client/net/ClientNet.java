package jjk.client.net;

import java.lang.reflect.RecordComponent;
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

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ScreenFxS2C.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    try {
                        // O componente "type" do contrato colide com CustomPacketPayload.type(); A1 pode ter
                        // renomeado o acessor. Lemos os 3 componentes do record pela ORDEM (int, float, int).
                        int type = ((Number) component(payload, 0)).intValue();
                        float intensity = ((Number) component(payload, 1)).floatValue();
                        int ticks = ((Number) component(payload, 2)).intValue();
                        ScreenFx.trigger(type, intensity, ticks);
                    } catch (Throwable t) {
                        JJKMod.LOGGER.error(JJKIds.LOG + "erro ao aplicar efeito de tela", t);
                    }
                }));

        ClientPlayNetworking.registerGlobalReceiver(QuoteS2C.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    try {
                        QuoteOverlay.push(payload.speakerId(), payload.langKey(), payload.style());
                    } catch (Throwable t) {
                        JJKMod.LOGGER.error(JJKIds.LOG + "erro ao mostrar fala", t);
                    }
                }));

        ClientPlayNetworking.registerGlobalReceiver(ConfigS2C.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    try {
                        JJKConfig.fromJson(payload.json());
                    } catch (Throwable t) {
                        JJKMod.LOGGER.error(JJKIds.LOG + "erro ao aplicar config do servidor", t);
                    }
                }));
    }

    private static Object component(Object record, int index) throws ReflectiveOperationException {
        RecordComponent[] rc = record.getClass().getRecordComponents();
        if (rc == null || index >= rc.length) throw new NoSuchFieldException("componente " + index + " de " + record.getClass());
        java.lang.reflect.Method m = rc[index].getAccessor();
        m.setAccessible(true);
        return m.invoke(record);
    }
}
