# Plano — [0007] Observatório Soterrado

## Design técnico

### Worldgen (só JSON + `.nbt`)
- **Estrutura** `fronteira:buried_observatory` (`worldgen/structure/buried_observatory.json`):
  `type: minecraft:jigsaw`, `start_pool: fronteira:buried_observatory/dome`, `size: 3` (cúpula → andar 1 → arena),
  `max_distance_from_center: 64`, `project_start_to_heightmap: WORLD_SURFACE_WG`, `start_height: {absolute: -3}`
  (cúpula afunda 3 blocos = "meio enterrada"), `step: surface_structures`, `terrain_adaptation: none`,
  `liquid_settings: ignore_waterlogging`, `use_expansion_hack: false` (campo **obrigatório** no codec),
  `biomes: #fronteira:has_structure/buried_observatory`,
  `spawn_overrides.monster = {bounding_box: "piece", spawns: []}` (nenhum monstro natural dentro das peças).
- **Conjunto** `worldgen/structure_set/buried_observatories.json`: `random_spread`, `spacing 36`, `separation 12`,
  `salt` próprio (número fixo novo). Parecido com vilas (34/8), um pouco mais raro.
- **Pools** `worldgen/template_pool/buried_observatory/{dome,halls,arena}.json`: 1 elemento cada,
  `single_pool_element` (coloca o ar do template, escavando as salas; o `legacy_*` não coloca ar), `projection: rigid`,
  `processors: {processors: []}`, `fallback: minecraft:empty`.
- **Biomas** `tags/worldgen/biome/has_structure/buried_observatory.json`: plains, sunflower_plains, meadow, forest,
  flower_forest, birch_forest, old_growth_birch_forest, dark_forest.
- **Por que `terrain_adaptation: none`:** no `Beardifier`, `beard_thin` soma densidade negativa (escava) acima do
  "chão" de **cada** peça rígida num raio de ~12 blocos; nas peças subterrâneas isso abriria cavernas em volta das
  salas. `bury` enterraria a cúpula inteira. Com `none`, cada peça escava só o próprio ar.

### Peças greybox (script `tools/structures/buried_observatory_0007.py`)
Writer NBT mínimo em Python puro (gzip + tags), `DataVersion 4790` (26.1.2). Só blocos listados são colocados:
paredes + **ar explícito** no interior; posições não listadas mantêm o terreno.

| Peça | Tamanho (X×Y×Z) | Conteúdo | Jigsaws |
|---|---|---|---|
| `dome` (inicial) | 23×20×23 | Piso em y=0 (3 blocos abaixo do chão: "meio enterrada"); anel de parede raio 10 até y≈10; meia-esfera rachada até y=19 com lanternas do mar no topo; 2 portas opostas **no nível do chão (y=4..6)** com degraus internos descendo até o piso; abertura de 1 bloco no centro com escada de mão descendo (cercada por mureta) | `down_north` em **y=0**, centro → `halls` |
| `halls` (andar 1) | 39×9×39 | Saguão central 7×7 com o poço da escada; 4 corredores (3 largos) para 4 salas 9×9; baús nas salas N/L/O; sala S com o poço para a arena; 4 Vigias (1 por corredor/sala); luz esparsa (lanternas do mar no teto) | `up_north` em **y=8** (topo), centro ← dome; `down_north` em **y=0**, sala S → `arena` |
| `arena` (andar 2) | 27×14×27 | Sala circular raio 12, teto alto; poço de escada num canto, com porta para a arena; 3 nichos vazios nas paredes (pedestais na 0009) | `up_north` em **y=13** (topo), no poço ← halls |

- **Altura:** com `start_height -3`, o y=0 local da cúpula fica 3 blocos abaixo do bloco de superfície; o pé do
  jogador no chão de fora corresponde a **y=4** local (`firstFree − 3`, `groundLevelDelta 1`).
- **Jigsaws só na camada externa** da peça (`down` em y=0, `up` no topo). Se o alvo cair dentro da caixa da peça-pai,
  o `JigsawPlacement` tenta encaixar a filha **dentro** dela e o andar inteiro é rejeitado.
- Campos dos jigsaws (sempre `joint: "aligned"`, `final_state` = bloco sólido do piso/teto; a abertura do poço é só a célula da escada de mão, sem risco de queda):

  | Jigsaw | `name` | `target` | `pool` |
  |---|---|---|---|
  | dome ↓ | `minecraft:empty` | `fronteira:halls` | `fronteira:buried_observatory/halls` |
  | halls ↑ | `fronteira:halls` | `minecraft:empty` | `minecraft:empty` |
  | halls ↓ | `minecraft:empty` | `fronteira:arena` | `fronteira:buried_observatory/arena` |
  | arena ↑ | `fronteira:arena` | `minecraft:empty` | `minecraft:empty` |

