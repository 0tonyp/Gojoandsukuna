# VERIFICAR — APIs e formatos NÃO confirmados nesta sessão
O build do Gradle não pôde rodar na nuvem (Maven do Fabric e hosts da Mojang bloqueados, só Java 21).
Tudo abaixo foi escrito com o melhor conhecimento dos nomes oficiais Mojang 26.x / Fabric API e precisa ser
conferido no primeiro `./gradlew build` real. Formato: `arquivo:linha — o que conferir`.
Ordem sugerida: G (build) → A1 (núcleo) → E/F1/F2 (registros) → A2 (GUI) → D1/D2 (render, a parte mais arriscada).

**Total: 146 itens.**

## Agente A2 (19 itens)

# verificar — A2 (núcleo do cliente)

Toda a API de desenho 2D está isolada em `jjk/client/hud/Draw.java`; se um nome mudou na 26.3, conserte só lá.

- src/main/java/jjk/client/hud/Draw.java:134 — `GuiGraphicsExtractor.text(Font, String|Component|FormattedCharSequence, int, int, int argb, boolean shadow)` (em 1.21.x era `drawString`); se não existir, trocar por `drawString`.
- src/main/java/jjk/client/hud/Draw.java:55 — `fill(int,int,int,int,int)` e `fillGradient(x1,y1,x2,y2,top,bottom)` em GuiGraphicsExtractor.
- src/main/java/jjk/client/hud/Draw.java:193 — `blit(RenderPipeline, Identifier, x, y, u, v, w, h, regionW, regionH, texW, texH, int color)` (12 args + cor) e `net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED`.
- src/main/java/jjk/client/hud/Draw.java:155 — `g.pose()` devolve `Matrix3x2fStack` (pushMatrix/popMatrix/translate(float,float)/scale(float,float)).
- src/main/java/jjk/client/hud/Draw.java:175 — `Font.split(FormattedText, int)` → `List<FormattedCharSequence>` e `font.lineHeight`.
- src/main/java/jjk/client/hud/JJKHud.java:54 — `HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier, HudElement)`; o lambda assume o método funcional `(GuiGraphicsExtractor, DeltaTracker)`.
- src/main/java/jjk/client/hud/JJKHud.java:111 — `guiWidth()/guiHeight()` em GuiGraphicsExtractor; `DeltaTracker.getGameTimeDeltaPartialTick(boolean)`; `mc.options.hideGui`.
- src/main/java/jjk/client/hud/JJKHud.java:395 — `Entity.pick(double, float, boolean)`, `ClientLevel.entitiesForRendering()`, `AABB.clip(Vec3, Vec3)` → Optional<Vec3>, `getEyePosition()`, `getViewVector(float)`.
- src/main/java/jjk/client/input/JJKKeys.java:44 — `KeyMapping.Category.register(Identifier)` e chave de tradução gerada (`key.category.jjk.main`).
- src/main/java/jjk/client/input/JJKKeys.java:82 — pacote/nome Fabric: `net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping` (1.21: `keybinding.v1.KeyBindingHelper.registerKeyBinding`); construtor `KeyMapping(String, InputConstants.Type, int, KeyMapping.Category)`.
- src/main/java/jjk/client/input/JJKKeys.java:65 — `ClientTickEvents.START_CLIENT_TICK/END_CLIENT_TICK`; `ClientPlayNetworking.canSend(CustomPacketPayload.Type)`.
- src/main/java/jjk/client/input/JJKKeys.java:221 — campos de `Options`: keyUp/keyDown/keyLeft/keyRight/keyJump/keySprint/keyShift/keyAttack/keyUse/keyPickItem/keyDrop/keySwapOffhand; `KeyMapping.setDown/consumeClick/isDown/getTranslatedKeyMessage`.
- src/main/java/jjk/client/net/ClientNet.java:19 — `ClientPlayNetworking.registerGlobalReceiver(Type, (payload, context) -> ...)` e `context.client()`. Os campos de ScreenFxS2C são lidos por reflexão (ordem dos componentes) porque o componente `type` do contrato colide com `CustomPacketPayload.type()`.
- src/main/java/jjk/core/net/ScreenFxS2C.java:9 — (arquivo de A1) record com componente `int type` + override `type()` devolvendo `Type<>` NÃO compila (acessor duplicado). Renomear o componente (ex.: `fxType`); ClientNet já funciona com qualquer nome.
- src/main/java/jjk/client/screen/TechniqueWheelScreen.java:120 — `Screen.extractBackground(GuiGraphicsExtractor,int,int,float)` (1.21: renderBackground) e `extractRenderState(GuiGraphicsExtractor,int,int,float)` (1.21: render); também em StatusScreen/ConfigScreen.
- src/main/java/jjk/client/screen/TechniqueWheelScreen.java:325 — `mouseClicked(MouseButtonEvent, boolean)`, `mouseReleased(MouseButtonEvent)`, `event.x()/y()/button()` (net.minecraft.client.input.MouseButtonEvent).
- src/main/java/jjk/client/screen/TechniqueWheelScreen.java:112 — `SimpleSoundInstance.forUI(SoundEvent, float)` e `JJKSounds.get(String)` devolvendo SoundEvent.
- src/main/java/jjk/client/screen/ConfigScreen.java:146 — `AbstractSliderButton(x,y,w,h,Component,double)`, campo protegido `value`, `updateMessage()/applyValue()`; `Button.builder(..).bounds(..).build()`, `Button.setMessage`.
- src/main/java/jjk/client/screen/StatusScreen.java:52 — `Screen.addRenderableWidget`, `this.font`, `this.title`, `isPauseScreen()`, `onClose()`.

