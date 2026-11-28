package jjk.command;

import java.util.Locale;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.FX;
import jjk.core.JJKConfig;
import jjk.core.JJKData;
import jjk.core.net.ConfigS2C;
import jjk.entity.JJKEntities;
import jjk.entity.Shinjuku;
import jjk.item.BlindfoldItem;
import jjk.item.JJKAdvancements;
import jjk.logic.CharacterType;
import jjk.logic.Specs;
import jjk.logic.TechniqueSpec;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/** Comando {@code /jjk} (op/gamemaster): transform, fingers, unlock, reset, energy, cooldowns, eyes, config, shinjuku, dummy, status. */
public final class JJKCommands {
    private JJKCommands() {}

    private static final String TARGET = "target";
    /** Chaves de JJKConfig aceitas por {@code JJKConfig.set(chave, valor)} (sugestões do comando). */
    public static final String[] CONFIG_KEYS = {"blockDestruction", "domainRadius", "damageMultiplier", "cooldownMultiplier",
            "pvp", "unlockAll", "screenFxIntensity", "blocksPerTick"};

    @FunctionalInterface
    private interface Action {
        int run(CommandContext<CommandSourceStack> ctx) throws Exception;
    }

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            try {
                dispatcher.register(build());
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro ao registrar /jjk", t);
            }
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("jjk")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));

        root.then(Commands.literal("transform")
                .then(targeted(Commands.literal("gojo"), c -> transform(c, CharacterType.GOJO)))
                .then(targeted(Commands.literal("sukuna"), c -> transform(c, CharacterType.SUKUNA)))
                .then(targeted(Commands.literal("none"), c -> transform(c, CharacterType.NONE))));

        root.then(Commands.literal("fingers")
                .then(targeted(Commands.argument("count", IntegerArgumentType.integer(0, 20)), JJKCommands::fingers)));

        root.then(targeted(Commands.literal("unlock"), JJKCommands::unlock));
        root.then(targeted(Commands.literal("reset"), JJKCommands::reset));
        root.then(targeted(Commands.literal("energy"), JJKCommands::energy));
        root.then(targeted(Commands.literal("cooldowns"), JJKCommands::cooldowns));
        root.then(targeted(Commands.literal("status"), JJKCommands::status));

        root.then(Commands.literal("eyes")
                .then(Commands.literal("blindfold").executes(safe(c -> eyes(c, JJKIds.EYE_BLINDFOLD))))
                .then(Commands.literal("glasses").executes(safe(c -> eyes(c, JJKIds.EYE_GLASSES))))
                .then(Commands.literal("uncovered").executes(safe(c -> eyes(c, JJKIds.EYE_UNCOVERED)))));

        root.then(Commands.literal("config")
                .executes(safe(JJKCommands::configShow))
                .then(Commands.argument("key", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(CONFIG_KEYS, b))
                        .then(Commands.argument("value", StringArgumentType.greedyString())
                                .executes(safe(JJKCommands::configSet)))));

        root.then(Commands.literal("shinjuku").executes(safe(JJKCommands::shinjuku)));
        root.then(Commands.literal("dummy").executes(safe(JJKCommands::dummy)));
        return root;
    }

    // ------------------------------------------------------------------ infraestrutura
    /** {@code <nó>} e {@code <nó> <alvo>} executam a mesma ação. */
    private static <B extends ArgumentBuilder<CommandSourceStack, B>> B targeted(B node, Action action) {
        return node.executes(safe(action))
                .then(Commands.argument(TARGET, EntityArgument.player()).executes(safe(action)));
    }

    private static Command<CommandSourceStack> safe(Action action) {
        return ctx -> {
            try {
                return action.run(ctx);
            } catch (CommandSyntaxException e) {
                throw e;
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro no comando /jjk", t);
                try {
                    ctx.getSource().sendFailure(Component.translatable("msg.jjk.cmd.error", String.valueOf(t.getMessage())));
                } catch (Throwable ignored) {
                    // sem feedback possível
                }
                return 0;
            }
        };
    }

    /** Alvo opcional: argumento {@code target} se existir, senão quem executou. */
    private static ServerPlayer target(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        try {
            return EntityArgument.getPlayer(ctx, TARGET);
        } catch (IllegalArgumentException noArgument) {
            return ctx.getSource().getPlayerOrException();
        }
    }

    private static void ok(CommandContext<CommandSourceStack> ctx, Component message) {
        ctx.getSource().sendSuccess(() -> message, true);
    }

    private static void info(CommandContext<CommandSourceStack> ctx, Component message) {
        ctx.getSource().sendSuccess(() -> message, false);
    }

    private static Component characterName(CharacterType c) {
        if (c == CharacterType.GOJO) return Component.translatable("gui.jjk.owner.gojo").withStyle(ChatFormatting.AQUA);
        if (c == CharacterType.SUKUNA) return Component.translatable("gui.jjk.owner.sukuna").withStyle(ChatFormatting.RED);
        return Component.translatable("msg.jjk.cmd.character.none").withStyle(ChatFormatting.GRAY);
    }

    private static String num(float v) {
        return String.format(Locale.ROOT, "%.0f", v);
    }

    // ------------------------------------------------------------------ subcomandos
    private static int transform(CommandContext<CommandSourceStack> ctx, CharacterType type) throws Exception {
        ServerPlayer p = target(ctx);
        ServerLevel level = (ServerLevel) p.level();
        if (type == CharacterType.NONE) {
            JJKData.reset(p);
        } else if (type == CharacterType.GOJO) {
            BlindfoldItem.becomeGojo(level, p);
        } else {
            int fingers = JJKData.character(p) == CharacterType.SUKUNA ? Math.max(1, JJKData.fingers(p)) : 1;
            JJKData.setCharacter(p, CharacterType.SUKUNA);
            JJKData.setFingers(p, fingers);
            JJKData.setEnergy(p, JJKData.maxEnergy(p));
            JJKData.playAnim(p, JJKIds.ANIM_ROAR);
            FX.sound(level, p.position(), "roar", 1.0f, 1.0f);
            FX.particles(level, "shrine_blood", p.position().add(0, 1.0, 0), 50, 0.6, 0.08);
            FX.title(level, p.position(), 48.0, "title.jjk.vessel", "title.jjk.fingers.surge");
            JJKAdvancements.grant(p, JJKAdvancements.ROOT);
            JJKAdvancements.grant(p, JJKAdvancements.VESSEL);
        }
        ok(ctx, Component.translatable("msg.jjk.cmd.transform", p.getDisplayName(), characterName(type)));
        return 1;
    }

    private static int fingers(CommandContext<CommandSourceStack> ctx) throws Exception {
        ServerPlayer p = target(ctx);
        int count = IntegerArgumentType.getInteger(ctx, "count");
        if (count > 0 && JJKData.character(p) != CharacterType.SUKUNA) JJKData.setCharacter(p, CharacterType.SUKUNA);
        if (JJKData.character(p) == CharacterType.SUKUNA) {
            JJKData.setFingers(p, count);
            JJKData.setEnergy(p, JJKData.maxEnergy(p));
            if (count >= 1) JJKAdvancements.grant(p, JJKAdvancements.VESSEL);
            if (count >= 20) JJKAdvancements.grant(p, JJKAdvancements.KING_OF_CURSES);
        }
        ok(ctx, Component.translatable("msg.jjk.cmd.fingers", p.getDisplayName(), count));
        return Math.max(1, count);
    }

    private static int unlock(CommandContext<CommandSourceStack> ctx) throws Exception {
        ServerPlayer p = target(ctx);
        boolean on = !JJKData.unlockAll(p);
        JJKData.setUnlockAll(p, on);
        ok(ctx, Component.translatable(on ? "msg.jjk.cmd.unlock.on" : "msg.jjk.cmd.unlock.off", p.getDisplayName()));
        return on ? 1 : 0;
    }

    private static int reset(CommandContext<CommandSourceStack> ctx) throws Exception {
        ServerPlayer p = target(ctx);
        JJKData.reset(p);
        ok(ctx, Component.translatable("msg.jjk.cmd.reset", p.getDisplayName()));
        return 1;
    }

    private static int energy(CommandContext<CommandSourceStack> ctx) throws Exception {
        ServerPlayer p = target(ctx);
        JJKData.setEnergy(p, JJKData.maxEnergy(p));
        JJKData.addDomainMeter(p, 100.0f);
        JJKData.setFlag(p, JJKIds.FLAG_EXHAUSTED, false);
        ok(ctx, Component.translatable("msg.jjk.cmd.energy", p.getDisplayName()));
        return 1;
    }

    private static int cooldowns(CommandContext<CommandSourceStack> ctx) throws Exception {
        ServerPlayer p = target(ctx);
        int cleared = 0;
        for (TechniqueSpec s : Specs.ALL) {
            if (JJKData.cooldownLeft(p, s.id()) > 0) {
                JJKData.setCooldown(p, s.id(), 0);
                cleared++;
            }
        }
        ok(ctx, Component.translatable("msg.jjk.cmd.cooldowns", p.getDisplayName()));
        return Math.max(1, cleared);
    }

    private static int eyes(CommandContext<CommandSourceStack> ctx, int mode) throws Exception {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        if (JJKData.character(p) != CharacterType.GOJO) {
            ctx.getSource().sendFailure(Component.translatable("msg.jjk.cmd.eyes.not_gojo"));
            return 0;
        }
        JJKData.setEyeMode(p, mode);
        ok(ctx, Component.translatable("msg.jjk.cmd.eyes", Component.translatable(BlindfoldItem.eyeKey(mode))));
        return 1;
    }

    private static int configShow(CommandContext<CommandSourceStack> ctx) {
        info(ctx, Component.translatable("msg.jjk.cmd.config.header").withStyle(ChatFormatting.GOLD));
        Object[] values = {JJKConfig.blockDestruction, JJKConfig.domainRadius, JJKConfig.damageMultiplier,
                JJKConfig.cooldownMultiplier, JJKConfig.pvp, JJKConfig.unlockAll, JJKConfig.screenFxIntensity, JJKConfig.blocksPerTick};
        for (int i = 0; i < CONFIG_KEYS.length; i++) {
            info(ctx, Component.translatable("msg.jjk.cmd.config.line",
                    Component.literal(CONFIG_KEYS[i]).withStyle(ChatFormatting.YELLOW), String.valueOf(values[i])));
        }
        return 1;
    }

    private static int configSet(CommandContext<CommandSourceStack> ctx) {
        String key = StringArgumentType.getString(ctx, "key");
        String value = StringArgumentType.getString(ctx, "value").trim();
        if (!JJKConfig.set(key, value)) {
            ctx.getSource().sendFailure(Component.translatable("msg.jjk.cmd.config.invalid", key, value));
            return 0;
        }
        JJKConfig.save();
        String json = JJKConfig.toJson();
        for (ServerPlayer p : ctx.getSource().getServer().getPlayerList().getPlayers()) {
            try {
                ServerPlayNetworking.send(p, new ConfigS2C(json));
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro ao ressincronizar config", t);
            }
        }
        ok(ctx, Component.translatable("msg.jjk.cmd.config.set", key, value));
        return 1;
    }

    private static int shinjuku(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack src = ctx.getSource();
        Shinjuku.start(src.getLevel(), src.getPosition());
        ok(ctx, Component.translatable("msg.jjk.cmd.shinjuku").withStyle(ChatFormatting.LIGHT_PURPLE));
        return 1;
    }

    private static int dummy(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack src = ctx.getSource();
        Vec3 pos = src.getPosition();
        Entity e = JJKEntities.DUMMY.spawn(src.getLevel(), BlockPos.containing(pos.x, pos.y, pos.z), EntitySpawnReason.COMMAND);
        if (e == null) {
            src.sendFailure(Component.translatable("msg.jjk.cmd.dummy.fail"));
            return 0;
        }
        ok(ctx, Component.translatable("msg.jjk.cmd.dummy"));
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> ctx) throws Exception {
        ServerPlayer p = target(ctx);
        CharacterType c = JJKData.character(p);
        MutableComponent yes = Component.translatable("msg.jjk.cmd.yes");
        MutableComponent no = Component.translatable("msg.jjk.cmd.no");
        info(ctx, Component.translatable("msg.jjk.cmd.status.header", p.getDisplayName()).withStyle(ChatFormatting.GOLD));
        info(ctx, Component.translatable("msg.jjk.cmd.status.character", characterName(c)));
        if (c == CharacterType.SUKUNA) info(ctx, Component.translatable("msg.jjk.cmd.status.fingers", JJKData.fingers(p)));
        info(ctx, Component.translatable("msg.jjk.cmd.status.energy", num(JJKData.energy(p)), num(JJKData.maxEnergy(p))));
        info(ctx, Component.translatable("msg.jjk.cmd.status.domain", num(JJKData.domainMeter(p))));
        info(ctx, Component.translatable("msg.jjk.cmd.status.unlock", JJKData.unlockAll(p) || JJKConfig.unlockAll ? yes : no));
        info(ctx, Component.translatable("msg.jjk.cmd.status.stats",
                JJKData.stat(p, JJKIds.STAT_BLACK_FLASH), JJKData.stat(p, JJKIds.STAT_KILLS), JJKData.stat(p, JJKIds.STAT_DOMAINS),
                JJKData.stat(p, JJKIds.STAT_CLASH_WINS), JJKData.stat(p, JJKIds.STAT_TECHNIQUES), JJKData.stat(p, JJKIds.STAT_DAMAGE)));
        return 1;
    }
}
