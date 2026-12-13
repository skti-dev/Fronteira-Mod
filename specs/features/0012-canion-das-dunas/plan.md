# Plano — [0012] Cânion das Dunas

## Design técnico

### 1. Estrutura (só dados + `.nbt`)
- `worldgen/structure/dune_canyon.json`: `minecraft:jigsaw`, `biomes: #fronteira:has_structure/dune_canyon`,
  `step: surface_structures`, `terrain_adaptation: none`, `start_pool: fronteira:dune_canyon/gate`, `size: 3`,
  `start_height: {absolute: -2}`, `project_start_to_heightmap: WORLD_SURFACE_WG`, `max_distance_from_center: 96`,
  `use_expansion_hack: false` (obrigatório no codec), `liquid_settings: ignore_waterlogging`,
  `spawn_overrides.monster` vazio com `bounding_box: piece` (cópia do padrão de `buried_observatory.json`).
- `worldgen/structure_set/dune_canyons.json`: `random_spread`, `spacing 32`, `separation 10`, salt próprio.
- 3 pools (`gate`, `corridor`, `chamber`), um elemento cada, `projection: rigid`.
- Peças (greybox, `tools/structures/dune_canyon_0012.py`, reaproveita `nbt.py` e o estilo de `buried_observatory_0007.py`):
  | Peça | Medida aprox. | Conteúdo |
  |---|---|---|
  | `gate` | 15×18×15 | 2 obeliscos (pedra clara, topo de bronze, lanterna do mar + barra do End ciano no topo), rampa de arenito descendo para o sul. Jigsaw ↓/→ na face de saída da rampa. |
  | `corridor` | 9×8×40 | Corredor fechado (teto **inteiro** de arenito: fresta deixaria a areia do deserto cair para dentro), descida suave, **12 Respiradouros** em 3 grupos de 4 (paredes leste/oeste alternadas, atrasos 0-1-2-3 = onda), 2 nichos com baús, luz no piso a cada 6 blocos. Jigsaw de entrada e de saída nas faces norte/sul. |
  | `chamber` | 27×14×27 | Câmara circular, poço de areia (anel de areia em volta, arenito liso no fundo), **Coração de Areia** no centro, raio ≥ 12 livre e ≥ 8 de altura (para o chefe da 0013), luz em grade. |
  Ligação **horizontal** (portal → corredor → câmara; o tipo de junta só importa em jigsaw vertical); jigsaws virados para a face, nomes
  `fronteira:corridor`/`fronteira:chamber`, como no guia da 0007. O script confere que cada jigsaw está na camada externa
  e imprime a contagem de Respiradouros, baús e Coração. **O `verify` da 0007 só confere jigsaws `up`/`down`**: o script
  novo também confere os horizontais (x=0/x=máx, z=0/z=máx conforme a face) e que os pares de jigsaw ligados têm a mesma
  altura relativa ao piso.
- `tags/worldgen/biome/has_structure/dune_canyon.json`: `minecraft:desert`.

### 2. Respiradouro de Areia (`SandVentBlock` + `SandVentBlockEntity`)
- Bloco `BaseEntityBlock` com `FACING` (horizontal) e `DELAY` (`IntegerProperty` 0..3); `rotate`/`mirror` como o
  `LunarSealBlock` (senão a estrutura girada sopra para a parede). Propriedades `sealed()` (indestrutível no sobrevivência,
  resistente a explosão), `lightLevel 2`.
- Ticker só no servidor (`getTicker` com `level.isClientSide() ? null`). Por tick:
  ```
  int t = (int) ((gameTime + DELAY * WAVE_STEP_TICKS) % CYCLE_TICKS);   // CYCLE 60, WAVE_STEP 15
  if (t == 0)                    active = algumJogadorPerto(≤ 12)      // loop por índice em serverLevel.players()
  if (!active) return;
  if (t < WARN_TICKS && t % 5 == 0) aviso(t)                            // WARN 20: partículas ciano; som em t == 0
  else if (t == WARN_TICKS)      sopro()                                // clarão branco + nuvem + som + dano
  ```
  `active` é campo da entidade (não salvo; recalcula no próximo ciclo). A primeira saída é a conta do módulo: sem
  alocação. Na janela de aviso, chama `HintService.onSandVentWarning(player)` para jogadores a ≤ 8 blocos (o
  `show` já sai cedo para quem viu).
