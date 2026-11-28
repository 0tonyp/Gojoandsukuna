package jjk.client.hud;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * ÚNICO ponto que toca a API de desenho 2D do Minecraft (GuiGraphicsExtractor).
 * Se algum nome de método mudou na 26.3, o conserto fica só aqui (ver verificar/A2.md).
 * Todas as cores são ARGB.
 */
public final class Draw {
    private Draw() {}

    // ------------------------------------------------------------------ cores
    public static int argb(int alpha, int rgb) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    public static int argb(float alpha, int rgb) { return argb(Math.round(alpha * 255f), rgb); }

    public static float clamp01(float v) { return v < 0f ? 0f : Math.min(v, 1f); }

    /** Interpola RGB (ignora alpha). */
    public static int lerp(int c1, int c2, float t) {
        t = clamp01(t);
        int r = (int) (((c1 >> 16) & 255) + (((c2 >> 16) & 255) - ((c1 >> 16) & 255)) * t);
        int g = (int) (((c1 >> 8) & 255) + (((c2 >> 8) & 255) - ((c1 >> 8) & 255)) * t);
        int b = (int) ((c1 & 255) + ((c2 & 255) - (c1 & 255)) * t);
        return (r << 16) | (g << 8) | b;
    }

    /** Multiplica o brilho do RGB. */
    public static int scale(int rgb, float f) {
        int r = Math.max(0, Math.min(255, (int) (((rgb >> 16) & 255) * f)));
        int g = Math.max(0, Math.min(255, (int) (((rgb >> 8) & 255) * f)));
        int b = Math.max(0, Math.min(255, (int) ((rgb & 255) * f)));
        return (r << 16) | (g << 8) | b;
    }

    // ------------------------------------------------------------------ formas
    public static void fill(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int argb) {
        if (x2 <= x1 || y2 <= y1) return;
        g.fill(x1, y1, x2, y2, argb);
    }

    /** Gradiente vertical (topo → base). */
    public static void vgrad(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int top, int bottom) {
        if (x2 <= x1 || y2 <= y1) return;
        g.fillGradient(x1, y1, x2, y2, top, bottom);
    }

    /** Gradiente horizontal em faixas de 2px. */
    public static void hgrad(GuiGraphicsExtractor g, int x, int y, int w, int h, int leftArgb, int rightArgb) {
        if (w <= 0 || h <= 0) return;
        int a1 = leftArgb >>> 24, a2 = rightArgb >>> 24;
        for (int i = 0; i < w; i += 2) {
            float t = i / (float) w;
            int c = argb((int) (a1 + (a2 - a1) * t), lerp(leftArgb, rightArgb, t));
            g.fill(x + i, y, Math.min(x + i + 2, x + w), y + h, c);
        }
    }

