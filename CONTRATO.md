# CONTRATO — mod `jjk` (Gojo & Sukuna) — Minecraft Java 26.3 / Fabric

Fonte única da verdade: `src/main/java/jjk/JJKIds.java` (ids) + `src/main/java/jjk/logic/Specs.java`
(tabela das 60 técnicas, GERADA por `tools/gen_specs.py`; dados também em `tools/techniques.json`).
**Todo agente lê este arquivo + JJKIds.java + Specs.java antes de escrever qualquer coisa.**

## 0. Regras gerais (valem para todos)
- **O build do Gradle NÃO roda nesta sessão** (maven.fabricmc.net e hosts da Mojang bloqueados; só Java 21 local).
  Não tente `./gradlew`. Escreva código cuidadoso com os **nomes oficiais da Mojang** (26.x não é ofuscado; nada de Yarn).
- Sintaxe **Java 21 no máximo** (sem `_` sem nome, sem features de preview), para o parse local com javac 21 funcionar.
- Toda API de Minecraft/Fabric que você não tem certeza absoluta para 26.3 → uma linha em `verificar/<AGENTE>.md`:
  `- caminho/Arquivo.java:linha — o que conferir`. Decisões ambíguas → `decisoes/<AGENTE>.md`.
- Textos: NUNCA edite `assets/jjk/lang/*.json` direto. Escreva fragmentos JSON planos em
  `lang_src/pt_br/<AGENTE>.json` e `lang_src/en_us/<AGENTE>.json` (o orquestrador faz o merge). PT-BR é o principal.
- Fique **só nos seus arquivos** (seção 6). Precisa de algo de outro pacote que não está no contrato? Faça um helper
  privado no seu pacote e anote em `decisoes/`. Nunca altere assinatura do contrato.
- Nenhum crash: handlers de tick/rede/eventos em `try/catch` com log `JJKMod.LOGGER.error(JJKIds.LOG + ...)`.
- Lógica no servidor, visual no cliente. Código de cliente só em `jjk.client.**` (e mixins de cliente).
- Uso pessoal/privado. Seja ambicioso, mas tudo tem que funcionar de verdade: nada de placeholder.
- Sem dependências além da Fabric API. Sem GeckoLib. Modelos = `LayerDefinition`/`ModelPart` vanilla em código
  (nomes de partes e texOffs organizados como exportação "Modded Entity" do Blockbench), animações = `AnimationDefinition`/`KeyframeAnimation` vanilla.

## 1. Cola de APIs 26.x (melhor conhecimento; o que usar daqui e não puder confirmar → verificar/)
- `net.minecraft.resources.Identifier` (antigo ResourceLocation): `Identifier.fromNamespaceAndPath`. Use sempre `JJKIds.id(...)`.
- Rede: `CustomPacketPayload` + `CustomPacketPayload.Type<T>` + `StreamCodec<RegistryFriendlyByteBuf,T>`;
  Fabric `PayloadTypeRegistry.serverboundPlay()/clientboundPlay()` (em 1.21 era `playC2S()/playS2C()`),
  `ServerPlayNetworking.registerGlobalReceiver/send`, `ClientPlayNetworking.registerGlobalReceiver/send`.
- Attachments: `net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.create(id, b -> b.initializer(..).persistent(codec).syncWith(streamCodec, AttachmentSyncPredicate.all()).copyOnDeath())`,
  `entity.getAttachedOrCreate(TYPE)`, `entity.setAttached(TYPE, v)`. Valores imutáveis (records).
- Teclas: `KeyMapping` + `KeyMapping.Category.register(Identifier)`; Fabric `KeyMappingHelper.registerKeyMapping` (antes `KeyBindingHelper.registerKeyBinding`).
- HUD: `net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementAfter(VanillaHudElements.X, id, element)`.
  GUI 26.x: `GuiGraphicsExtractor` / métodos `extractRenderState(...)` (em 1.21.x: `GuiGraphics` / `render`). Telas: `mouseClicked(MouseButtonEvent, boolean)`, `keyPressed(KeyEvent)`.
- Render de entidade (1.21.9+): `EntityRenderer<T, S extends EntityRenderState>`: `createRenderState()`, `extractRenderState(T,S,float)`,
  `submit(S, PoseStack, SubmitNodeCollector, CameraRenderState)`. Jogador: `AvatarRenderer` / `AvatarRenderState`.
  Camadas: `RenderLayer<S, M>.submit(PoseStack, SubmitNodeCollector, int light, S state, float yRot, float xRot)`.
  Fabric: `EntityRendererRegistry.register`, `ModelLayerRegistry`/`EntityModelLayerRegistry.registerModelLayer`,
  `LivingEntityRenderLayerRegistrationCallback` (antes `LivingEntityFeatureRendererRegistrationCallback`).
