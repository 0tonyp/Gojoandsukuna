package jjk.client.screen;

import java.util.ArrayList;
import java.util.List;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.client.hud.Draw;
import jjk.client.hud.JJKHud;
import jjk.core.JJKData;
import jjk.core.net.SetEyeModeC2S;
import jjk.logic.CharacterType;
import jjk.logic.FingerProgression;
import jjk.logic.Specs;
import jjk.logic.TechniqueSpec;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Tela de status (J): personagem, energia, dedos e marcos, marcas, estatísticas, modos de olho, config. */
public final class StatusScreen extends Screen {
    private static final String[] STATS = {JJKIds.STAT_BLACK_FLASH, JJKIds.STAT_KILLS, JJKIds.STAT_DOMAINS,
            JJKIds.STAT_CLASH_WINS, JJKIds.STAT_TECHNIQUES, JJKIds.STAT_DAMAGE};
    private static final int PW = 300, PH = 196;
    private int left, top;

    public StatusScreen() {
        super(Component.translatable("gui.jjk.status.title"));
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        super.init();
        left = (this.width - PW) / 2;
        top = Math.max(4, (this.height - PH - 26) / 2);
        LocalPlayer p = Minecraft.getInstance().player;
        int by = Math.min(this.height - 24, top + PH + 4);
        boolean gojo = p != null && JJKData.character(p) == CharacterType.GOJO;
        if (gojo) {
            int bw = 62;
            String[] keys = {"gui.jjk.status.eye.blindfold", "gui.jjk.status.eye.glasses", "gui.jjk.status.eye.uncovered"};
            int[] modes = {JJKIds.EYE_BLINDFOLD, JJKIds.EYE_GLASSES, JJKIds.EYE_UNCOVERED};
            for (int i = 0; i < 3; i++) {
                final int mode = modes[i];
                this.addRenderableWidget(Button.builder(Component.translatable(keys[i]), b -> setEye(mode))
                        .bounds(left + i * (bw + 2), by, bw, 20).build());
            }
        }
        this.addRenderableWidget(Button.builder(Component.translatable("gui.jjk.status.config"),
                b -> Minecraft.getInstance().gui.setScreen(new ConfigScreen(this)))
                .bounds(left + PW - 100, by, 100, 20).build());
    }

    private void setEye(int mode) {
        try {
            ClientPlayNetworking.send(new SetEyeModeC2S(mode));
            TechniqueWheelScreen.playUi("ui_select", 1f);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "falha ao trocar modo de olho", t);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        try {
            draw(g, mouseX, mouseY);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro ao desenhar a tela de status", t);
            this.onClose();
        }
    }

