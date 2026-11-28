# JUJUTSU — O Mais Forte vs O Rei das Maldições

Mod **Fabric** para **Minecraft Java 26.3** (id `jjk`). Vire **Gojo Satoru** ou **Ryomen Sukuna**: 60 técnicas,
Expansão de Domínio com choque de domínios, Black Flash, progressão por dedos, dois bosses e um boneco de treino.
Uso pessoal/privado.

## Instalação (para jogar)

1. Instale o **Java 25** (o Minecraft 26.x exige).
2. Instale o **Fabric Loader 0.19.5 ou mais novo** para o Minecraft **26.3** (https://fabricmc.net/use/ — o mod é compilado contra o 0.20.1).
3. Baixe a **Fabric API para 26.3** (a usada no build é a `0.166.2+26.3`) e coloque na pasta `mods`.
4. Copie `dist/jjk-gojo-sukuna-26.3.jar` para a pasta `mods`.
5. Abra o jogo com o perfil do Fabric. Num mundo com cheats: `/jjk transform gojo` ou `/jjk transform sukuna`.

Em servidor, o mod precisa estar no servidor **e** em cada cliente.

## Como compilar

Requisitos: **JDK 25** no `PATH`/`JAVA_HOME` e internet (maven.fabricmc.net, Maven Central e os servidores da Mojang).

```bash
./gradlew build          # compila, roda os testes de lógica e gera dist/jjk-gojo-sukuna-26.3.jar
./gradlew runClient      # abre o jogo com o mod
./gradlew runDatagen     # regenera os dados em src/main/generated
./gradlew test           # só os testes JUnit da lógica pura (jjk.logic)
./gradlew runGameTest -Pjjk_eula=true   # GameTests do Fabric (servidor dedicado; -Pjjk_eula=true = você aceita a EULA do Minecraft)
```

No Windows use `gradlew.bat` no lugar de `./gradlew`.

Versões do build (em `gradle.properties`): Minecraft `26.3`, Fabric Loader `0.20.1`, Fabric Loom `1.19-SNAPSHOT`,
Fabric API `0.166.2+26.3`, Gradle Wrapper `9.8.2`.

> **Nota sobre versões.** O plano original era Loom 1.17 / Gradle 9.6.0 / Loader 0.19.5+. O template oficial do Fabric para
> 26.3 (`FabricMC/fabric-example-mod`) hoje usa Loom 1.19-SNAPSHOT / Gradle 9.8.2 / Loader 0.20.1, então o projeto segue o
> template. Para voltar: troque `loom_version=1.17-SNAPSHOT` em `gradle.properties` e rode `./gradlew wrapper --gradle-version 9.6.0`.

### Checagens que não precisam do Gradle nem do Minecraft

```bash
scripts/test_logic.sh            # baixa o JUnit para .cache/, compila jjk.logic com javac 21 e roda os 79 testes
python3 tools/check_sources.py   # javac em todos os fontes: erros de sintaxe e símbolos jjk.* inconsistentes
python3 tools/validate.py        # ícones, sons, partículas, traduções, itens, texturas e registro das 60 técnicas
python3 tools/gen_readme_table.py --write   # regrava a tabela de técnicas deste README a partir de tools/techniques.json
```

O resultado do último `scripts/test_logic.sh` fica em `scripts/ultimo_teste_logica.txt`.

## Controles

Todas as teclas podem ser trocadas em *Opções → Controles → JUJUTSU*.

| Tecla | Ação |
|:--:|---|
| **R** | Slot 1 do loadout atual |
| **F** | Slot 2 |
| **G** | Slot 3 |
| **V** | Slot 4 |
| **Z** | Próximo loadout (são 3 loadouts de 4 slots = 12 técnicas à mão) |
| **X** | Expansão de Domínio (Gojo: Vazio Infinito · Sukuna: Santuário Malevolente). **Shift + X** = variante |
| **C** | Técnica Reversa enquanto segura (Sukuna com 6+ dedos usa a Reversa Superior) |
| **B** | Gojo: Infinito (**Shift + B**: Reforço) · Sukuna: Reforço (**Shift + B**: Forma Verdadeira) |
| **H** | Roda de técnicas: usar qualquer técnica liberada ou arrastar para um slot |
| **J** | Tela de status (personagem, dedos, estatísticas, modo dos olhos do Gojo, configuração) |

### Variantes: o jeito de apertar muda a técnica

O slot guarda a técnica-base; a forma de apertar escolhe a variante (se ela estiver liberada — senão sai a base):

| Como apertar | Variante | Exemplo (Azul em **R**) |
|---|---|---|
| Toque | base | Azul |
| **Segurar** (≥ 0,5 s) e soltar | carregada — a carga vai de 0 a 100% em 2 s | Azul Carregado |
| **Shift** + tecla | alternativa | Azul em Mim |
| Tecla **no ar** | aérea | Queda do Céu |
| Tecla **correndo** | de corrida | Punho Azul |
| Toque rápido numa técnica de carga | versão instantânea | Roxo → Roxo Instantâneo |

Prioridade: segurar > Shift > no ar > correndo. Técnicas *contínuas* (ex.: Rajada de Desmantelar) duram enquanto a tecla
estiver apertada; *liga/desliga* gastam energia por segundo enquanto ligadas.

### Energia, Zona e domínio

- **Energia amaldiçoada**: Gojo tem 1000 (os Seis Olhos reduzem o custo em 40%); Sukuna tem 300 + 60 por dedo (1500 com 20).
  Zerou a energia → **exausto** por 5 s (regenera a 25%).
- **Black Flash**: golpe corpo a corpo crítico tem 12% de chance (40% dentro da Zona) de causar 2,5x de dano e abrir a
  **Zona** por 30 s: custos -30%, cooldowns -20%.
- **Medidor de domínio** (0–100): enche lutando; a Expansão de Domínio exige 100 (o Domínio de 0,2 s exige 50).
- **Choque de domínios**: abrir um domínio dentro de outro inicia o choque — os dois drenam energia por 3 s e o de menor
  `energia × (0,5 + refinamento)` estilhaça.
- **Infinito** bloqueia tudo, menos: atacante com **Amplificação de Domínio**, o **Corte do Mundo** e o acerto garantido de um domínio.
  **Domínio Simples** anula o acerto garantido. **Amplificação** no alvo neutraliza técnicas inatas.
- **Dedos do Sukuna** (0–20): cada dedo dá +60 de energia, +6% de dano e libera técnicas nos marcos da tabela abaixo;
  com 20 dedos libera a Forma Verdadeira.

## Todas as técnicas

Colunas: custo em energia amaldiçoada (`/s` = por segundo enquanto ativa), cooldown em segundos, dedos = mínimo de dedos do Sukuna.

<!-- TABELA_TECNICAS:INICIO (gerado por tools/gen_readme_table.py — não editar à mão) -->
### Gerais (qualquer personagem) — 10 técnicas

| # | Técnica | id | Tecla / como usar | Custo | Cooldown | Dedos |
|--:|---|---|---|--:|--:|--:|
| 1 | **Reforço de Energia** | `reinforcement` | Gojo: **Shift + B** · Sukuna: **B** (liga/desliga) | 8/s | 1 s | — |
| 2 | **Black Flash (Kokusen)** | `black_flash` | Passiva (automática) | — | — | — |
| 3 | **Técnica Reversa** | `reverse_technique` | segurar **C** | 60/s | 1 s | — |
| 4 | **Reversa Automática** | `auto_reverse` | Passiva (automática) | 100 por disparo | 120 s | — |
| 5 | **Domínio Simples** | `simple_domain` | Loadout 3 · **G** (Gojo); Loadout 3 · **G** (Sukuna); *liga/desliga* | 15/s | 5 s | — |
| 6 | **Amplificação de Domínio** | `domain_amplification` | Loadout 3 · **V** (Gojo); Loadout 3 · **V** (Sukuna); *liga/desliga* | 12/s | 3 s | — |
| 7 | **Véu (Cortina)** | `veil` | Roda de técnicas (**H**) ou atribuir a um slot | 60 | 30 s | — |
| 8 | **Investida** <br>↳ Shift → Salto Amaldiçoado · no ar → Salto Amaldiçoado | `dash` | Loadout 3 · **R** (Gojo); Loadout 3 · **R** (Sukuna) | 10 | 1,5 s | — |
| 9 | **Salto Amaldiçoado** | `cursed_leap` | **R** no ar (Investida); Shift + **R** (Investida); ou roda (**H**) | 15 | 3 s | — |
| 10 | **Sentir Energia** | `sense_energy` | Loadout 3 · **F** (Gojo) | 5 | 5 s | — |

### Gojo Satoru — 26 técnicas

| # | Técnica | id | Tecla / como usar | Custo | Cooldown | Dedos |
|--:|---|---|---|--:|--:|--:|
| 11 | **Infinito** <br>↳ Shift → Contra-Ataque do Infinito | `infinity` | **B** (liga/desliga) | 4/s | 0,5 s | — |
| 12 | **Seis Olhos** | `six_eyes` | Passiva (automática) | — | — | — |
| 13 | **Infinito Automático** | `auto_infinity` | Passiva (automática) | 30 por disparo | 2 s | — |
| 14 | **Azul** <br>↳ segurar → Azul Carregado · Shift → Azul em Mim · no ar → Queda do Céu · correndo → Punho Azul | `blue` | Loadout 1 · **R** | 40 | 4 s | — |
| 15 | **Azul Carregado** | `blue_charged` | segurar **R** (Azul); ou roda (**H**); *segurar e soltar* | 90 | 8 s | — |
| 16 | **Azul em Mim** | `blue_self` | Shift + **R** (Azul); segurar **V** (Blink); ou roda (**H**) | 20 | 2 s | — |
| 17 | **Azul em Cadeia** | `blue_chain` | Loadout 2 · **F** | 70 | 10 s | — |
| 18 | **Punho Azul** | `blue_fist` | **R** correndo (Azul); ou roda (**H**) | 30 | 3 s | — |
| 19 | **Azul Orbital** | `blue_orbital` | Loadout 2 · **R** | 60 | 15 s | — |
| 20 | **Vermelho** <br>↳ segurar → Vermelho Carregado · Shift → Vermelho à Queima-Roupa · no ar → Vermelho de Longo Alcance · correndo → Vermelho à Queima-Roupa | `red` | Loadout 1 · **F** | 60 | 5 s | — |
| 21 | **Vermelho Carregado** | `red_charged` | segurar **F** (Vermelho); ou roda (**H**); *segurar e soltar* | 130 | 12 s | — |
| 22 | **Vermelho à Queima-Roupa** | `red_point_blank` | Shift + **F** (Vermelho); **F** correndo (Vermelho); ou roda (**H**) | 50 | 6 s | — |
| 23 | **Vermelho de Longo Alcance** | `red_long_range` | **F** no ar (Vermelho); ou roda (**H**) | 70 | 7 s | — |
| 24 | **Roxo** <br>↳ toque → Roxo Instantâneo · Shift → Roxo 200% · no ar → Chuva Roxa | `purple` | Loadout 1 · **G**; *segurar e soltar* | 300 | 30 s | — |
| 25 | **Roxo 200%** | `purple_200` | Shift + **G** (Roxo); *segurar e soltar*; exige energia ≥ 99% | 1000 | 120 s | — |
| 26 | **Roxo Instantâneo** | `purple_instant` | toque rápido em **G** (Roxo); ou roda (**H**) | 150 | 15 s | — |
| 27 | **Chuva Roxa** | `purple_rain` | **G** no ar (Roxo); ou roda (**H**) | 400 | 60 s | — |
| 28 | **Blink** <br>↳ segurar → Azul em Mim · Shift → Marca de Retorno | `blink` | Loadout 1 · **V** | 15 | 1 s | — |
| 29 | **Marca de Retorno** | `return_mark` | Shift + **V** (Blink); ou roda (**H**) | 25 | 5 s | — |
| 30 | **Levitação** | `levitation` | Loadout 2 · **G**; *liga/desliga* | 6/s | 1 s | — |
| 31 | **Queda do Céu** | `sky_fall` | **R** no ar (Azul); ou roda (**H**) | 50 | 8 s | — |
| 32 | **Contra-Ataque do Infinito** | `infinity_counter` | Shift + a tecla (com Infinito num slot); ou roda (**H**) | 40 | 6 s | — |
| 33 | **Expansão de Domínio: Vazio Infinito** <br>↳ Shift → Domínio de 0,2 Segundo | `unlimited_void` | **X** (medidor de domínio 100%) | 400 | 180 s | — |
| 34 | **Domínio de 0,2 Segundo** | `void_02` | **Shift + X** (medidor de domínio ≥ 50%) | 200 | 60 s | — |
| 35 | **Hora do Ensino** | `teaching_time` | Loadout 2 · **V** | 80 | 45 s | — |
| 36 | **Despertar** | `awakening` | Roda de técnicas (**H**) ou atribuir a um slot; exige energia ≥ 90% e vida ≤ 35% | — | 300 s | — |

### Ryomen Sukuna — 24 técnicas

| # | Técnica | id | Tecla / como usar | Custo | Cooldown | Dedos |
|--:|---|---|---|--:|--:|--:|
| 37 | **Aura do Rei** | `king_aura` | Passiva (automática) | — | — | 1 |
| 38 | **Regeneração Superior** | `superior_regen` | Passiva (automática) | — | — | 1 |
| 39 | **Fome de Dedos** | `finger_hunger` | Passiva (automática) | — | — | 1 |
| 40 | **Desmantelar** <br>↳ segurar → Rajada de Desmantelar · Shift → Leque de Cortes · no ar → Grade de Cortes · correndo → Corte de Terreno | `dismantle` | Loadout 1 · **R** | 20 | 1 s | 1 |
| 41 | **Leque de Cortes** | `dismantle_fan` | Shift + **R** (Desmantelar); ou roda (**H**) | 45 | 4 s | 2 |
| 42 | **Rajada de Desmantelar** | `dismantle_barrage` | segurar **R** (Desmantelar); ou roda (**H**); *contínua enquanto segura* | 90/s | 5 s | 4 |
| 43 | **Grade de Cortes** | `dismantle_grid` | **R** no ar (Desmantelar); ou roda (**H**) | 90 | 10 s | 8 |
| 44 | **Corte de Terreno** | `terrain_cut` | **R** correndo (Desmantelar); ou roda (**H**) | 120 | 15 s | 12 |
| 45 | **Clivar** <br>↳ segurar → Clivar Carregado · Shift → Agarrar e Arremessar · no ar → Salto do Rei · correndo → Combo de 4 Braços | `cleave` | Loadout 1 · **F** | 35 | 3 s | 3 |
| 46 | **Clivar Carregado** | `cleave_charged` | segurar **F** (Clivar); ou roda (**H**); *segurar e soltar* | 80 | 8 s | 7 |
| 47 | **Teia de Aranha** <br>↳ Shift → Rugido · no ar → Salto do Rei | `spider_web` | Loadout 1 · **V** | 100 | 12 s | 9 |
| 48 | **Fuga — "Abrir"** <br>↳ toque → Lâmina de Fogo · Shift → Fuga Dispersa | `fuga` | Loadout 1 · **G**; *segurar e soltar* | 250 | 30 s | 10 |
| 49 | **Fuga Dispersa** | `fuga_scatter` | Shift + **G** (Fuga — "Abrir"); ou roda (**H**) | 300 | 40 s | 14 |
| 50 | **Lâmina de Fogo** | `fire_blade` | toque rápido em **G** (Fuga — "Abrir"); ou roda (**H**) | 60 | 6 s | 6 |
| 51 | **Técnica Reversa Superior** | `superior_reverse` | segurar **C** (substitui a Técnica Reversa) | 50/s | 1 s | 6 |
| 52 | **Regeneração Total** | `total_regen` | Loadout 3 · **F** | 400 | 180 s | 16 |
| 53 | **Expansão de Domínio: Santuário Malevolente** <br>↳ Shift → Santuário + Fuga | `malevolent_shrine` | **X** (medidor de domínio 100%) | 500 | 180 s | 15 |
| 54 | **Santuário + Fuga** | `shrine_fuga` | **Shift + X** (medidor de domínio 100%) | 700 | 240 s | 18 |
| 55 | **Forma Verdadeira** | `true_form` | **Shift + B** (liga/desliga) | — | 5 s | 20 |
| 56 | **Combo de 4 Braços** | `four_arm_combo` | **F** correndo (Clivar); ou roda (**H**) | 80 | 10 s | 20 |
| 57 | **Corte do Mundo** | `world_slash` | Loadout 2 · **V**; *segurar e soltar* | 600 | 120 s | 20 |
| 58 | **Salto do Rei** | `king_leap` | Loadout 2 · **R**; **F** no ar (Clivar); **V** no ar (Teia de Aranha) | 40 | 5 s | 5 |
| 59 | **Agarrar e Arremessar** | `grab_throw` | Loadout 2 · **F**; Shift + **F** (Clivar) | 30 | 4 s | 5 |
| 60 | **Rugido** | `roar` | Loadout 2 · **G**; Shift + **V** (Teia de Aranha) | 60 | 20 s | 11 |

Total: **60 técnicas** (10 gerais, 26 do Gojo, 24 do Sukuna). Custo de técnicas *liga/desliga* e *contínuas* é por segundo; cooldown já em segundos (20 ticks = 1 s).
<!-- TABELA_TECNICAS:FIM -->

## Comandos (`/jjk`, nível de operador 2)

| Comando | O que faz |
|---|---|
| `/jjk transform gojo` | Vira o Gojo (loadout padrão, energia cheia) |
| `/jjk transform sukuna` | Vira o Sukuna |
| `/jjk transform none` | Volta ao normal |
| `/jjk fingers <n>` | Define a quantidade de dedos do Sukuna (0–20) |
| `/jjk unlock` | Libera todas as técnicas do seu personagem (ignora o requisito de dedos) |
| `/jjk reset` | Zera o perfil: personagem, dedos, loadouts, cooldowns e estatísticas |
| `/jjk energy` | Enche a energia amaldiçoada |
| `/jjk domainmeter` | Enche o medidor de domínio |
| `/jjk config <chave> <valor>` | Muda uma opção de configuração (tabela abaixo) e sincroniza com os clientes |
| `/jjk shinjuku` | Monta o confronto de Shinjuku: invoca os bosses Gojo e Sukuna frente a frente |

Sem comandos também dá: o item **Venda do Gojo** transforma em Gojo, comer um **Dedo do Sukuna** transforma em Sukuna
(e soma um dedo), o **Talismã de Purificação** volta ao normal. Os ovos de invocação criam os bosses e o **Boneco de Treino**
serve de alvo.

## Configuração (`config/jjk.json`)

Editável pelo arquivo, por `/jjk config <chave> <valor>` ou pela tela de configuração (tecla **J**).

| Chave | Padrão | Efeito |
|---|:--:|---|
| `blockDestruction` | `true` | Técnicas quebram blocos (nunca blocos com inventário nem indestrutíveis) |
| `domainRadius` | `12` | Raio, em blocos, das Expansões de Domínio |
| `damageMultiplier` | `1.0` | Multiplicador de todo dano de técnica |
| `cooldownMultiplier` | `1.0` | Multiplicador de todos os cooldowns (0 = sem cooldown) |
| `pvp` | `true` | Técnicas acertam outros jogadores |
| `unlockAll` | `false` | Todas as técnicas do personagem liberadas para todo mundo (ignora dedos) |
| `screenFxIntensity` | `1.0` | Intensidade dos efeitos de tela (tremor, flashes); 0 desliga |
| `blocksPerTick` | `64` | Quantos blocos a fila de destruição quebra por tick (menor = menos lag) |

## Estrutura do projeto

- `CONTRATO.md` — contrato entre os módulos; `src/main/java/jjk/JJKIds.java` e `jjk/logic/Specs.java` são a fonte única de ids.
- `tools/gen_specs.py` → `tools/techniques.json` + `Specs.java` (tabela das 60 técnicas).
- `src/main/java/jjk/logic` — lógica pura sem Minecraft (energia, dedos, choque de domínios, interações, fila de blocos), com testes em `src/test/java/jjk/logic`.
- `src/main/java/jjk/gametest` — GameTests do Fabric.
- `verificar/*.md` — APIs do Minecraft/Fabric 26.3 a conferir no primeiro build; `decisoes/*.md` — decisões de cada módulo.
