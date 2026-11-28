# ESTADO DO PROJETO — passagem da nuvem para a sessão local

Branch: `ccr-510c61d9-zy6p4t` do repositório `0tonyp/Gojoandsukuna` (tudo commitado e enviado).
Para levar para a máquina local:
```bash
git clone -b ccr-510c61d9-zy6p4t https://github.com/0tonyp/Gojoandsukuna.git
cd Gojoandsukuna
```

## O que existe (126 arquivos Java, ~18 mil linhas)
| Área | Pacote / arquivos | Situação |
|---|---|---|
| Contrato e ids | `CONTRATO.md`, `jjk/JJKIds.java`, `jjk/logic/Specs.java` (gerado por `tools/gen_specs.py`) | pronto |
| Lógica pura | `jjk/logic/*` + `src/test/java/jjk/logic/*` | **79/79 testes JUnit passando** (`scripts/test_logic.sh`) |
| Núcleo servidor (A1) | `jjk/core/**`, `jjk/technique/*.java`, `jjk/entity/EffectEntity.java` | escrito; o agente parou antes de revisar contra `API_26_3.md` |
| Núcleo cliente (A2) | `jjk/client/{input,net,hud,screen}` | escrito; a revisão contra a API não terminou |
| Técnicas Gojo (B) | `jjk/technique/gojo/**` | 26/26 registradas |
| Técnicas Sukuna + gerais (C) | `jjk/technique/{sukuna,general}/**` | 24 + 10 registradas |
| Personagens (D1) | `jjk/client/{render,model,anim}`, `jjk/mixin/models` | Java escrito; **texturas de pele não geradas** (ver abaixo) |
| Efeitos/domínios (D2) | `jjk/client/fx/**`, `jjk/mixin/client/**` | Java escrito + 26 texturas de efeito |
| Arte/som (E) | `jjk/registry`, `jjk/client/particle`, `tools/gen_*.py` | 60 ícones, 12 status, 70 sprites de partícula, 6 itens, **40 sons .ogg** |
| Bosses (F1) | `jjk/entity/**` (Gojo, Sukuna, boneco, Shinjuku, IA) | escrito; a revisão contra a API foi interrompida |
| Itens/comandos/dados (F2) | `jjk/{item,command,loot,datagen}`, `data/jjk/**` | escrito; a revisão contra a API foi interrompida |
| Build/testes/docs (G) | `build.gradle`, `settings.gradle`, `gradle.properties`, wrapper 9.8.2, `README_PT.md`, GameTests | escrito; **o Gradle nunca rodou** |

## Por que nada foi compilado
Na nuvem, `maven.fabricmc.net` e os hosts da Mojang estavam bloqueados, e só havia o Java 21. Por isso:
- `tools/check_sources.py` (javac 21) **não encontra erros de sintaxe**. Sobram 3 símbolos internos `jjk.*` não resolvidos (ver `HANDOFF/ultimo_check_sources.txt`).
- `tools/validate.py`: tudo OK **menos 18 texturas de entidade** (`HANDOFF/texturas_pendentes.txt`).
- **`API_26_3.md` é a referência mais confiável**: nomes e assinaturas confirmados no código-fonte real da Fabric API 0.167 para o 26.3. Diferenças importantes em relação ao que os agentes assumiram:
  - `Minecraft.gui` agora gerencia telas (`gui.setScreen`); o HUD está em `gui.hud`.
  - GUI: `GuiGraphicsExtractor.text/centeredText`; `pose()` é 2D.
  - `RenderTypes` (plural) fica no pacote `rendertype`.
  - `CameraRenderState` fica em `state.level`.
  - Partículas: `ParticleProviderRegistry` e `SingleQuadParticle`.
  - Mundo: `LevelRenderEvents` (não existe `WorldRenderEvents`).
  - Entidades vanilla: `EntityTypes.X`; chaves: `ResourceKey.identifier()`.
  - Abas criativas: `fabric-creative-tab-api-v1`.
  - Ovos: `SpawnEggItem` com `Properties.spawnEgg(type)`.
  - Rede: `PayloadTypeRegistry.serverboundPlay/clientboundPlay`.
  - Teclas: `KeyMappingHelper`.
- `VERIFICAR.md` lista 146 pontos de API não confirmados, com arquivo:linha.

## Pendências, em ordem
1. `./gradlew build` com JDK 25 e corrigir os erros de compilação. Comece pelo núcleo (`jjk/core`, `jjk/technique`) e use `API_26_3.md` + `VERIFICAR.md`.
2. **Texturas de pele** (`HANDOFF/texturas_pendentes.txt`): `gojo_hair`, `gojo_face`, `gojo_eyes`, `gojo_uniform`, `gojo_aura`, `gojo_boss(_eyes)`, `sukuna_hair`, `sukuna_eyes`, `sukuna_marks_1..5`, `sukuna_true_form`, `sukuna_boss(_eyes)`, `training_dummy`. Pinte no Blockbench usando os UVs dos modelos em `jjk/client/model/*`. Sem elas, aparece a textura roxo/preto de "faltando", mas o jogo não crasha.
3. Revisões que os subagentes não concluíram:
   - A2/F1/F2/C contra `API_26_3.md`.
   - Pedidos ao núcleo anotados em `decisoes/*.md`, entre eles canais de boss com `useFree`, `Combat.canTarget` boss×boss e velocidade de jogador sincronizada em `Combat.pull/knockback`.
4. Rodar `./gradlew runGametest` (os GameTests ficam em `jjk/gametest`).
5. Testar no jogo (`./gradlew runClient`) e escrever `RELATORIO.md`.
6. BACKLOG da missão original: cinemática dos domínios, mais variantes, falas, advancements, ajuste de PvP.

## Comandos úteis
```bash
bash scripts/test_logic.sh          # testes JUnit da lógica (não precisa do Minecraft)
python3 tools/check_sources.py      # sintaxe + símbolos internos (javac)
python3 tools/validate.py           # recursos: ícones, sons, partículas, lang, texturas
python3 tools/integrar.py           # junta verificar/ decisoes/ lang_src/ e roda as checagens
python3 tools/gen_specs.py          # regenera Specs.java a partir da tabela de técnicas
python3 tools/gen_icons.py ; python3 tools/gen_particles.py ; python3 tools/gen_items.py ; python3 tools/gen_sounds.py ; python3 tools/gen_fx_textures.py
python3 tools/gen_readme_table.py --write
./gradlew build                     # jar em dist/jjk-gojo-sukuna-26.3.jar
```