## Agente B (25 itens)

# verificar — agente B (técnicas do Gojo, `jjk/technique/gojo/**`)

Parse de sintaxe (javac 21, parar em PARSE) passou nos 9 arquivos. Nada foi compilado contra Minecraft/Fabric — conferir em 26.3:

- src/main/java/jjk/technique/gojo/GojoPassives.java:33 — pacote de `Creeper` (`net.minecraft.world.entity.monster.Creeper`; em 26.x alguns monstros foram para subpacotes) e `Creeper.getSwellDir()` (linha 146).
- src/main/java/jjk/technique/gojo/GojoPassives.java:34 — `net.minecraft.world.entity.monster.Enemy` continua nesse pacote.
- src/main/java/jjk/technique/gojo/GojoPassives.java:143 — `PrimedTnt.getFuse()` e pacote `net.minecraft.world.entity.item.PrimedTnt`.
- src/main/java/jjk/technique/gojo/GojoPassives.java:140 — `Entity.fallDistance` campo público (double em 1.21.5+) e `Entity.resetFallDistance()` (154 e demais usos).
- src/main/java/jjk/technique/gojo/GojoPassives.java:111 — nomes pós-1.21.5 de `MobEffects`: `NIGHT_VISION`, `STRENGTH` (218), `SPEED` (219), `SLOW_FALLING` (GojoMobility.java:153); construtores `MobEffectInstance(Holder, int, int)` e `(Holder, int, int, boolean, boolean, boolean)`; `isInfiniteDuration()` (112).
- src/main/java/jjk/technique/gojo/GojoPassives.java:117 — `Attributes.ENTITY_INTERACTION_RANGE` / `BLOCK_INTERACTION_RANGE` como `Holder<Attribute>`; `LivingEntity.getAttribute(Holder)`; `AttributeInstance.hasModifier(Identifier)` / `addTransientModifier` (128) / `removeModifier(Identifier)`; `new AttributeModifier(Identifier, double, Operation.ADD_VALUE)`.
- src/main/java/jjk/technique/gojo/GojoPassives.java:185 — `Projectile.setOwner(Entity)` e `Projectile.shoot(double,double,double,float,float)` (186; também GojoRed.java:77-78); `Projectile.getOwner()`; pacote `net.minecraft.world.entity.projectile.Projectile`.
- src/main/java/jjk/technique/gojo/GojoRed.java:91 — campos públicos `Entity.xo/yo/zo` (posição do tick anterior) usados para medir a velocidade real do FX_SLASH.
- src/main/java/jjk/technique/gojo/GojoRed.java:207 — campo público `Entity.horizontalCollision` (atualizado no servidor só para mobs; jogador-alvo cai no ramo `onGround`).
- src/main/java/jjk/technique/gojo/GojoMobility.java:69 — `Level.noCollision(Entity, AABB)` e `AABB.move(Vec3)`.
- src/main/java/jjk/technique/gojo/GojoMobility.java:78 — `Entity.teleportTo(double,double,double)` para ServerPlayer e para Mob (boss).
- src/main/java/jjk/technique/gojo/GojoMobility.java:103 — `Vec3.atBottomCenterOf(Vec3i)`; `GlobalPos.of(ResourceKey<Level>, BlockPos)`, `GlobalPos.dimension()/pos()` (linhas 91-103).
- src/main/java/jjk/technique/gojo/GojoMobility.java:127 — `Level.isLoaded(BlockPos)`.
- src/main/java/jjk/technique/gojo/GojoMobility.java:188 — `Player.getAbilities()` → `Abilities.mayfly/flying` públicos, `Player.onUpdateAbilities()`, `ServerPlayer.isCreative()/isSpectator()`.
- src/main/java/jjk/technique/gojo/GojoUtil.java:118 — `new ClipContext(Vec3, Vec3, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, Entity)` e `Level.clip` → `BlockHitResult`.
- src/main/java/jjk/technique/gojo/GojoUtil.java:137 — `ServerPlayer.sendSystemMessage(Component, boolean overlay)` (actionbar das mensagens da Marca de Retorno).
- src/main/java/jjk/technique/gojo/GojoUtil.java:110 — `Level.getEntitiesOfClass(Class, AABB, Predicate)` com `EffectEntity` (também GojoPurple.java:62) e `Level.getEntities(Entity, AABB, Predicate)` (GojoBlue.java, GojoRed.java).
- src/main/java/jjk/technique/gojo/GojoQuotes.java:27 — `Entity.level().getGameTime()` e `LivingEntity.getRandom()` → `RandomSource.nextFloat/nextInt/nextDouble/nextBoolean`.