- Entidades: `EntityType.Builder.of(Factory, MobCategory).sized(w,h).build(ResourceKey<EntityType<?>>)`, `FabricDefaultAttributeRegistry.register`,
  dano no servidor `hurtServer(ServerLevel, DamageSource, float)`, save `addAdditionalSaveData(ValueOutput)`/`readAdditionalSaveData(ValueInput)`.
- Itens: `new Item.Properties().setId(ResourceKey<Item>)` obrigatório; `use(Level, Player, InteractionHand)` → `InteractionResult`;
  definição de item em `assets/jjk/items/<nome>.json` + modelo em `assets/jjk/models/item/<nome>.json`.
- Comandos: `CommandRegistrationCallback.EVENT`, `Commands.literal(..).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))`.
- Eventos Fabric: `ServerTickEvents.END_SERVER_TICK`, `ServerLivingEntityEvents.ALLOW_DAMAGE/AFTER_DEATH`, `AttackEntityCallback`,
  `ServerPlayConnectionEvents.JOIN`, `ClientTickEvents.END_CLIENT_TICK`, `LootTableEvents.MODIFY`.

## 2. Modelo de dados (dono: A1) — `jjk.core`
Dois attachments em **qualquer LivingEntity** (jogador E bosses), persistentes e sincronizados:
`Profile` (`JJKIds.ATT_PROFILE`: character, fingers, eyeMode, flags, loadout, slots[12], unlockAll, stats, markPos, animId, animStart)
e `Vitals` (`JJKIds.ATT_VITALS`: energy, domainMeter, cooldowns{id→gameTime fim}, zoneUntil, surgeUntil, awakenedUntil).
Vitals só é re-sincronizado no máx. a cada 4 ticks. API estática (funciona nos dois lados; setters só no servidor):

```java
package jjk.core;
public final class JJKData {
  static CharacterType character(LivingEntity e);      static void setCharacter(LivingEntity e, CharacterType c); // aplica loadout padrão, energia cheia
  static int fingers(LivingEntity e);                  static void setFingers(LivingEntity e, int n);            // 0..20
  static float energy(LivingEntity e);                 static float maxEnergy(LivingEntity e);
  static void setEnergy(LivingEntity e, float v);      static void addEnergy(LivingEntity e, float delta);
  static boolean drain(LivingEntity e, float amount);  // false se não tem (Despertar = grátis). Zerou → FLAG_EXHAUSTED por 5s
  static float domainMeter(LivingEntity e);            static void addDomainMeter(LivingEntity e, float delta);  // 0..100
  static boolean flag(LivingEntity e, int flagBit);    static void setFlag(LivingEntity e, int flagBit, boolean on); // JJKIds.FLAG_*
  static int eyeMode(LivingEntity e);                  static void setEyeMode(LivingEntity e, int mode);
  static int loadout(LivingEntity e);                  static void setLoadout(LivingEntity e, int index);        // 0..2
  static String slot(LivingEntity e, int loadout, int slot); static void setSlot(LivingEntity e, int loadout, int slot, String id);
  static int cooldownLeft(LivingEntity e, String id);  static void setCooldown(LivingEntity e, String id, int ticks);
  static int animId(LivingEntity e);                   static long animStart(LivingEntity e);
  static void playAnim(LivingEntity e, int animId);    // JJKIds.ANIM_* (visível para todos)
  static int stat(LivingEntity e, String stat);        static void addStat(LivingEntity e, String stat, int delta);
  static boolean unlockAll(LivingEntity e);            static void setUnlockAll(LivingEntity e, boolean v);
  static boolean unlocked(LivingEntity e, String techniqueId); // dono certo + dedos (ou unlockAll/config)
  static boolean isJJK(LivingEntity e);                // character != NONE
  static GlobalPos mark(LivingEntity e);               static void setMark(LivingEntity e, GlobalPos pos); // Marca de Retorno (null = sem)
  static void reset(LivingEntity e);                   // volta ao normal
}
public final class JJKConfig {           // arquivo config/jjk.json + sync S2C + tela (A2)
  static boolean blockDestruction; static float domainRadius /*12*/; static float damageMultiplier; static float cooldownMultiplier;
  static boolean pvp; static boolean unlockAll; static float screenFxIntensity; static int blocksPerTick /*64*/;
  static void load(); static void save(); static String toJson(); static void fromJson(String json);
}
```

