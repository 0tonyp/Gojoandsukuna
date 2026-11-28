package jjk.entity;

import java.util.function.Consumer;
import jjk.JJKIds;
import jjk.JJKMod;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Entidade puramente visual (tipo {@code JJKEntities.EFFECT}): kind/scale/roll/maxLife/ownerId sincronizados +
 * callback de servidor por tick. Sem física, sem gravidade, não salva em disco.
 */
public class EffectEntity extends Entity {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(EffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(EffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROLL = SynchedEntityData.defineId(EffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE = SynchedEntityData.defineId(EffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(EffectEntity.class, EntityDataSerializers.INT);

    private int life;
    private Consumer<EffectEntity> callback;
    private LivingEntity ownerRef;

    public EffectEntity(EntityType<? extends EffectEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(SCALE, 1f);
        builder.define(ROLL, 0f);
        builder.define(MAX_LIFE, 20);
        builder.define(OWNER_ID, -1);
    }

    /** Configuração inicial (servidor, antes do addFreshEntity). */
    public EffectEntity setup(int kind, float scale, int maxLife, LivingEntity owner) {
        this.entityData.set(KIND, kind);
        this.entityData.set(SCALE, scale);
        this.entityData.set(MAX_LIFE, Math.max(1, maxLife));
        this.entityData.set(OWNER_ID, owner == null ? -1 : owner.getId());
        this.ownerRef = owner;
        return this;
    }

    public int kind() { return this.entityData.get(KIND); }

    public float scale() { return this.entityData.get(SCALE); }

    public void setScale(float s) { this.entityData.set(SCALE, s); }

    public float roll() { return this.entityData.get(ROLL); }

    public void setRoll(float r) { this.entityData.set(ROLL, r); }

    public int life() { return this.life; }

    public int maxLife() { return this.entityData.get(MAX_LIFE); }

    public LivingEntity owner() {
        if (this.ownerRef != null && !this.ownerRef.isRemoved()) return this.ownerRef;
        int id = this.entityData.get(OWNER_ID);
        if (id < 0) return null;
        Entity e = this.level().getEntity(id);
        if (e instanceof LivingEntity l) {
            this.ownerRef = l;
            return l;
        }
        return null;
    }

    /** Só servidor; não persiste (some ao recarregar o mundo). */
    public EffectEntity onTick(Consumer<EffectEntity> cb) {
        this.callback = cb;
        return this;
    }

    /** Move sozinho por tick, sem colisão (a técnica checa impacto no callback). */
    public EffectEntity velocity(Vec3 perTick) {
        this.setDeltaMovement(perTick == null ? Vec3.ZERO : perTick);
        this.hurtMarked = true;
        return this;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = this.getDeltaMovement();
        if (v.lengthSqr() > 1.0E-8) {
            this.setPos(this.getX() + v.x, this.getY() + v.y, this.getZ() + v.z);
        }
        this.life++;
        if (!this.level().isClientSide()) {
            if (this.callback != null && !this.isRemoved()) {
                try {
                    this.callback.accept(this);
                } catch (Throwable t) {
                    JJKMod.LOGGER.error(JJKIds.LOG + "callback de EffectEntity (kind " + kind() + ") falhou; efeito removido", t);
                    this.callback = null;
                    this.discard();
                    return;
                }
            }
            if (this.life >= maxLife()) this.discard();
        } else if (this.life > maxLife() + 40) {
            this.discard(); // segurança no cliente caso o pacote de remoção se perca
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        // não persiste: se algum dia for carregada do disco, some no primeiro tick
        this.entityData.set(MAX_LIFE, 1);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        return distanceSqr < 256.0 * 256.0;
    }
}
