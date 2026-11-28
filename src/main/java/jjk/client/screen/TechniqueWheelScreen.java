package jjk.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.client.hud.Draw;
import jjk.client.hud.JJKHud;
import jjk.client.input.JJKKeys;
import jjk.core.JJKData;
import jjk.core.net.SetSlotC2S;
import jjk.core.net.UseDirectC2S;
import jjk.logic.CharacterType;
import jjk.logic.Specs;
import jjk.logic.TechniqueKind;
import jjk.logic.TechniqueSpec;
import jjk.logic.Variant;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;

/**
 * Roda de técnicas (H): anel interno = gerais, anel externo = do personagem.
 * Clique = usar direto; arrastar para um dos 12 quadros = equipar; botão direito num quadro = limpar.
 */
public final class TechniqueWheelScreen extends Screen {
    private static final int FRAME = 20, FRAME_GAP = 3, GROUP_GAP = 12;
    private static final int GROUP_W = 4 * FRAME + 3 * FRAME_GAP;
    private static final int STRIP_W = 3 * GROUP_W + 2 * GROUP_GAP;

    private static final class Node {
        final TechniqueSpec spec;
        final int x, y, size;

        Node(TechniqueSpec spec, int x, int y, int size) {
            this.spec = spec;
            this.x = x;
            this.y = y;
            this.size = size;
        }

        boolean over(double mx, double my) {
            return mx >= x - 1 && mx < x + size + 1 && my >= y - 1 && my < y + size + 1;
        }
    }

    private final List<Node> nodes = new ArrayList<>();
    private int cx, cy, outerR, innerR, stripX, stripY;
    private Node pressed;
    private double pressX, pressY;
    private boolean dragging;
    private boolean soundPlayed;
    private boolean wheelKeyReleased;
    private final long openedMs = System.currentTimeMillis();

    public TechniqueWheelScreen() {
        super(Component.translatable("gui.jjk.wheel.title"));
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        super.init();
        nodes.clear();
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        CharacterType ch = JJKData.character(p);
        int availH = this.height - 40 - 14;
        cx = Math.max(96, (int) (this.width * 0.36f));
        cy = 14 + availH / 2;
        outerR = Math.max(56, Math.min(availH / 2 - 12, 116));
        outerR = Math.min(outerR, cx - 14);
        innerR = Math.round(outerR * 0.56f);
        stripX = (this.width - STRIP_W) / 2;
        stripY = this.height - FRAME - 8;

        List<TechniqueSpec> general = Specs.of(CharacterType.GENERAL);
        List<TechniqueSpec> own = Specs.of(ch);
        place(general, innerR, -Math.PI / 2);
        place(own, outerR, -Math.PI / 2);

        if (!soundPlayed) {
            soundPlayed = true;
            playUi("ui_wheel", 1f);
        }
    }

    private void place(List<TechniqueSpec> list, int radius, double startAngle) {
        int n = list.size();
        if (n == 0) return;
        int size = Math.max(12, Math.min(20, (int) (2 * Math.PI * radius / n) - 3));
        for (int i = 0; i < n; i++) {
            double a = startAngle + i * (Math.PI * 2 / n);
            int x = cx + (int) Math.round(Math.cos(a) * radius) - size / 2;
            int y = cy + (int) Math.round(Math.sin(a) * radius) - size / 2;
            nodes.add(new Node(list.get(i), x, y, size));
        }
    }

