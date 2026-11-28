package jjk.item;

import java.util.function.Supplier;

import jjk.JJKIds;
import jjk.JJKMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Coloca uma entidade do mod no bloco clicado: ovos de spawn do Gojo/Sukuna e o Boneco de Treino.
 * (Item próprio em vez de SpawnEggItem — ver decisoes/F2.md.)
 */
public class SummonItem extends Item {
    private final Supplier<? extends EntityType<?>> type;
    private final boolean faceUser;

    public SummonItem(Item.Properties properties, Supplier<? extends EntityType<?>> type, boolean faceUser) {
        super(properties);
        this.type = type;
        this.faceUser = faceUser;
    }

    /** Tipo de entidade que este item invoca. */
    public EntityType<?> entityType() {
        return type.get();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        try {
            Player player = context.getPlayer();
            ItemStack stack = context.getItemInHand();
            BlockPos clicked = context.getClickedPos();
            Direction face = context.getClickedFace();
            boolean solid = !level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty();
            BlockPos pos = solid ? clicked.relative(face) : clicked;

            Entity spawned = type.get().spawn(level, stack, player, pos, EntitySpawnReason.SPAWN_ITEM_USE,
                    true, !pos.equals(clicked) && face == Direction.UP);
            if (spawned == null) {
                if (player instanceof ServerPlayer sp) {
                    JJKItems.msg(sp, Component.translatable("msg.jjk.item.summon.fail").withStyle(ChatFormatting.RED), true);
                }
                return InteractionResult.FAIL;
            }
            if (faceUser && player != null) {
                float yaw = player.getYRot() + 180.0f;
                spawned.setYRot(yaw);
                spawned.setYHeadRot(yaw);
                spawned.setYBodyRot(yaw);
            }
            if (player != null) stack.consume(1, player);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro ao invocar entidade pelo item", t);
            return InteractionResult.FAIL;
        }
        return InteractionResult.SUCCESS;
    }
}