## Dependências do contrato (conferir quando A1/G entregarem)
- `Combat.stoppedProjectiles(LivingEntity)` → `List<Projectile>` (GojoPassives.java, `counter`) — não está no CONTRATO.md, veio só do briefing.
- `jjk.logic.Interactions.bluePullsFuga()/redDeflectsDismantle()/sureHitLands(boolean,boolean)` — usados como portões das interações.
- `Combat.knockback/pull` precisam sincronizar a velocidade com o cliente quando o alvo é ServerPlayer (uso no próprio caster: blue_self, sky_fall, levitation).
- `EffectEntity.velocity(...)` chamado de novo a cada tick (orbitais do Azul, esferas da carga do Roxo, Fuga puxada, corte rebatido) precisa SUBSTITUIR a velocidade anterior.
- `EffectEntity.onTick(...)`: uso só nos projéteis que eu mesmo crio (red_long_range, Roxo, Chuva Roxa); nunca sobrescrevo o callback dos efeitos do Sukuna.
- `Domains.open(...)` devolvendo false quando não abre; o `t` do `DomainTick` começando em 0.
- `TechniqueRegistry.setToggle(e, "infinity", true)` chamado de dentro de uma PassiveAction (Infinito Automático).

## Agente C (24 itens)

# verificar/C.md — agente C (Sukuna + gerais). Sem build nesta sessão: conferir no primeiro compile.
- src/main/java/jjk/technique/general/TechUtil.java:105 — campo público `Entity.hurtMarked` ainda existe em 26.3 (sincroniza velocidade p/ o cliente).
- src/main/java/jjk/technique/general/TechUtil.java:109 — construtor `MobEffectInstance(Holder<MobEffect>, int, int, boolean ambient, boolean visible, boolean showIcon)`.
- src/main/java/jjk/technique/general/TechUtil.java:116 — `MobEffectInstance.getEffect()` devolve `Holder<MobEffect>`; `MobEffect.getCategory()`; `LivingEntity.removeEffect(Holder)`.
- src/main/java/jjk/technique/general/TechUtil.java:123 — `ServerPlayer.displayClientMessage(Component, boolean actionBar)` (nome em 26.3).
- src/main/java/jjk/technique/general/TechUtil.java:129 — `BlockState.getCollisionShape(BlockGetter, BlockPos)`, `getDestroySpeed(BlockGetter, BlockPos)`, `getFluidState()`.
- src/main/java/jjk/technique/general/TechUtil.java:81 — `Level.getEntitiesOfClass(Class, AABB)` (overload de 2 args).
- src/main/java/jjk/technique/general/GeneralTechniques.java:60 — nomes pós-1.21.5: `MobEffects.STRENGTH/SPEED/RESISTANCE/SLOWNESS/WEAKNESS/GLOWING/DARKNESS` (antes DAMAGE_BOOST/MOVEMENT_SPEED/DAMAGE_RESISTANCE/MOVEMENT_SLOWDOWN).
- src/main/java/jjk/technique/general/GeneralTechniques.java:311 — campo público `Entity.invulnerableTime` (i-frames da Investida).
- src/main/java/jjk/technique/general/GeneralTechniques.java:177 — `Entity.setPos(double,double,double)` em EffectEntity sincroniza posição (FX que segue o caster); `isRemoved()`.
- src/main/java/jjk/technique/general/GeneralTechniques.java:312 — `Entity.resetFallDistance()`; `onGround()`; `isInWater()`.
- src/main/java/jjk/technique/general/GeneralTechniques.java:404 — `Component.translatable(String, Object...)` com Integer/Component como args.
- src/main/java/jjk/technique/sukuna/SukunaTechniques.java:203 — `AttributeInstance.addOrUpdateTransientModifier(AttributeModifier)`, `removeModifier(Identifier)`, `new AttributeModifier(Identifier, double, Operation)`, `LivingEntity.getAttribute(Holder<Attribute>)`.
- src/main/java/jjk/technique/sukuna/SukunaTechniques.java:213 — `Attributes.SCALE / STEP_HEIGHT / ENTITY_INTERACTION_RANGE / BLOCK_INTERACTION_RANGE`; `Operation.ADD_VALUE / ADD_MULTIPLIED_BASE`.
- src/main/java/jjk/technique/sukuna/SukunaTechniques.java:91 — `Mob.getNavigation().moveTo(x,y,z,speed)`, `Mob.setTarget(null)`, interface `net.minecraft.world.entity.monster.Enemy`.
- src/main/java/jjk/technique/sukuna/SukunaTechniques.java:356 — `Entity.teleportTo(double,double,double)` (Agarrar); `Entity.horizontalCollision` público.
- src/main/java/jjk/technique/sukuna/SukunaTechniques.java:141 — `ServerPlayer.sendSystemMessage(Component)`.
- src/main/java/jjk/technique/sukuna/SukunaTechniques.java:182 — `Entity.clearFire()` / `isOnFire()`.
- src/main/java/jjk/technique/sukuna/SukunaFire.java:42 — `Entity.igniteForSeconds(float)`.
- src/main/java/jjk/technique/sukuna/SukunaFire.java:218 — `DomainInstance.owner/center/radius` públicos e `sureHitVictims()`; `Domains.open` devolve false sem efeitos colaterais.
- src/main/java/jjk/technique/sukuna/SukunaSlashes.java:39 — convenção do renderer (D2): roll 0 = crescente horizontal, 90 = vertical; yaw/pitch do FX no padrão vanilla (yaw = atan2(-x, z)).
- src/main/java/jjk/technique/sukuna/SukunaSlashes.java:45 — o callback `onTick` do EffectEntity roda DEPOIS do movimento por `velocity` no mesmo tick (se rodar antes, só atrasa 1 tick; a varredura usa posição anterior→atual).
- src/main/java/jjk/technique/sukuna/SukunaVoice.java:31 — `Entity.level()`, `LivingEntity.getRandom()` (RandomSource), `Level.getRandom()`.
- src/main/java/jjk/technique/general/TechUtil.java:145 — `BlockBreaker.temp` aceita substituir AR por fogo e restaurar (fogo vanilla pode se espalhar conforme a gamerule).
- Métodos de `TechniqueContext` (player/eye/look/target/aim/near/fail/anim/quote) precisam ser `public` (uso a partir de `jjk.technique.sukuna`/`general`).

