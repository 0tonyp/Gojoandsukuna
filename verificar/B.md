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