- **Caixa do sopro**: `AABB` de 5 blocos à frente (1 de largura, 2 de altura), calculada **uma vez** (lazy) a partir de
  `pos` + `FACING` e guardada junto com o `FACING` usado; no sopro, se o `FACING` atual for outro, recalcula (sem
  depender do `setBlockState`, que é `@Deprecated`). Sopro: loop por índice em `serverLevel.players()`,
  ignora criativo/espectador/morto, `player.getBoundingBox().intersects(box)` → `hurtServer(level,
  damageSources().source(ModDamageTypes.SAND_BLAST), CanyonTuning.BLAST_DAMAGE)` + `push(dir * KNOCKBACK, 0.15, …)` +
  `hurtMarked = true` (mesmo caminho do dash). `source(key)` cria um `DamageSource` por sopro atingido: 1 objeto a cada 3 s,
  fora de caminho quente.
- Partículas: `DustParticleOptions` ciano e branca como **constantes estáticas** (`new DustParticleOptions(0x5FE6E0,
  1.0F)`); `ParticleTypes.FALLING_DUST`/`CLOUD`-like para a areia (confirmar o tipo com opção de bloco:
  `BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState())`, também constante). Envio por
  `serverLevel.sendParticles(...)` (respeita a config de partículas do cliente).
- Sons novos em `ModSounds` + `sounds.json`: `block.sand_vent.charge` (vanilla re-tunado, ex. `entity.breeze.inhale`) e
  `block.sand_vent.blast` (ex. `entity.breeze.wind_burst`), com legendas. Escolher no índice de assets (ver handoff).

### 3. Coração de Areia (`SandHeartBlock` + `SandHeartBlockEntity`)
- Decorativo, `sealed()`, luz 6. Ticker no servidor a cada 20 ticks (`(gameTime + pos.hashCode()) % 20`, padrão da 0009):
  jogadores a ≤ 8 blocos (horizontal) e ≤ 6 de altura com objetivo `act2/explore_canyon` → `act2/canyon_depths`.
  Na 0013 vira a âncora do chefe (fica fora daqui).

### 4. Entrada no cânion (`CanyonService`)
- Como o `ObservatoryService`: `END_SERVER_TICK`, a cada 20 ticks, loop por índice, sai cedo se o objetivo não for
  `follow_compass`/`dunes_reached`; `structureManager().getStructureWithPieceAt(pos, structure).isValid()` → `explore_canyon`.
  Mesmo `ResourceKey<Structure>` `fronteira:dune_canyon`.
- `JournalPath.MAIN` ganha `EXPLORE_CANYON` e `CANYON_DEPTHS` depois de `DUNES_OBJECTIVE`.