## Agente F1 (26 itens)

# verificar — F1 (bosses / entidades)

- src/main/java/jjk/entity/JJKEntities.java:22 — `EntityType.Builder`: `.eyeHeight(float)`, `.updateInterval(int)`, `.noSave()`, `.fireImmune()`, `.clientTrackingRange(int)` e `build(ResourceKey<EntityType<?>>)` em 26.3.
- src/main/java/jjk/entity/JJKEntities.java:50 — `Registry.register(BuiltInRegistries.ENTITY_TYPE, ResourceKey, EntityType)` (overload com ResourceKey).
- src/main/java/jjk/entity/JJKEntities.java:55 — pacote `net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry` e `register(EntityType, AttributeSupplier.Builder)`.
- src/main/java/jjk/entity/JJKEntities.java:60 — `UseEntityCallback` (5 parâmetros: player, level, hand, entity, hitResult → `InteractionResult`); `level.isClientSide()`.
- src/main/java/jjk/entity/JJKBoss.java:89 — construtor `ServerBossEvent(Component, BossBarColor, BossBarOverlay)` (alguma versão nova pode pedir UUID) + `setDarkenScreen/setCreateWorldFog/setName/setProgress/addPlayer/removePlayer/removeAllPlayers`.
- src/main/java/jjk/entity/JJKBoss.java:164 — `ServerLevel.getEntity(UUID)` devolvendo `Entity`.
- src/main/java/jjk/entity/JJKBoss.java:181 — `defineSynchedData(SynchedEntityData.Builder)` + `SynchedEntityData.defineId` + `EntityDataSerializers.INT/BOOLEAN`.
- src/main/java/jjk/entity/JJKBoss.java:189 — construtores dos goals vanilla: `MeleeAttackGoal(PathfinderMob,double,boolean)`, `WaterAvoidingRandomStrollGoal(PathfinderMob,double)`, `LookAtPlayerGoal(Mob,Class,float)`, `HurtByTargetGoal(PathfinderMob, Class...)`.
- src/main/java/jjk/entity/JJKBoss.java:210 — `Mob.checkDespawn()` público sem parâmetros (sobrescrito vazio para nunca despawnar) e `removeWhenFarAway(double)`.
- src/main/java/jjk/entity/JJKBoss.java:218 — `hurtServer(ServerLevel, DamageSource, float)` e `DamageTypeTags.IS_FALL`.
- src/main/java/jjk/entity/JJKBoss.java:233 — assinatura `Mob.doHurtTarget(ServerLevel, Entity)` (melee do boss passa por `Combat.hurt(..., MELEE)`).
- src/main/java/jjk/entity/JJKBoss.java:262 — `startSeenByPlayer(ServerPlayer)` / `stopSeenByPlayer(ServerPlayer)`.
- src/main/java/jjk/entity/JJKBoss.java:451 — `Entity.lookAt(EntityAnchorArgument.Anchor, Vec3)` e `LookControl.setLookAt(Entity, float, float)`.
- src/main/java/jjk/entity/JJKBoss.java:530 — `LivingEntity.die(DamageSource)`.
- src/main/java/jjk/entity/JJKBoss.java:545 — `addAdditionalSaveData(ValueOutput)`/`readAdditionalSaveData(ValueInput)` declarados `public` (compila se o pai for protected ou public); `putInt/putBoolean/putString`, `getIntOr/getBooleanOr/getStringOr`.
- src/main/java/jjk/entity/JJKBoss.java:381 — canais de boss: `TechniqueRegistry.useFree(boss, idDeCanal)` é chamado A CADA TICK por 40 ticks (dismantle_barrage, reverse_technique, superior_reverse). Conferir com A1 se `useFree` de técnica CHANNEL executa um tick do canal por chamada (se iniciar um canal persistente ou aplicar cooldown na 1ª chamada, só o primeiro tick terá efeito).
- src/main/java/jjk/entity/JJKBoss.java:478 — técnicas CHARGE: `TechniqueRegistry.use(boss, base, 40, Variant.CHARGED)` com fallback `useFree(boss, id)`; conferir se `use` resolve a variante a partir da base (blue→blue_charged; purple/fuga/world_slash ficam na base com carga total).
- src/main/java/jjk/entity/GojoBoss.java:44 — campo `Mob.xpReward` (protected int) e atributo `Attributes.FALL_DAMAGE_MULTIPLIER`; `Monster.createMonsterAttributes()`.
- src/main/java/jjk/entity/GojoBoss.java:222 — `dropCustomDeathLoot(ServerLevel, DamageSource, boolean)` e `spawnAtLocation(ServerLevel, ItemStack)`; `JJKItems.BLINDFOLD/FINGER/DUMMY` precisam ser `ItemLike`.
- src/main/java/jjk/entity/TrainingDummy.java:30 — `LivingEntity` não-Mob: em 26.x só `getMainArm()` é abstrato (equipamento fica em `EntityEquipment`); se `getItemBySlot/setItemSlot/getArmorSlots` ainda forem abstratos, implementar vazios.
- src/main/java/jjk/entity/TrainingDummy.java:70 — campo público `Entity.invulnerableTime`; `DamageTypeTags.BYPASSES_INVULNERABILITY`.
- src/main/java/jjk/entity/TrainingDummy.java:100 — `ServerLevel.sendParticles(ParticleOptions, x, y, z, count, dx, dy, dz, speed)`; `ParticleTypes.DAMAGE_INDICATOR/POOF`.
- src/main/java/jjk/entity/TrainingDummy.java:150 — `player.getAbilities().instabuild`, `Inventory.add(ItemStack)`.
- src/main/java/jjk/entity/Shinjuku.java:118 — `ServerLevel.getHeightmapPos(Heightmap.Types, BlockPos)`, `BlockPos.containing(Vec3)`, `Entity.teleportTo(double,double,double)`.
- src/main/java/jjk/entity/ai/GuardedTargetGoal.java:13 — `NearestAttackableTargetGoal(Mob, Class<T>, boolean)` e campo protegido `target` (usado na classe anônima em JJKBoss.registerGoals).
- src/main/java/jjk/entity/ai/BossStrafeGoal.java:62 — `MoveControl.strafe(float forward, float strafe)`.