## 3. Técnicas — `jjk.technique` (dono: A1), implementações em `jjk.technique.{gojo,sukuna,general}` (B, C)
```java
package jjk.technique;
public final class TechniqueContext {
  public final ServerLevel level; public final LivingEntity caster; public final TechniqueSpec spec;
  public final Variant variant; public final int heldTicks;
  public final float charge;   // 0..1 (heldTicks/40 limitado) — 0 em toque
  public final float power;    // multiplicador de dano final (dedos, Zona, Surto, Despertar, config) — multiplique SEU dano base por isto
  ServerPlayer player();                 // null se o caster é boss
  Vec3 eye(); Vec3 look();               // boss: olha para o alvo
  LivingEntity target();                 // boss: mob.getTarget(); jogador: entidade na mira (32 blocos) ou null
  Vec3 aim(double range);                // ponto mirado (bloco/entidade) ou eye+look*range
  List<LivingEntity> near(Vec3 center, double radius); // vivos, != caster, Combat.canTarget
  boolean fail(String langKey);          // mostra msg na actionbar do jogador e retorna false
  void anim(int animId); void quote(String langKey); // atalhos p/ JJKData.playAnim / FX.quote
}
@FunctionalInterface public interface TechniqueAction { boolean run(TechniqueContext ctx); } // true = gastou (custo+cooldown aplicados pelo registro)
public interface ChannelAction { boolean tick(TechniqueContext ctx, int tick); default void end(TechniqueContext ctx, int ticks) {} } // todo tick enquanto segura; false = parar
public interface ToggleAction { void set(TechniqueContext ctx, boolean on); default void tick(TechniqueContext ctx, int ticksOn) {} } // tick a cada tick ligado
@FunctionalInterface public interface PassiveAction { void tick(ServerLevel level, LivingEntity e); } // a cada 5 ticks p/ quem tem a técnica liberada
public final class TechniqueRegistry {
  static void instant(String id, TechniqueAction a);            // kinds INSTANT e CHARGE
  static void channel(String id, ChannelAction a);
  static void toggle(String id, int flagBit, ToggleAction a);   // o registro liga/desliga a flag e drena custo/20 por tick
  static void passive(String id, PassiveAction a);
  static boolean has(String id);
  static boolean use(LivingEntity caster, String id, int heldTicks, Variant variant); // pipeline completo (liberada? cooldown? energia?) — teclas, roda e IA
  static boolean useFree(LivingEntity caster, String id);       // bosses: ignora custo/desbloqueio, respeita cooldown
  static void setToggle(LivingEntity caster, String id, boolean on);
  static void logMissing();                                     // loga specs sem implementação
}
```
- O **registro** faz: checar desbloqueio/cooldown/energia, custo efetivo (`EnergyMath`), cooldown, stat, sync. A **ação** faz só a mecânica
  e checa requisitos especiais devolvendo `ctx.fail("msg.jjk....")`: `unlimited_void`/`malevolent_shrine`/`shrine_fuga` exigem medidor de domínio 100
  (a ação consome com `addDomainMeter(-100)`), `void_02` exige 50, `purple_200` exige energia ≥ 99%, `awakening` exige energia ≥ 90% e vida ≤ 35%.
- Variantes (seção VARIANTS de `tools/gen_specs.py`): slot guarda a técnica-base; servidor resolve: segurou ≥ 10 ticks → CHARGED;
  senão Shift → SHIFT; no ar → AIR; correndo → SPRINT; base CHARGE com toque < 10 ticks → TAP (se existir). Variante bloqueada → cai na base.
  Se a variante CHARGED é CHANNEL (ex.: `dismantle`→`dismantle_barrage`), o canal começa quando o hold chega a 10 ticks e termina ao soltar.
- Teclas especiais: X = `Specs.domainOf` (Shift = variante); C = `superior_reverse` se liberada, senão `reverse_technique` (canal enquanto segura);
  B = Gojo: `infinity` (Shift: `reinforcement`) / Sukuna: `reinforcement` (Shift: `true_form`); Z = próximo loadout.
- Toda técnica: chama `ctx.anim(...)`, toca `FX.sound(...)` (som da spec no mínimo), solta partícula própria e, quando marcante, `ctx.quote(...)` + efeito de tela.

