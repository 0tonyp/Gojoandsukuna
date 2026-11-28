package jjk.entity;

import jjk.JJKIds;
import jjk.JJKMod;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Tipos de entidade do mod (dono: F). Ids em {@link JJKIds}. */
public final class JJKEntities {
    private JJKEntities() {}

    public static final EntityType<EffectEntity> EFFECT = register(JJKIds.ENT_EFFECT,
            EntityType.Builder.<EffectEntity>of(EffectEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .fireImmune()
                    .noSave());

    public static final EntityType<GojoBoss> GOJO = register(JJKIds.ENT_GOJO,
            EntityType.Builder.<GojoBoss>of(GojoBoss::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .eyeHeight(1.74f)
                    .clientTrackingRange(12)
                    .updateInterval(2));

    public static final EntityType<SukunaBoss> SUKUNA = register(JJKIds.ENT_SUKUNA,
            EntityType.Builder.<SukunaBoss>of(SukunaBoss::new, MobCategory.MONSTER)
                    .sized(0.8f, 2.6f)
                    .eyeHeight(2.3f)
                    .clientTrackingRange(12)
                    .updateInterval(2)
                    .fireImmune());

    public static final EntityType<TrainingDummy> DUMMY = register(JJKIds.ENT_DUMMY,
            EntityType.Builder.<TrainingDummy>of(TrainingDummy::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(8));

    private static <T extends Entity> EntityType<T> register(Identifier id, EntityType.Builder<T> builder) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }

    /** Chamado por JJKMod: registra atributos e a interação de quebrar o boneco de treino. */
    public static void init() {
        FabricDefaultAttributeRegistry.register(GOJO, GojoBoss.createAttributes());
        FabricDefaultAttributeRegistry.register(SUKUNA, SukunaBoss.createAttributes());
        FabricDefaultAttributeRegistry.register(DUMMY, TrainingDummy.createAttributes());

        // shift + clique direito no boneco de treino → quebra e devolve o item
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            try {
                if (entity instanceof TrainingDummy dummy && player.isShiftKeyDown()
                        && hand == InteractionHand.MAIN_HAND && !player.isSpectator()) {
                    if (!level.isClientSide()) dummy.breakBy(player);
                    return InteractionResult.SUCCESS;
                }
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro ao quebrar o boneco de treino", t);
            }
            return InteractionResult.PASS;
        });
    }
}
