# Tarefas — [0007] Observatório Soterrado

> Primeira tarefa: criar a branch `feat/0007-observatorio-soterrado` a partir de `staging`.

## Ferramentas (greybox)
- [x] `tools/structures/nbt.py`: writer NBT mínimo (gzip, compound/list/int/double/string/byte) — gera um `.nbt` que
      o próprio leitor de teste relê igual — invariante: dados
- [x] `tools/structures/buried_observatory_0007.py`: gera `dome`, `halls`, `arena` nas medidas do plano, com jigsaws
      na camada externa (tabela de campos do plano, `joint: aligned` explícito), portas da cúpula em y=4..6, escadas de
      mão no mesmo deslocamento XZ do jigsaw em todas as peças, 3 baús com loot table, 4 Vigias persistentes, ar
      interior explícito; `--out` para o diretório de dados — rodar 2× gera arquivos idênticos; o leitor relê e
      confere jigsaws em y=0/topo — invariante: dados

## Comum / servidor
- [x] `ObservatoryService`: chave da estrutura, ids `act1/find_ruins` → `act1/explore_observatory`, tick a cada 20 ticks
      só para quem tem `find_ruins`, loop por índice, sem alocação além do necessário — entrar na cúpula troca o
      objetivo uma vez; fora dela nada acontece — invariantes: guiado, servidor, performance
- [x] `StoneSentinel.finalizeSpawn`: `STRUCTURE` ⇒ `setPersistenceRequired()` — Vigia de estrutura não some longe
      do jogador; ovo/`/summon` continuam como antes — invariante: servidor
- [x] `Fronteira.onInitialize` chama `ObservatoryService.init()` — invariante: dados (entrypoint só registra)

## Recursos
- [x] `worldgen/structure` (com `use_expansion_hack: false`), `structure_set`, 3 `template_pool`, tag de biomas —
      o log não mostra erro de datapack e `/locate` acha a estrutura em mundo novo — invariantes: dados, performance (spacing 36)
- [x] 3 loot tables de baú (fragmento garantido + 2–4 comuns) — cada baú tem exatamente 1 fragmento, um de cada tipo
      — invariante: dados
- [x] Lang `pt_br` + `en_us` do objetivo `act1.explore_observatory` (title/body) — Diário mostra o texto traduzido
      — invariante: dados/i18n
- [x] `troca-de-nbt.md`: medidas, posição/config dos jigsaws, baús, Vigias, como salvar com Structure Block e onde
      colocar os arquivos — o Augusto consegue trocar sem tocar em código — invariante: dados

## Validação final (Definition of Done)
- [x] `./gradlew build` verde, sem novos warnings relevantes
- [x] `./gradlew runClient`: fluxo da spec validado no jogo pelo Augusto (2026-11-19); luz reforçada depois, a pedido
- [x] `./gradlew runServer` sobe sem crash (até a EULA: datapack de worldgen só é validado no runClient)
- [x] Textos com tradução `pt_br` e `en_us`
- [x] Sem lógica pesada por tick/frame (invariante de performance revisada)
