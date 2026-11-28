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
