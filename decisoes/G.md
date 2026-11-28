# decisões — agente G (build / lógica pura / testes / docs)

## Versões do build (mudança em relação à missão)
- A missão pedia **Loom 1.17-SNAPSHOT / Gradle 9.6.0 / Fabric Loader 0.19.5+**. O template oficial
  `FabricMC/fabric-example-mod` (HEAD, lido em 2026-11-28) para Minecraft 26.3 usa
  **Loom 1.19-SNAPSHOT / Gradle 9.8.2 / Loader 0.20.1 / Fabric API 0.166.2+26.3**, então adotamos o template
  (instrução do orquestrador). Para voltar: `loom_version=1.17-SNAPSHOT` em `gradle.properties` e
  `./gradlew wrapper --gradle-version 9.6.0`.
- Wrapper gerado com `gradle wrapper --gradle-version 9.8.2` (Gradle 8.14.3 local, diretório temporário vazio); a 9.8.2 existe
  em services.gradle.org (URL validada), então não foi preciso cair para a 9.6.0.
- `loom_version` parametrizado em `gradle.properties`; sem `splitEnvironmentSourceSets()` (cliente em `src/main/java/jjk/client`).
- Sem bloco `toolchain`: como no template, só `options.release = 25` + `source/targetCompatibility = 25`. Um toolchain sem
  resolvedor (foojay) quebraria o build de quem roda o Gradle com outro JDK; assim o erro é claro ("release 25 não suportado").
- `org.gradle.configuration-cache=false` (o template liga): o build nunca rodou aqui, e um problema de configuration cache
  derrubaria o build inteiro. Ligar depois do primeiro build verde.
- Tirei `maven-publish` e `withSourcesJar()` do template (mod de uso pessoal; build mais rápido).
- `dist`: tarefa `Copy` do `jar` para `dist/jjk-gojo-sukuna-<minecraft_version>.jar`, finalizer de `build`.
- GameTest: `eula` vem da propriedade `jjk_eula` (padrão `false`). Não aceitei a EULA do Minecraft em nome do usuário;
  para rodar `./gradlew runGameTest` é preciso `-Pjjk_eula=true` (ou editar `gradle.properties`).
- `junit_version=5.11.4` no Gradle; o script offline usa `junit-platform-console-standalone` 1.11.4 (última 1.11.x no Maven Central).

## Lógica pura (`jjk.logic`)
- `FingerProgression.unlocked`: **unlockAll dispensa só os dedos**; nunca libera técnica de outro personagem
  (Gojo não ganha Desmantelar). Personagem `NONE`/`GENERAL`/`null` → nada liberado, mesmo com unlockAll.
- Sukuna com 0 dedos só tem as 10 técnicas gerais (toda técnica dele exige ≥ 1 dedo, conforme `Specs`).
- Dedos são limitados a 0..20 em todas as contas (`maxEnergy`, `regenPerTick`, `damageMultiplier`, `marksStage`).
- `EnergyMath.effectiveCost`: Seis Olhos (x0,6) e Zona (x0,7) **acumulam** (x0,42); Despertar zera.
- `EnergyMath.effectiveCooldown`: `round(cooldown * configMult * (zona ? 0.8 : 1))`; cooldown 0 continua 0; `configMult <= 0` → 0;
  `NaN` → trata como 1; se há cooldown e mult > 0, o mínimo é 1 tick.
- `EnergyMath.maxEnergy`/`regenPerTick` para `GENERAL` = 0 (igual a `NONE`).
- `DomainClash.resolve`: empate (0) quando a diferença de score é ≤ 2% do maior (`TIE_MARGIN`), não só igualdade exata —
  senão "os dois quebram" praticamente nunca aconteceria com floats. Dois scores 0 → empate. Energia/refinamento negativos contam como 0.
- `Interactions.blackFlashChance`: crítico 0,12; crítico em Zona 0,40; Zona sem crítico 0,08; sem nada 0.
- `Interactions.bluePullsFuga()` e `redDeflectsDismantle()` devolvem `true` (interações ligadas).
- `BlockQueueLogic`: `LinkedHashSet` (FIFO + sem duplicata por `equals`); `enqueue(null)` → false; orçamento < 1 vira 1;
  item já drenado pode voltar para a fila. Extras além do contrato (não mudam assinatura): `drain(int max)`, `isEmpty()`,
  `contains(T)`, `budget()`, `clear()` — `drain(int)` serve para o BlockBreaker usar `JJKConfig.blocksPerTick` alterado em jogo.

## Testes
- `src/test/java/jjk/logic/*Test.java` (JUnit 5, 79 testes) rodam por `scripts/test_logic.sh` (sem Gradle) e por `./gradlew test`.
- Um teste que eu tinha escrito ("variante nunca exige menos dedos que a base") falhou contra a tabela (`spider_web`/AIR → `king_leap`,
  5 < 9 dedos). A tabela é a fonte da verdade e o contrato já define "variante bloqueada → cai na base", então troquei pelo teste
  dessa regra (não mexi em `Specs`).
- GameTests ficam em `src/main/java/jjk/gametest` (entrypoint `fabric-gametest` já está no `fabric.mod.json`), não em source set
  separado, para o `fabric.mod.json` único funcionar. O teste de comer o item Dedo é `required = false` (depende de como F consome o item).

## Ferramentas
- `tools/check_sources.py` usa `-XDrawDiagnostics` (chaves estáveis do javac em vez de texto). Só (a) derruba o código de saída;
  `--strict` faz (b) derrubar também. Com erro de sintaxe, faz uma 2ª passada sem os arquivos quebrados para ainda listar (b).
- `tools/validate.py` procura recursos em `src/main/resources` e `src/main/generated`. Chaves de tradução montadas por
  concatenação (literal terminando em `.`) são verificadas só pelo prefixo e viram aviso.
- `tools/gen_readme_table.py --write` regrava a tabela do `README_PT.md` entre os marcadores `TABELA_TECNICAS`.
