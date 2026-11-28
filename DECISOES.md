# DECISÕES (orquestrador)

Decisões tomadas sem perguntar, conforme a missão ("escolha a opção mais ambiciosa que ainda funcione, anote e siga").
As decisões de cada subagente ficam em `decisoes/<AGENTE>.md` (A1, A2, B, C, D1, D2, E, F1, F2, G).

1. **Build não roda nesta sessão de nuvem.** `maven.fabricmc.net`, `piston-meta.mojang.com`, `libraries.minecraft.net` estão
   bloqueados pela política de rede do ambiente e só há Java 21 (o 26.3 exige Java 25). Seguindo a regra da missão: código
   escrito com os nomes oficiais da Mojang, cada API não confirmada listada em `VERIFICAR.md`. Para compensar:
   lógica pura isolada em `jjk.logic` (sem imports de Minecraft) e testada de verdade com JUnit via `scripts/test_logic.sh`;
   checagem de sintaxe/consistência interna com `tools/check_sources.py` (javac 21); validador de recursos `tools/validate.py`.
2. **Fonte única das técnicas**: `tools/gen_specs.py` gera `jjk/logic/Specs.java` + `tools/techniques.json` (60 técnicas:
   10 gerais, 26 Gojo, 24 Sukuna). Ícones, lang, README, validador e testes derivam dessa tabela.
3. **Registro por id + ação**: metadados (custo, cooldown, dedos, tipo, som, partícula) vivem na spec; a implementação é só a
   mecânica (`TechniqueRegistry.instant/channel/toggle/passive`). O pipeline (desbloqueio, energia, cooldown, variantes) é único
   e é o MESMO usado por teclas, roda de técnicas e IA dos bosses (`useFree`).
4. **Variantes por forma de apertar** (segurar/Shift/no ar/correndo/toque) mapeiam para OUTRAS técnicas do registro (ex.: slot
   "Azul": segurar = Azul Carregado, Shift = Azul em Mim, no ar = Queda do Céu, correndo = Punho Azul). Toda técnica também
   pode ir direto num slot ou ser usada pela Roda (H).
5. **Uma entidade de efeito genérica (`jjk:effect`)** com `kind` sincronizado + callback de servidor, em vez de dezenas de
   entidades: os domínios, esferas, cortes, flechas de Fuga e marcas são todos `EffectEntity` renderizados por um renderer
   que despacha por tipo. Os domínios são entidades renderizadas (API de renderer de entidade é a superfície mais estável).
6. **Dados em dois attachments** (`jjk:profile` raro, `jjk:vitals` com throttle de 4 ticks) em qualquer LivingEntity — os
   bosses usam exatamente o mesmo sistema de energia/flags/técnicas do jogador.
7. **Tecla extra J** = tela de status (a missão pedia a tela mas não dava tecla). B = Infinito (Gojo) / Reforço (Sukuna);
   Shift+B = Reforço (Gojo) / Forma Verdadeira (Sukuna).
8. **Lang por fragmentos** (`lang_src/<lingua>/<AGENTE>.json` → `tools/merge_lang.py`) para 10 agentes escreverem em paralelo
   sem conflito. O datagen existe (classes em `jjk.datagen`), mas os JSONs finais também estão commitados, já que o datagen
   não pôde rodar aqui.
9. **Modelos**: vanilla `LayerDefinition` em código, um arquivo por modelo com texOffs no padrão "Modded Entity" do Blockbench.
   Texturas e sons 100% procedurais (Python + Pillow / síntese + ffmpeg), reproduzíveis pelos scripts em `tools/`.
10. **Mixins só no cliente** (tremor de câmera, zoom de FOV, poses do jogador) e com `require = 0` onde o alvo é incerto,
    para nunca crashar o jogo se um nome tiver mudado no 26.3.

<!-- AUTO: decisões dos subagentes (gerado por tools/integrar.py) -->

## Agente A2

# decisões — A2 (núcleo do cliente)