    private void draw(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        Font font = this.font;
        CharacterType ch = JJKData.character(p);
        int accent = JJKHud.accent(ch);
        Draw.frame(g, left, top, PW, PH, 6, Draw.argb(255, ch == CharacterType.NONE ? 0x6A7280 : accent), 0xF0080A10);
        Draw.textCentered(g, font, this.title, left + PW / 2, top + 6, 0xFFFFFFFF, true);
        Draw.fill(g, left + 8, top + 17, left + PW - 8, top + 18, Draw.argb(140, accent));

        if (ch == CharacterType.NONE || ch == CharacterType.GENERAL) {
            Draw.wrapped(g, font, Component.translatable("gui.jjk.status.none"), left + 12, top + 30, PW - 24, 0xFFC8D2E6);
            return;
        }
        boolean gojo = ch == CharacterType.GOJO;
        int x = left + 10;
        int y = top + 24;

        // retrato + nome + energia
        Draw.frame(g, x, y, 36, 36, 5, Draw.argb(255, accent), 0xFF05070C);
        Draw.tex(g, gojo ? JJKIds.TEX_PORTRAIT_GOJO : JJKIds.TEX_PORTRAIT_SUKUNA, x + 2, y + 2, 32, 32, 32, 32);
        int tx = x + 42;
        Draw.text(g, font, Component.translatable(gojo ? "gui.jjk.character.gojo" : "gui.jjk.character.sukuna"), tx, y + 1,
                Draw.argb(255, Draw.lerp(accent, 0xFFFFFF, 0.35f)), true);
        Draw.text(g, font, Component.translatable(gojo ? "gui.jjk.character.gojo.title" : "gui.jjk.character.sukuna.title"), tx, y + 12,
                0xFF9AA4B8, false);
        float energy = JJKData.energy(p);
        float max = Math.max(1f, JJKData.maxEnergy(p));
        int bw = PW - 20 - 42;
        Draw.fill(g, tx - 1, y + 24, tx + bw + 1, y + 34, Draw.argb(255, Draw.scale(accent, 0.6f)));
        Draw.fill(g, tx, y + 25, tx + bw, y + 33, 0xFF05070C);
        Draw.hgrad(g, tx, y + 25, Math.round(bw * Draw.clamp01(energy / max)), 8,
                Draw.argb(255, gojo ? 0x12B4F2 : 0xE8142F), Draw.argb(255, gojo ? 0xFFFFFF : 0x3A0410));
        Draw.textCentered(g, font, Component.translatable("gui.jjk.status.energy", (int) energy, (int) max), tx + bw / 2, y + 25,
                0xFFFFFFFF, true);
        y += 44;

        List<TechniqueSpec> hoverList = null;
        int hoverFinger = -1;
        if (gojo) {
            int mode = JJKData.eyeMode(p);
            String modeKey = mode == JJKIds.EYE_GLASSES ? "gui.jjk.status.eye.glasses"
                    : mode == JJKIds.EYE_UNCOVERED ? "gui.jjk.status.eye.uncovered" : "gui.jjk.status.eye.blindfold";
            Draw.text(g, font, Component.translatable("gui.jjk.status.eye", Component.translatable(modeKey)), x, y, 0xFFFFFFFF, false);
            y += 11;
            y += Draw.wrapped(g, font, Component.translatable("gui.jjk.status.six_eyes"), x, y, PW - 20, 0xFF8FE9FF);
            y += 4;
        } else {
            int fingers = JJKData.fingers(p);
            Draw.tex(g, JJKIds.TEX_FINGER_ICON, x, y - 3, 12, 12, 16, 16);
            Draw.text(g, font, Component.translatable("gui.jjk.status.fingers", fingers), x + 15, y, 0xFFFFFFFF, false);
            int stage = FingerProgression.marksStage(fingers);
            Component marks = Component.translatable("gui.jjk.status.marks", stage, Component.translatable("gui.jjk.status.marks." + stage));
            Draw.text(g, font, marks, left + PW - 10 - Draw.width(font, marks), y, 0xFFFF8A9A, false);
            y += 13;
            // 20 marcadores de dedo, com losango nos marcos que liberam técnicas
            int mw = 11, gap = 3;
            int startX = left + (PW - (20 * mw + 19 * gap)) / 2;
            for (int i = 1; i <= 20; i++) {
                int mx = startX + (i - 1) * (mw + gap);
                boolean have = i <= fingers;
                List<TechniqueSpec> unlocks = unlocksAt(i);
                boolean milestone = !unlocks.isEmpty();
                int border = have ? (milestone ? 0xFFC83C : 0xFF5A6E) : (milestone ? 0x7A6420 : 0x3A2028);
                Draw.frame(g, mx, y, mw, 14, 2, Draw.argb(255, border), have ? 0xFFB01028 : 0xFF14060A);
                if (have) Draw.fill(g, mx + 2, y + 2, mx + mw - 2, y + 4, 0x60FFFFFF);
                Draw.textScaledCentered(g, font, String.valueOf(i), mx + mw / 2f, y + 5, 0.5f, have ? 0xFFFFFFFF : 0xFF8A7078, false);
                if (milestone) {
                    int dc = Draw.argb(255, have ? 0xFFD75A : 0x7A6420);
                    int dx = mx + mw / 2;
                    Draw.fill(g, dx, y + 16, dx + 1, y + 17, dc);
                    Draw.fill(g, dx - 1, y + 17, dx + 2, y + 18, dc);
                    Draw.fill(g, dx, y + 18, dx + 1, y + 19, dc);
                }
                if (mouseX >= mx && mouseX < mx + mw && mouseY >= y && mouseY < y + 20 && milestone) {
                    hoverList = unlocks;
                    hoverFinger = i;
                }
            }
            y += 24;
            Draw.textScaled(g, font, Component.translatable("gui.jjk.status.milestone_hint").getString(), x, y, 0.75f, 0xFF8A94A8, false);
            y += 10;
        }

        // estatísticas (2 colunas)
        Draw.text(g, font, Component.translatable("gui.jjk.status.stats"), x, y, Draw.argb(255, Draw.lerp(accent, 0xFFFFFF, 0.4f)), true);
        y += 12;
        int colW = (PW - 20) / 2;
        for (int i = 0; i < STATS.length; i++) {
            int sx = x + (i % 2) * colW;
            int sy = y + (i / 2) * 11;
            Component label = Component.translatable("gui.jjk.stat." + STATS[i]);
            String value = String.valueOf(JJKData.stat(p, STATS[i]));
            Draw.text(g, font, label, sx, sy, 0xFFB8C4D8, false);
            Draw.text(g, font, value, sx + colW - 10 - font.width(value), sy, 0xFFFFFFFF, false);
        }

        if (hoverList != null) {
            int tw = Draw.width(font, Component.translatable("gui.jjk.status.unlocks_at", hoverFinger));
            for (TechniqueSpec s : hoverList) tw = Math.max(tw, Draw.width(font, Component.translatable(s.nameKey())) + 8);
            int th = 14 + hoverList.size() * 10;
            int hx = Math.max(2, Math.min(mouseX + 8, this.width - tw - 12));
            int hy = Math.max(2, mouseY - th - 4);
            Draw.frame(g, hx, hy, tw + 10, th, 3, 0xFFFFC83C, 0xF8080A10);
            Draw.text(g, font, Component.translatable("gui.jjk.status.unlocks_at", hoverFinger), hx + 5, hy + 4, 0xFFFFD75A, false);
            int ly = hy + 14;
            for (TechniqueSpec s : hoverList) {
                Draw.text(g, font, Component.literal("• ").append(Component.translatable(s.nameKey())), hx + 5, ly, 0xFFFFFFFF, false);
                ly += 10;
            }
        }
    }

    /** Técnicas do Sukuna liberadas exatamente com {@code fingers} dedos (a partir de Specs). */
    private static List<TechniqueSpec> unlocksAt(int fingers) {
        List<TechniqueSpec> out = new ArrayList<>();
        for (TechniqueSpec s : Specs.of(CharacterType.SUKUNA)) {
            if (s.fingers() == fingers) out.add(s);
        }
        return out;
    }
}
