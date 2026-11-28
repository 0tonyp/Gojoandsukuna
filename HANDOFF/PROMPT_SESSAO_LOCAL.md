Você vai continuar o mod Fabric "JUJUTSU — O Mais Forte vs O Rei das Maldições" (Gojo & Sukuna) para Minecraft Java 26.3. Ele foi começado numa sessão de nuvem que NÃO conseguia compilar: Maven do Fabric e da Mojang bloqueados, só Java 21. Agora estamos na minha máquina local, com rede e JDK 25.

LEIA ANTES DE TUDO, nesta ordem:
1. `HANDOFF/ESTADO.md`: o que existe, o que falta e por quê.
2. `CONTRATO.md`: arquitetura, assinaturas entre pacotes e donos.
3. `API_26_3.md`: nomes e assinaturas CONFIRMADOS no código-fonte real da Fabric API para o 26.3. É a verdade, acima do contrato e do código existente.
4. `VERIFICAR.md` (pontos de API não confirmados, com arquivo:linha) e `DECISOES.md`.

Regras do projeto:
- 26.x não é ofuscado: use nomes oficiais Mojang, plugin `net.fabricmc.fabric-loom`, sem mappings, `implementation`.
- Única dependência: Fabric API. Sem GeckoLib.
- Lógica no servidor, visual no cliente. Nada de crash: handlers protegidos, log com prefixo `[JJK]`.
- Textos em pt_br (principal) e en_us. Edite os fragmentos em `lang_src/<lingua>/*.json` e rode `python3 tools/merge_lang.py`.
- A tabela das 60 técnicas é gerada: edite `tools/gen_specs.py` e rode-o; nunca edite `Specs.java` à mão.

TAREFA, em ordem, sem parar para perguntar (decisões ambíguas → `DECISOES.md`):
1. Confira o JDK 25 (`java -version`). Rode `./gradlew build --stacktrace`. Corrija TODOS os erros de compilação, pacote por pacote: `jjk/logic` → `jjk/core` + `jjk/technique` → `jjk/registry` + `jjk/entity` + `jjk/item` + `jjk/command` + `jjk/loot` + `jjk/datagen` → `jjk/technique/{gojo,sukuna,general}` → `jjk/client/{input,net,hud,screen}` → `jjk/client/{particle,fx,render,model,anim}` + mixins. Use `API_26_3.md`. Quando faltar algo, consulte as fontes reais da Fabric API e do Minecraft (`./gradlew genSources` ou o jar mapeado no cache do Loom). Corrija a causa, não remova funcionalidade. A cada item de `VERIFICAR.md` resolvido, apague a linha.
2. Mantenha verdes `bash scripts/test_logic.sh` (79 testes) e `./gradlew test`. Depois rode `./gradlew runGametest` (pode precisar de `-Pjjk_eula=true`; se a EULA for exigida, me pergunte antes de aceitar) e corrija até passar.
3. Resolva os pedidos ao núcleo anotados em `decisoes/*.md`:
   - canais de boss via `useFree`;
   - `Combat.canTarget` boss×boss;
   - velocidade sincronizada ao jogador em `Combat.pull/knockback`;
   - `EffectEntity.velocity()` substituindo a anterior;
   - e os demais itens de lá.
4. Rode `python3 tools/validate.py` e `python3 tools/check_sources.py`: o objetivo é zero erros, exceto as texturas de pele de `HANDOFF/texturas_pendentes.txt`. Essas eu vou pintar no Blockbench: não gere imagens dos personagens, só deixe os UVs de cada modelo documentados em `RELATORIO.md`.
5. `./gradlew runClient` para um teste rápido de fumaça:
   - transformar com a Venda e com o Dedo;
   - usar as teclas R F G V Z X C B H J;
   - abrir os dois domínios;
   - rodar `/jjk shinjuku`.
   Corrija crashes e erros do log.
6. Gere `dist/jjk-gojo-sukuna-26.3.jar` (a tarefa `dist` já existe) e escreva `RELATORIO.md`:
   - o que foi feito;
   - o que foi testado e como;
   - o que eu preciso testar no jogo;
   - limitações;
   - o que refinar no Blockbench/Blender, com nomes de arquivo.
   Atualize `README_PT.md` (`python3 tools/gen_readme_table.py --write`).
7. Faça commits pequenos e frequentes. Sobrou tempo? Puxe o BACKLOG (fim de `HANDOFF/ESTADO.md`).