- **Draw.java**: criei `jjk.client.hud.Draw` como único wrapper da API 2D (fill, gradientes, moldura chanfrada, setor radial do cooldown, texto em escala, blit). HUD e telas nunca chamam `GuiGraphicsExtractor` direto (exceto `guiWidth/guiHeight`).
- **Layout do HUD**: tela larga (≥ ~460px de GUI) → painel (retrato+energia+domínio) no canto inferior esquerdo e os 4 slots à direita da hotbar; tela estreita → painel sobe para acima da linha de corações e os slots ficam centralizados acima da actionbar. Nunca cobre hotbar/corações/offhand.
- **Variante prevista** (`JJKKeys.predictVariant`): hold ≥ 10 → CHARGED (se existir); senão o primeiro modificador que TEM variante declarada, na ordem Shift → Ar → Corrida; senão base CHARGE em toque → TAP. Variante bloqueada → BASE. Se A1 resolver "literal" (Shift sem variante SHIFT cai direto na base mesmo no ar), só o rótulo do HUD difere em `fuga`/`purple` no ar/correndo.
- **Seis Olhos no custo mostrado**: `sixEyes = character == GOJO` (independe do modo de olho). Ajustar `JJKHud.sixEyes` se A1 condicionar ao eyeMode.
- **Tempo da Zona**: o contrato não expõe `zoneUntil`; o HUD cronometra localmente 600 ticks (30s) a partir do momento em que FLAG_ZONE liga (renovação da Zona não reinicia o contador; ao zerar some só o número).
- **Paralisado**: input travado em START e END do tick do cliente. Teclas de ação que estavam seguradas recebem um `KeyActionC2S(pressed=false)` de limpeza (para encerrar canais); nenhum press é enviado.
- **Release ao abrir tela**: o vanilla solta as teclas ao abrir GUI; o release é enviado normalmente (o servidor precisa encerrar canais/cargas).
- **Roda**: passivas e bloqueadas não podem ser usadas nem equipadas (clique ignorado). Arraste detectado por distância > 4px entre press e release (sem depender de `mouseDragged`). H de novo não fecha (só ESC) para não depender de `keyPressed(KeyEvent)`.
- **Tela de status sem personagem**: J abre mesmo sem personagem e mostra instrução; a roda (H) só abre com personagem.
- **ConfigScreen**: "Salvar" serializa os valores editados com `JJKConfig.toJson()` aplicando-os temporariamente e restaurando em seguida (o espelho local só muda quando o servidor responder `ConfigS2C`); `screenFxIntensity` fica aplicado localmente na hora.
- **QuoteOverlay.style**: 0 normal, 1 ênfase (120%), 2 sussurro (apagado). Cor do falante pelo personagem da entidade (fallback: "gojo"/"sukuna" na chave). Mostradas mesmo para quem não é JJK (bosses falam com todos).
- **ScreenFxS2C**: lido por reflexão na ordem dos componentes (int, float, int), pois o nome `type` do contrato colide com `CustomPacketPayload.type()`.
- **Nome da técnica com fade**: mostrado ao SOLTAR a tecla do slot (nome da variante prevista) e ao trocar de loadout ("Loadout N").

## Agente B

# decisões — agente B (técnicas do Gojo)

## Estrutura
- `GojoTechniques.register()` → `GojoPassives` (6) + `GojoBlue` (7) + `GojoRed` (4) + `GojoPurple` (4) + `GojoMobility` (3) + `GojoDomain` (2) = **26**.
- Helpers privados do pacote (nada é contrato): `GojoUtil` (try/catch, cone, mão, projétil-efeito) e `GojoQuotes` (falas com cooldown).
- Toda ação passa por `GojoUtil.run/safe/later/repeat` (try/catch + `JJKMod.LOGGER.error(JJKIds.LOG + ...)`).

## Jogador x boss
- Requisitos de recurso valem só para jogador; boss (`ctx.player() == null`, usado via `useFree`) ignora: medidor de domínio
  (`unlimited_void`, `void_02`), energia ≥ 99% (`purple_200`), energia ≥ 90% (`awakening` — a vida ≤ 35% continua valendo) e
  `heldTicks ≥ 10` do `purple`. Motivo: `useFree` não passa hold e o contrato não diz como o boss enche o medidor; o cooldown já limita.
