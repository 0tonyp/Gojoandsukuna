package jjk.item;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.FX;
import jjk.core.JJKData;
import jjk.logic.CharacterType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Venda do Gojo: vira Gojo; se já é Gojo alterna venda → óculos → olhos descobertos. Nunca é consumida. */
public class BlindfoldItem extends Item {
    private static final String[] EYE_KEYS = {"msg.jjk.item.eye.blindfold", "msg.jjk.item.eye.glasses", "msg.jjk.item.eye.uncovered"};
    private static final Map<UUID, Long> LAST_USE = new HashMap<>();

    public BlindfoldItem(Item.Properties properties) {
        super(properties);
    }

    /** Chave de tradução do nome do modo de olhos (0..2). */
    public static String eyeKey(int mode) {
        return EYE_KEYS[Math.floorMod(mode, EYE_KEYS.length)];
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        try {
            long now = sl.getGameTime();
            Long last = LAST_USE.get(sp.getUUID());
            if (last != null && now >= last && now - last < 10) return InteractionResult.PASS; // segurar o botão não fica alternando
            LAST_USE.put(sp.getUUID(), now);

            CharacterType c = JJKData.character(sp);
            if (c == CharacterType.SUKUNA) {
                JJKItems.msg(sp, Component.translatable("msg.jjk.item.blindfold.refuse_sukuna").withStyle(ChatFormatting.RED), true);
                FX.sound(sl, sp.position(), "laugh", 0.7f, 1.0f);
                return InteractionResult.FAIL;
            }
            if (c == CharacterType.GOJO) {
                int next = Math.floorMod(JJKData.eyeMode(sp) + 1, 3);
                JJKData.setEyeMode(sp, next);
                JJKItems.msg(sp, Component.translatable("msg.jjk.item.blindfold.eyes",
                        Component.translatable(eyeKey(next)).withStyle(ChatFormatting.AQUA)), true);
                FX.sound(sl, sp.position(), "ui_select", 0.8f, 1.0f + 0.15f * next);
                if (next == JJKIds.EYE_UNCOVERED) FX.particles(sl, "sense", sp.getEyePosition(), 12, 0.25, 0.02);
                return InteractionResult.SUCCESS;
            }
            becomeGojo(sl, sp);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro ao usar a Venda do Gojo", t);
        }
        return InteractionResult.SUCCESS;
    }

    /** Transformação completa em Gojo (kit padrão, energia cheia, efeitos). */
    public static void becomeGojo(ServerLevel sl, ServerPlayer sp) {
        JJKData.setCharacter(sp, CharacterType.GOJO);
        JJKData.setEyeMode(sp, JJKIds.EYE_BLINDFOLD);
        JJKData.setEnergy(sp, JJKData.maxEnergy(sp));
        sp.heal(sp.getMaxHealth());
        JJKData.playAnim(sp, JJKIds.ANIM_SIGN_GOJO);
        FX.title(sl, sp.position(), 48.0, "title.jjk.strongest", "title.jjk.strongest.sub");
        FX.sound(sl, sp.position(), "awaken", 1.2f, 1.0f);
        FX.screen(sp, JJKIds.SFX_FLASH_WHITE, 1.0f, 20);
        FX.particles(sl, "awaken", sp.position().add(0, 1.0, 0), 80, 0.8, 0.12);
        FX.ring(sl, "infinity", sp.position().add(0, 0.1, 0), 2.5, 48);
        FX.quote(sp, "quote.jjk.item.gojo");
        JJKItems.msg(sp, Component.translatable("msg.jjk.item.blindfold.become").withStyle(ChatFormatting.AQUA), false);
        JJKAdvancements.grant(sp, JJKAdvancements.ROOT);
        JJKAdvancements.grant(sp, JJKAdvancements.THE_STRONGEST);
    }
}