## 4. Helpers de jogo (dono: A1) — `jjk.core`
```java
public final class Combat {
  public static final int MELEE=1, TECHNIQUE=2, IGNORE_INFINITY=4, SURE_HIT=8, IGNORE_SIMPLE_DOMAIN=16, FORCE_BLACK_FLASH=32, NO_KNOCKBACK=64, FIRE=128;
  static boolean hurt(LivingEntity attacker, LivingEntity target, float amount, int flags); // true se o dano entrou. Trata: config dano/PvP,
     // Infinito do alvo (bloqueia salvo IGNORE_INFINITY ou atacante com FLAG_AMPLIFICATION → FX_INFINITY_BARRIER + som infinity_block),
     // Amplificação do alvo neutraliza TECHNIQUE, Domínio Simples do alvo anula SURE_HIT (salvo IGNORE_SIMPLE_DOMAIN),
     // Black Flash em MELEE crítico (ou FORCE_BLACK_FLASH): dano x2.5, Zona 30s, FX + SFX_BLACK_FLASH, medidor de domínio +.
  static boolean canTarget(LivingEntity attacker, LivingEntity target);
  static void knockback(Entity target, Vec3 dir, double strength);
  static void pull(Entity target, Vec3 toward, double strength);
  static void paralyze(LivingEntity e, int ticks);        // jogador: FLAG_PARALYZED + lentidão; mob: NoAI temporário (restaurado)
  static LivingEntity raycastEntity(LivingEntity from, double range);
  static Vec3 raycastPoint(LivingEntity from, double range);
}
public final class BlockBreaker {       // fila distribuída por tick; respeita JJKConfig.blockDestruction; NUNCA quebra BlockEntity/indestrutível
  static void queue(ServerLevel level, BlockPos pos, float maxHardness, boolean drop);
  static void sphere(ServerLevel level, Vec3 center, double radius, float maxHardness, boolean drop);
  static void line(ServerLevel level, Vec3 from, Vec3 to, double radius, float maxHardness, boolean drop);
  static void temp(ServerLevel level, BlockPos pos, BlockState replacement, int restoreAfterTicks); // restaura depois (domínios/fogo)
  static boolean enabled();
}
public final class Tasks {
  public interface TickTask { boolean tick(int t); }      // false = parar
  static void later(ServerLevel level, int delayTicks, Runnable r);
  static void repeat(ServerLevel level, int durationTicks, TickTask task);
}
public final class FX {
  static void particles(ServerLevel level, String particle, Vec3 pos, int count, double spread, double speed); // nome de JJKIds.PARTICLES
  static void line(ServerLevel level, String particle, Vec3 from, Vec3 to, double step);
  static void ring(ServerLevel level, String particle, Vec3 center, double radius, int points);
  static void sphere(ServerLevel level, String particle, Vec3 center, double radius, int points);
  static void sound(ServerLevel level, Vec3 pos, String sound, float volume, float pitch);                    // nome de JJKIds.SOUNDS
  static void screen(ServerPlayer p, int sfxType, float intensity, int ticks);                                 // JJKIds.SFX_*
  static void screenNear(ServerLevel level, Vec3 pos, double radius, int sfxType, float intensity, int ticks);
  static void quote(LivingEntity speaker, String langKey);            // fala na tela de quem está a até 48 blocos (chave "quote.jjk.*")
  static void title(ServerLevel level, Vec3 pos, double radius, String titleKey, String subtitleKey);
  static EffectEntity effect(ServerLevel level, int kind, Vec3 pos, float yaw, float pitch, float scale, int lifeTicks, LivingEntity owner); // JJKIds.FX_*
}
public final class Domains {
  public interface DomainTick { void tick(DomainInstance d, int t); }
  public static final class DomainInstance { public final LivingEntity owner; public final ServerLevel level; public final Vec3 center;
     public final float radius; public final int type; public final EffectEntity visual;
     List<LivingEntity> victims();        // dentro do raio, canTarget
     List<LivingEntity> sureHitVictims(); // victims() sem quem está com Domínio Simples ativo
  }
  static boolean open(LivingEntity caster, int domainType, float radius, int durationTicks, DomainTick tick, Runnable onEnd);
     // cria o visual (FX_VOID_DOMAIN/FX_SHRINE_DOMAIN), FLAG_DOMAIN, títulos; se já há domínio inimigo cobrindo o caster → CHOQUE
     // (jjk.logic.DomainClash: drena os dois por segundo, 3s depois o perdedor estilhaça: FX_DOMAIN_SHATTER + SFX_SHATTER + títulos)
  static boolean hasDomain(LivingEntity caster); static void close(LivingEntity caster, boolean shattered);
  static DomainInstance at(ServerLevel level, Vec3 pos);   // domínio que cobre o ponto (ou null)
}
package jjk.entity;
public class EffectEntity extends Entity {   // tipo JJKEntities.EFFECT; visual sincronizado (kind, scale, roll, life, ownerId) + callback de servidor
  int kind(); float scale(); void setScale(float s); float roll(); void setRoll(float r); int life(); int maxLife(); LivingEntity owner();
  EffectEntity onTick(java.util.function.Consumer<EffectEntity> cb); // só servidor, não persiste (some ao recarregar o mundo)
  EffectEntity velocity(Vec3 perTick);   // move sozinho por tick (sem colisão; a técnica checa impacto no callback)
}
```
`jjk.entity.JJKEntities` (dono: F): `EFFECT`, `GOJO`, `SUKUNA`, `DUMMY` (`EntityType<...>` estáticos) + `init()`.
`jjk.registry.JJKSounds.get(String)` → `SoundEvent`; `jjk.registry.JJKParticles.get(String)` → `SimpleParticleType` (dono: E) + `init()`.
`jjk.item.JJKItems` (dono: F): `BLINDFOLD`, `FINGER`, `TALISMAN`, `GOJO_EGG`, `SUKUNA_EGG`, `DUMMY` + `init()`.

