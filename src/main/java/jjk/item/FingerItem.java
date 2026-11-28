package jjk.item;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.FX;
import jjk.core.JJKData;
import jjk.logic.CharacterType;
import jjk.logic.Specs;
import jjk.logic.TechniqueSpec;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Dedo do Sukuna: comestível (componente CONSUMABLE). 1º dedo = receptáculo; cada dedo cura, enche energia e dá pico de poder. */
public class FingerItem extends Item {
    public static final int MAX_FINGERS = 20;
    public static final int SURGE_TICKS = 600; // 30s (o núcleo expira FLAG_SURGE sozinho)
    public static final float HEAL_FRACTION = 0.40f;

    public FingerItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        try {
            CharacterType c = JJKData.character(player);
            if (c == CharacterType.GOJO) {
                if (player instanceof ServerPlayer sp) {
                    JJKItems.msg(sp, Component.translatable("msg.jjk.item.finger.refuse_gojo").withStyle(ChatFormatting.AQUA), true);
                }
                return InteractionResult.FAIL;
            }
            if (c == CharacterType.SUKUNA && JJKData.fingers(player) >= MAX_FINGERS) {
                if (player instanceof ServerPlayer sp) {
                    JJKItems.msg(sp, Component.translatable("msg.jjk.item.finger.full").withStyle(ChatFormatting.RED), true);
                }
                return InteractionResult.FAIL;
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro ao checar o Dedo do Sukuna", t);
        }
        return super.use(level, player, hand); // começa a animação de comer (CONSUMABLE)
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level instanceof ServerLevel sl && entity instanceof ServerPlayer sp) {
            try {
                if (!eat(sl, sp)) return stack; // recusado: não consome
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro ao comer o Dedo do Sukuna", t);
                return stack;
            }
        }
        return super.finishUsingItem(stack, level, entity);
    }

    /** Aplica um dedo. false = não pode comer (Gojo ou já tem 20). */
    public static boolean eat(ServerLevel sl, ServerPlayer sp) {
        CharacterType c = JJKData.character(sp);
        if (c == CharacterType.GOJO) return false;
        int before = c == CharacterType.SUKUNA ? JJKData.fingers(sp) : 0;
        if (before >= MAX_FINGERS) return false;
        int now = before + 1;

        if (c != CharacterType.SUKUNA) JJKData.setCharacter(sp, CharacterType.SUKUNA);
        JJKData.setFingers(sp, now);
        sp.heal(sp.getMaxHealth() * HEAL_FRACTION);
        JJKData.setEnergy(sp, JJKData.maxEnergy(sp));
        JJKData.setFlag(sp, JJKIds.FLAG_SURGE, true);
        sp.addEffect(new MobEffectInstance(MobEffects.STRENGTH, SURGE_TICKS, 1));
        sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, SURGE_TICKS, 1));
        JJKData.playAnim(sp, JJKIds.ANIM_EAT);

        FX.sound(sl, sp.position(), "finger_eat", 1.0f, 1.0f);
        FX.particles(sl, "shrine_blood", sp.position().add(0, 1.0, 0), 40 + now * 2, 0.6, 0.08);
        FX.ring(sl, "shrine_slash", sp.position().add(0, 0.1, 0), 1.5 + now * 0.1, 32);
        FX.screen(sp, JJKIds.SFX_VIGNETTE, 0.8f, 40);
        FX.screen(sp, JJKIds.SFX_SHAKE, 0.4f + now * 0.02f, 12);

        // técnicas liberadas exatamente neste marco
        MutableComponent unlocked = null;
        for (TechniqueSpec s : Specs.of(CharacterType.SUKUNA)) {
            if (s.fingers() != now) continue;
            MutableComponent name = Component.translatable(s.nameKey());
            unlocked = unlocked == null ? name : unlocked.append(Component.literal(", ")).append(name);
        }
        Component count = Component.translatable("title.jjk.fingers", now).withStyle(ChatFormatting.RED);
        Component sub = unlocked != null
                ? Component.translatable("title.jjk.fingers.unlocked", unlocked).withStyle(ChatFormatting.GOLD)
                : Component.translatable("title.jjk.fingers.surge").withStyle(ChatFormatting.GRAY);

        if (now >= MAX_FINGERS) {
            JJKItems.title(sp, Component.translatable("title.jjk.king_of_curses").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), count);
            FX.sound(sl, sp.position(), "roar", 1.4f, 0.9f);
            FX.sound(sl, sp.position(), "laugh", 1.0f, 1.0f);
            FX.screenNear(sl, sp.position(), 32.0, JJKIds.SFX_SHRINE_TINT, 0.8f, 60);
            FX.quote(sp, "quote.jjk.item.king");
        } else if (now == 1) {
            JJKItems.title(sp, Component.translatable("title.jjk.vessel").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), count);
            FX.sound(sl, sp.position(), "laugh", 1.0f, 1.0f);
            FX.quote(sp, "quote.jjk.item.vessel");
        } else {
            JJKItems.title(sp, count, sub);
            if (now % 5 == 0) FX.quote(sp, "quote.jjk.item.finger");
        }
        JJKItems.msg(sp, Component.translatable("msg.jjk.item.finger.eaten", now).withStyle(ChatFormatting.RED), false);
        if (unlocked != null) {
            JJKItems.msg(sp, Component.translatable("msg.jjk.item.finger.unlocked", unlocked.copy()).withStyle(ChatFormatting.GOLD), false);
        }

        JJKAdvancements.grant(sp, JJKAdvancements.ROOT);
        JJKAdvancements.grant(sp, JJKAdvancements.VESSEL);
        if (now >= MAX_FINGERS) JJKAdvancements.grant(sp, JJKAdvancements.KING_OF_CURSES);
        return true;
    }
}
