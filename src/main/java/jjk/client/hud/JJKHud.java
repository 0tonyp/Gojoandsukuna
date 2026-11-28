package jjk.client.hud;

import java.util.Locale;
import java.util.Optional;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.client.input.JJKKeys;
import jjk.core.JJKAttachments;
import jjk.core.JJKConfig;
import jjk.core.JJKData;
import jjk.logic.CharacterType;
import jjk.logic.EnergyMath;
import jjk.logic.Specs;
import jjk.logic.TechniqueKind;
import jjk.logic.TechniqueSpec;
import jjk.logic.Variant;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** HUD próprio do mod, todo desenhado por código (barras, slots, cooldown radial, status, alvo, falas). */
public final class JJKHud {
    private JJKHud() {}

    public static final int CYAN = 0x4FE3FF;
    public static final int CRIMSON = 0xD4122E;
    private static final int SLOT = 22, SLOT_GAP = 4;

    private static final int[] STATUS_FLAGS = {
            JJKIds.FLAG_INFINITY, JJKIds.FLAG_ZONE, JJKIds.FLAG_DOMAIN, JJKIds.FLAG_REINFORCE, JJKIds.FLAG_AMPLIFICATION,
            JJKIds.FLAG_SIMPLE_DOMAIN, JJKIds.FLAG_LEVITATION, JJKIds.FLAG_AWAKENED, JJKIds.FLAG_TRUE_FORM,
            JJKIds.FLAG_EXHAUSTED, JJKIds.FLAG_SURGE, JJKIds.FLAG_PARALYZED};

    private static Component flashText;
    private static int flashColor = 0xFFFFFF;
    private static long flashStartMs;
    private static final long FLASH_MS = 2200L;
    private static int lastLoadout = -1;
    private static long zoneStartTick = -1L;
    private static LivingEntity target;
    private static long targetCheckTick = -1L;
    private static boolean errorLogged;

