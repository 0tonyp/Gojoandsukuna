package jjk.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Map;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.client.hud.JJKHud;
import jjk.client.screen.StatusScreen;
import jjk.client.screen.TechniqueWheelScreen;
import jjk.core.JJKData;
import jjk.core.net.KeyActionC2S;
import jjk.logic.Specs;
import jjk.logic.TechniqueKind;
import jjk.logic.TechniqueSpec;
import jjk.logic.Variant;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

/** Teclas do mod: registro, bordas press/release → KeyActionC2S, trava de input quando paralisado. */
public final class JJKKeys {
    private JJKKeys() {}

    /** ticks de hold a partir dos quais a técnica sai "carregada" (igual ao servidor). */
    public static final int CHARGED_TICKS = 10;
    public static final int MAX_CHARGE_TICKS = 40;
    private static final int ACTIONS = 8;

    public static KeyMapping SLOT_1, SLOT_2, SLOT_3, SLOT_4, LOADOUT, DOMAIN, REVERSE, GUARD, WHEEL, STATUS;

    /** índice = JJKIds.ACT_* */
    private static final KeyMapping[] ACTION_KEYS = new KeyMapping[ACTIONS];
    private static final boolean[] WAS_DOWN = new boolean[ACTIONS];
    private static final long[] PRESS_TICK = new long[ACTIONS];
    private static long clientTicks;

