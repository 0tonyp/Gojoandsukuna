package jjk.item;

import java.util.ArrayList;
import java.util.List;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.JJKData;
import jjk.logic.CharacterType;
import jjk.logic.Specs;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Advancements do mod (JSONs em data/jjk/advancement/&lt;nome&gt;.json). Os critérios {@code minecraft:impossible}
 * são concedidos por código: direto com {@link #grant} ou pelo tick de servidor (a cada 40 ticks) via estatísticas.
 */
public final class JJKAdvancements {
    private JJKAdvancements() {}

    public static final String ROOT = "root";
    public static final String THE_STRONGEST = "the_strongest";
    public static final String VESSEL = "vessel";
    public static final String KING_OF_CURSES = "king_of_curses";
    public static final String KOKUSEN = "kokusen";
    public static final String BLACK_SPARKS = "black_sparks";
    public static final String DOMAIN_EXPANSION = "domain_expansion";
    public static final String DOMAIN_CLASH = "domain_clash";
    public static final String HOLLOW_PURPLE = "hollow_purple";
    public static final String YOU_WERE_MAGNIFICENT = "you_were_magnificent"; // matar o boss Sukuna
    public static final String THE_HONORED_ONE = "the_honored_one";           // matar o boss Gojo

    public static final int CHECK_INTERVAL = 40;
    private static final String[] PURPLES = {Specs.PURPLE, Specs.PURPLE_INSTANT, Specs.PURPLE_200, Specs.PURPLE_RAIN};

    private static boolean initialized;

    /** Registra o tick de servidor que concede por estatística. Chamado por JJKItems.init(). */
    public static void init() {
        if (initialized) return;
        initialized = true;
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            try {
                if (server.getTickCount() % CHECK_INTERVAL != 0) return;
                List<ServerPlayer> players = new ArrayList<>(server.getPlayerList().getPlayers());
                for (ServerPlayer p : players) check(p);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro no tick de advancements", t);
            }
        });
    }

    /** Concede o advancement {@code jjk:<nome>} (todos os critérios que faltam). Seguro chamar repetidamente. */
    public static void grant(ServerPlayer player, String name) {
        try {
            if (player == null || name == null) return;
            MinecraftServer server = ((ServerLevel) player.level()).getServer();
            AdvancementHolder holder = server.getAdvancements().get(JJKIds.id(name));
            if (holder == null) return;
            AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
            if (progress.isDone()) return;
            List<String> remaining = new ArrayList<>();
            for (String criterion : progress.getRemainingCriteria()) remaining.add(criterion);
            for (String criterion : remaining) player.getAdvancements().award(holder, criterion);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro ao conceder advancement " + name, t);
        }
    }

    /** Checagem periódica por estado/estatística do jogador. */
    public static void check(ServerPlayer p) {
        try {
            CharacterType c = JJKData.character(p);
            if (c == CharacterType.NONE) return;
            grant(p, ROOT);
            if (c == CharacterType.GOJO) {
                grant(p, THE_STRONGEST);
                for (String purple : PURPLES) {
                    if (JJKData.cooldownLeft(p, purple) > 0) {
                        grant(p, HOLLOW_PURPLE);
                        break;
                    }
                }
            } else if (c == CharacterType.SUKUNA) {
                int fingers = JJKData.fingers(p);
                if (fingers >= 1) grant(p, VESSEL);
                if (fingers >= 20) grant(p, KING_OF_CURSES);
            }
            int blackFlashes = JJKData.stat(p, JJKIds.STAT_BLACK_FLASH);
            if (blackFlashes >= 1) grant(p, KOKUSEN);
            if (blackFlashes >= 4) grant(p, BLACK_SPARKS);
            if (JJKData.stat(p, JJKIds.STAT_DOMAINS) >= 1) grant(p, DOMAIN_EXPANSION);
            if (JJKData.stat(p, JJKIds.STAT_CLASH_WINS) >= 1) grant(p, DOMAIN_CLASH);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro ao checar advancements de " + p.getScoreboardName(), t);
        }
    }
}
