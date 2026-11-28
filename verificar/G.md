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