- `blink` do boss para a ~2 blocos do alvo em vez de atravessá-lo.
- `levitation` do boss: `setNoGravity(true)` + ajuste vertical suave para pairar ~2,5 blocos acima do alvo; ao desligar, gravidade + Queda Lenta 4s.

## Passivas
- `six_eyes`: Visão Noturna de 420 ticks renovada quando sobra < 260 (nunca pisca; ambiente, sem partícula, sem ícone).
  Olhos descobertos (`EYE_UNCOVERED`): +25% de alcance de mira nas técnicas do Gojo que miram (`GojoUtil.range`: Azul, Azul Máximo,
  Puxão, Corrente, Chuva Roxa) e +1,5 bloco de alcance de interação (modificador transitório `jjk:six_eyes_reach`; não é salvo,
  some ao relogar se o jogador deixar de ser Gojo).
- A passiva dos Seis Olhos também chama `GojoMobility.keepMark` (a cada 5 ticks) para manter o `FX_RETURN_MARK` vivo: `return_mark`
  é INSTANT e não tem tick próprio. O efeito é criado com vida de 200 ticks e recriado quando some (inclusive após recarregar o mundo).
- `auto_infinity`: custo e cooldown lidos da spec (30 / 40 ticks) e aplicados à mão (`JJKData.drain` + `setCooldown`), porque passiva
  não passa pelo pipeline. "Prestes a explodir" = TNT com fuse ≤ 20 ou creeper com `getSwellDir() > 0`, a ≤ 4 blocos. Liga o Infinito
  por `setToggle`, marca o caster num conjunto e desliga após 40 ticks só se ninguém mexeu no toggle nesse meio-tempo; enquanto durar,
  zera `fallDistance` a cada tick.
- `infinity`: o empurrão para fora só atinge hostis (`Enemy` ou mob cujo alvo é o caster) a < 1,5 bloco.

## Azul
- Dano de esmagamento em pulsos a cada 10 ticks (6/s = 3 por pulso), só no núcleo (`max(1,8; raio*0,25)`).
- Azul puxa a Fuga: redireciono a `velocity` das `EffectEntity` `FX_FUGA_ARROW` para o ponto (e paro a flecha no centro). O callback
  de impacto continua sendo o do Sukuna (agente C) — não mexo no `onTick` delas.
- `blue_charged`: arranca blocos com dureza ≤ 1,5 (drop=true) e termina com implosão. `blue_self` falha (`msg.jjk.gojo.too_close`) a < 3 blocos.
- `blue_fist` sem alvo a ≤ 6 blocos procura o mais próximo à frente; sem ninguém → `msg.jjk.gojo.no_target` (sem custo). Danos 4/4/5/7.
- `sky_fall`: se a mira não aponta para baixo, o mergulho é forçado para baixo; impacto = onda + cratera (dureza ≤ 3) + Azul de 1,5s.

## Vermelho
- Vermelho rebate o Desmantelar: o contrato não tem getter de velocidade nem `setOwner` na `EffectEntity`. Meço o deslocamento real do
  último tick (`x - xo`) e inverto com `velocity(-v)` (sem movimento medido → empurro na direção do Vermelho a 1,5/tick). Como o corte
  continua com o dono original (o callback do Sukuna provavelmente ignora o próprio dono), agendo o acerto: quando o corte rebatido
  chega a ≤ 4 blocos do dono, ele leva 8 × power de dano do Gojo e o corte é descartado. Cada corte só é rebatido uma vez.
- Projéteis no cone trocam de dono (`setOwner(caster)`) e são relançados; itens são empurrados.
- `red_charged` é uma onda que avança 2,5 blocos/tick; "frágil" = dureza ≤ 1,0 (sem drop).
- `red_point_blank`: 10 no contato + 12 se bater em parede (`horizontalCollision`) ou 6 ao pousar.