- Junta `aligned` (`down_north`/`up_north`, com o mesmo "topo" `north`): a filha herda a rotação da mãe. O `joint`
  precisa estar escrito: jigsaw vertical sem ele vira `rollable`. Cada escada de mão fica **no mesmo deslocamento XZ
  em relação ao seu jigsaw** em todas as peças, então os trechos se alinham.
- Baús: block entity com `LootTable` `fronteira:chests/buried_observatory/{dawn,zenith,dusk}`.
- Vigias: entidades no NBT `{pos, blockPos, nbt: {id: "fronteira:stone_sentinel", PersistenceRequired: 1b}}`.
- Paleta: calcita/tijolos de pedra (rachados e lapidados), cobre cortado (exposto/oxidado), vidro ciano, lanternas do mar.

### Código (Java, mínimo)
- `world/ObservatoryService` (novo): chave `ResourceKey<Structure> BURIED_OBSERVATORY` e ids dos objetivos.
  `ServerTickEvents.END_SERVER_TICK` a cada 20 ticks: para cada jogador **com objetivo `act1/find_ruins`**, consulta
  `level.structureManager().getStructureWithPieceAt(player.blockPosition(), structure).isValid()`; se dentro,
  `JournalService.setObjective(player, act1/explore_observatory)`. A `Structure` vem de
  `registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(KEY)` (null ⇒ datapack sem a estrutura: ignora).
  Só avança de `find_ruins`, nunca regride.
- `StoneSentinel.finalizeSpawn` (override): se `spawnReason == EntitySpawnReason.STRUCTURE` →
  `setPersistenceRequired()`. Garante persistência mesmo se o `.nbt` final vier sem a tag.
- `Fronteira.onInitialize`: `ObservatoryService.init()`.

### Recursos
- Loot tables `loot_table/chests/buried_observatory/{dawn,zenith,dusk}.json`: pool 1 = fragmento garantido;
  pool 2 = 2–4 itens comuns (pão, osso, flecha, lingote de ferro, pepita de cobre/ouro, garrafa de XP).
- Lang `pt_br`/`en_us`: `journal.objective.fronteira.act1.explore_observatory.{title,body}`.
- Guia `specs/features/0007-observatorio-soterrado/troca-de-nbt.md`.

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência (classe/arquivo/decisão) |
|---|---|---|
| Jogador guiado | Objetivo atual já descreve bioma + forma; cúpula visível com luz ciano; objetivo novo ao entrar diz o que fazer; Vigias com dica/bestiário (0006); tooltips dos fragmentos | `ObservatoryService`, lang `act1.explore_observatory`, `dome.nbt` |
| Servidor autoridade | Geração, loot, persistência e objetivo no servidor; sem pacote novo | `JournalService.setObjective` (attachment já sincroniza só ao mudar) |
| Preparado para classes | Nada muda no jogador | — |
| Performance | Tick: `now % 20`, loop por índice, sai no 1º `if` para quem não tem `find_ruins`; consulta só referências de estrutura do chunk do jogador (sem varrer blocos/entidades). Worldgen: 1 conjunto com spacing 36, 3 peças fixas, nenhuma feature por chunk | `StructureManager.getStructureWithPieceAt(BlockPos, Structure)` → `startsForStructure(SectionPos, …)` |
| Data-driven/i18n | Worldgen, tag, loot em JSON; peças em `.nbt` trocáveis sem código; texto via lang | `data/fronteira/worldgen/**`, `structure/**`, `loot_table/chests/**` |

## Verificação de premissas
Conferido em `.mc-sources/minecraft` (26.1.2) e nos dados do jar `minecraft-common-…-26.1.2.jar`:
- JSON de `jigsaw`: `pillager_outpost.json` / `trail_ruins.json`; `use_expansion_hack` é `fieldOf` (obrigatório,
  `JigsawStructure.java:43`); opcionais `liquid_settings`, `dimension_padding`, `pool_aliases`.
  `max_distance_from_center` int ⇒ 64 na horizontal e na vertical; com `none` o limite é 128 (`:64-73`).
- Encaixe vertical: `JigsawBlock.canAttach` (`:85-92`) pede frentes opostas e, com `aligned`, topos iguais;
  `JigsawPlacement` põe o jigsaw da filha em `sourceJigsawPos.relative(front)` (`:315`) e rejeita só colisão com
  caixas já colocadas (`:410`), além do caso `attachInsideSource` (`:330-334`).
