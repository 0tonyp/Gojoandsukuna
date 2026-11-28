package jjk.client.screen;

import java.util.Locale;
import java.util.function.DoubleConsumer;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.client.hud.Draw;
import jjk.core.JJKConfig;
import jjk.core.net.ConfigC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Configurações do mod. "Salvar" envia ConfigC2S (o servidor valida op); intensidade de tela vale localmente. */
public final class ConfigScreen extends Screen {
    private final Screen parent;

    // cópia de edição (só vira JJKConfig ao salvar)
    private boolean blockDestruction, pvp, unlockAll;
    private float domainRadius, damageMultiplier, cooldownMultiplier, screenFxIntensity;
    private int blocksPerTick;
    private boolean loaded;
    private boolean saved;

    public ConfigScreen(Screen parent) {
        super(Component.translatable("gui.jjk.config.title"));
        this.parent = parent;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        super.init();
        if (!loaded) {
            loaded = true;
            blockDestruction = JJKConfig.blockDestruction;
            pvp = JJKConfig.pvp;
            unlockAll = JJKConfig.unlockAll;
            domainRadius = JJKConfig.domainRadius;
            damageMultiplier = JJKConfig.damageMultiplier;
            cooldownMultiplier = JJKConfig.cooldownMultiplier;
            screenFxIntensity = JJKConfig.screenFxIntensity;
            blocksPerTick = JJKConfig.blocksPerTick;
        }
        int colW = 150, gap = 6, rowH = 24;
        int x1 = this.width / 2 - colW - gap / 2;
        int x2 = this.width / 2 + gap / 2;
        int y = Math.max(24, this.height / 2 - 78);

        this.addRenderableWidget(toggle(x1, y, colW, "gui.jjk.config.block_destruction", blockDestruction, v -> blockDestruction = v));
        this.addRenderableWidget(toggle(x2, y, colW, "gui.jjk.config.pvp", pvp, v -> pvp = v));
        y += rowH;
        this.addRenderableWidget(toggle(x1, y, colW, "gui.jjk.config.unlock_all", unlockAll, v -> unlockAll = v));
        this.addRenderableWidget(new Slider(x2, y, colW, "gui.jjk.config.domain_radius", 6, 24, 1, domainRadius, 0,
                v -> domainRadius = (float) v));
        y += rowH;
        this.addRenderableWidget(new Slider(x1, y, colW, "gui.jjk.config.damage_multiplier", 0.25, 4, 0.05, damageMultiplier, 2,
                v -> damageMultiplier = (float) v));
        this.addRenderableWidget(new Slider(x2, y, colW, "gui.jjk.config.cooldown_multiplier", 0.1, 3, 0.05, cooldownMultiplier, 2,
                v -> cooldownMultiplier = (float) v));
        y += rowH;
        this.addRenderableWidget(new Slider(x1, y, colW, "gui.jjk.config.screen_fx", 0, 2, 0.05, screenFxIntensity, 2,
                v -> screenFxIntensity = (float) v));
        this.addRenderableWidget(new Slider(x2, y, colW, "gui.jjk.config.blocks_per_tick", 8, 256, 8, blocksPerTick, 0,
                v -> blocksPerTick = (int) Math.round(v)));
        y += rowH + 10;
        this.addRenderableWidget(Button.builder(Component.translatable("gui.jjk.config.save"), b -> save())
                .bounds(x1, y, colW, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.jjk.config.back"), b -> this.onClose())
                .bounds(x2, y, colW, 20).build());
    }

    private interface BoolSetter { void set(boolean v); }

    private static Component toggleLabel(String key, boolean on) {
        return Component.translatable(key, Component.translatable(on ? "gui.jjk.config.on" : "gui.jjk.config.off"));
    }

    private Button toggle(int x, int y, int w, String key, boolean initial, BoolSetter setter) {
        final boolean[] state = {initial};
        return Button.builder(toggleLabel(key, initial), b -> {
            state[0] = !state[0];
            setter.set(state[0]);
            b.setMessage(toggleLabel(key, state[0]));
        }).bounds(x, y, w, 20).build();
    }

    private void save() {
        // Monta o JSON com os valores editados SEM deixar o espelho local divergir do servidor:
        // aplica, serializa e restaura (o servidor responde com ConfigS2C se aceitar). Só a intensidade
        // dos efeitos de tela é uma preferência local e fica aplicada na hora.
        boolean oBlock = JJKConfig.blockDestruction, oPvp = JJKConfig.pvp, oUnlock = JJKConfig.unlockAll;
        float oRadius = JJKConfig.domainRadius, oDmg = JJKConfig.damageMultiplier, oCd = JJKConfig.cooldownMultiplier;
        int oBlocks = JJKConfig.blocksPerTick;
        String json;
        try {
            JJKConfig.blockDestruction = blockDestruction;
            JJKConfig.pvp = pvp;
            JJKConfig.unlockAll = unlockAll;
            JJKConfig.domainRadius = domainRadius;
            JJKConfig.damageMultiplier = damageMultiplier;
            JJKConfig.cooldownMultiplier = cooldownMultiplier;
            JJKConfig.screenFxIntensity = screenFxIntensity;
            JJKConfig.blocksPerTick = blocksPerTick;
            json = JJKConfig.toJson();
        } finally {
            JJKConfig.blockDestruction = oBlock;
            JJKConfig.pvp = oPvp;
            JJKConfig.unlockAll = oUnlock;
            JJKConfig.domainRadius = oRadius;
            JJKConfig.damageMultiplier = oDmg;
            JJKConfig.cooldownMultiplier = oCd;
            JJKConfig.blocksPerTick = oBlocks;
        }
        JJKConfig.screenFxIntensity = screenFxIntensity; // local, imediato
        try {
            ClientPlayNetworking.send(new ConfigC2S(json));
            saved = true;
            TechniqueWheelScreen.playUi("ui_select", 1f);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "falha ao enviar config", t);
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        int top = Math.max(24, this.height / 2 - 78);
        Draw.textCentered(g, this.font, this.title, this.width / 2, top - 16, 0xFFFFFFFF, true);
        Component note = Component.translatable(saved ? "gui.jjk.config.saved" : "gui.jjk.config.note");
        Draw.textCentered(g, this.font, note, this.width / 2, top + 4 * 24 + 36, saved ? 0xFF7CFF9A : 0xFFA0A8B8, false);
    }

    /** Slider com faixa real [min,max] e passo. */
    private static final class Slider extends AbstractSliderButton {
        private final String key;
        private final double min, max, step;
        private final int decimals;
        private final DoubleConsumer setter;

        Slider(int x, int y, int w, String key, double min, double max, double step, double current, int decimals, DoubleConsumer setter) {
            super(x, y, w, 20, Component.empty(), Math.max(0.0, Math.min(1.0, (current - min) / (max - min))));
            this.key = key;
            this.min = min;
            this.max = max;
            this.step = step;
            this.decimals = decimals;
            this.setter = setter;
            this.updateMessage();
        }

        private double real() {
            double v = min + this.value * (max - min);
            v = Math.round(v / step) * step;
            return Math.max(min, Math.min(max, v));
        }

        @Override
        protected void updateMessage() {
            String s = decimals == 0 ? String.valueOf((int) Math.round(real())) : String.format(Locale.ROOT, "%." + decimals + "f", real());
            this.setMessage(Component.translatable(key, s));
        }

        @Override
        protected void applyValue() {
            setter.accept(real());
        }
    }
}