### 5. Bússola mira a estrutura
- `ModTags.STAR_COMPASS_STRUCTURE = TagKey<Structure>` `fronteira:star_compass_target` (arquivo em
  `tags/worldgen/structure/`). O tag de bioma antigo fica, renomeado no código para `DUNES_BIOMES` (só para "chegou às
  dunas"); o arquivo JSON continua com o mesmo nome (o id não muda, mundos/datapacks não quebram).
- `StarCompassService.calibrate`: troca `findClosestBiome3d` por `level.findNearestMapStructure(STAR_COMPASS_STRUCTURE,
  player.blockPosition(), CompassTuning.STRUCTURE_SEARCH_SECTORS /*24*/, false)`. Retorno `BlockPos` (null = nada). O
  resto (componente, mensagem, som, objetivo) igual. `CompassTuning`: remove os números da busca de bioma, adiciona
  `STRUCTURE_SEARCH_SECTORS = 24`. **O raio é em setores do `random_spread`, não em chunks** (`ChunkGenerator.java:169-189`):
  24 × 32 chunks ≈ 12 mil blocos. Cada setor novo monta as peças do jigsaw para testar e pode gerar o chunk até
  `STRUCTURE_STARTS` (`ChunkGenerator.java:292`), com cache por chunk; a busca para no primeiro anel com resultado. Perto
  de deserto é barata; sem deserto por perto o pior caso são ~2.400 setores (24² × 4), então 24, não 100.
- `findNearestMapStructure` devolve null se a geração de estruturas estiver desligada no mundo: cai na mensagem "sem
  rumo" (texto novo menciona isso de leve: "nenhuma ruína ao alcance").
- A chegada (`dunes_reached`) continua por bioma.

### 6. Diário, dica, advancements
- `CanyonService`: `EXPLORE_OBJECTIVE = act2/explore_canyon`, `DEPTHS_OBJECTIVE = act2/canyon_depths`.
- `HintService.FIRST_SAND_VENT` + `onSandVentWarning(player)` (com `keybind key.fronteira.dash`) e
  `JournalService.unlockEntry(player, CANYON_ENTRY = canyon/sand_vent)`; `TutorialService.TUTORIALS` ganha a dica.
- Advancements `act2/canyon.json` (pai `act2/dunes`, objetivo `explore_canyon`) e `act2/canyon_depths.json` (pai
  `act2/canyon`), trigger `fronteira:journal_progress` existente.
- Lang: títulos/corpos dos 2 objetivos novos, textos revistos de `follow_compass`/`dunes_reached` e das mensagens da
  bússola, dica, entrada do Diário, 2 blocos (+ tooltip), legendas dos 2 sons, morte por `sand_blast` (com e sem
  atacante), advancements. `pt_br` + `en_us`, editados por script `.py` no scratchpad (heredoc estraga `\`).

### 7. Tipo de dano
- `data/fronteira/damage_type/sand_blast.json` (`message_id: fronteira.sand_blast`, `exhaustion 0.1`, `scaling: never`);
  `ModDamageTypes.SAND_BLAST = ResourceKey.create(Registries.DAMAGE_TYPE, id("sand_blast"))`. Sem tag de parry (não é
  aparável: o tema é esquivar).

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência (classe/arquivo/decisão) |
|---|---|---|
| Jogador guiado | Bússola mira a ruína; Diário diz deserto + obeliscos; obeliscos com luz; 1 s de aviso ciano→branco + som; ritmo fixo em onda; tutorial com pausa; 2 objetivos novos; fim dito no mundo | `StarCompassService`, lang `act2/*`, `gate.nbt`, `SandVentBlockEntity`, `HintService.FIRST_SAND_VENT`, `TutorialService` |
| Servidor autoridade | Tickers só no servidor; dano/empurrão/objetivos/busca no servidor; zero pacote novo | `getTicker` com `isClientSide ? null`; `ShowTutorialPayload` existente |
| Preparado para classes | Nenhum número do jogador; Respiradouro é ambiente; esquiva = `DashAbility` | `CanyonTuning` |
| Performance | Ticker do Respiradouro: 1 módulo por tick, trabalho em 5 ticks de 60 e só com jogador perto; caixa e partículas constantes; Coração a cada 20 ticks; entrada a cada 20 ticks só para 2 objetivos; busca só ao calibrar | seções 2–5 |
| Data-driven/i18n | Worldgen, tags, loot, dano, advancements, blockstates em JSON; `.nbt` trocável; textos em lang | `data/fronteira/**`, `lang/*.json` |

## Verificação de premissas
| API (26.1.2) | Onde foi confirmada |
|---|---|
| `ServerLevel.findNearestMapStructure(TagKey<Structure>, BlockPos, int, boolean)` → `@Nullable BlockPos` | `.mc-sources/.../server/level/ServerLevel.java:1413` (usado por `EnderEyeItem`, `ExplorationMapFunction`) |
| `ChunkGenerator.getNearestGeneratedStructure` percorre anéis de setores `random_spread` | `ChunkGenerator.java:~233` |
| `StructureManager.getStructureWithPieceAt(BlockPos, Structure)` | `StructureManager.java:129` (já usado na 0007) |
| `DustParticleOptions(int color, float scale)` | `core/particles/DustParticleOptions.java:14` |
| `DamageSources.source(ResourceKey<DamageType>)` | `damagesource/DamageSources.java:84` |
| `Player.hurtServer(ServerLevel, DamageSource, float)` | `entity/player/Player.java:678` |
| `ServerLevel.sendParticles(T, x, y, z, count, dx, dy, dz, speed)` | `ServerLevel.java:1292` |
| `FabricBlockEntityTypeBuilder.create(...).build()`; `BaseEntityBlock`, `createTickerHelper` | `ModBlockEntities`, `LunarSealBlock` (0009) |
| **A confirmar na implementação:** construtor de `BlockParticleOption`, nomes dos sons vanilla do Breeze no 26.1, `IntegerProperty.create`, `AABB` imutável/`intersects` | fontes do Loom; trocar por alternativa se não existir |

## Arquivos (criar/alterar)
### comum (`src/main`)
- Novos: `block/SandVentBlock.java`, `block/SandHeartBlock.java`, `block/entity/SandVentBlockEntity.java`,
  `block/entity/SandHeartBlockEntity.java`, `world/CanyonService.java`, `world/CanyonTuning.java`,
  `registry/ModDamageTypes.java`.
- Alterados: `registry/ModBlocks.java`, `registry/ModBlockEntities.java`, `registry/ModSounds.java`,
  `registry/ModTags.java`, `world/StarCompassService.java`, `world/CompassTuning.java`, `journal/JournalPath.java`,
  `hint/HintService.java`, `tutorial/TutorialService.java`, `Fronteira.java` (init do `CanyonService`).
### cliente (`src/client`)
- Nada de código: a tela de tutorial e o Diário já leem o texto pela chave. (Se o modelo do bloco precisar de
  `RenderType` transparente, não precisa: blocos sólidos.)
### recursos (`assets/`, `data/`)
- `assets`: blockstates `sand_vent.json` (variantes por FACING; o DELAY não muda o visual; o brilho é partícula) e `sand_heart.json`;
  modelos de bloco/item; texturas (`dune_canyon_0012.py`); `sounds.json`; `lang/pt_br.json`, `lang/en_us.json`.
- `data`: `worldgen/structure/dune_canyon.json`, `worldgen/structure_set/dune_canyons.json`,
  `worldgen/template_pool/dune_canyon/{gate,corridor,chamber}.json`, `structure/dune_canyon/{gate,corridor,chamber}.nbt`,
  `tags/worldgen/biome/has_structure/dune_canyon.json`, `tags/worldgen/structure/star_compass_target.json`,
  `damage_type/sand_blast.json`, `loot_table/chests/dune_canyon/niche.json`, `advancement/fronteira/act2/{canyon,canyon_depths}.json`,
  loot tables de bloco não (indestrutíveis; sem drop).
- Docs: `troca-de-nbt.md` desta pasta; `specs/system/roadmap.md` (v0.2: 0012–0014).

## Ordem de execução
1. Registros: blocos, entidades de bloco, sons, tag, tipo de dano (compila vazio).
2. Lógica: `SandVentBlockEntity`, `SandHeartBlockEntity`, `CanyonService`, bússola, `JournalPath`, dica/tutorial.
3. Dados: worldgen, tags, loot, dano, advancements.
4. Assets: texturas, modelos, blockstates, sons, lang.
5. Greybox `.nbt` por script + guia de troca.
6. `./gradlew build` → teste no jogo.

## Como testar no jogo
1. Mundo novo (criativo para achar, sobrevivência para testar dano). `/locate structure fronteira:dune_canyon` aparece em
   deserto. `/place structure fronteira:dune_canyon` num deserto plano também.
2. Obeliscos visíveis de longe, de dia e de noite.
3. Sobrevivência: `/give @s fronteira:star_compass` com o objetivo do Astrolábio vencido (comando de teste existente para
   pular objetivo, se houver; senão `/fronteira` da 0011) → mensagem "ruína nas dunas", agulha aponta para o cânion.
   Entrar no deserto → "As dunas". Entrar na rampa → "Explore o Cânion" + toast de advancement.
4. Corredor: Respiradouros parados até chegar perto; depois aviso ciano 1 s + som → sopro branco, dano ~1,5 coração e
   empurrão; onda visível nos grupos; tutorial abre no primeiro aviso (pausa) e não abre de novo. Criativo não toma dano.
5. Atravessar com dash no intervalo. Baús com loot. Nenhum husk dentro.
6. Câmara: chegar perto do Coração → "O fundo do cânion" + advancement.
7. `runServer` (via `--quickPlaySingleplayer` com cópia de mundo, ver handoff) sem erro de dados no log.
8. Desempenho: F3 com o corredor carregado; sem queda perceptível de TPS (`/tick query` ou o gráfico do F3).

## Riscos / rollback
- **Busca da bússola:** ver spec. Medir no teste (log `debug`) num lugar sem deserto por perto; se engasgar, baixar
  `STRUCTURE_SEARCH_SECTORS` para 16.
- **Jigsaw horizontal:** a 0007 só fez vertical. Se a peça não encaixar, conferir orientação dos jigsaws (`north_up` etc.)
  e o `verify` do script antes de abrir o jogo.
- **Sopro atravessando parede:** a caixa é fixa de 5 blocos; o greybox garante corredor de 7 de largura livre à frente
  de cada boca. No `.nbt` final o guia avisa da regra (5 blocos livres à frente).
- **Rollback:** a feature é aditiva; reverter a branch tira estrutura, blocos e objetivos. Jogadores que já estiverem em
  `explore_canyon`/`canyon_depths` num mundo de teste ficariam com objetivo desconhecido (só em teste).