## Agente F2 (30 itens)

# verificar — F2 (itens, comandos, loot, datagen, dados, lang)

Nada aqui foi compilado (build bloqueado). Só passou no parse do javac 21 (sem erros de sintaxe).

## Java
- src/main/java/jjk/command/JJKCommands.java:68 — `Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)` (forma do contrato; em ≤1.21.10 era `src -> src.hasPermission(2)`).
- src/main/java/jjk/command/JJKCommands.java:261 — `new jjk.core.net.ConfigS2C(String json)` + `ServerPlayNetworking.send(ServerPlayer, payload)`; conferir construtor do record do A1.
- src/main/java/jjk/command/JJKCommands.java:280 — `EntityType.spawn(ServerLevel, BlockPos, EntitySpawnReason)` e a constante `EntitySpawnReason.COMMAND`.
- src/main/java/jjk/command/JJKCommands.java:21 — `jjk.entity.Shinjuku.start(ServerLevel, Vec3)` (F1) precisa existir como método estático público.
- src/main/java/jjk/command/JJKCommands.java:133 — `EntityArgument.getPlayer` sem o argumento `target` deve lançar `IllegalArgumentException` (Brigadier) — é assim que o alvo opcional cai no executor.
- src/main/java/jjk/item/JJKItems.java:51 — `Consumables.defaultFood().build()` (net.minecraft.world.item.component) + `DataComponents.CONSUMABLE` sem `FOOD`: come sem fome em 1,6 s (32 ticks).
- src/main/java/jjk/item/JJKItems.java:67 — `CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)` vanilla (o Fabric repagina abas de mods); se a aba colidir com as vanilla, trocar por `FabricItemGroup.builder()` (nome 26.x do Fabric a confirmar).
- src/main/java/jjk/item/JJKItems.java:97 — `new ItemLore(List<Component>)` + `DataComponents.LORE` como tooltip (evita `appendHoverText`, cuja assinatura mudou em 1.21.5).
- src/main/java/jjk/item/JJKItems.java:103 — `ServerPlayer.sendSystemMessage(Component, boolean overlay)`.
- src/main/java/jjk/item/JJKItems.java:108 — pacotes `ClientboundSetTitlesAnimationPacket(int,int,int)`, `ClientboundSetSubtitleTextPacket`, `ClientboundSetTitleTextPacket` e campo público `ServerPlayer.connection`.
- src/main/java/jjk/item/BlindfoldItem.java:37 — `Item.use(Level, Player, InteractionHand)` → `InteractionResult` (idem TalismanItem.java:30 e FingerItem.java:36); `InteractionResult.SUCCESS/FAIL/PASS` como constantes.
- src/main/java/jjk/item/FingerItem.java:58 — `finishUsingItem(ItemStack, Level, LivingEntity)`; `super` consome 1 via componente CONSUMABLE (devolver `stack` sem chamar `super` = não consumir).
- src/main/java/jjk/item/FingerItem.java:83 — `MobEffects.STRENGTH` / `MobEffects.REGENERATION` (nomes 1.21.5+; antes `DAMAGE_BOOST`).
- src/main/java/jjk/item/SummonItem.java:52 — `EntityType.spawn(ServerLevel, ItemStack, LivingEntity|Player, BlockPos, EntitySpawnReason, boolean, boolean)` e `EntitySpawnReason.SPAWN_ITEM_USE`.
- src/main/java/jjk/item/SummonItem.java:61 — `Entity.setYHeadRot/setYBodyRot` existem em `Entity` (no-op fora de LivingEntity).
- src/main/java/jjk/item/SummonItem.java:66 — `ItemStack.consume(int, LivingEntity)` (idem TalismanItem.java:45).
- src/main/java/jjk/item/TalismanItem.java:49 — `Inventory.add(ItemStack)` e `Player.drop(ItemStack, boolean)`.
- src/main/java/jjk/item/JJKAdvancements.java:48 — `MinecraftServer.getTickCount()` e `ServerTickEvents.END_SERVER_TICK`.
- src/main/java/jjk/item/JJKAdvancements.java:62 — `server.getAdvancements().get(Identifier)` → `AdvancementHolder`; `PlayerAdvancements.getOrStartProgress/award`; `AdvancementProgress.getRemainingCriteria()`.
- src/main/java/jjk/loot/JJKLoot.java:32 — `Identifier.withDefaultNamespace(String)` e `Registries.LOOT_TABLE`.
- src/main/java/jjk/loot/JJKLoot.java:67 — `net.fabricmc.fabric.api.loot.v3.LootTableEvents.MODIFY` com lambda de 4 parâmetros `(key, tableBuilder, source, registries)` e `source.isBuiltin()`.
- src/main/java/jjk/datagen/JJKDatagen.java:35 — `FabricDataGenerator.Pack.addProvider(Factory)` com lambda de 1 parâmetro (tipo `FabricDataOutput`/`FabricPackOutput`, que estende `PackOutput`).
- src/main/java/jjk/datagen/JJKDatagen.java:57 — `PackOutput.getOutputFolder(PackOutput.Target.DATA_PACK|RESOURCE_PACK)` e `DataProvider.saveStable(CachedOutput, JsonElement, Path)`.

