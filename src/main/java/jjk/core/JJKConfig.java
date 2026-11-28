package jjk.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import jjk.JJKIds;
import jjk.JJKMod;
import net.fabricmc.loader.api.FabricLoader;

/** Configuração do mod: arquivo config/jjk.json + sync S2C (ConfigS2C) + tela (A2) + comando /jjk config (F). */
public final class JJKConfig {
    private JJKConfig() {}

    public static boolean blockDestruction = true;
    public static float domainRadius = 12f;
    public static float damageMultiplier = 1f;
    public static float cooldownMultiplier = 1f;
    public static boolean pvp = true;
    public static boolean unlockAll = false;
    public static float screenFxIntensity = 1f;
    public static int blocksPerTick = 64;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("jjk.json");
    }

    public static void load() {
        try {
            Path p = path();
            if (Files.exists(p)) {
                fromJson(new String(Files.readAllBytes(p), StandardCharsets.UTF_8));
            }
            save(); // grava defaults / chaves novas
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "falha ao carregar config/jjk.json (usando padrões)", t);
        }
    }

    public static void save() {
        try {
            Path p = path();
            if (p.getParent() != null) Files.createDirectories(p.getParent());
            Files.write(p, toJson().getBytes(StandardCharsets.UTF_8));
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "falha ao salvar config/jjk.json", t);
        }
    }

    public static String toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("blockDestruction", blockDestruction);
        o.addProperty("domainRadius", domainRadius);
        o.addProperty("damageMultiplier", damageMultiplier);
        o.addProperty("cooldownMultiplier", cooldownMultiplier);
        o.addProperty("pvp", pvp);
        o.addProperty("unlockAll", unlockAll);
        o.addProperty("screenFxIntensity", screenFxIntensity);
        o.addProperty("blocksPerTick", blocksPerTick);
        return GSON.toJson(o);
    }

    public static void fromJson(String json) {
        try {
            if (json == null || json.isEmpty()) return;
            JsonElement el = JsonParser.parseString(json);
            if (!el.isJsonObject()) return;
            JsonObject o = el.getAsJsonObject();
            if (o.has("blockDestruction")) blockDestruction = o.get("blockDestruction").getAsBoolean();
            if (o.has("domainRadius")) domainRadius = o.get("domainRadius").getAsFloat();
            if (o.has("damageMultiplier")) damageMultiplier = o.get("damageMultiplier").getAsFloat();
            if (o.has("cooldownMultiplier")) cooldownMultiplier = o.get("cooldownMultiplier").getAsFloat();
            if (o.has("pvp")) pvp = o.get("pvp").getAsBoolean();
            if (o.has("unlockAll")) unlockAll = o.get("unlockAll").getAsBoolean();
            if (o.has("screenFxIntensity")) screenFxIntensity = o.get("screenFxIntensity").getAsFloat();
            if (o.has("blocksPerTick")) blocksPerTick = o.get("blocksPerTick").getAsInt();
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "config inválida ignorada", t);
        }
        clamp();
    }

    /** Usado por /jjk config &lt;chave&gt; &lt;valor&gt;. Retorna false se a chave/valor for inválido. Não salva sozinho. */
    public static boolean set(String key, String value) {
        if (key == null || value == null) return false;
        try {
            String v = value.trim();
            switch (key) {
                case "blockDestruction": blockDestruction = parseBool(v); break;
                case "domainRadius": domainRadius = Float.parseFloat(v); break;
                case "damageMultiplier": damageMultiplier = Float.parseFloat(v); break;
                case "cooldownMultiplier": cooldownMultiplier = Float.parseFloat(v); break;
                case "pvp": pvp = parseBool(v); break;
                case "unlockAll": unlockAll = parseBool(v); break;
                case "screenFxIntensity": screenFxIntensity = Float.parseFloat(v); break;
                case "blocksPerTick": blocksPerTick = Integer.parseInt(v); break;
                default: return false;
            }
            clamp();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Chaves aceitas por {@link #set}. */
    public static String[] keys() {
        return new String[] {"blockDestruction", "domainRadius", "damageMultiplier", "cooldownMultiplier", "pvp",
                "unlockAll", "screenFxIntensity", "blocksPerTick"};
    }

    private static boolean parseBool(String v) {
        if (v.equalsIgnoreCase("true") || v.equals("1") || v.equalsIgnoreCase("on") || v.equalsIgnoreCase("sim")) return true;
        if (v.equalsIgnoreCase("false") || v.equals("0") || v.equalsIgnoreCase("off") || v.equalsIgnoreCase("nao")) return false;
        throw new IllegalArgumentException(v);
    }

    private static float finite(float v, float def) {
        return Float.isNaN(v) || Float.isInfinite(v) ? def : v;
    }

    private static void clamp() {
        domainRadius = Math.max(4f, Math.min(48f, finite(domainRadius, 12f)));
        damageMultiplier = Math.max(0f, Math.min(100f, finite(damageMultiplier, 1f)));
        cooldownMultiplier = Math.max(0f, Math.min(100f, finite(cooldownMultiplier, 1f)));
        screenFxIntensity = Math.max(0f, Math.min(2f, finite(screenFxIntensity, 1f)));
        blocksPerTick = Math.max(1, Math.min(4096, blocksPerTick));
    }
}