## 5. Lógica pura `jjk.logic` (dono: G; sem imports de Minecraft; testada com JUnit)
```java
public final class EnergyMath {
  static float maxEnergy(CharacterType c, int fingers);   // GOJO 1000; SUKUNA 300 + 60*dedos (20 → 1500); NONE 0
  static float regenPerTick(CharacterType c, int fingers, boolean exhausted); // GOJO 1.2; SUKUNA 0.4 + 0.05*dedos; exausto x0.25
  static float effectiveCost(TechniqueSpec s, boolean sixEyes, boolean zone, boolean awakened); // sixEyes x0.6, zona x0.7, despertar → 0
  static int effectiveCooldown(TechniqueSpec s, float configMult, boolean zone);                // zona x0.8
  static float charge(int heldTicks);                     // 0..1 (40 ticks = 1)
}
public final class FingerProgression {
  static boolean unlocked(TechniqueSpec s, CharacterType c, int fingers, boolean unlockAll);
  static float damageMultiplier(int fingers);             // 1 + 0.06*dedos
  static int marksStage(int fingers);                     // 0 nada; 1 (1-4); 2 (5-9); 3 (10-14); 4 (15-19); 5 (20: olhos extras)
  static boolean trueForm(int fingers);
}
public final class DomainClash {
  public record Side(float energy, float refinement) {}   // refinamento: Gojo 1.0 + Seis Olhos; Sukuna 0.5 + dedos*0.03
  static float score(Side s); static int resolve(Side a, Side b); // -1 = a vence, 1 = b vence, 0 = empate (os dois quebram)
  static float drainPerSecond(float radius);
}
public final class Interactions {
  static boolean infinityBlocks(boolean targetInfinity, boolean attackerAmplification, boolean ignoresInfinity);
  static boolean sureHitLands(boolean targetSimpleDomain, boolean ignoresSimpleDomain);
  static boolean techniqueNeutralized(boolean targetAmplification, boolean isInnateTechnique);
  static float blackFlashChance(boolean critical, boolean inZone); static float blackFlashMultiplier(); // 2.5
  static boolean bluePullsFuga(); static boolean redDeflectsDismantle();
}
public final class BlockQueueLogic<T> { BlockQueueLogic(int perTickBudget); boolean enqueue(T item); java.util.List<T> drain(); int size(); } // FIFO sem duplicatas
```

