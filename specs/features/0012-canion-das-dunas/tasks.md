# Tarefas — [0012] Cânion das Dunas

> Primeira tarefa: criar a branch `feat/0012-canion-das-dunas` a partir de `staging`.

## Comum / servidor
- [x] T1 Branch `feat/0012-canion-das-dunas` a partir de `staging`; spec com status `em implementação` — branch existe.
- [x] T2 `CanyonTuning` (ciclo 60, aviso 20, passo da onda 15, alcance 12, dica 8, dano 3, empurrão, caixa 5×1×2,
      Coração 8/6, intervalo 20) — nenhum número do Respiradouro/Coração fora dele — invariante: classes, dados.
- [x] T3 Registros: `SAND_VENT`/`SAND_HEART` em `ModBlocks` (`sealed()`, aba Blocos funcionais), entidades de bloco em
      `ModBlockEntities`, 2 sons em `ModSounds`, `ModDamageTypes.SAND_BLAST`, `ModTags.STAR_COMPASS_STRUCTURE`
      (e o tag de bioma renomeado para `DUNES_BIOMES`) — `./gradlew build` compila — invariante: dados.
- [x] T4 `SandVentBlock` (FACING + DELAY, rotate/mirror, ticker só no servidor) — `/setblock` com `facing`/`delay`
      funciona; estrutura girada sopra para o corredor — invariante: servidor.
- [x] T5 `SandVentBlockEntity.serverTick`: módulo primeiro, checagem de jogador perto só no tick 0, aviso 4×, sopro com
      caixa guardada, dano `sand_blast` + empurrão só em jogador sobrevivência/aventura; sem `new` fora do lazy da caixa
      e do `DamageSource` do sopro — invariante: performance, servidor, guiado (telegrafia ≥ 1 s).
- [x] T6 `SandHeartBlock` + entidade: a cada 20 ticks, `explore_canyon` → `canyon_depths` a ≤ 8 blocos — invariante:
      guiado, performance.
- [x] T7 `CanyonService` (entrada na estrutura → `explore_canyon` a partir de `follow_compass`/`dunes_reached`) + init
      no `Fronteira`; `JournalPath.MAIN` com as 2 etapas novas — nunca regride; avança de `follow_compass` direto se o
      jogador achou o cânion sem passar pelo bioma (impossível na prática, mas seguro) — invariante: guiado, performance.
- [x] T8 Bússola: `findNearestMapStructure(STAR_COMPASS_STRUCTURE, …, 24 setores, false)`; `CompassTuning` limpo; log `debug`
      do tempo — aponta para o cânion; sem cânion/geração desligada → "sem rumo" — invariante: performance, guiado.
- [x] T9 `HintService.FIRST_SAND_VENT` + `onSandVentWarning` (keybind do dash) + entrada `canyon/sand_vent` no Diário;
      `TutorialService.TUTORIALS` com ela — tela abre uma vez — invariante: guiado.

## Cliente
- [x] T10 Nenhum código novo de cliente esperado; conferir que a tela de tutorial mostra a dica nova pela chave —
      texto aparece com o nome da tecla.

## Recursos
- [x] T11 Worldgen: `structure/dune_canyon.json`, `structure_set/dune_canyons.json`, 3 pools, tag de bioma
      `has_structure/dune_canyon`, tag de estrutura `star_compass_target` — `/locate` acha em deserto.
- [x] T12 `damage_type/sand_blast.json`, `loot_table/chests/dune_canyon/niche.json`, advancements `act2/canyon` e
      `act2/canyon_depths` — mensagem de morte traduzida; baú com loot; toasts aparecem.
- [x] T13 Texturas por script `tools/textures/dune_canyon_0012.py` (Respiradouro: frente/lados/topo; Coração), modelos de
      bloco e item, blockstates por FACING — blocos aparecem certos em todas as direções.
- [x] T14 Sons: 2 entradas no `sounds.json` (vanilla re-tunado, tom final ≥ 0,5), legendas — som de aviso distinto do
      sopro.
- [x] T15 Lang `pt_br` + `en_us` (script `.py` no scratchpad): objetivos novos e revistos, mensagens da bússola, dica,
      entrada do Diário, blocos + tooltip, legendas, morte, advancements — nenhuma chave crua no jogo — invariante: dados.
- [x] T16 Greybox `tools/structures/dune_canyon_0012.py` → 3 `.nbt` (jigsaws na camada externa; 12 Respiradouros em ondas
      0-1-2-3 com ≥ 5 blocos livres à frente; 2 baús; 1 Coração; luz ≥ 6 no piso; raio ≥ 12 livre na câmara) com
      `verify` — script roda limpo e imprime as contagens.
- [x] T17 `troca-de-nbt.md` (medidas, jigsaws, regras dos Respiradouros e do Coração) e `roadmap.md` (v0.2: 0012–0014).

## Validação final (Definition of Done)
- [x] `./gradlew build` verde, sem novos warnings relevantes
- [x] `./gradlew runClient`: fluxo da spec validado no jogo (passos do plano)
- [x] Dados validados sem erro no log (`--quickPlaySingleplayer` com cópia de mundo)
- [x] Textos com tradução `pt_br` e `en_us`
- [x] Sem lógica pesada por tick/frame (invariante de performance revisada)
- [x] Augusto testou e aprovou → merge `--no-ff` em `staging`