- `TerrainAdjustment`: `none|bury|beard_thin|beard_box|encapsulate`; efeito em `Beardifier.compute`.
- `StructurePoolElementType`: `single_pool_element` e `legacy_single_pool_element`.
- `SinglePoolElement.getSettings`: `setIgnoreEntities(false)` + `setFinalizeEntities(true)` → entidades do NBT são
  criadas e recebem `finalizeSpawn(..., EntitySpawnReason.STRUCTURE, ...)` (`StructureTemplate.placeEntities`,
  que também remove o `UUID`).
- `StructureSpawnOverride`: `bounding_box` `piece|full`; `NaturalSpawner` devolve `override.spawns()` (vazio) dentro da peça.
- `ServerLevel.structureManager()`, `StructureManager.getStructureWithPieceAt(BlockPos, Structure)`,
  `StructureStart.isValid()`, `Registry.getValue(ResourceKey)`, `Mob.setPersistenceRequired()`,
  `Mob.finalizeSpawn(ServerLevelAccessor, DifficultyInstance, EntitySpawnReason, SpawnGroupData)`.
- NBT de estrutura (decodificado de `pillager_outpost/watchtower.nbt`): `size`, `palette`, `blocks[{pos,state,nbt}]`,
  `entities[{pos,blockPos,nbt}]`, `DataVersion 4790`; jigsaw: `name`, `target`, `pool`, `joint`, `final_state`, `id`.
- Fabric: `ServerTickEvents.END_SERVER_TICK` (já usado em `StaminaService`).

## Arquivos (criar/alterar)
### comum (`src/main`)
- criar `dev/fronteira/world/ObservatoryService.java`
- alterar `dev/fronteira/entity/StoneSentinel.java` (override `finalizeSpawn`)
- alterar `dev/fronteira/Fronteira.java` (init)
### cliente (`src/client`)
- nada
### recursos (`assets/`, `data/`)
- `data/fronteira/worldgen/structure/buried_observatory.json`
- `data/fronteira/worldgen/structure_set/buried_observatories.json`
- `data/fronteira/worldgen/template_pool/buried_observatory/{dome,halls,arena}.json`
- `data/fronteira/tags/worldgen/biome/has_structure/buried_observatory.json`
- `data/fronteira/structure/buried_observatory/{dome,halls,arena}.nbt` (gerados)
- `data/fronteira/loot_table/chests/buried_observatory/{dawn,zenith,dusk}.json`
- `assets/fronteira/lang/{pt_br,en_us}.json`
### ferramentas e docs
- `tools/structures/nbt.py` (writer), `tools/structures/buried_observatory_0007.py` (greybox)
- `specs/features/0007-observatorio-soterrado/troca-de-nbt.md`

## Ordem de execução
script NBT + greybox → JSON de worldgen/tag/loot → `ObservatoryService` + persistência → lang → build → teste no jogo

## Como testar no jogo
1. `./gradlew runClient`, **mundo novo** (estruturas só aparecem em chunks novos).
2. `/locate structure fronteira:buried_observatory` → `/tp` até lá. Cúpula visível? Entradas acessíveis?
3. Abrir o Diário antes de entrar (`find_ruins`); entrar na cúpula → aviso "Diário atualizado" e objetivo
   "Explore o Observatório". Reset para repetir: `/fronteira journal objective fronteira:act1/find_ruins`.
4. Descer ao andar 1: 4 Vigias; baús N/L/O com Aurora/Zênite/Ocaso; nenhum zumbi/esqueleto nasce dentro (testar à noite).
5. Afastar > 128 blocos, voltar: Vigias continuam lá.
6. Descer à arena: sala circular vazia com 3 nichos.
7. `/place structure fronteira:buried_observatory` num lugar plano e numa encosta: avaliar terreno e água.
8. Structure Block (modo Load) com `fronteira:buried_observatory/dome`: carrega o greybox (base para a construção final).
9. `./gradlew runServer` sobe sem crash (parar na EULA).

## Riscos / rollback
- Terreno em encosta e água de aquífero/caverna dentro das salas (ver spec). Rollback barato: só dados.
- Se o jigsaw recusar o encaixe vertical com `aligned`, trocar para `rollable` e centralizar as escadas de mão
  (custo: escadas podem desalinhar entre peças).
- Entidades no NBT com tag mínima: se faltar algum campo obrigatório ao carregar, salvar um Vigia real via
  Structure Block e copiar a tag completa.
- Spacing/raridade: palpite; ajustar no teste.
- **Pacífico:** `Mob.checkDespawn` remove monstros, inclusive os Vigias persistentes, e eles não voltam depois.
  Comportamento vanilla (igual aos monstros de qualquer estrutura); registrar no guia. Morcegos ainda nascem
  (categoria `ambient`, fora do override).
- Entrar no ar em volta da cúpula (dentro da caixa 23×23) já conta como "entrou": aceitável.
