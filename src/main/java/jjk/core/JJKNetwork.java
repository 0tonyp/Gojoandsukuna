package jjk.core;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.net.ConfigC2S;
import jjk.core.net.ConfigS2C;
import jjk.core.net.KeyActionC2S;
import jjk.core.net.QuoteS2C;
import jjk.core.net.ScreenFxS2C;
import jjk.core.net.SetEyeModeC2S;
import jjk.core.net.SetSlotC2S;
import jjk.core.net.UseDirectC2S;
import jjk.logic.CharacterType;
import jjk.logic.Specs;
import jjk.logic.TechniqueKind;
import jjk.logic.TechniqueSpec;
import jjk.logic.Variant;
import jjk.technique.TechniqueRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Registro dos 8 payloads e handlers de servidor (teclas, slots, roda, olhos, config). */
public final class JJKNetwork {
    private JJKNetwork() {}

    private static final int ACTIONS = 8;
    private static final int CHARGE_THRESHOLD = 10;

    private static final class Hold {
        long start = -1;
        int mods;
        boolean consumed;
        boolean channel;
        String base = "";
        long lastAnim;
    }

    private static final Map<UUID, Hold[]> HOLDS = new HashMap<>();
    private static long tick;

    public static void init() {
        PayloadTypeRegistry.serverboundPlay().register(KeyActionC2S.TYPE, KeyActionC2S.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SetSlotC2S.TYPE, SetSlotC2S.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(UseDirectC2S.TYPE, UseDirectC2S.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SetEyeModeC2S.TYPE, SetEyeModeC2S.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ConfigC2S.TYPE, ConfigC2S.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ScreenFxS2C.TYPE, ScreenFxS2C.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(QuoteS2C.TYPE, QuoteS2C.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ConfigS2C.TYPE, ConfigS2C.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(KeyActionC2S.TYPE,
                (payload, context) -> run(context, "key_action", p -> onKey(p, payload)));
        ServerPlayNetworking.registerGlobalReceiver(SetSlotC2S.TYPE,
                (payload, context) -> run(context, "set_slot", p -> onSetSlot(p, payload)));
        ServerPlayNetworking.registerGlobalReceiver(UseDirectC2S.TYPE,
                (payload, context) -> run(context, "use_direct", p -> onUseDirect(p, payload)));
        ServerPlayNetworking.registerGlobalReceiver(SetEyeModeC2S.TYPE,
                (payload, context) -> run(context, "set_eye_mode", p -> onEyeMode(p, payload)));
        ServerPlayNetworking.registerGlobalReceiver(ConfigC2S.TYPE,
                (payload, context) -> run(context, "config", p -> onConfig(p, payload)));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            try {
                ServerPlayer p = handler.getPlayer();
                ServerPlayNetworking.send(p, new ConfigS2C(JJKConfig.toJson()));
                HOLDS.remove(p.getUUID());
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "falha ao enviar config no join", t);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            try {
                HOLDS.remove(handler.getPlayer().getUUID());
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "falha ao limpar teclas no disconnect", t);
            }
        });
    }