    static void playUi(String sound, float pitch) {
        try {
            SoundEvent ev = jjk.registry.JJKSounds.get(sound);
            if (ev != null) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ev, pitch));
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "falha ao tocar som de UI " + sound, t);
        }
    }

    // ------------------------------------------------------------------ desenho
    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        // fundo próprio (sem blur vanilla): escurece o jogo + arte da roda
        float open = Draw.clamp01((System.currentTimeMillis() - openedMs) / 180f);
        // véu → arte da roda → véu: a arte fica escurecida sem "quadrado" visível em volta dela
        Draw.fill(g, 0, 0, this.width, this.height, Draw.argb(open * 0.45f, 0x020308));
        int s = Math.round((outerR * 2 + 52) * (0.9f + 0.1f * open));
        Draw.tex(g, JJKIds.TEX_WHEEL_BG, cx - s / 2, cy - s / 2, s, s, 256, 256);
        Draw.fill(g, 0, 0, this.width, this.height, Draw.argb(open * 0.42f, 0x020308));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        try {
            draw(g, mouseX, mouseY);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro ao desenhar a roda de técnicas", t);
            this.onClose();
        }
    }

    private void draw(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        Font font = this.font;
        CharacterType ch = JJKData.character(p);
        int accent = JJKHud.accent(ch);
        float time = (System.currentTimeMillis() - openedMs) / 50f;

        if (pressed != null && !dragging) {
            double dx = mouseX - pressX, dy = mouseY - pressY;
            if (dx * dx + dy * dy > 16) dragging = true;
        }

        // anéis decorativos
        Draw.dottedRing(g, cx, cy, innerR, 72, time * 0.01f, Draw.argb(120, 0xC8D2E6));
        Draw.dottedRing(g, cx, cy, outerR, 128, -time * 0.006f, Draw.argb(150, accent));
        Draw.dottedRing(g, cx, cy, outerR + 15, 160, time * 0.004f, Draw.argb(70, accent));

        // centro: retrato + energia
        Draw.frame(g, cx - 18, cy - 22, 36, 36, 5, Draw.argb(255, accent), 0xE0080A10);
        Draw.tex(g, ch == CharacterType.SUKUNA ? JJKIds.TEX_PORTRAIT_SUKUNA : JJKIds.TEX_PORTRAIT_GOJO, cx - 16, cy - 20, 32, 32, 32, 32);
        Draw.textScaledCentered(g, font, (int) JJKData.energy(p) + "/" + (int) JJKData.maxEnergy(p), cx, cy + 17, 0.75f, Draw.argb(255, accent), true);

        Draw.textCentered(g, font, this.title, cx, 4, 0xFFFFFFFF, true);

        Node hovered = null;
        for (Node n : nodes) {
            if (n.over(mouseX, mouseY)) hovered = n;
        }
        float energy = JJKData.energy(p);
        for (Node n : nodes) {
            TechniqueSpec s = n.spec;
            boolean locked = !JJKData.unlocked(p, s.id());
            boolean passive = s.kind() == TechniqueKind.PASSIVE;
            boolean hot = n == hovered && !dragging;
            int own = s.owner() == CharacterType.GENERAL ? 0xB4BECF : accent;
            int border = hot ? 0xFFFFFF : locked ? 0x40444C : passive ? Draw.scale(own, 0.55f) : own;
            int grow = hot ? 2 : 0;
            Draw.frame(g, n.x - 2 - grow, n.y - 2 - grow, n.size + 4 + grow * 2, n.size + 4 + grow * 2, 3,
                    Draw.argb(255, border), 0xE0080A10);
            boolean noEnergy = !locked && !passive && JJKHud.costOf(p, s) > energy;
            int tint = locked ? 0xFF4A4A4A : noEnergy ? 0xFF8A8A98 : 0xFFFFFFFF;
            Draw.tex(g, JJKIds.icon(s.id()), n.x - grow, n.y - grow, n.size + grow * 2, n.size + grow * 2, 32, 32, tint);
            if (locked) {
                Draw.fill(g, n.x, n.y, n.x + n.size, n.y + n.size, 0x90000000);
                int ls = Math.min(12, n.size - 2);
                Draw.tex(g, JJKIds.TEX_LOCK, n.x + (n.size - ls) / 2, n.y + (n.size - ls) / 2, ls, ls, 16, 16);
            } else {
                int left = JJKData.cooldownLeft(p, s.id());
                if (left > 0) {
                    int total = Math.max(left, Math.max(1, JJKHud.cooldownOf(p, s)));
                    Draw.sector(g, n.x, n.y, n.size, left / (float) total, 0xB0000000);
                }
            }
        }

        drawStrip(g, font, p, accent, mouseX, mouseY);

        // dica de uso
        Draw.textScaledCentered(g, font, Component.translatable("gui.jjk.wheel.hint").getString(), this.width / 2f, stripY - 21, 0.75f,
                0xC0FFFFFF, true);

        if (dragging && pressed != null) {
            Draw.tex(g, JJKIds.icon(pressed.spec.id()), mouseX - 9, mouseY - 9, 18, 18, 32, 32, 0xD0FFFFFF);
        } else if (hovered != null) {
            drawPanel(g, font, p, hovered.spec, accent);
        } else {
            int slot = slotAt(mouseX, mouseY);
            if (slot >= 0) {
                TechniqueSpec s = Specs.get(JJKData.slot(p, slot / 4, slot % 4));
                if (s != null) drawPanel(g, font, p, s, accent);
            }
        }
    }

    private int frameX(int index) {
        int group = index / 4, slot = index % 4;
        return stripX + group * (GROUP_W + GROUP_GAP) + slot * (FRAME + FRAME_GAP);
    }

    /** índice 0..11 (loadout*4 + slot) do quadro sob o mouse, ou -1. */
    private int slotAt(double mx, double my) {
        if (my < stripY - 1 || my >= stripY + FRAME + 1) return -1;
        for (int i = 0; i < 12; i++) {
            int x = frameX(i);
            if (mx >= x - 1 && mx < x + FRAME + 1) return i;
        }
        return -1;
    }

    private void drawStrip(GuiGraphicsExtractor g, Font font, LocalPlayer p, int accent, int mouseX, int mouseY) {
        int current = JJKData.loadout(p);
        int over = slotAt(mouseX, mouseY);
        for (int group = 0; group < 3; group++) {
            int gx = stripX + group * (GROUP_W + GROUP_GAP);
            boolean cur = group == current;
            Draw.chamfer(g, gx - 4, stripY - 11, GROUP_W + 8, FRAME + 15, 4, cur ? Draw.argb(120, Draw.scale(accent, 0.5f)) : 0x60080A10);
            Draw.textScaledCentered(g, font, Component.translatable("gui.jjk.wheel.loadout", group + 1).getString(),
                    gx + GROUP_W / 2f, stripY - 9, 0.75f, cur ? 0xFFFFFFFF : 0xFFA0A8B8, true);
        }
        for (int i = 0; i < 12; i++) {
            int x = frameX(i);
            boolean hot = i == over;
            boolean dropTarget = hot && dragging && pressed != null;
            int border = dropTarget ? 0xFFE070 : hot ? 0xFFFFFF : Draw.scale(accent, 0.6f);
            Draw.frame(g, x, stripY, FRAME, FRAME, 3, Draw.argb(255, border), 0xE0080A10);
            String id = JJKData.slot(p, i / 4, i % 4);
            if (Specs.exists(id)) {
                boolean locked = !JJKData.unlocked(p, id);
                Draw.tex(g, JJKIds.icon(id), x + 2, stripY + 2, FRAME - 4, FRAME - 4, 32, 32, locked ? 0xFF505050 : 0xFFFFFFFF);
                if (locked) Draw.tex(g, JJKIds.TEX_LOCK, x + 5, stripY + 5, 10, 10, 16, 16);
            } else {
                Draw.textScaledCentered(g, font, String.valueOf(i % 4 + 1), x + FRAME / 2f, stripY + 7, 0.75f, 0x60FFFFFF, false);
            }
        }
    }

    private static String num(float v) {
        return v == Math.rint(v) ? String.valueOf((int) v) : String.format(Locale.ROOT, "%.1f", v);
    }

    private void drawPanel(GuiGraphicsExtractor g, Font font, LocalPlayer p, TechniqueSpec s, int accent) {
        int px = cx + outerR + 30;
        int pw = Math.min(190, this.width - px - 6);
        if (pw < 110) { // tela estreita: painel por cima, à direita
            pw = Math.min(150, this.width - 12);
            px = this.width - pw - 6;
        }
        int inner = pw - 12;
        boolean locked = !JJKData.unlocked(p, s.id());
        Component name = Component.translatable(s.nameKey());
        Component desc = Component.translatable(s.descKey());
        Map<Variant, String> variants = Specs.variants(s.id());
        boolean perSecond = s.kind() == TechniqueKind.TOGGLE || s.kind() == TechniqueKind.CHANNEL;

        int hgt = 8 + 11 + 10 + 10 + 10 + 4 + Draw.wrappedHeight(font, desc, inner) + 4;
        if (locked) hgt += 11;
        if (!variants.isEmpty()) hgt += 11 + variants.size() * 10;
        int py = Math.max(6, Math.min(cy - hgt / 2, stripY - 30 - hgt));

        int own = s.owner() == CharacterType.GENERAL ? 0xC8D2E6 : accent;
        Draw.frame(g, px, py, pw, hgt, 5, Draw.argb(255, own), 0xF0080A10);
        int x = px + 6;
        int y = py + 6;
        Draw.text(g, font, name, x, y, Draw.argb(255, Draw.lerp(own, 0xFFFFFF, 0.45f)), true);
        y += 11;
        Draw.fill(g, x, y - 1, px + pw - 6, y, Draw.argb(120, own));
        y += 2;
        Draw.text(g, font, Component.translatable("gui.jjk.wheel.type",
                Component.translatable("gui.jjk.kind." + s.kind().name().toLowerCase(Locale.ROOT))), x, y, 0xFFB8C4D8, false);
        y += 10;
        String cost = num(JJKHud.costOf(p, s));
        Draw.text(g, font, Component.translatable(perSecond ? "gui.jjk.wheel.cost_per_sec" : "gui.jjk.wheel.cost", cost), x, y,
                0xFF8FE9FF, false);
        y += 10;
        Draw.text(g, font, Component.translatable("gui.jjk.wheel.cooldown", num(JJKHud.cooldownOf(p, s) / 20f)), x, y, 0xFFFFD98A, false);
        y += 10;
        if (locked) {
            Component req = s.owner() == CharacterType.SUKUNA && s.fingers() > 0
                    ? Component.translatable("gui.jjk.wheel.requires_fingers", s.fingers())
                    : Component.translatable("gui.jjk.wheel.locked");
            Draw.text(g, font, req, x, y, 0xFFFF5A5A, false);
            y += 11;
        }
        y += 2;
        y += Draw.wrapped(g, font, desc, x, y, inner, 0xFFE6E6EC);
        if (!variants.isEmpty()) {
            y += 2;
            Draw.text(g, font, Component.translatable("gui.jjk.wheel.variants"), x, y, 0xFFFFFFFF, false);
            y += 10;
            for (Map.Entry<Variant, String> e : variants.entrySet()) {
                TechniqueSpec vs = Specs.get(e.getValue());
                if (vs == null) continue;
                boolean vLocked = !JJKData.unlocked(p, vs.id());
                String line = Component.translatable("gui.jjk.variant." + e.getKey().name().toLowerCase(Locale.ROOT)).getString()
                        + ": " + Component.translatable(vs.nameKey()).getString();
                while (line.length() > 4 && font.width(line) > inner) line = line.substring(0, line.length() - 1);
                Draw.text(g, font, line, x, y, vLocked ? 0xFF707078 : 0xFFC8D2E6, false);
                y += 10;
            }
        }
    }

    // ------------------------------------------------------------------ teclado: H de novo fecha
    @Override
    public boolean keyPressed(KeyEvent event) {
        try {
            // só depois de a tecla ter sido solta uma vez (ignora o auto-repeat de quem abriu segurando H)
            if (wheelKeyReleased && JJKKeys.WHEEL != null && JJKKeys.WHEEL.matches(event)) {
                this.onClose();
                return true;
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro de teclado na roda", t);
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        try {
            if (JJKKeys.WHEEL != null && JJKKeys.WHEEL.matches(event)) wheelKeyReleased = true;
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro de teclado na roda", t);
        }
        return super.keyReleased(event);
    }

    // ------------------------------------------------------------------ mouse
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        try {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) return super.mouseClicked(event, doubleClick);
            double mx = event.x(), my = event.y();
            int button = event.button();
            int slot = slotAt(mx, my);
            if (button == 1 && slot >= 0) { // botão direito: limpa o quadro
                send(new SetSlotC2S(slot / 4, slot % 4, ""));
                playUi("ui_select", 0.7f);
                return true;
            }
            if (button == 0) {
                for (Node n : nodes) {
                    if (!n.over(mx, my)) continue;
                    if (n.spec.kind() == TechniqueKind.PASSIVE || !JJKData.unlocked(p, n.spec.id())) return true;
                    pressed = n;
                    pressX = mx;
                    pressY = my;
                    dragging = false;
                    return true;
                }
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro no clique da roda", t);
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        try {
            if (event.button() == 0 && pressed != null) {
                Node n = pressed;
                boolean wasDrag = dragging;
                pressed = null;
                dragging = false;
                double mx = event.x(), my = event.y();
                if (wasDrag) {
                    int slot = slotAt(mx, my);
                    if (slot >= 0) {
                        send(new SetSlotC2S(slot / 4, slot % 4, n.spec.id()));
                        playUi("ui_select", 1.2f);
                    }
                } else if (n.over(mx, my)) {
                    send(new UseDirectC2S(n.spec.id()));
                    playUi("ui_select", 1f);
                    this.onClose();
                }
                return true;
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro ao soltar o mouse na roda", t);
        }
        return super.mouseReleased(event);
    }

    private static void send(net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
        try {
            ClientPlayNetworking.send(payload);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "falha ao enviar pacote da roda", t);
        }
    }
}