## Roxo
- "Apagar" = `BlockBreaker.line/sphere` com dureza máxima 100 e drop=false (o BlockBreaker já protege indestrutíveis/BlockEntity/config).
- O Roxo também descarta `FX_SLASH`, `FX_FUGA_ARROW` e `FX_FIRE_PILLAR` de outros donos que estiverem no caminho.
- `purple`: carga fixa de 25 ticks depois de soltar a tecla (as duas esferas acompanham a mira); `FLAG_CHARGING` ligada durante a carga.
  `purple_200`: 45 ticks. Dano fixo (60 / 140 / 28), cada alvo é atingido uma vez por disparo.
- `purple_200` é a variante SHIFT (toque), então não exige hold; a checagem de energia ≥ 99% é a primeira linha da ação.
- `purple_rain`: as esferas explodem na altura do ponto mirado (não no primeiro bloco do caminho), para funcionar sob teto.

## Mobilidade
- `return_mark`: marcar custa e entra em cooldown normalmente (retorna true). O 2º uso teleporta e limpa a marca; em outra dimensão
  falha sem custo. A técnica já é a variante SHIFT do `blink`, então `ctx.variant` é ignorado aqui; não há gesto para apagar a marca sem voltar.
- `levitation`: ao desligar, tira `mayfly/flying` de quem não está em criativo/espectador, sem guardar estado (robusto a relog, pois a
  flag persiste e o tick devolve o voo). Efeito colateral: voo concedido por outro mod em survival seria removido ao desligar.
- `blink` usa `ANIM_FLICK` (gesto curto) em vez de um braço estendido.

## Domínio / despertar
- `unlimited_void` só consome o medidor depois de `Domains.open` devolver true; não soma `STAT_DOMAINS` (assumo que o núcleo conta).
- `void_02` NÃO usa `Domains.open` (por isso não gera choque): só o visual `FX_VOID_DOMAIN` por 8 ticks + `Combat.paralyze(80)` em todos
  no raio; Domínio Simples do alvo anula (via `Interactions.sureHitLands`). Sem dano.
- `awakening`: o contrato não tem setter de `awakenedUntil`; ligo `FLAG_AWAKENED` e eu mesmo desligo após 400 ticks. Se o núcleo também
  controlar o fim, o segundo desligamento é inofensivo. Extra: a onda do despertar empurra quem está a ≤ 6 blocos.

## Falas
- Marcantes sempre saem (encantamento e nome do Roxo, domínio, 0,2s, despertar, chuva roxa, aula); as demais têm probabilidade e um
  intervalo mínimo de 120 ticks por caster (`GojoQuotes`).
- Lang: só `quote.jjk.gojo.*` e `msg.jjk.gojo.*`. Não escrevi `technique.jjk.<id>` (nome/descrição) — assumo que é de outro agente.

## Agente C