## JSON (formatos 26.x)
- src/main/resources/data/jjk/advancement/root.json — `display.background` = `"minecraft:block/crying_obsidian"` (formato 1.21.5+ sem `textures/` nem `.png`; antes era `minecraft:textures/block/crying_obsidian.png`).
- src/main/resources/data/jjk/advancement/root.json — critério `minecraft:inventory_changed` com `"items": [{"items": "#jjk:cursed_objects"}]`.
- src/main/resources/data/jjk/advancement/*.json — `display.icon` = `{"id": "..."}`; `requirements` em OR com o critério `code` (`minecraft:impossible`).
- src/main/resources/data/jjk/advancement/you_were_magnificent.json, the_honored_one.json — `minecraft:player_killed_entity` com `conditions.entity = {"type": "jjk:sukuna"|"jjk:gojo"}` (forma abreviada do predicado).
- src/main/resources/data/jjk/recipe/*.json — ingredientes como string/lista de ids (1.21.2+), `result` = `{"id","count"}`; `category` `equipment`/`misc`.
- src/main/resources/data/jjk/loot_table/entities/{gojo,sukuna}.json — só talismãs; valem se os bosses usarem a loot table padrão do tipo (`jjk:entities/<id>`) além do `dropCustomDeathLoot` do F1.
- src/main/resources/data/jjk/tags/{entity_type/bosses,item/cursed_objects}.json — pastas de tag no singular (1.21+).

## Agente G (22 itens)

# verificar — agente G (build / testes / docs)

Nada daqui pôde ser compilado contra Minecraft/Fabric nesta sessão. Conferir no primeiro `./gradlew build`.

## Build
- build.gradle:3 — plugin `net.fabricmc.fabric-loom` versão `1.19-SNAPSHOT` (valor do template oficial em 2026-11-28); SNAPSHOT muda com o tempo.
- build.gradle:25 — `fabricApi { configureDataGeneration { client = true } }`: confirmar que a tarefa gerada se chama `runDatagen` e que a saída é `src/main/generated`.
- build.gradle:30 — `fabricApi { configureTests { createSourceSet = false; modId; enableGameTests; enableClientGameTests; eula } }`: confirmar nomes das propriedades no Loom 1.19 e o nome da tarefa (`runGameTest`). Se `modId` for rejeitado com `createSourceSet = false`, apague a linha.
- build.gradle:35 — `eula = (findProperty('jjk_eula') ?: 'false')...`: se o Loom exigir `Property<Boolean>` em vez de boolean, use `eula.set(...)`.
- build.gradle:61 — `it.options.release = 25`: exige rodar o Gradle com JDK 25+ (não há toolchain auto-provisionada).
- build.gradle:80 — tarefa `dist` (Copy do `jar`): em 26.x o Loom não tem `remapJar`; se a versão usada ainda gerar `remapJar`, troque `tasks.named('jar')` por `tasks.named('remapJar')`.
- gradle.properties:13 — `fabric_api_version=0.166.2+26.3` (template oficial); conferir em https://fabricmc.net/develop.
- gradle/wrapper/gradle-wrapper.properties:3 — Gradle 9.8.2 (gerado com `gradle wrapper --gradle-version 9.8.2`; `./gradlew --version` rodou aqui e mostrou 9.8.2). Qualquer tarefa além de `--version` falha nesta sessão ao resolver o Loom (maven.fabricmc.net bloqueado).
- src/main/resources/fabric.mod.json — (arquivo do orquestrador) declara `fabricloader >= 0.19.5`, compilamos contra 0.20.1; ok, só anotado.

## GameTests (src/main/java/jjk/gametest/JJKGameTests.java)
- JJKGameTests.java:15 — `net.fabricmc.fabric.api.gametest.v1.GameTest` (anotação do Fabric desde 1.21.5) com atributos `maxTicks` e `required`; confirmar nomes em 26.3.
- JJKGameTests.java:17 — `net.minecraft.gametest.framework.GameTestHelper`: `succeed()`, `getLevel()`, `runAfterDelay(long, Runnable)`.
- JJKGameTests.java:44 — `helper.spawnWithNoFreeWill(EntityType<E extends Mob>, BlockPos)` (posição relativa à estrutura).
- JJKGameTests.java:156 — `helper.makeMockServerPlayerInLevel()` devolvendo `ServerPlayer` (pode ter sido renomeado/removido; o teste é `required = false`).
- JJKGameTests.java:163 — `ItemStack.finishUsingItem(Level, LivingEntity)`: só incrementa dedos se o item `sukuna_finger` consumir via `finishUsingItem` (se F consumir direto em `use(...)`, trocar a chamada).
- JJKGameTests.java:188 — `level.damageSources().mobAttack(LivingEntity)` e `LivingEntity.hurtServer(ServerLevel, DamageSource, float)`.
- JJKGameTests.java:203 — campo público `LivingEntity.invulnerableTime` (usado para zerar o i-frame entre golpes).
- JJKGameTests.java:189 — o teste presume que A1 bloqueia dano vanilla de mob com Infinito via `ServerLivingEntityEvents.ALLOW_DAMAGE` (não só em `Combat.hurt`).
- JJKGameTests.java:247 — presume que `Domains.open` do segundo conjurador devolve `true` quando entra em choque e que, 100 ticks depois, só o vencedor (`DomainClash.resolve`) continua com domínio.
- JJKGameTests.java:119 — presume regeneração de energia de mobs JJK no tick do servidor (energia > 0 depois de 40 ticks exausto).
- Estrutura padrão do `@GameTest` do Fabric (`fabric-gametest-api-v1:empty`, 8x8x8): os golems nascem em y=1 relativo; se a estrutura vazia não tiver chão e o mob cair, usar `helper.setBlock` para criar piso.

## Ferramentas
- tools/check_sources.py — a classificação (b)/(c) é heurística (sem classpath do Minecraft o javac não sabe o que é herdado); (a) é confiável.
- tools/validate.py — a seção 1 acha registros pelo padrão `instant|channel|toggle|passive("<id>" | Specs.<ID>` em `jjk/technique/**`; se B/C registrarem por laço ou por variável, a técnica aparece como "sem implementação" (falso positivo).