## 6. Donos (pacotes/arquivos) e pontos de entrada
| Agente | Arquivos | `init` exigido (chamado por JJKMod/JJKClient) |
|---|---|---|
| A1 núcleo servidor | `jjk/core/**`, `jjk/technique/*.java`, `jjk/entity/EffectEntity.java` | `JJKConfig.load()`, `JJKAttachments.init()`, `JJKNetwork.init()`, `JJKEvents.init()` |
| A2 núcleo cliente | `jjk/client/input/**`, `jjk/client/net/**`, `jjk/client/hud/**`, `jjk/client/screen/**` | `JJKKeys.init()`, `ClientNet.init()`, `JJKHud.init()` |
| B Gojo | `jjk/technique/gojo/**` | `GojoTechniques.register()` |
| C Sukuna+gerais | `jjk/technique/sukuna/**`, `jjk/technique/general/**` | `SukunaTechniques.register()`, `GeneralTechniques.register()` |
| D1 personagens | `jjk/client/render/**`, `jjk/client/model/**`, `jjk/client/anim/**`, `jjk/mixin/models/**`, `jjk.models.mixins.json`, `tools/gen_entity_textures.py`, `assets/jjk/textures/entity/**` | `JJKRenderers.init()` |
| D2 efeitos | `jjk/client/fx/**`, `jjk/mixin/client/**`, `jjk.client.mixins.json`, `tools/gen_fx_textures.py`, `assets/jjk/textures/fx/**` | `EffectRenderers.init()`, `ScreenFx.init()` + `ScreenFx.trigger(int type, float intensity, int ticks)` |
| E arte/som | `jjk/registry/**`, `jjk/client/particle/**`, `tools/gen_icons.py`, `tools/gen_particles.py`, `tools/gen_sounds.py`, `tools/gen_items.py`, `assets/jjk/{textures/gui,textures/particle,textures/item,particles,sounds,items,models/item}/**`, `assets/jjk/sounds.json`, `assets/jjk/icon.png` | `JJKSounds.init()`, `JJKParticles.init()`, `JJKParticlesClient.init()` |
| F bosses/itens/dados | `jjk/entity/**` (menos EffectEntity), `jjk/item/**`, `jjk/command/**`, `jjk/loot/**`, `jjk/datagen/**`, `data/jjk/**`, `tools/merge_lang.py` | `JJKEntities.init()`, `JJKItems.init()`, `JJKCommands.init()`, `JJKLoot.init()`, `jjk.datagen.JJKDatagen` |
| G build/testes/docs | `build.gradle`, `settings.gradle`, `gradle.properties`, wrapper, `jjk/logic/**` (menos os gerados), `src/test/java/**`, `jjk/gametest/**`, `tools/validate.py`, `tools/check_sources.py`, `scripts/**`, `README_PT.md` | `jjk.gametest.JJKGameTests` |

Rede (A1 define os records em `jjk.core.net`, A2 consome): `KeyActionC2S(int action, boolean pressed, int mods)`, `SetSlotC2S(int loadout, int slot, String technique)`,
`UseDirectC2S(String technique)`, `SetEyeModeC2S(int mode)`, `ConfigC2S(String json)`, `ScreenFxS2C(int fxType, float intensity, int ticks)`,
`QuoteS2C(int speakerId, String langKey, int style)`, `ConfigS2C(String json)` — todos com `public static final CustomPacketPayload.Type<X> TYPE` e
`public static final StreamCodec<RegistryFriendlyByteBuf, X> CODEC`. A1 registra TODOS os tipos (C2S e S2C) em `JJKNetwork.init()`; A2 só registra os receivers de cliente.
Cliente: `ClientNet` encaminha `ScreenFxS2C` → `jjk.client.fx.ScreenFx.trigger(type, intensity, ticks)` e `QuoteS2C` → overlay de fala do HUD (A2).

## 7. Convenções de recursos
- Ícones de técnica: `assets/jjk/textures/gui/technique/<id>.png` (32x32) — um por id de `Specs.ALL`.
- Status HUD: `assets/jjk/textures/gui/status/<nome>.png` (16x16), nomes em `JJKIds.STATUS_ICONS`. Barras do HUD são desenhadas por código.
- Lang: `technique.jjk.<id>` + `technique.jjk.<id>.desc`, `quote.jjk.*`, `msg.jjk.*`, `title.jjk.*`, `key.jjk.*`, `item.jjk.*`, `entity.jjk.*`, `gui.jjk.*`, `advancements.jjk.*`, `subtitles.jjk.<som>`.
- Sons: evento `jjk:<nome>` para cada nome de `JJKIds.SOUNDS`, arquivo `assets/jjk/sounds/<nome>.ogg`.
- Partículas: tipo `jjk:<nome>` para cada nome de `JJKIds.PARTICLES`, `assets/jjk/particles/<nome>.json`, texturas `assets/jjk/textures/particle/<nome>_<n>.png`.