    private static void run(ServerPlayNetworking.Context context, String what, Consumer<ServerPlayer> body) {
        ServerPlayer player = context.player();
        MinecraftServer server = context.server();
        server.execute(() -> {
            try {
                if (player == null || player.isRemoved()) return;
                body.accept(player);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "handler de rede '" + what + "' falhou", t);
            }
        });
    }

    /** Re-envia a config atual a todos os jogadores (após /jjk config ou tela de config). */
    public static void broadcastConfig(MinecraftServer server) {
        if (server == null) return;
        ConfigS2C pkt = new ConfigS2C(JJKConfig.toJson());
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            try {
                ServerPlayNetworking.send(p, pkt);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "falha ao enviar config", t);
            }
        }
    }

    // ------------------------------------------------------------------ teclas
    private static Hold[] holds(ServerPlayer p) {
        Hold[] h = HOLDS.get(p.getUUID());
        if (h == null) {
            h = new Hold[ACTIONS];
            for (int i = 0; i < ACTIONS; i++) h[i] = new Hold();
            HOLDS.put(p.getUUID(), h);
        }
        return h;
    }

    private static boolean usable(ServerPlayer p, String id) {
        return id != null && Specs.exists(id) && JJKData.unlocked(p, id);
    }

    private static Variant modVariant(int mods, Map<Variant, String> vars) {
        if ((mods & JJKIds.MOD_SHIFT) != 0 && vars.containsKey(Variant.SHIFT)) return Variant.SHIFT;
        if ((mods & JJKIds.MOD_AIR) != 0 && vars.containsKey(Variant.AIR)) return Variant.AIR;
        if ((mods & JJKIds.MOD_SPRINT) != 0 && vars.containsKey(Variant.SPRINT)) return Variant.SPRINT;
        return Variant.BASE;
    }

    /** Usa a variante pedida; variante bloqueada → cai na base. */
    private static void fire(ServerPlayer p, String base, Variant variant, int held) {
        String id = Specs.resolve(base, variant);
        Variant v = variant;
        if (!id.equals(base) && !usable(p, id)) {
            id = base;
            v = Variant.BASE;
        }
        if (id.equals(base) && v != Variant.BASE) v = Variant.BASE;
        TechniqueRegistry.use(p, id, held, v);
    }

    private static void onKey(ServerPlayer p, KeyActionC2S pkt) {
        int a = pkt.action();
        if (a < 0 || a >= ACTIONS) return;
        Hold h = holds(p)[a];
        if (!p.isAlive() || p.isSpectator() || !JJKData.isJJK(p)) {
            h.start = -1;
            return;
        }
        if (pkt.pressed()) {
            if (h.start >= 0) release(p, a, h); // press duplicado: fecha o anterior
            h.start = tick;
            h.mods = pkt.mods();
            h.consumed = false;
            h.channel = false;
            h.base = "";
            h.lastAnim = tick;
            press(p, a, h);
        } else {
            if (h.start < 0) return;
            release(p, a, h);
        }
    }

    private static void press(ServerPlayer p, int a, Hold h) {
        CharacterType c = JJKData.character(p);
        boolean shift = (h.mods & JJKIds.MOD_SHIFT) != 0;
        switch (a) {
            case JJKIds.ACT_DOMAIN: {
                h.consumed = true;
                String base = Specs.domainOf(c);
                if (base == null || base.isEmpty()) return;
                fire(p, base, shift ? Variant.SHIFT : Variant.BASE, 0);
                return;
            }
            case JJKIds.ACT_REVERSE: {
                h.consumed = true;
                String id = c == CharacterType.SUKUNA && JJKData.unlocked(p, Specs.SUPERIOR_REVERSE)
                        ? Specs.SUPERIOR_REVERSE : Specs.REVERSE_TECHNIQUE;
                h.channel = TechniqueRegistry.startChannel(p, id);
                return;
            }
            case JJKIds.ACT_GUARD: {
                h.consumed = true;
                String id;
                if (c == CharacterType.GOJO) id = shift ? Specs.REINFORCEMENT : Specs.INFINITY;
                else id = shift ? Specs.TRUE_FORM : Specs.REINFORCEMENT;
                TechniqueRegistry.use(p, id, 0, Variant.BASE);
                return;
            }
            case JJKIds.ACT_LOADOUT: {
                h.consumed = true;
                int n = (JJKData.loadout(p) + 1) % 3;
                JJKData.setLoadout(p, n);
                if (p.level() instanceof ServerLevel sl) FX.sound(sl, p.position(), "ui_select", 0.6f, 1f + n * 0.1f);
                FX.actionbar(p, Component.translatable("msg.jjk.loadout", n + 1));
                return;
            }
            default:
                slotPress(p, a, h);
        }
    }

    private static void slotPress(ServerPlayer p, int slot, Hold h) {
        String base = JJKData.slot(p, JJKData.loadout(p), slot);
        TechniqueSpec spec = Specs.get(base);
        if (spec == null) {
            h.consumed = true;
            return;
        }
        h.base = base;
        Map<Variant, String> vars = Specs.variants(base);
        if (spec.kind() == TechniqueKind.CHANNEL) { // canal: começa no press, termina no release
            h.consumed = true;
            h.channel = TechniqueRegistry.startChannel(p, base);
            return;
        }
        boolean hasCharged = usable(p, vars.get(Variant.CHARGED));
        if (spec.kind() != TechniqueKind.CHARGE && !hasCharged) { // nada para carregar: dispara já (mais responsivo)
            h.consumed = true;
            fire(p, base, modVariant(h.mods, vars), 0);
            return;
        }
        if (spec.kind() == TechniqueKind.CHARGE && usable(p, base)) startCharging(p, h);
    }

    private static void startCharging(ServerPlayer p, Hold h) {
        if (JJKData.flag(p, JJKIds.FLAG_PARALYZED) || JJKData.flag(p, JJKIds.FLAG_EXHAUSTED)) return;
        JJKData.setFlag(p, JJKIds.FLAG_CHARGING, true);
        JJKData.playAnim(p, JJKIds.ANIM_CHARGE);
        h.lastAnim = tick;
    }

    private static void release(ServerPlayer p, int a, Hold h) {
        int held = (int) Math.max(0, Math.min(Integer.MAX_VALUE, tick - h.start));
        h.start = -1;
        if (a <= JJKIds.ACT_SLOT_4 && JJKData.flag(p, JJKIds.FLAG_CHARGING)) JJKData.setFlag(p, JJKIds.FLAG_CHARGING, false);
        if (h.channel) {
            h.channel = false;
            TechniqueRegistry.stopChannel(p);
            return;
        }
        if (h.consumed || a > JJKIds.ACT_SLOT_4 || h.base.isEmpty()) return;
        TechniqueSpec spec = Specs.get(h.base);
        if (spec == null) return;
        Map<Variant, String> vars = Specs.variants(h.base);
        Variant v;
        if (held >= CHARGE_THRESHOLD) {
            if (vars.containsKey(Variant.CHARGED)) {
                v = Variant.CHARGED;
            } else {
                // base CHARGE sem variante CHARGED: segurar + modificador vale se a variante também for de carga
                v = modVariant(h.mods, vars);
                TechniqueSpec vs = Specs.get(Specs.resolve(h.base, v));
                if (v != Variant.BASE && (vs == null || vs.kind() != TechniqueKind.CHARGE)) v = Variant.BASE;
            }
        } else {
            v = modVariant(h.mods, vars);
            if (v == Variant.BASE && spec.kind() == TechniqueKind.CHARGE && vars.containsKey(Variant.TAP)) v = Variant.TAP;
        }
        fire(p, h.base, v, held);
    }

    /** JJKEvents: avança os holds (canal da variante CHARGED aos 10 ticks, animação de carga). */
    static void tick(MinecraftServer server) {
        tick++;
        if (HOLDS.isEmpty()) return;
        for (Iterator<Map.Entry<UUID, Hold[]>> it = HOLDS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Hold[]> en = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            if (p == null) {
                it.remove();
                continue;
            }
            try {
                tickHolds(p, en.getValue());
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "tick de teclas falhou", t);
            }
        }
    }

    private static void tickHolds(ServerPlayer p, Hold[] holds) {
        for (int a = 0; a < ACTIONS; a++) {
            Hold h = holds[a];
            if (h.start < 0) continue;
            if (!p.isAlive() || !JJKData.isJJK(p)) { // morreu segurando: solta sem disparar
                h.start = -1;
                if (h.channel) TechniqueRegistry.stopChannel(p);
                h.channel = false;
                if (JJKData.flag(p, JJKIds.FLAG_CHARGING)) JJKData.setFlag(p, JJKIds.FLAG_CHARGING, false);
                continue;
            }
            if (h.channel && TechniqueRegistry.channeling(p) == null) h.channel = false; // canal acabou sozinho
            if (a > JJKIds.ACT_SLOT_4 || h.consumed || h.base.isEmpty()) continue;
            long held = tick - h.start;
            if (held == CHARGE_THRESHOLD) {
                String charged = Specs.variants(h.base).get(Variant.CHARGED);
                TechniqueSpec cs = Specs.get(charged);
                if (cs != null && usable(p, charged)) {
                    if (cs.kind() == TechniqueKind.CHANNEL) {
                        h.consumed = true;
                        h.channel = TechniqueRegistry.startChannel(p, charged);
                        continue;
                    }
                    if (!JJKData.flag(p, JJKIds.FLAG_CHARGING)) startCharging(p, h);
                }
            }
            if (JJKData.flag(p, JJKIds.FLAG_CHARGING) && tick - h.lastAnim >= JJKIds.ANIM_TICKS[JJKIds.ANIM_CHARGE]) {
                JJKData.playAnim(p, JJKIds.ANIM_CHARGE);
                h.lastAnim = tick;
            }
        }
    }

    // ------------------------------------------------------------------ slots / roda / olhos / config
    private static void onSetSlot(ServerPlayer p, SetSlotC2S pkt) {
        if (!JJKData.isJJK(p)) return;
        if (pkt.loadout() < 0 || pkt.loadout() > 2 || pkt.slot() < 0 || pkt.slot() > 3) return;
        String id = pkt.technique() == null ? "" : pkt.technique();
        if (!id.isEmpty()) {
            TechniqueSpec spec = Specs.get(id);
            if (spec == null || spec.kind() == TechniqueKind.PASSIVE) return;
            if (!JJKData.unlocked(p, id)) {
                FX.actionbar(p, Component.translatable("msg.jjk.locked"));
                return;
            }
        }
        JJKData.setSlot(p, pkt.loadout(), pkt.slot(), id);
        if (p.level() instanceof ServerLevel sl) FX.sound(sl, p.position(), "ui_select", 0.5f, 1.2f);
    }

    private static void onUseDirect(ServerPlayer p, UseDirectC2S pkt) {
        if (!p.isAlive() || p.isSpectator() || !JJKData.isJJK(p)) return;
        TechniqueSpec spec = Specs.get(pkt.technique());
        if (spec == null || spec.kind() == TechniqueKind.PASSIVE) return;
        int held = spec.kind() == TechniqueKind.CHARGE ? 20 : 0; // roda: meia carga
        TechniqueRegistry.use(p, spec.id(), held, Variant.BASE);
    }

    private static void onEyeMode(ServerPlayer p, SetEyeModeC2S pkt) {
        if (JJKData.character(p) != CharacterType.GOJO) return;
        int mode = Math.max(JJKIds.EYE_BLINDFOLD, Math.min(JJKIds.EYE_UNCOVERED, pkt.mode()));
        JJKData.setEyeMode(p, mode);
    }

    private static boolean isOp(ServerPlayer p) {
        try {
            return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(p.createCommandSourceStack());
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "falha ao checar permissão", t);
            return false;
        }
    }

    private static void onConfig(ServerPlayer p, ConfigC2S pkt) {
        MinecraftServer server = p.level().getServer();
        if (!isOp(p)) {
            FX.actionbar(p, Component.translatable("msg.jjk.no_permission"));
            ServerPlayNetworking.send(p, new ConfigS2C(JJKConfig.toJson())); // desfaz a mudança local do cliente
            return;
        }
        JJKConfig.fromJson(pkt.json());
        JJKConfig.save();
        broadcastConfig(server);
    }
}
