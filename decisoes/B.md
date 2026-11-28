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
