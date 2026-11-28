package jjk.entity;

import java.util.UUID;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.Combat;
import jjk.core.Domains;
import jjk.core.FX;
import jjk.core.JJKData;
import jjk.entity.ai.AttackPicker;
import jjk.entity.ai.BossCastGoal;
import jjk.entity.ai.BossStrafeGoal;
import jjk.entity.ai.GuardedTargetGoal;
import jjk.entity.ai.RivalTargetGoal;
import jjk.logic.CharacterType;
import jjk.logic.Variant;
import jjk.technique.TechniqueRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Base dos bosses (Gojo / Sukuna): boss bar, 3 fases, cooldown global, telégrafo, canal, falas, rival de duelo.
 * As técnicas são AS MESMAS do registro ({@link TechniqueRegistry#useFree}).
 */
public abstract class JJKBoss extends Monster {
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(JJKBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CASTING =
            SynchedEntityData.defineId(JJKBoss.class, EntityDataSerializers.BOOLEAN);

    protected final ServerBossEvent bossEvent;

    private boolean setupDone;
    private boolean spawnQuoted;
    private boolean deathQuoted;
    private boolean provoked;

    private int globalCd = 40;
    private AttackPicker.Attack pending;
    private int pendingTicks;
    private AttackPicker.Attack channel;
    private int channelTicks;

    private int speechCd;
    private LivingEntity checkTarget;
    private float checkHealth;
    private int checkAt = -1;
    private LivingEntity lastTarget;
    private int fightTicks;
    private int tauntAt = 300;
    private int spacingTicks;
    private int holdUntil = -1;

    private UUID rivalId;
    private JJKBoss rivalCache;

    /** quantas técnicas já acertou em sequência de uso (subclasses usam para abrir janelas). */
    protected int techCount;

    protected JJKBoss(EntityType<? extends JJKBoss> type, Level level) {
        super(type, level);
        this.bossEvent = new ServerBossEvent(barName(1), barColor(), BossEvent.BossBarOverlay.NOTCHED_10);
        this.bossEvent.setDarkenScreen(false);
        this.bossEvent.setCreateWorldFog(false);
        this.setPersistenceRequired();
    }

    // ------------------------------------------------------------------ o que cada boss define
    protected abstract CharacterType characterType();
    /** "gojo" / "sukuna" — usado em "quote.jjk.boss.&lt;key&gt;.*" e "gui.jjk.bossbar.&lt;key&gt;.&lt;fase&gt;". */
    protected abstract String bossKey();
    protected abstract BossEvent.BossBarColor barColor();
    protected abstract ChatFormatting barFormat();
    /** setCharacter + dedos/toggles. Chamado no 1º tick e de novo se o attachment vier vazio. */
    protected abstract void setupCharacter(ServerLevel level);
    protected abstract String domainId();
    protected abstract int domainAnim();
    protected abstract String auraParticle();
    protected abstract String telegraphSound();
    /** chance (0..1) de preferir combate à distância (strafe) depois de uma técnica. */
    protected abstract float spacingChance();
    /** Monta a lista de ataques para a distância/fase/estado atuais. */
    protected abstract void buildAttacks(ServerLevel level, LivingEntity target, double dist, AttackPicker picker);

    protected void onPhase(ServerLevel level, int phase) {}
    /** todo tick, vivo (mesmo sem alvo): janelas do Infinito, despertar, regeneração única... */
    protected void upkeep(ServerLevel level) {}
    /** combos próprios (ex.: levitar + queda). true = ocupado neste tick. */
    protected boolean tickSpecial(ServerLevel level, LivingEntity target) { return false; }
    protected void onFired(ServerLevel level, AttackPicker.Attack attack, LivingEntity target) {}

    // ------------------------------------------------------------------ estado público
    /** 1..3 (sincronizado com o cliente — o renderer pode usar para pose/expressão). */
    public int phase() { return this.entityData.get(DATA_PHASE); }

    /** true enquanto telegrafa/canaliza/está parado na cinemática (sincronizado). */
    public boolean isCasting() { return this.entityData.get(DATA_CASTING); }

    protected void setCasting(boolean v) {
        if (this.entityData.get(DATA_CASTING) != v) this.entityData.set(DATA_CASTING, v);
    }

    private void setPhase(int phase) { this.entityData.set(DATA_PHASE, Mth.clamp(phase, 1, 3)); }

    /** quem o boss encara enquanto está parado: alvo, ou o rival durante a cinemática. */
    public LivingEntity focus() {
        LivingEntity t = getTarget();
        if (t != null && t.isAlive()) return t;
        return rival();
    }

    public boolean wantsSpacing() { return spacingTicks > 0; }
    public double spacingMin() { return 6.0; }
    public double spacingMax() { return 13.0; }

    // ------------------------------------------------------------------ duelo (Shinjuku)
    public void setRival(JJKBoss other) {
        this.rivalId = other == null ? null : other.getUUID();
        this.rivalCache = other;
        this.provoked = false;
    }

    public boolean hasRival() { return rival() != null; }

    public boolean isRivalOf(LivingEntity other) {
        return other != null && rivalId != null && rivalId.equals(other.getUUID());
    }

    /** rival vivo ou null. */
    public JJKBoss rival() {
        if (rivalId == null) return null;
        if (rivalCache != null) {
            if (rivalCache.isAlive() && !rivalCache.isRemoved()) return rivalCache;
            rivalCache = null;
        }
        if (level() instanceof ServerLevel sl) {
            Entity e = sl.getEntity(rivalId);
            if (e instanceof JJKBoss b && b.isAlive()) {
                rivalCache = b;
                return b;
            }
        }
        return null;
    }

    /** em duelo, ignora jogadores até ser atacado por um. */
    public boolean ignoresPlayers() { return !provoked && rival() != null; }

    /** fica parado (encarando o rival/alvo) por {@code ticks} — usado na cinemática. */
    public void hold(int ticks) { this.holdUntil = this.tickCount + Math.max(0, ticks); }

    // ------------------------------------------------------------------ registro de dados / goals
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PHASE, 1);
        builder.define(DATA_CASTING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new BossCastGoal(this));
        this.goalSelector.addGoal(2, new BossStrafeGoal(this));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0f));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new RivalTargetGoal(this));
        this.targetSelector.addGoal(3, new GuardedTargetGoal<>(this, JJKBoss.class, false, this::hasRival) {
            @Override
            public boolean canUse() {
                return super.canUse() && this.target != null && isRivalOf(this.target);
            }
        });
        this.targetSelector.addGoal(4, new GuardedTargetGoal<>(this, Player.class, true, () -> !ignoresPlayers()));
    }

    // ------------------------------------------------------------------ não despawna / imune a queda
    @Override
    public void checkDespawn() {
        // boss nunca despawna (nem longe, nem no Pacífico)
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) { return false; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL)) return false;
        boolean ok = super.hurtServer(level, source, amount);
        try {
            if (ok) {
                if (source.getEntity() instanceof Player) provoked = true;
                if (isAlive() && amount >= getMaxHealth() * 0.08f) say("hurt");
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro no hurt do boss", t);
        }
        return ok;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (target instanceof LivingEntity living) {
            try {
                float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
                swing(InteractionHand.MAIN_HAND);
                FX.sound(level, position(), "punch", 1.0f, 0.9f + this.random.nextFloat() * 0.2f);
                return Combat.hurt(this, living, dmg, Combat.MELEE);
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro no melee do boss", t);
                return false;
            }
        }
        return super.doHurtTarget(level, target);
    }

    // ------------------------------------------------------------------ boss bar
    protected Component barName(int phase) {
        return Component.translatable("gui.jjk.bossbar." + bossKey() + "." + Mth.clamp(phase, 1, 3))
                .withStyle(barFormat(), ChatFormatting.BOLD);
    }

    private void applyBar() {
        int p = phase();
        bossEvent.setName(barName(p));
        bossEvent.setDarkenScreen(p >= 3);
        bossEvent.setCreateWorldFog(p >= 3);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    // ------------------------------------------------------------------ falas
    protected String quoteKey(String suffix) { return "quote.jjk.boss." + bossKey() + "." + suffix; }

    /** fala respeitando o cooldown de fala. */
    public void say(String suffix) {
        if (speechCd > 0 || !(level() instanceof ServerLevel)) return;
        speechCd = 100;
        FX.quote(this, quoteKey(suffix));
    }

    /** fala importante (fase, domínio, morte...): ignora o cooldown. */
    public void sayForce(String suffix) {
        if (!(level() instanceof ServerLevel)) return;
        speechCd = 70;
        FX.quote(this, quoteKey(suffix));
    }

    // ------------------------------------------------------------------ tick
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        try {
            serverTick(sl);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro no tick do boss " + bossKey(), t);
        }
    }

    private void serverTick(ServerLevel sl) {
        if (!setupDone || (tickCount % 40 == 0 && JJKData.character(this) != characterType())) {
            setupDone = true;
            setupCharacter(sl);
            applyBar();
        }
        bossEvent.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0.0f, 1.0f));
        if (!isAlive()) return;

        if (!spawnQuoted && tickCount >= 20) {
            spawnQuoted = true;
            if (rivalId == null) sayForce("spawn");
        }
        if (tickCount % 20 == 0) JJKData.setEnergy(this, JJKData.maxEnergy(this));
        if (speechCd > 0) speechCd--;
        if (spacingTicks > 0) spacingTicks--;

        // fases (nunca voltam)
        float ratio = getHealth() / getMaxHealth();
        int want = ratio > 0.66f ? 1 : ratio > 0.33f ? 2 : 3;
        while (phase() < want) {
            int next = phase() + 1;
            setPhase(next);
            applyBar();
            onPhase(sl, next);
        }

        upkeep(sl);

        // matou o alvo?
        LivingEntity target = getTarget();
        if (target != null && target.isAlive()) {
            lastTarget = target;
        } else if (lastTarget != null) {
            LivingEntity dead = lastTarget;
            lastTarget = null;
            if (dead.isDeadOrDying() && (dead instanceof Player || dead instanceof JJKBoss)) {
                boolean strong = dead instanceof JJKBoss || JJKData.isJJK(dead) || fightTicks > 1200
                        || dead.getMaxHealth() >= 40.0f;
                sayForce(strong ? "kill_strong" : "kill");
                fightTicks = 0;
            }
        }

        // acertou / errou a última técnica?
        if (checkAt >= 0 && tickCount >= checkAt) {
            checkAt = -1;
            LivingEntity ct = checkTarget;
            checkTarget = null;
            if (ct != null && ct.isAlive() && this.random.nextInt(3) == 0) {
                boolean hit = ct.getHealth() < checkHealth - 0.5f;
                say(hit ? "hit" + (1 + this.random.nextInt(3)) : "miss" + (1 + this.random.nextInt(2)));
            }
        }

        if (isNoAi()) { // paralisado (ex.: preso no Vazio Infinito)
            setCasting(false);
            return;
        }

        // cinemática: parado encarando o rival
        if (holdUntil >= 0) {
            if (tickCount < holdUntil) {
                setCasting(true);
                LivingEntity f = focus();
                if (f != null) face(f);
                return;
            }
            holdUntil = -1;
            setCasting(false);
        }

        if (target == null || !target.isAlive()) {
            pending = null;
            channel = null;
            setCasting(false);
            return;
        }
        fightTicks++;
        if (fightTicks >= tauntAt) {
            tauntAt = fightTicks + 500 + this.random.nextInt(300);
            say("taunt" + (1 + this.random.nextInt(3)));
        }

        // canal em andamento (ex.: Barragem de Desmantelar por 2s, Técnica Reversa)
        if (channel != null) {
            setCasting(true);
            face(target);
            TechniqueRegistry.useFree(this, channel.id());
            if (tickCount % 4 == 0) FX.particles(sl, auraParticle(), position().add(0, 1.0, 0), 4, 0.5, 0.02);
            if (--channelTicks <= 0) {
                AttackPicker.Attack done = channel;
                channel = null;
                setCasting(false);
                globalCd = cooldownBase() + this.random.nextInt(11);
                techCount++;
                rollSpacing();
                onFired(sl, done, target);
            }
            return;
        }

        // telégrafo de ataque grande
        if (pending != null) {
            setCasting(true);
            face(target);
            if (pendingTicks % 3 == 0) {
                FX.ring(sl, auraParticle(), position().add(0, 0.15, 0), 1.2 + pendingTicks * 0.08, 20);
            }
            if (--pendingTicks <= 0) {
                AttackPicker.Attack a = pending;
                pending = null;
                setCasting(false);
                fire(sl, a, target);
            }
            return;
        }

        if (tickSpecial(sl, target)) return;

        if (globalCd > 0) {
            globalCd--;
            return;
        }
        double dist = distanceTo(target);
        AttackPicker picker = new AttackPicker();
        buildAttacks(sl, target, dist, picker);
        AttackPicker.Attack choice = picker.pick(this.random, this::ready);
        if (choice == null) {
            globalCd = 10;
            return;
        }
        begin(sl, choice, target);
    }

    // ------------------------------------------------------------------ execução de técnicas
    protected boolean ready(String id) { return JJKData.cooldownLeft(this, id) <= 0; }

    /** cooldown global entre técnicas: menor a cada fase (50 / 40 / 30 ticks, + até 10 aleatórios). */
    protected int cooldownBase() { return phase() >= 3 ? 30 : phase() == 2 ? 40 : 50; }

    protected void setGlobalCooldown(int ticks) { this.globalCd = Math.max(0, ticks); }

    protected void rollSpacing() {
        spacingTicks = this.random.nextFloat() < spacingChance() ? 50 + this.random.nextInt(50) : 0;
    }

    /** vira o corpo e a cabeça para o alvo imediatamente (as técnicas usam o olhar do mob / mob.getTarget()). */
    public void face(LivingEntity target) {
        this.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        this.getLookControl().setLookAt(target, 360.0f, 360.0f);
    }

    protected void begin(ServerLevel sl, AttackPicker.Attack a, LivingEntity target) {
        face(target);
        if (a.channelTicks() > 0) {
            channel = a;
            channelTicks = a.channelTicks();
            if (a.anim() != JJKIds.ANIM_NONE) JJKData.playAnim(this, a.anim());
            setCasting(true);
            return;
        }
        if (a.telegraph()) {
            pending = a;
            pendingTicks = a.chargeBase() != null || a.domain() ? 25 : 15;
            if (a.anim() != JJKIds.ANIM_NONE) JJKData.playAnim(this, a.anim());
            FX.ring(sl, auraParticle(), position().add(0, 0.15, 0), 1.6, 28);
            FX.sound(sl, position(), telegraphSound(), 0.9f, 1.25f);
            setCasting(true);
            return;
        }
        fire(sl, a, target);
    }

    protected void fire(ServerLevel sl, AttackPicker.Attack a, LivingEntity target) {
        face(target);
        JJKData.setEnergy(this, JJKData.maxEnergy(this));
        float before = target.getHealth();
        boolean ok;
        if (a.domain()) {
            ok = openDomain();
        } else if (a.chargeBase() != null) {
            ok = TechniqueRegistry.use(this, a.chargeBase(), 40, Variant.CHARGED)
                    || TechniqueRegistry.useFree(this, a.id());
        } else {
            ok = TechniqueRegistry.useFree(this, a.id());
        }
        if (!ok) {
            globalCd = 10;
            return;
        }
        globalCd = cooldownBase() + this.random.nextInt(11);
        techCount++;
        checkTarget = target;
        checkHealth = before;
        checkAt = tickCount + 30;
        rollSpacing();
        onFired(sl, a, target);
    }

    /** agenda a expansão de domínio com telégrafo (usado ao entrar na fase 3). */
    protected void queueDomain() {
        if (!(level() instanceof ServerLevel sl)) return;
        if (Domains.hasDomain(this) || !ready(domainId())) return;
        channel = null;
        pending = new AttackPicker.Attack(domainId(), 1, true, domainAnim(), 0, null, true);
        pendingTicks = 25;
        JJKData.playAnim(this, domainAnim());
        FX.ring(sl, auraParticle(), position().add(0, 0.15, 0), 2.2, 36);
        setCasting(true);
    }

    /** Abre o domínio AGORA (enche o medidor antes). Usado pela IA e pela cinemática de Shinjuku. */
    public boolean openDomain() {
        if (!(level() instanceof ServerLevel) || !isAlive()) return false;
        if (Domains.hasDomain(this)) return false;
        LivingEntity f = focus();
        if (f != null) face(f);
        JJKData.addDomainMeter(this, 100.0f);
        JJKData.setEnergy(this, JJKData.maxEnergy(this));
        JJKData.playAnim(this, domainAnim());
        boolean ok = TechniqueRegistry.useFree(this, domainId());
        if (ok) sayForce("domain");
        return ok;
    }

    // ------------------------------------------------------------------ morte
    @Override
    public void die(DamageSource source) {
        try {
            if (!deathQuoted && level() instanceof ServerLevel) {
                deathQuoted = true;
                FX.quote(this, quoteKey("death"));
                if (Domains.hasDomain(this)) Domains.close(this, true);
            }
            this.bossEvent.removeAllPlayers();
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro na morte do boss", t);
        }
        super.die(source);
    }

    // ------------------------------------------------------------------ persistência
    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("JJKPhase", phase());
        output.putBoolean("JJKSpoke", spawnQuoted);
        output.putBoolean("JJKProvoked", provoked);
        output.putString("JJKRival", rivalId == null ? "" : rivalId.toString());
        saveBoss(output);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setPhase(input.getIntOr("JJKPhase", 1));
        spawnQuoted = input.getBooleanOr("JJKSpoke", false);
        provoked = input.getBooleanOr("JJKProvoked", false);
        String rival = input.getStringOr("JJKRival", "");
        rivalCache = null;
        rivalId = null;
        if (!rival.isEmpty()) {
            try {
                rivalId = UUID.fromString(rival);
            } catch (IllegalArgumentException e) {
                rivalId = null;
            }
        }
        setupDone = false; // reaplica personagem/boss bar no próximo tick
        loadBoss(input);
    }

    protected void saveBoss(ValueOutput output) {}
    protected void loadBoss(ValueInput input) {}
}