# decisoes/C.md — agente C (Sukuna + gerais)
- **Helper compartilhado**: `jjk.technique.general.TechUtil` (público) é usado pelos dois pacotes (vetores, `near` próprio para callbacks, fogo temporário, wrappers try/catch de `Tasks`/`onTick`, `guard` das ações). Não toca em nada do núcleo.
- **Custo de CHANNEL/TOGGLE**: assumi que o REGISTRO drena o custo por segundo (Specs: "TOGGLE/CHANNEL por SEGUNDO"). As ações de canal (`dismantle_barrage`, `superior_reverse`, `reverse_technique`) NÃO drenam energia por conta própria. `dismantle_barrage` para sozinho em 200 ticks.
- **Passivas que gastam**: `superior_regen` drena 2x o valor curado; `auto_reverse` drena o custo da spec (100) e usa `JJKData.setCooldown(e, "auto_reverse", spec.cooldown())`.
- **Boss sem hold**: quando `ctx.player() == null`, técnicas CHARGE usam carga mínima (Fuga/Clivar carregado 0.6; Corte do Mundo 1.0) e o Corte do Mundo dispensa `heldTicks >= 10`.
- **Clivar sem alvo vivo**: fatia o bloco tocado (até dureza 50, raio 1.3) — "adapta-se à resistência". Sem alvo nem bloco → `msg.jjk.no_target` (não gasta).
- **Clivar carregado**: até 45% da vida máx (15% + 30%*carga), limite absoluto 50 + 70*carga (antes de `power`), cai 6 ticks depois (lento) e paralisa o alvo.
- **Fuga**: a flecha é `EffectEntity FX_FUGA_ARROW` com `velocity`; o impacto é detectado varrendo posição anterior→ATUAL lida a cada tick (Azul/qualquer coisa pode desviá-la). Explode ao tocar bloco sólido, entidade ou ao fim do voo (60 ticks).
- **Desmantelar**: mesma varredura por tick (Vermelho pode desviar). Corta blocos com dureza ≤ 0.6 no centro e nas duas pontas da lâmina (eixo inclinado pelo roll); bloco mais duro para o corte.
- **shrine_fuga**: a Fuga final só explode se o domínio terminou naturalmente (último tick visto ≥ 228 de 240); se estilhaçou num choque, não explode. O `onEnd` não recebe o motivo, então uso um contador próprio no tick.
- **Medidor de domínio**: consumido (`addDomainMeter(-100)`) só DEPOIS de `Domains.open` devolver true.
- **Santuário**: Clivar (alvos `isJJK`) = min(3 + 4% vida máx, 12) por pulso; Desmantelar (resto) = 5 por pulso; pulsos a cada 5 ticks com `TECHNIQUE|SURE_HIT|NO_KNOCKBACK`; 28 amostras de bloco/tick com dureza ≤ 0.6.
- **Forma Verdadeira**: modificadores TRANSIENTES (ids `jjk:true_form_*`) reaplicados a cada 40 ticks ligados (sobrevive a relog porque a flag persiste); também +0.5 de STEP_HEIGHT.
- **finger_hunger**: memória em mapa estático por UUID (reinicia com o servidor → sem anúncio falso no primeiro tick). Título usa a `nameKey()` da primeira técnica liberada como subtítulo; lista completa vai no chat (`msg.jjk.unlocked`).
- **Reforço**: ao desligar remove Força/Velocidade/Resistência (inclusive se vieram de poção).
- **Domínio Simples**: quebra se `isSprinting()` ou deslocamento horizontal > 0.25 bloco/tick; desliga via `TechniqueRegistry.setToggle` 1 tick depois (fora da iteração do registro).
- **Sem dano de queda** (saltos/investida): `resetFallDistance()` a cada tick da tarefa (pode sobrar no máx. a queda de 1 tick).
- **Falas**: cooldown de 70 ticks por caster em `SukunaVoice`; nomes de técnica marcantes (`say`) sempre saem; desprezo (`maybe`) tem chance + cooldown; "Você foi magnífico." quando morre alvo com vida máx ≥ 80 ou `isJJK`.
- **Lang**: não escrevi `technique.jjk.<id>`/`.desc` (não estava na minha lista); só `quote.jjk.sukuna.*`, `quote.jjk.general.veil`, `msg.jjk.*` e `title.jjk.*` que uso.

## Agente F1

# decisões — F1 (bosses / entidades)

- **Classe base `jjk.entity.JJKBoss extends Monster`** (abstrata): `GojoBoss` e `SukunaBoss` estendem ela (continuam sendo `Monster`).
  Concentra boss bar, fases, cooldown global, telégrafo, canal, falas, rival e persistência.
- **Setup no 1º tick, não em `finalizeSpawn`**: evita depender da assinatura de `finalizeSpawn` e cobre ovo, `/summon`, Shinjuku e
  carregamento do disco. A cada 40 ticks, se `JJKData.character(boss)` não bater, o setup é refeito (attachment vazio).
- **Fase e "casting" sincronizados** (`SynchedEntityData`): `JJKBoss.phase()` (1..3) e `JJKBoss.isCasting()` para o renderer (D1)
  poder trocar pose/expressão (ex.: Sukuna de braços cruzados na F1). Fases nunca regridem, mesmo se o boss se curar.
- **Energia do boss é reposta ao máximo a cada 20 ticks** e antes de cada técnica: toggles (Infinito, Forma Verdadeira, Levitação)
  nunca caem por falta de energia e `use(...)`/`awakening` sempre cumprem o requisito de energia.