    public static void init() {
        KeyMapping.Category category = KeyMapping.Category.register(JJKIds.KEY_CATEGORY);
        SLOT_1 = reg(JJKIds.KEY_SLOT_1, GLFW.GLFW_KEY_R, category);
        SLOT_2 = reg(JJKIds.KEY_SLOT_2, GLFW.GLFW_KEY_F, category);
        SLOT_3 = reg(JJKIds.KEY_SLOT_3, GLFW.GLFW_KEY_G, category);
        SLOT_4 = reg(JJKIds.KEY_SLOT_4, GLFW.GLFW_KEY_V, category);
        LOADOUT = reg(JJKIds.KEY_LOADOUT, GLFW.GLFW_KEY_Z, category);
        DOMAIN = reg(JJKIds.KEY_DOMAIN, GLFW.GLFW_KEY_X, category);
        REVERSE = reg(JJKIds.KEY_REVERSE, GLFW.GLFW_KEY_C, category);
        GUARD = reg(JJKIds.KEY_GUARD, GLFW.GLFW_KEY_B, category);
        WHEEL = reg(JJKIds.KEY_WHEEL, GLFW.GLFW_KEY_H, category);
        STATUS = reg(JJKIds.KEY_STATUS, GLFW.GLFW_KEY_J, category);

        ACTION_KEYS[JJKIds.ACT_SLOT_1] = SLOT_1;
        ACTION_KEYS[JJKIds.ACT_SLOT_2] = SLOT_2;
        ACTION_KEYS[JJKIds.ACT_SLOT_3] = SLOT_3;
        ACTION_KEYS[JJKIds.ACT_SLOT_4] = SLOT_4;
        ACTION_KEYS[JJKIds.ACT_DOMAIN] = DOMAIN;
        ACTION_KEYS[JJKIds.ACT_REVERSE] = REVERSE;
        ACTION_KEYS[JJKIds.ACT_GUARD] = GUARD;
        ACTION_KEYS[JJKIds.ACT_LOADOUT] = LOADOUT;

        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            try {
                startTick(mc);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro no tick de teclas (inicio)", t);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            try {
                endTick(mc);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro no tick de teclas", t);
            }
        });
    }

    private static KeyMapping reg(String name, int glfwKey, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYBOARD, glfwKey, category));
    }

    // ------------------------------------------------------------------ consulta (HUD / telas)
    /** KeyMapping do slot 0..3. */
    public static KeyMapping slotKey(int slot) {
        return slot >= 0 && slot < 4 ? ACTION_KEYS[slot] : null;
    }

    /** Ticks segurando a ação (JJKIds.ACT_*), ou -1 se solta. */
    public static int heldTicks(int action) {
        if (action < 0 || action >= ACTIONS || !WAS_DOWN[action]) return -1;
        return (int) Math.min(Integer.MAX_VALUE, clientTicks - PRESS_TICK[action]);
    }

    /** Slot (0..3) que está sendo segurado há mais tempo, ou -1. */
    public static int heldSlot() {
        int best = -1;
        int bestTicks = -1;
        for (int i = 0; i < 4; i++) {
            int t = heldTicks(i);
            if (t > bestTicks) {
                bestTicks = t;
                best = i;
            }
        }
        return best;
    }

    /** Nome curto da tecla configurada (ex.: "R"), para desenhar no HUD. */
    public static String keyLabel(KeyMapping key) {
        if (key == null) return "?";
        String s = key.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT);
        return s.length() > 3 ? s.substring(0, 3) : s;
    }

    public static int mods(LivingEntity p) {
        int m = 0;
        if (p.isShiftKeyDown()) m |= JJKIds.MOD_SHIFT;
        if (!p.onGround()) m |= JJKIds.MOD_AIR;
        if (p.isSprinting()) m |= JJKIds.MOD_SPRINT;
        return m;
    }

    /**
     * Variante que o servidor vai resolver (CONTRATO §3): hold ≥ 10 → CHARGED; senão Shift → SHIFT; ar → AIR;
     * correndo → SPRINT; base CHARGE em toque → TAP. Variante inexistente/bloqueada → BASE.
     */
    public static Variant predictVariant(LivingEntity p, String baseId, int heldTicks, int mods) {
        TechniqueSpec base = Specs.get(baseId);
        if (base == null) return Variant.BASE;
        Map<Variant, String> vs = Specs.variants(baseId);
        Variant v = Variant.BASE;
        if (heldTicks >= CHARGED_TICKS) {
            if (vs.containsKey(Variant.CHARGED)) v = Variant.CHARGED;
        } else if ((mods & JJKIds.MOD_SHIFT) != 0 && vs.containsKey(Variant.SHIFT)) {
            v = Variant.SHIFT;
        } else if ((mods & JJKIds.MOD_AIR) != 0 && vs.containsKey(Variant.AIR)) {
            v = Variant.AIR;
        } else if ((mods & JJKIds.MOD_SPRINT) != 0 && vs.containsKey(Variant.SPRINT)) {
            v = Variant.SPRINT;
        } else if (base.kind() == TechniqueKind.CHARGE && vs.containsKey(Variant.TAP)) {
            v = Variant.TAP;
        }
        if (v != Variant.BASE) {
            String target = vs.get(v);
            if (target == null || !Specs.exists(target) || !JJKData.unlocked(p, target)) v = Variant.BASE;
        }
        return v;
    }

    // ------------------------------------------------------------------ tick
    private static boolean paralyzed(LocalPlayer p) {
        return JJKData.isJJK(p) && JJKData.flag(p, JJKIds.FLAG_PARALYZED);
    }

    private static void startTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p != null && mc.level != null && paralyzed(p)) lockInput(mc);
    }

    private static void endTick(Minecraft mc) {
        clientTicks++;
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            java.util.Arrays.fill(WAS_DOWN, false);
            drain(WHEEL);
            drain(STATUS);
            return;
        }
        boolean jjk = JJKData.isJJK(p);
        boolean locked = jjk && JJKData.flag(p, JJKIds.FLAG_PARALYZED);
        if (locked) lockInput(mc);

        boolean openWheel = false;
        boolean openStatus = false;
        while (WHEEL.consumeClick()) openWheel = true;
        while (STATUS.consumeClick()) openStatus = true;
        if (mc.gui.screen() == null && !locked) {
            if (openWheel && jjk) mc.gui.setScreen(new TechniqueWheelScreen());
            else if (openStatus) mc.gui.setScreen(new StatusScreen());
        }

        int mods = mods(p);
        for (int a = 0; a < ACTIONS; a++) {
            KeyMapping key = ACTION_KEYS[a];
            drain(key);
            if (!jjk) {
                WAS_DOWN[a] = false; // sem personagem: nunca envia nada
                continue;
            }
            boolean down = key.isDown() && !locked;
            if (down == WAS_DOWN[a]) continue;
            int held = heldTicks(a);
            WAS_DOWN[a] = down;
            if (down) PRESS_TICK[a] = clientTicks;
            send(a, down, mods);
            if (!down && a < 4) JJKHud.onSlotReleased(a, Math.max(0, held), mods);
        }
    }

    private static void drain(KeyMapping key) {
        if (key == null) return;
        while (key.consumeClick()) { /* descarta cliques acumulados */ }
    }

    private static void send(int action, boolean pressed, int mods) {
        try {
            if (ClientPlayNetworking.canSend(KeyActionC2S.TYPE)) {
                ClientPlayNetworking.send(new KeyActionC2S(action, pressed, mods));
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "falha ao enviar tecla " + action, t);
        }
    }

    /** Preso no Vazio Infinito: solta movimento/pulo/ataque/uso a cada tick. */
    private static void lockInput(Minecraft mc) {
        Options o = mc.options;
        KeyMapping[] keys = {o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keySprint, o.keyShift,
                o.keyAttack, o.keyUse, o.keyPickItem, o.keyDrop, o.keySwapOffhand};
        for (KeyMapping k : keys) {
            if (k == null) continue;
            k.setDown(false);
            while (k.consumeClick()) { /* descarta */ }
        }
    }
}
