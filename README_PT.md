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