- **Janela do Infinito do Gojo**: 60 ticks desligado depois de técnica telegrafada (grande/carregada/domínio), do combo levitar+queda
  e também a cada 3 técnicas usadas (na F1 não há técnica "grande", então sem isso não haveria abertura).
- **Levitar + sky_fall**: combo próprio (liga `levitation`, impulso para cima, 16 ticks depois `useFree(sky_fall)`, desliga levitação).
- **Despertar / regeneração total**: se `useFree` devolver false, aplica um equivalente simples (cura 15% / 30% + som + partículas).
- **Acertou/errou**: 30 ticks depois de cada técnica compara a vida do alvo; fala em 1/3 das vezes, com cooldown de fala (100 ticks).
  **Matou**: detectado por tick (alvo anterior morto), sem depender da assinatura de `killedEntity`. Alvo "forte" = outro boss,
  entidade JJK, vida máxima ≥ 40 ou luta com mais de 60s → elogio final.
- **Imunidade a queda**: `hurtServer` recusa `IS_FALL` + atributo `FALL_DAMAGE_MULTIPLIER = 0`. **Não despawna**: `checkDespawn()` vazio.
- **Melee do boss** passa por `Combat.hurt(boss, alvo, ATTACK_DAMAGE, Combat.MELEE)` para respeitar Infinito/Black Flash.
- **`EFFECT` registrado com `.noSave()`**: o contrato diz que o callback não persiste e o efeito some ao recarregar o mundo.
- **TrainingDummy**: o dano mostrado é o valor recebido em `hurtServer` (sem i-frames: todo golpe conta). A vida real cai e volta ao
  máximo após 3s; se um golpe mataria, a vida é restaurada antes. Quebra com shift + clique esquerdo (no `hurtServer`) OU shift +
  clique direito (`UseEntityCallback` registrado em `JJKEntities.init()`), evitando a assinatura de `Entity.interact`.
  No criativo não devolve o item. `/kill` remove normalmente.
- **Shinjuku**: os bosses nascem a 16 blocos e ficam parados (`hold`) durante a cinemática; aos 4,6s cada um avança
  instantaneamente para 4,5 blocos do centro (9 entre eles) para que o domínio de um cubra o outro (raio padrão 12) e o
  `Domains.open` do segundo dispare o CHOQUE. Gojo abre primeiro, Sukuna em seguida, no mesmo tick.
- **Duelo**: `RivalTargetGoal` (alvo = rival por UUID) + `GuardedTargetGoal` vanilla para jogadores, bloqueado enquanto
  `ignoresPlayers()`; `HurtByTargetGoal` tem prioridade, então quem atacar o boss vira alvo e libera a busca por jogadores.
- **Textos de boss bar** em `gui.jjk.bossbar.<boss>.<fase>`; leitura do boneco em `gui.jjk.dummy.readout`.

## Agente F2

# decisões — F2 (itens, comandos, loot, datagen, dados, lang)

