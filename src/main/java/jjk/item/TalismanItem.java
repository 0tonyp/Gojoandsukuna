package jjk.item;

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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Talismã de Purificação: JJKData.reset (volta ao normal). Consumido. Devolve os dedos do Sukuna como itens. */
public class TalismanItem extends Item {
    /** Opção: devolver os dedos consumidos quando um Sukuna se purifica (ver decisoes/F2.md). */
    public static boolean RETURN_FINGERS = true;

    public TalismanItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return JJKData.isJJK(player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        try {
            CharacterType c = JJKData.character(sp);
            if (c == CharacterType.NONE) {
                JJKItems.msg(sp, Component.translatable("msg.jjk.item.talisman.nothing").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.FAIL;
            }
            int fingers = c == CharacterType.SUKUNA ? JJKData.fingers(sp) : 0;
            ItemStack stack = sp.getItemInHand(hand);

            JJKData.reset(sp);
            sp.removeEffect(MobEffects.STRENGTH);
            sp.removeEffect(MobEffects.REGENERATION);
            stack.consume(1, sp);

            if (RETURN_FINGERS && fingers > 0 && JJKItems.FINGER != null) {
                ItemStack back = new ItemStack(JJKItems.FINGER, Math.min(fingers, 20));
                if (!sp.getInventory().add(back) && !back.isEmpty()) sp.drop(back, false);
                JJKItems.msg(sp, Component.translatable("msg.jjk.item.talisman.returned", fingers).withStyle(ChatFormatting.RED), false);
            }

            FX.sound(sl, sp.position(), "heal", 1.0f, 1.3f);
            FX.sound(sl, sp.position(), "infinity_off", 0.8f, 0.8f);
            FX.particles(sl, "heal", sp.position().add(0, 1.0, 0), 50, 0.6, 0.05);
            FX.ring(sl, "simple_domain", sp.position().add(0, 0.1, 0), 2.0, 40);
            FX.screen(sp, JJKIds.SFX_FLASH_WHITE, 0.7f, 14);
            JJKItems.title(sp, Component.translatable("title.jjk.purified").withStyle(ChatFormatting.YELLOW), null);
            JJKItems.msg(sp, Component.translatable("msg.jjk.item.talisman.used").withStyle(ChatFormatting.YELLOW), false);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro ao usar o Talismã de Purificação", t);
        }
        return InteractionResult.SUCCESS;
    }
}