    public static void init() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, JJKIds.id("hud"),
                (GuiGraphicsExtractor g, DeltaTracker delta) -> {
                    try {
                        render(g, delta);
                    } catch (Throwable t) {
                        if (!errorLogged) {
                            errorLogged = true;
                            JJKMod.LOGGER.error(JJKIds.LOG + "erro ao desenhar o HUD (logado uma vez)", t);
                        }
                    }
                });
    }

    // ------------------------------------------------------------------ eventos vindos das teclas
    /** Chamado por JJKKeys quando uma tecla de slot é solta: mostra o nome da técnica que saiu. */
    public static void onSlotReleased(int slot, int heldTicks, int mods) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        String base = JJKData.slot(p, JJKData.loadout(p), slot);
        TechniqueSpec spec = Specs.get(base);
        if (spec == null) return;
        Variant v = JJKKeys.predictVariant(p, base, heldTicks, mods);
        TechniqueSpec out = Specs.get(Specs.resolve(base, v));
        if (out == null) out = spec;
        flash(Component.translatable(out.nameKey()), accent(JJKData.character(p)));
    }

    public static void flash(Component text, int rgb) {
        flashText = text;
        flashColor = rgb;
        flashStartMs = System.currentTimeMillis();
    }

    public static int accent(CharacterType c) {
        return c == CharacterType.SUKUNA ? CRIMSON : CYAN;
    }

    /** Seis Olhos: custo reduzido para o Gojo (mesma regra usada no HUD e nas telas). */
    public static boolean sixEyes(LivingEntity e) {
        return JJKData.character(e) == CharacterType.GOJO;
    }

    public static float costOf(LivingEntity e, TechniqueSpec spec) {
        return EnergyMath.effectiveCost(spec, sixEyes(e), JJKData.flag(e, JJKIds.FLAG_ZONE), JJKData.flag(e, JJKIds.FLAG_AWAKENED));
    }

    public static int cooldownOf(LivingEntity e, TechniqueSpec spec) {
        return EnergyMath.effectiveCooldown(spec, JJKConfig.cooldownMultiplier, JJKData.flag(e, JJKIds.FLAG_ZONE));
    }

    // ------------------------------------------------------------------ render
    private static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gui.hud.isHidden()) return;
        Font font = mc.font;
        int w = g.guiWidth();
        int h = g.guiHeight();
        boolean wide = w / 2 - 126 >= 104;

        QuoteOverlay.draw(g, font, w, wide ? h - 74 : h - 134);

        if (!JJKData.isJJK(p) || p.isSpectator()) {
            lastLoadout = -1;
            return;
        }
        CharacterType ch = JJKData.character(p);
        int accent = accent(ch);
        long gameTime = mc.level.getGameTime();
        float time = gameTime + delta.getGameTimeDeltaPartialTick(false);

        int panelBottom = wide ? h - 4 : h - 56;
        int barW = wide ? Math.min(120, w / 2 - 126 - 40) : 100;
        int slotsX = wide ? w / 2 + 91 + 30 : w / 2 - (4 * SLOT + 3 * SLOT_GAP) / 2;
        int slotsY = wide ? h - SLOT - 4 : h - 98;

        drawPanel(g, font, p, ch, accent, time, panelBottom, barW);
        drawStatus(g, font, p, gameTime, time, panelBottom);
        drawSlots(g, font, p, accent, time, slotsX, slotsY);
        drawChargeAndName(g, font, p, accent, time, slotsX, slotsY);
        if (ch == CharacterType.GOJO || JJKData.flag(p, JJKIds.FLAG_SENSE)) drawTarget(g, font, mc, p, gameTime, w, h);
    }

    // ------------------------------------------------------------------ painel: retrato + energia + domínio
    private static void drawPanel(GuiGraphicsExtractor g, Font font, LocalPlayer p, CharacterType ch, int accent,
                                  float time, int pb, int barW) {
        boolean gojo = ch == CharacterType.GOJO;
        boolean exhausted = JJKData.flag(p, JJKIds.FLAG_EXHAUSTED);
        boolean awakened = JJKData.flag(p, JJKIds.FLAG_AWAKENED);
        float pulse = 0.88f + 0.12f * (float) Math.sin(time * 0.12f);

        // retrato
        int px = 4, py = pb - 36;
        int border = exhausted ? Draw.lerp(0x802020, 0xFF4040, 0.5f + 0.5f * (float) Math.sin(time * 0.6f)) : Draw.scale(accent, pulse);
        Draw.frame(g, px, py, 36, 36, 5, Draw.argb(255, border), 0xE0080A10);
        Draw.tex(g, gojo ? JJKIds.TEX_PORTRAIT_GOJO : JJKIds.TEX_PORTRAIT_SUKUNA, px + 2, py + 2, 32, 32, 32, 32);
        if (awakened) Draw.chamfer(g, px + 2, py + 2, 32, 32, 4, Draw.argb(0.18f + 0.12f * (float) Math.sin(time * 0.4f), 0xFFFFFF));

        // energia
        float energy = JJKData.energy(p);
        float max = Math.max(1f, JJKData.maxEnergy(p));
        float frac = Draw.clamp01(energy / max);
        int bx = 46, by = pb - 26, bh = 11;
        Draw.textScaled(g, font, Component.translatable("gui.jjk.hud.energy").getString(), bx, pb - 36, 0.75f, Draw.argb(230, accent), true);
        String num = (int) energy + "/" + (int) max;
        int numColor = exhausted ? (((int) (time / 4f) & 1) == 0 ? 0xFF4040 : 0xFFB0B0) : 0xFFFFFF;
        Draw.textScaledRight(g, font, num, bx + barW, pb - 36, 0.75f, Draw.argb(255, numColor), true);

        Draw.frame(g, bx - 3, by - 2, barW + 6, bh + 4, 3, Draw.argb(255, Draw.scale(border, 0.8f)), 0xF005070C);
        int fillW = Math.round(barW * frac);
        boolean blink = ((int) (time / 4f) & 1) == 0;
        for (int i = 0; i < fillW; i += 2) {
            float t = i / (float) barW;
            float shimmer = 0.5f + 0.5f * (float) Math.sin(i * 0.2f - time * 0.28f);
            int c;
            if (exhausted) c = blink ? 0xFF2A2A : 0x6A0C0C;
            else if (gojo) c = Draw.lerp(0x12B4F2, 0xFFFFFF, t * 0.75f + shimmer * 0.3f);
            else c = Draw.lerp(0xE8142F, 0x14020A, t * 0.9f - shimmer * 0.22f + 0.1f);
            c = Draw.scale(c, pulse);
            int x1 = bx + i;
            int x2 = Math.min(x1 + 2, bx + fillW);
            Draw.vgrad(g, x1, by, x2, by + bh, Draw.argb(255, Draw.lerp(c, 0xFFFFFF, 0.28f)), Draw.argb(255, Draw.scale(c, 0.62f)));
        }
        if (fillW > 1) {
            // ponta brilhante + brilho pulsante
            int tip = exhausted ? 0xFF8080 : gojo ? 0xFFFFFF : 0xFF5A6E;
            Draw.fill(g, bx + fillW - 1, by, bx + fillW, by + bh, Draw.argb(0.7f + 0.3f * (float) Math.sin(time * 0.3f), tip));
            Draw.fill(g, bx, by, bx + fillW, by + 1, 0x50FFFFFF);
            Draw.fill(g, bx, by + bh - 1, bx + fillW, by + bh, 0x40000000);
        }
        for (int q = 1; q < 4; q++) { // marcações de 25%
            int qx = bx + barW * q / 4;
            Draw.fill(g, qx, by, qx + 1, by + 2, 0x90000000);
            Draw.fill(g, qx, by + bh - 2, qx + 1, by + bh, 0x90000000);
        }
        if (exhausted && blink) {
            Draw.textScaledCentered(g, font, Component.translatable("gui.jjk.hud.exhausted").getString(), bx + barW / 2f, by + 2.5f,
                    0.75f, 0xFFFFE0E0, true);
        }

        // medidor de domínio
        float meter = Draw.clamp01(JJKData.domainMeter(p) / 100f);
        int my = pb - 9, mh = 3;
        boolean ready = meter >= 0.999f;
        float mp = 0.5f + 0.5f * (float) Math.sin(time * 0.35f);
        int mBorder = ready ? Draw.lerp(accent, 0xFFFFFF, mp) : 0x30343C;
        Draw.fill(g, bx - 2, my - 1, bx + barW + 2, my + mh + 1, Draw.argb(255, mBorder));
        Draw.fill(g, bx - 1, my, bx + barW + 1, my + mh, 0xFF05070C);
        int mFill = Math.round(barW * meter);
        int m1 = gojo ? 0x7A4DFF : 0xFF7A1A;
        int m2 = gojo ? 0xE6DBFF : 0xFFE08A;
        if (ready) {
            Draw.hgrad(g, bx, my, mFill, mh, Draw.argb(255, Draw.lerp(m1, 0xFFFFFF, mp * 0.7f)), Draw.argb(255, Draw.lerp(m2, 0xFFFFFF, mp)));
            Draw.fill(g, bx - 3, my - 2, bx + barW + 3, my - 1, Draw.argb(mp * 0.6f, m2));
            Draw.fill(g, bx - 3, my + mh + 1, bx + barW + 3, my + mh + 2, Draw.argb(mp * 0.6f, m2));
            Component txt = Component.translatable("gui.jjk.hud.domain_ready", JJKKeys.keyLabel(JJKKeys.DOMAIN));
            Draw.text(g, font, txt, 5, pb - 68, Draw.argb(0.65f + 0.35f * mp, Draw.lerp(m2, 0xFFFFFF, mp)), true);
        } else {
            Draw.hgrad(g, bx, my, mFill, mh, Draw.argb(255, Draw.scale(m1, 0.8f)), Draw.argb(255, m1));
        }
    }

    // ------------------------------------------------------------------ status + dedos
    private static void drawStatus(GuiGraphicsExtractor g, Font font, LocalPlayer p, long gameTime, float time, int pb) {
        int x = 4;
        int y = pb - 56;
        if (JJKData.character(p) == CharacterType.SUKUNA) {
            int fingers = JJKData.fingers(p);
            String s = fingers + "/20";
            int fw = 16 + 2 + font.width(s) + 5;
            Draw.frame(g, x, y, fw, 18, 3, Draw.argb(255, fingers >= 20 ? 0xFFC83C : 0x7A1020), 0xD0080A10);
            Draw.tex(g, JJKIds.TEX_FINGER_ICON, x + 1, y + 1, 16, 16, 16, 16);
            Draw.text(g, font, s, x + 19, y + 5, fingers >= 20 ? 0xFFFFD75A : 0xFFFFFFFF, true);
            x += fw + 3;
        }
        boolean zone = JJKData.flag(p, JJKIds.FLAG_ZONE);
        if (zone) {
            if (zoneStartTick < 0) zoneStartTick = gameTime;
        } else {
            zoneStartTick = -1L;
        }
        for (int i = 0; i < JJKIds.STATUS_ICONS.length && i < STATUS_FLAGS.length; i++) {
            if (!JJKData.flag(p, STATUS_FLAGS[i])) continue;
            String name = JJKIds.STATUS_ICONS[i];
            boolean bad = STATUS_FLAGS[i] == JJKIds.FLAG_EXHAUSTED || STATUS_FLAGS[i] == JJKIds.FLAG_PARALYZED;
            float pulse = 0.5f + 0.5f * (float) Math.sin(time * 0.25f + i);
            int border = bad ? Draw.lerp(0x7A1010, 0xFF3030, pulse) : Draw.lerp(0x3A4658, 0xC8E6FF, pulse * 0.6f);
            Draw.frame(g, x, y, 18, 18, 3, Draw.argb(255, border), 0xD0080A10);
            Draw.tex(g, JJKIds.status(name), x + 1, y + 1, 16, 16, 16, 16);
            if (STATUS_FLAGS[i] == JJKIds.FLAG_ZONE && zoneStartTick >= 0) {
                // fim real da Zona vem do Vitals sincronizado (leitura sem escrita); senão, cronômetro local
                long left = p.getAttachedOrElse(JJKAttachments.VITALS, JJKAttachments.Vitals.DEFAULT).zoneUntil() - gameTime;
                if (left <= 0 || left > JJKData.ZONE_TICKS) left = JJKData.ZONE_TICKS - (gameTime - zoneStartTick);
                if (left > 0) {
                    Draw.textScaledCentered(g, font, ((left + 19) / 20) + "s", x + 9, y + 11, 0.75f, 0xFFFFF0A0, true);
                }
            }
            x += 20;
        }
    }

    // ------------------------------------------------------------------ slots do loadout
    private static void drawSlots(GuiGraphicsExtractor g, Font font, LocalPlayer p, int accent, float time, int x0, int y0) {
        int loadout = Math.max(0, Math.min(2, JJKData.loadout(p)));
        if (lastLoadout != -1 && lastLoadout != loadout) {
            flash(Component.translatable("gui.jjk.hud.loadout", loadout + 1), 0xFFFFFF);
        }
        lastLoadout = loadout;
        float energy = JJKData.energy(p);
        int held = JJKKeys.heldSlot();

        // indicador de loadout: 3 pinos + número
        int pipX = x0 - 8;
        for (int i = 0; i < 3; i++) {
            int py = y0 + 3 + i * 6;
            boolean on = i == loadout;
            Draw.fill(g, pipX, py, pipX + 5, py + 5, Draw.argb(255, on ? 0xFFFFFF : 0x20242C));
            Draw.fill(g, pipX + 1, py + 1, pipX + 4, py + 4, Draw.argb(255, on ? accent : 0x3A4050));
        }
        Draw.textScaledCentered(g, font, String.valueOf(loadout + 1), pipX + 2.5f, y0 - 5, 0.75f, Draw.argb(255, accent), true);

        for (int i = 0; i < 4; i++) {
            int x = x0 + i * (SLOT + SLOT_GAP);
            String id = JJKData.slot(p, loadout, i);
            TechniqueSpec spec = Specs.get(id);
            boolean isHeld = held == i;
            int border = isHeld ? Draw.lerp(accent, 0xFFFFFF, 0.5f + 0.5f * (float) Math.sin(time * 0.6f)) : Draw.scale(accent, 0.6f);
            Draw.frame(g, x, y0, SLOT, SLOT, 4, Draw.argb(255, border), 0xE0080A10);
            String keyLabel = JJKKeys.keyLabel(JJKKeys.slotKey(i));
            if (spec == null) {
                Draw.textScaledCentered(g, font, keyLabel, x + SLOT / 2f, y0 + 8, 0.75f, 0x80FFFFFF, false);
                continue;
            }
            boolean locked = !JJKData.unlocked(p, id);
            float cost = costOf(p, spec);
            boolean noEnergy = !locked && spec.kind() != TechniqueKind.PASSIVE && cost > energy;
            int left = JJKData.cooldownLeft(p, id);
            int tint = locked ? 0xFF505050 : noEnergy ? 0xFF6A6A78 : 0xFFFFFFFF;
            Draw.tex(g, JJKIds.icon(id), x + 2, y0 + 2, 18, 18, 32, 32, tint);
            if (noEnergy) Draw.chamfer(g, x + 1, y0 + 1, SLOT - 2, SLOT - 2, 3, 0x80200008);
            if (locked) {
                Draw.chamfer(g, x + 1, y0 + 1, SLOT - 2, SLOT - 2, 3, 0xA0000000);
                Draw.tex(g, JJKIds.TEX_LOCK, x + 5, y0 + 5, 12, 12, 16, 16);
            } else if (left > 0) {
                int total = Math.max(1, Math.max(left, cooldownOf(p, spec)));
                Draw.sector(g, x + 2, y0 + 2, 18, left / (float) total, 0xC0000000);
                String s = left >= 100 ? String.valueOf((left + 19) / 20) : String.format(Locale.ROOT, "%.1f", left / 20f);
                Draw.textScaledCentered(g, font, s, x + SLOT / 2f, y0 + 8, 0.75f, 0xFFFFFFFF, true);
            } else if (isHeld) {
                Draw.chamfer(g, x + 1, y0 + 1, SLOT - 2, SLOT - 2, 3, Draw.argb(0.2f + 0.1f * (float) Math.sin(time * 0.6f), 0xFFFFFF));
            }
            // letra da tecla (canto inferior direito)
            float kw = font.width(keyLabel) * 0.75f;
            Draw.fill(g, Math.round(x + SLOT - kw - 3), y0 + SLOT - 8, x + SLOT - 1, y0 + SLOT - 1, 0xC0000000);
            Draw.textScaledRight(g, font, keyLabel, x + SLOT - 2, y0 + SLOT - 7.5f, 0.75f, 0xFFFFFFFF, false);
        }
    }

    // ------------------------------------------------------------------ barra de carga + nome da técnica
    private static void drawChargeAndName(GuiGraphicsExtractor g, Font font, LocalPlayer p, int accent, float time, int x0, int y0) {
        int totalW = 4 * SLOT + 3 * SLOT_GAP;
        int cx = x0 + totalW / 2;
        int held = JJKKeys.heldSlot();
        if (held >= 0) {
            String base = JJKData.slot(p, Math.max(0, Math.min(2, JJKData.loadout(p))), held);
            TechniqueSpec spec = Specs.get(base);
            if (spec != null && spec.kind() != TechniqueKind.PASSIVE) {
                int ticks = Math.max(0, JJKKeys.heldTicks(held));
                float frac = Draw.clamp01(ticks / (float) JJKKeys.MAX_CHARGE_TICKS);
                boolean charged = ticks >= JJKKeys.CHARGED_TICKS;
                int bx = x0, by = y0 - 9, bh = 4;
                Draw.fill(g, bx - 1, by - 1, bx + totalW + 1, by + bh + 1, Draw.argb(255, charged ? 0xFFFFFF : Draw.scale(accent, 0.7f)));
                Draw.fill(g, bx, by, bx + totalW, by + bh, 0xFF05070C);
                int c1 = charged ? Draw.lerp(accent, 0xFFFFFF, 0.3f) : Draw.scale(accent, 0.75f);
                int c2 = charged ? 0xFFFFFF : accent;
                Draw.hgrad(g, bx, by, Math.round(totalW * frac), bh, Draw.argb(255, c1), Draw.argb(255, c2));
                // marco do "carregado" (10 de 40 ticks)
                int mx = bx + totalW * JJKKeys.CHARGED_TICKS / JJKKeys.MAX_CHARGE_TICKS;
                Draw.fill(g, mx, by - 2, mx + 1, by + bh + 2, charged ? 0xFFFFE070 : 0xFFFFFFFF);

                Variant v = JJKKeys.predictVariant(p, base, ticks, JJKKeys.mods(p));
                TechniqueSpec out = Specs.get(Specs.resolve(base, v));
                if (out == null) out = spec;
                String label = Component.translatable("gui.jjk.variant." + v.name().toLowerCase(Locale.ROOT)).getString()
                        + " » " + Component.translatable(out.nameKey()).getString();
                Draw.textScaledCentered(g, font, label, cx, by - 9, 0.75f, Draw.argb(255, charged ? 0xFFE070 : 0xFFFFFF), true);
                return;
            }
        }
        if (flashText != null) {
            long age = System.currentTimeMillis() - flashStartMs;
            if (age > FLASH_MS) {
                flashText = null;
            } else {
                float a = age < 120 ? age / 120f : age > FLASH_MS - 700 ? (FLASH_MS - age) / 700f : 1f;
                int tw = Draw.width(font, flashText);
                int ty = y0 - 13;
                Draw.chamfer(g, cx - tw / 2 - 5, ty - 2, tw + 10, 12, 3, Draw.argb(a * 0.55f, 0x05060A));
                Draw.textCentered(g, font, flashText, cx, ty, Draw.argb(a, Draw.lerp(flashColor, 0xFFFFFF, 0.35f)), true);
            }
        }
    }

    // ------------------------------------------------------------------ alvo na mira (Seis Olhos / Sentir Energia)
    private static void drawTarget(GuiGraphicsExtractor g, Font font, Minecraft mc, LocalPlayer p, long gameTime, int w, int h) {
        if (gameTime != targetCheckTick && (gameTime & 1L) == 0L || targetCheckTick < 0) {
            targetCheckTick = gameTime;
            target = findTarget(mc, p);
        }
        LivingEntity t = target;
        if (t == null || !t.isAlive() || t.isRemoved()) return;
        int x = w / 2 + 14;
        int y = h / 2 - 16;
        boolean cursed = JJKData.isJJK(t);
        int pw = 92;
        int ph = cursed ? 31 : 22;
        int tAccent = cursed ? accent(JJKData.character(t)) : 0x8A96A8;
        Draw.frame(g, x, y, pw, ph, 3, Draw.argb(220, tAccent), 0xC0080A10);
        String name = t.getDisplayName().getString();
        while (name.length() > 3 && font.width(name) * 0.75f > pw - 8) name = name.substring(0, name.length() - 1);
        Draw.textScaled(g, font, name, x + 4, y + 3, 0.75f, 0xFFFFFFFF, true);
        float hp = t.getHealth();
        float maxHp = Math.max(1f, t.getMaxHealth());
        int bw = pw - 8;
        Draw.fill(g, x + 4, y + 11, x + 4 + bw, y + 15, 0xFF200808);
        Draw.hgrad(g, x + 4, y + 11, Math.round(bw * Draw.clamp01(hp / maxHp)), 4, 0xFFB01818, 0xFFFF5050);
        Draw.textScaledRight(g, font, (int) Math.ceil(hp) + "/" + (int) maxHp, x + pw - 4, y + 16, 0.5f, 0xFFFFC0C0, false);
        if (cursed) {
            float e = JJKData.energy(t);
            float me = Math.max(1f, JJKData.maxEnergy(t));
            Draw.fill(g, x + 4, y + 22, x + 4 + bw, y + 25, 0xFF05070C);
            Draw.hgrad(g, x + 4, y + 22, Math.round(bw * Draw.clamp01(e / me)), 3, Draw.argb(255, Draw.scale(tAccent, 0.7f)), Draw.argb(255, tAccent));
            Draw.textScaledRight(g, font, Component.translatable("gui.jjk.hud.target_energy", (int) e, (int) me).getString(),
                    x + pw - 4, y + 26, 0.5f, Draw.argb(255, Draw.lerp(tAccent, 0xFFFFFF, 0.5f)), false);
        }
    }

    private static LivingEntity findTarget(Minecraft mc, LocalPlayer p) {
        if (mc.level == null) return null;
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getViewVector(1f);
        double range = 32.0;
        HitResult block = p.pick(range, 1f, false);
        if (block != null && block.getType() != HitResult.Type.MISS) {
            range = Math.min(range, block.getLocation().distanceTo(eye) + 0.3);
        }
        Vec3 end = eye.add(look.scale(range));
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity le) || e == p || !le.isAlive() || e.isInvisible()) continue;
            if (e.distanceToSqr(p) > 34.0 * 34.0) continue;
            Optional<Vec3> hit = e.getBoundingBox().inflate(0.3).clip(eye, end);
            if (hit.isPresent()) {
                double d = hit.get().distanceToSqr(eye);
                if (d < bestD) {
                    bestD = d;
                    best = le;
                }
            }
        }
        return best;
    }
}