- **Campos de `JJKItems` não são `final`**: são preenchidos em `JJKItems.init()` (depois de `JJKEntities.init()`), para não registrar itens no carregamento da classe. Quem lê `JJKItems.FINGER` etc. deve fazê-lo depois do init do mod.
- **Ovos de spawn e Boneco = `SummonItem` próprio**, não `SpawnEggItem`: a API do ovo mudou em 1.21.4 e de novo em 1.21.9 e não dá para compilar aqui. Perde: dispenser e troca de mob em spawner. Ganha: um item só para os três, com o mesmo comportamento de "colocar no bloco clicado".
- **Tooltips via componente `LORE`** em vez de `appendHoverText` (assinatura instável entre versões).
- **Venda do Gojo nunca é consumida** (nem na transformação), porque o mesmo item alterna o modo de olhos depois. Debounce de 10 ticks para o botão segurado não ficar alternando.
- **Dedo do Sukuna**: só o componente `CONSUMABLE` (sem `FOOD`) → comestível sem fome, não mexe na barra de comida. Gojo e quem já tem 20 dedos são recusados antes da animação; nesses casos o item não é gasto.
- **Talismã devolve os dedos** (`TalismanItem.RETURN_FINGERS = true`, campo estático público, sem entrada no config). Usar sem ser personagem não gasta o item.
- **`/jjk transform sukuna`** dá 1 dedo (ou mantém os atuais); **`/jjk fingers N`** define o total (não soma) e transforma em Sukuna se N > 0; `fingers 0` num não-Sukuna não faz nada.
- **`/jjk eyes`** só vale para o executor e só se for Gojo. **`/jjk config`** lista as 8 chaves do contrato; a ressincronização usa `jjk.core.net.ConfigS2C` (está no contrato, seção 6).
- **Advancement "Roxo"**: não existe estatística de Roxo, então o tick de 40 ticks olha `JJKData.cooldownLeft` de `purple`, `purple_instant`, `purple_200` e `purple_rain` (recarga mínima de 300 ticks, então sempre é pego). B pode chamar `JJKAdvancements.grant(p, JJKAdvancements.HOLLOW_PURPLE)` direto se preferir.
- **Advancements de matar boss**: trigger vanilla `player_killed_entity` OU critério `code`; F1 pode chamar `JJKAdvancements.grant(...)` com `YOU_WERE_MAGNIFICENT` / `THE_HONORED_ONE` quando o dano final vier de técnica (kill sem crédito vanilla).
- **Loot de entidade em JSON** (`data/jjk/loot_table/entities/{gojo,sukuna}.json`): só 1–2 Talismãs de Purificação. A Venda (Gojo) e os Dedos (Sukuna) já são dropados por código pelo F1 (`dropCustomDeathLoot`), então ficaram FORA do JSON para não dobrar o drop.
- **Loot de baús**: além dos pedidos, entraram masmorra, mina, tesouro enterrado, outpost, portal em ruínas, naufrágio, ruína oceânica, iglu, templo da selva e mais tabelas de bastion/stronghold, com chances de 3–15%. Tabelas substituídas por datapack não são tocadas (`source.isBuiltin()`).
- **Datagen (desvio do pedido)**: em vez de `FabricRecipeProvider`/`FabricTagProvider`/`FabricLanguageProvider`/`FabricAdvancementProvider`, uso `DataProvider` vanilla registrado no `FabricDataGenerator.Pack`, escrevendo o texto de `JJKDatagenData` (o mesmo dos JSONs à mão). Motivo: esses providers do Fabric mudaram de assinatura em quase toda versão desde 1.21.2 e nada compila nesta sessão; assim o resultado é idêntico por construção. O lang do datagen lê `lang_src/` em tempo de execução (propriedade `-Djjk.langSrc=` para forçar o caminho).
- **Datagen x arquivos à mão**: a saída do datagen (`src/main/generated`) duplica `src/main/resources/data/jjk/**` e `assets/jjk/lang/*.json`. Não incluir as duas pastas como recursos ao mesmo tempo.
- `JJKDatagenData.java` e os JSONs de `data/jjk/**` saíram de um gerador descartável; se editar um JSON à mão, espelhar a mudança em `JJKDatagenData`.
- **Descrições das técnicas** (`technique.jjk.<id>.desc`) foram escritas a partir do contrato e dos nomes/variantes, sem ler as implementações de B e C (ainda em andamento). Conferir depois: `veil`, `teaching_time`, `king_aura`, `blue_chain`, `blue_orbital`, `four_arm_combo`, `sense_energy`.
- Chaves `quote.jjk.item.*` e `title.jjk.{strongest,vessel,fingers,king_of_curses,purified}*` são minhas (usadas pelos itens).
- **Lang compartilhado com A2**: `gui.jjk.kind.*` e `gui.jjk.variant.*` também existem em `lang_src/*/A2.json` (rótulos em maiúsculas da roda/HUD). Para o merge não acusar conflito, o meu fragmento adotou o texto do A2 nessas chaves (A2 é quem desenha a tela).

## Agente G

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
