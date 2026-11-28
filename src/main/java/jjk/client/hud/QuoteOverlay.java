package jjk.client.hud;

import java.util.ArrayList;
import java.util.List;
import jjk.core.JJKData;
import jjk.logic.CharacterType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Falas dos personagens na tela: até 3 empilhadas, ~3.5s cada, com fade in/out, acima da hotbar. */
public final class QuoteOverlay {
    private QuoteOverlay() {}

    public static final int COLOR_GOJO = 0x55E6FF;
    public static final int COLOR_SUKUNA = 0xFF3B3B;
    private static final int MAX = 3;
    private static final long LIFE_MS = 3500L, FADE_IN_MS = 220L, FADE_OUT_MS = 550L;

    private static final class Entry {
        final Component speaker;
        final int color;
        final Component text;
        final int style;
        final long start;

        Entry(Component speaker, int color, Component text, int style, long start) {
            this.speaker = speaker;
            this.color = color;
            this.text = text;
            this.style = style;
            this.start = start;
        }
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();

    /** style: 0 = normal, 1 = ênfase (maior), 2 = sussurro (itálico/apagado). */
    public static void push(int speakerId, String langKey, int style) {
        if (langKey == null || langKey.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Component speaker = Component.translatable("gui.jjk.quote.unknown");
        int color = 0xE8E8E8;
        if (mc.level != null) {
            Entity e = mc.level.getEntity(speakerId);
            if (e != null) {
                speaker = e.getDisplayName();
                if (e instanceof LivingEntity le) {
                    CharacterType c = JJKData.character(le);
                    if (c == CharacterType.GOJO) color = COLOR_GOJO;
                    else if (c == CharacterType.SUKUNA) color = COLOR_SUKUNA;
                }
            }
        }
        // sem dica do falante: deduz pela chave (quote.jjk.gojo.* / quote.jjk.sukuna.*)
        if (color == 0xE8E8E8) {
            if (langKey.contains("gojo")) color = COLOR_GOJO;
            else if (langKey.contains("sukuna")) color = COLOR_SUKUNA;
        }
        ENTRIES.add(new Entry(speaker, color, Component.translatable(langKey), style, System.currentTimeMillis()));
        while (ENTRIES.size() > MAX) ENTRIES.remove(0);
    }

    public static void clear() { ENTRIES.clear(); }

    /** Desenha as falas centradas; {@code baseY} = linha de base da fala mais recente (as antigas sobem). */
    public static void draw(GuiGraphicsExtractor g, Font font, int screenW, int baseY) {
        if (ENTRIES.isEmpty()) return;
        long now = System.currentTimeMillis();
        ENTRIES.removeIf(e -> now - e.start > LIFE_MS);
        int y = baseY;
        for (int i = ENTRIES.size() - 1; i >= 0; i--) {
            Entry e = ENTRIES.get(i);
            long age = now - e.start;
            float alpha = 1f;
            if (age < FADE_IN_MS) alpha = age / (float) FADE_IN_MS;
            else if (age > LIFE_MS - FADE_OUT_MS) alpha = (LIFE_MS - age) / (float) FADE_OUT_MS;
            alpha = Draw.clamp01(alpha);
            if (e.style == 2) alpha *= 0.75f;
            float slide = (1f - Draw.clamp01(age / (float) FADE_IN_MS)) * 6f;

            String name = e.speaker.getString();
            String quote = "“" + e.text.getString() + "”";
            float scale = e.style == 1 ? 1.2f : 1f;
            int nameW = font.width(name + "  ");
            int quoteW = font.width(quote);
            float totalW = (nameW + quoteW) * scale;
            float x = screenW / 2f - totalW / 2f;
            int lineH = Math.round((font.lineHeight + 6) * scale);
            int top = y - lineH + Math.round(slide);

            int bgA = Math.round(120 * alpha);
            Draw.chamfer(g, Math.round(x) - 6, top, Math.round(totalW) + 12, lineH - 1, 3, Draw.argb(bgA, 0x05060A));
            Draw.fill(g, Math.round(x) - 6, top + 3, Math.round(x) - 4, top + lineH - 4, Draw.argb(alpha, e.color));

            float ty = top + 3 * scale;
            Draw.textScaled(g, font, name, x, ty, scale, Draw.argb(alpha, e.color), true);
            Draw.textScaled(g, font, quote, x + nameW * scale, ty, scale,
                    Draw.argb(alpha, e.style == 2 ? 0xB8B8C8 : 0xFFFFFF), true);
            y -= lineH + 1;
        }
    }
}