    /** Retângulo com os 4 cantos chanfrados em {@code cut} pixels. */
    public static void chamfer(GuiGraphicsExtractor g, int x, int y, int w, int h, int cut, int argb) {
        if (w <= 0 || h <= 0) return;
        cut = Math.max(0, Math.min(cut, Math.min(w, h) / 2));
        for (int i = 0; i < cut; i++) {
            int inset = cut - i;
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, argb);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, argb);
        }
        fill(g, x, y + cut, x + w, y + h - cut, argb);
    }

    /** Moldura chanfrada: borda de 1px + fundo. */
    public static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, int cut, int borderArgb, int bgArgb) {
        chamfer(g, x, y, w, h, cut, borderArgb);
        chamfer(g, x + 1, y + 1, w - 2, h - 2, Math.max(0, cut - 1), bgArgb);
    }

    /**
     * Setor radial (relógio de cooldown): cobre a fração {@code frac} (0..1) do quadrado size×size,
     * recortado em círculo, encolhendo no sentido horário a partir do topo.
     */
    public static void sector(GuiGraphicsExtractor g, int x, int y, int size, float frac, int argb) {
        frac = clamp01(frac);
        if (frac <= 0f || size <= 0) return;
        float half = size / 2f;
        float r2 = (half + 1.5f) * (half + 1.5f);
        double startAngle = (1.0 - frac) * Math.PI * 2.0;
        for (int row = 0; row < size; row++) {
            float dy = row + 0.5f - half;
            int runStart = -1;
            for (int col = 0; col <= size; col++) {
                boolean in = false;
                if (col < size) {
                    float dx = col + 0.5f - half;
                    if (dx * dx + dy * dy <= r2) {
                        double ang = Math.atan2(dx, -dy);
                        if (ang < 0) ang += Math.PI * 2.0;
                        in = frac >= 0.999f || ang >= startAngle;
                    }
                }
                if (in && runStart < 0) runStart = col;
                if (!in && runStart >= 0) {
                    g.fill(x + runStart, y + row, x + col, y + row + 1, argb);
                    runStart = -1;
                }
            }
        }
    }

    /** Anel pontilhado (decoração da roda). */
    public static void dottedRing(GuiGraphicsExtractor g, int cx, int cy, float radius, int points, float phase, int argb) {
        for (int i = 0; i < points; i++) {
            double a = phase + i * (Math.PI * 2.0 / points);
            int px = cx + (int) Math.round(Math.cos(a) * radius);
            int py = cy + (int) Math.round(Math.sin(a) * radius);
            g.fill(px, py, px + 1, py + 1, argb);
        }
    }

    // ------------------------------------------------------------------ texto
    private static boolean visible(int argb) { return (argb >>> 24) > 3; }

    public static void text(GuiGraphicsExtractor g, Font font, String s, int x, int y, int argb, boolean shadow) {
        if (!visible(argb) || s == null || s.isEmpty()) return;
        g.text(font, s, x, y, argb, shadow);
    }

    public static void text(GuiGraphicsExtractor g, Font font, Component c, int x, int y, int argb, boolean shadow) {
        if (!visible(argb) || c == null) return;
        g.text(font, c, x, y, argb, shadow);
    }

    public static void textCentered(GuiGraphicsExtractor g, Font font, String s, int cx, int y, int argb, boolean shadow) {
        if (s == null) return;
        text(g, font, s, cx - font.width(s) / 2, y, argb, shadow);
    }

    public static void textCentered(GuiGraphicsExtractor g, Font font, Component c, int cx, int y, int argb, boolean shadow) {
        if (c == null) return;
        text(g, font, c, cx - font.width(c) / 2, y, argb, shadow);
    }

    /** Texto em escala (âncora no canto superior esquerdo). */
    public static void textScaled(GuiGraphicsExtractor g, Font font, String s, float x, float y, float scale, int argb, boolean shadow) {
        if (!visible(argb) || s == null || s.isEmpty()) return;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.text(font, s, 0, 0, argb, shadow);
        g.pose().popMatrix();
    }

    public static void textScaledCentered(GuiGraphicsExtractor g, Font font, String s, float cx, float y, float scale, int argb, boolean shadow) {
        if (s == null) return;
        textScaled(g, font, s, cx - font.width(s) * scale / 2f, y, scale, argb, shadow);
    }

    public static void textScaledRight(GuiGraphicsExtractor g, Font font, String s, float rightX, float y, float scale, int argb, boolean shadow) {
        if (s == null) return;
        textScaled(g, font, s, rightX - font.width(s) * scale, y, scale, argb, shadow);
    }

    /** Texto com quebra de linha; devolve a altura usada. */
    public static int wrapped(GuiGraphicsExtractor g, Font font, Component c, int x, int y, int width, int argb) {
        if (c == null) return 0;
        List<FormattedCharSequence> lines = font.split(c, Math.max(20, width));
        int yy = y;
        for (FormattedCharSequence line : lines) {
            if (visible(argb)) g.text(font, line, x, yy, argb, false);
            yy += font.lineHeight + 1;
        }
        return yy - y;
    }

    public static int wrappedHeight(Font font, Component c, int width) {
        if (c == null) return 0;
        return font.split(c, Math.max(20, width)).size() * (font.lineHeight + 1);
    }

    // ------------------------------------------------------------------ texturas
    /** Desenha a textura inteira (texW×texH) esticada em w×h, com tinta ARGB. */
    public static void tex(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h, int texW, int texH, int argb) {
        if (w <= 0 || h <= 0) return;
        g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, texW, texH, texW, texH, argb);
    }

    public static void tex(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h, int texW, int texH) {
        tex(g, id, x, y, w, h, texW, texH, 0xFFFFFFFF);
    }
}
