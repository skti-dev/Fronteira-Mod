# Plano — [0009] Segredo da lua cheia

## Design técnico

### Registro (primeiros blocos do mod)
- **`registry/ModBlocks`** (novo), no padrão do `Blocks.register` do 26.1 (`Properties.setId(key)` antes do construtor).
  Propriedades comuns "selado" (cópia do `BEDROCK`, `Blocks:222`): `strength(-1.0F, 3600000.0F)`, `noLootTable()`,
  `isValidSpawn(Blocks::never)`, `pushReaction(PushReaction.BLOCK)`, `mapColor(MapColor.STONE)`, som de pedra.
  - `SEALED_STONE` (`Block`): casca do Cofre e porta.
  - `LUNAR_SEAL` (`LunarSealBlock extends BaseEntityBlock`, `FACING` horizontal com `rotate`/`mirror`): o núcleo da
    porta. `lightLevel(s -> 3)` (não há sobrecarga com `int`). Sobrescreve `rotate`/`mirror` (o `BaseEntityBlock` não
    tem; corpo igual ao do `HorizontalDirectionalBlock:20-28`), senão o `FACING` não gira com a estrutura.
  - `MURAL_PEDESTAL` (`MuralPedestalBlock extends Block`): `SUN` (`EnumProperty<PedestalSun>`: `dawn|zenith|dusk`) e
    `FILLED` (`BooleanProperty`). `lightLevel(s -> s.getValue(FILLED) ? 7 : 0)`.
  - `TRUE_MURAL` (`TrueMuralBlock extends HorizontalDirectionalBlock`): o mural do Cofre.
  - Item de bloco de cada um: `new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix())`
    (os `registerBlock` do `Items` são privados; o corpo deles faz isso, `Items:2339`). Na aba **Blocos funcionais**.
- **`registry/ModBlockEntities`** (novo): `LUNAR_SEAL = FabricBlockEntityTypeBuilder.create(LunarSealBlockEntity::new,
  ModBlocks.LUNAR_SEAL).build()` registrado em `BuiltInRegistries.BLOCK_ENTITY_TYPE` (o construtor do vanilla é
  privado, `BlockEntityType:285`).
- **`ModItems.LUNAR_PENDANT`** (`LoreItem`, `stacksTo(1)`, `Rarity.RARE`): `ItemAttributeModifiers` com
  `ModAttributes.STAMINA_REGEN` `+CombatTuning.LUNAR_PENDANT_STAMINA_REGEN` (5.0, `ADD_VALUE`) em `OFFHAND`.
  Na aba Combate.
- **`ModTags.MURAL_FRAGMENTS`** (`fronteira:mural_fragments`, item): os 3 fragmentos.

### Regra da lua (`world/LunarSecret.java`, comum: servidor e cliente usam)
- `isFullMoonNight(Level level)`: `!level.dimensionType().hasFixedTime()` (o Nether e o End devolvem `FULL_MOON` como
  padrão do atributo, `EnvironmentAttributes:64`) **e** hora do dia
  (`Math.floorMod(level.getOverworldClockTime(), 24000)`, `Level:882`; o relógio chega ao cliente pelo `handleSetTime`) em `[SecretTuning.NIGHT_START, NIGHT_END)` = `[12600, 23400)`
  **e** `level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, pos) == MoonPhase.FULL_MOON`
  (`MOON_PHASE` é posicional: o `getDimensionValue` quebra o contrato; todo o vanilla usa `getValue`; no serviço,
  `Vec3.ZERO`). Sem alocação (cai no valor de dimensão em cache).
- `nightsUntilFullMoon(Level)`: fase `i = phase.index()` (`MoonPhase`: `FULL_MOON` = 0, uma fase por 24000 ticks,
  `Timelines:157`). `i == 0` e hora `< NIGHT_END` → 0 ("esta noite"); senão `MoonPhase.COUNT - i` (`i == 0` → 8).
- Ids: `VAULT_ENTRY = fronteira:secret/lunar_vault`, `TRUE_PAGE_ENTRY = fronteira:secret/true_page_1`.
  `solved(PlayerData)` = `entries().contains(TRUE_PAGE_ENTRY)`.
- **`world/SecretTuning`**: `NIGHT_START`, `NIGHT_END`, `CHECK_INTERVAL_TICKS = 20`, `DISCOVER_RADIUS = 20`
  (horizontal, a partir do selo; `|dy| ≤ 8`), `SEAL_SEARCH_RADIUS = 32`, `ANNOUNCE_RADIUS = 32`.

### Pedestal (`block/MuralPedestalBlock`)
- `PedestalSun` (enum `StringRepresentable`): `DAWN(MURAL_FRAGMENT_DAWN)`, `ZENITH(...)`, `DUSK(...)`, com `bit()`
  (1, 2, 4) e a chave do entalhe.
- `useItemOn` (assinatura em `BlockBehaviour:208`): cliente → `InteractionResult.SUCCESS` (balança o braço).
  Servidor (`ServerPlayer`):
  1. libera `VAULT_ENTRY` (se ainda não resolveu);
  2. `FILLED` → barra de ação "O fragmento está no lugar." e `SUCCESS`;
  3. item é fragmento (tag) **e** é o do `SUN` → `stack.consume(1, player)`, `setBlock(FILLED=true)`, som
     `END_PORTAL_FRAME_FILL`, partículas `END_ROD`, barra "O fragmento se encaixa."; acha o selo e chama
     `seal.onPedestalFilled(sun, player)`;
  4. outro fragmento → barra "Este fragmento não encaixa. O entalhe mostra %s.";
  5. qualquer outro item → `TRY_WITH_EMPTY_HAND` (cai no `useWithoutItem`).
- `useWithoutItem` (`BlockBehaviour:204`): libera a anotação + barra "Um entalhe: %s. Há um encaixe vazio no topo." (ou
  "O fragmento está no lugar."). Sempre devolve `SUCCESS` no servidor (com `PASS` o servidor colocaria o bloco que
  está na mão e o cliente não: dessincroniza).
- **Achar o selo** (`LunarSealBlockEntity.findNear(ServerLevel, BlockPos)`): percorre os chunks que cobrem
  `pos ± SEAL_SEARCH_RADIUS` (≤ 5×5) com `level.getChunkSource().getChunkNow(x, z)` (não carrega chunk,
  `ServerChunkCache:178`) e `chunk.getBlockEntities().values()` (`LevelChunk:558`); devolve o `LunarSealBlockEntity`
  mais perto dentro do raio. Só roda no clique.
- `animateTick` (cliente, `Block:357`): `LunarSecret.isFullMoonNight(level)` → 1 partícula `END_ROD` subindo do topo
  (2 se `FILLED`), com chance 1/2. O vanilla já respeita a config de partículas no `addParticle`.

### Selo (`block/LunarSealBlock` + `block/entity/LunarSealBlockEntity`)
- Bloco: `codec()` = `simpleCodec(LunarSealBlock::new)`; `newBlockEntity`; `getTicker` só no servidor
  (`createTickerHelper`, `BaseEntityBlock:35`). `useWithoutItem`: libera a anotação + barra "Uma porta selada. O desenho
  de uma lua cheia brilha nas bordas." e, se já tem os 3, tenta abrir. `animateTick` igual ao do pedestal.
- Entidade de bloco: `int filled` (máscara dos 3 sóis), salvo em `saveAdditional(ValueOutput)` /
  `loadAdditional(ValueInput)` (`BlockEntity:97/109`) como `"filled"`; `setChanged()` ao mudar.
  - `onPedestalFilled(sun, player)`: `filled |= sun.bit()`; completo → `tryOpen()`; se não abriu, barra "Os três
    fragmentos estão no lugar... falta a luz certa." para quem encaixou o último.
  - `serverTick` (a cada `CHECK_INTERVAL_TICKS`, por `gameTime + pos.hashCode()` para espalhar): (a) loop por índice em
    `level.players()`: jogador vivo, não espectador, dentro do raio de descoberta e ainda não resolvido →
    `JournalService.unlockEntry(VAULT_ENTRY)` (`contains` barato quando já tem); (b) `filled == 7` → `tryOpen()`.
  - `tryOpen()`: `isFullMoonNight(level)`? Abre: som `BEACON_ACTIVATE` + `PISTON_CONTRACT` grave, partículas
    `END_ROD` na porta, mensagem "O selo lunar se abre." no chat para jogadores a ≤ `ANNOUNCE_RADIUS`; troca por ar os
    8 blocos de `SEALED_STONE` no plano 3×3 em volta do núcleo (plano perpendicular a `FACING`, só se o bloco for
    `SEALED_STONE`); depois apaga as **barreiras** ligadas à porta (busca em largura a partir dos vizinhos atrás da
    porta, só por `Blocks.BARRIER`, limite 512, flag de update `Block.UPDATE_CLIENTS`), e por último o próprio núcleo
    (some com a entidade de bloco). Fica aberta para sempre. Roda uma vez na vida do Observatório.

### Mural Verdadeiro (`block/TrueMuralBlock`)
- `useWithoutItem` (o `useItemOn` padrão já cai nele; servidor, sempre `SUCCESS`): **selo ainda fechado** (há um
  `LunarSealBlockEntity` a ≤ `SEAL_SEARCH_RADIUS`, mesma busca do pedestal) → barra "O mural está apagado. O selo
  ainda está fechado." e nada mais (quem entrou por comando/criativo não ganha nada). Já tem `TRUE_PAGE_ENTRY` → barra
  "Você já copiou este mural.". Senão:
  `unlockEntry(TRUE_PAGE_ENTRY)` (som de página + "Diário atualizado" do `JournalService`), Pingente no inventário (ou
  aos pés, padrão da Lente), chat "Você copia o mural no Diário. Atrás dele, um Pingente Lunar.", som
  `AMETHYST_BLOCK_CHIME`.

### Aviso da lua cheia (`world/LunarSecretService`)
- `END_SERVER_TICK`, a cada 20 ticks: `boolean now = isFullMoonNight(server.overworld())`; `now && !wasFullMoonNight`
  → para cada jogador do overworld (índice), não resolvido **e** (`entries` tem `VAULT_ENTRY` **ou**
  `getInventory().contains(tag MURAL_FRAGMENTS)`) → chat "A lua cheia nasce. Algo no Observatório desperta..."
  (`DARK_AQUA`). `wasFullMoonNight = now`. Zerado em `SERVER_STARTED` (o estático sobrevive entre mundos no
  singleplayer).

### Diário (cliente, `JournalScreens`)
- Ao montar a página de `VAULT_ENTRY` e o jogador **não** ter `TRUE_PAGE_ENTRY`: soma `"\n\n"` + linha da lua
  (`ChatFormatting.DARK_AQUA`): `journal.fronteira.moon.tonight` ou `journal.fronteira.moon.nights` (`%1$s` = nome da
  fase `moon_phase.fronteira.<nome>`, `%2$s` = noites; `.one` para 1 noite). Calcula com o `minecraft.level` só na
  abertura.

### Greybox (`tools/structures/buried_observatory_0007.py`)
- Arena cresce para o norte: `27×14×36`, arena deslocada `z + 9` (centro `(13, *, 22)`); o poço da escada e o jigsaw
  `↑` (`(3, 13, 12)`) vão junto. O jigsaw `↓` do andar 1 não muda.
- Pedestais no lugar do centro de cada nicho, em `y = 1`: leste `[sun=dawn]`, sul `[sun=zenith]`, oeste `[sun=dusk]`.
- Parede norte (`z = 10`): frente da casca de `SEALED_STONE` (`x 11..15`, `y 0..4`), porta 3×3 (`x 12..14`, `y 1..3`)
  com `LUNAR_SEAL[facing=south]` em `(13, 2, 10)` e NBT `{id:"fronteira:lunar_seal"}`. Corredor `x 12..14`, `z 8..9`.
  Cofre `x 10..16`, `z 1..6`, `y 1..4` (casca `x 9..17`, `z 0..7`, `y 0..5`), 2 lanternas do mar no piso,
  `TRUE_MURAL[facing=south]` em `(13, 2, 0)`. **Todo o ar do corredor e do Cofre vira `minecraft:barrier`** (impede
  fruta do coro, pérola do Ender e qualquer teleporte para dentro: `LivingEntity.randomTeleport` exige espaço livre).
  A casca não tem buracos.
- `verify()`: 3 pedestais com sóis distintos, 1 selo com os 8 `sealed_stone` do plano da porta, 1 mural, nenhum ar
  dentro da casca (só barreira), barreiras ≤ 512, Astrolábio continua 1. Rodar o script regenera os 3 `.nbt` (dome e halls idênticos).

### Texturas (`tools/textures/lunar_secret_0009.py`)
- 16×16 na paleta: `sealed_stone` (pedra clara com fendas finas ciano), `lunar_seal` (frente com lua cheia ciano sobre
  bronze, resto `sealed_stone`), `mural_pedestal_side_{dawn,zenith,dusk}` (sol na posição certa), `mural_pedestal_top`
  (encaixe vazio), `mural_pedestal_top_filled` (fragmento ciano), `true_mural` (tábua com glifos), `item/lunar_pendant`.
- Modelos: `cube_all` (pedra), `orientable` (selo, mural), `cube_bottom_top` (pedestal, 6 variantes);
  `blockstates/*.json` e `items/*.json` (formato do 26.1: `{"model": {"type": "minecraft:model", ...}}`).

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência (classe/arquivo/decisão) |
|---|---|---|
| Jogador guiado | Tooltips; entalhes + mensagens ao clicar; anotação do segredo com contagem; partículas na lua cheia; aviso no chat; "falta a luz certa" | `MuralPedestalBlock`, `LunarSealBlockEntity`, `LunarSecretService`, `JournalScreens`, lang |
| Servidor autoridade | Encaixe, consumo, máscara, abertura, anotações e Pingente no servidor; nenhum payload novo | `useItemOn` com `level.isClientSide()` → só `SUCCESS`; ticker só no servidor |
| Preparado para classes | Pingente = `AttributeModifier` de `stamina_regen` no item | `ModItems.LUNAR_PENDANT`, `CombatTuning` |
| Performance | Selo: 1 ticker por Observatório carregado, trabalho a cada 20 ticks, O(jogadores). Aviso: O(1) a cada 20 ticks, loop só na virada. Busca do selo só no clique, nas entidades de bloco de ≤16 chunks já carregados. Pedestal sem entidade de bloco. Partículas pelo `animateTick` vanilla. Diário: cálculo só ao abrir | `SecretTuning`, `LunarSecret.isFullMoonNight` sem alocação, loops por índice |
| Data-driven/i18n | Lang `pt_br` + `en_us` (blocos, mensagens, anotações, 8 fases); tags JSON; blockstates/modelos; `.nbt` trocável | `assets/.../lang`, `data/fronteira/tags/item/mural_fragments.json`, `data/minecraft/tags/block/{wither,dragon}_immune.json` |

## Verificação de premissas
| Premissa | Confirmado em |
|---|---|
| `MoonPhase` com `FULL_MOON` índice 0, `COUNT` 8, fase de 24000 ticks | `world/level/MoonPhase.java` |
| Fase vem do timeline `MOON` do relógio do overworld, keyframe em `phase.startTick()` | `world/timeline/Timelines.java:157` |
| `EnvironmentAttributes.MOON_PHASE` padrão `FULL_MOON`, `syncable` (cliente tem) | `EnvironmentAttributes.java:64`; uso no cliente em `client/renderer/item/properties/numeric/Time.java:63` |
| `environmentAttributes().getDimensionValue(attr)` | `EnvironmentAttributeSystem.java:104` |
| `Level.getOverworldClockTime()`, `dimensionType().hasFixedTime()` | `Level.java:882`, `Level.java:383` |
| `useItemOn(ItemStack, BlockState, Level, BlockPos, Player, InteractionHand, BlockHitResult)`, `useWithoutItem(...)` | `BlockBehaviour.java:204/208` |
| `Block.animateTick(BlockState, Level, BlockPos, RandomSource)` | `Block.java:357` |
| Bedrock: `strength(-1, 3600000)`, `noLootTable`, `isValidSpawn(Blocks::never)` | `Blocks.java:222` |
| `BaseEntityBlock.createTickerHelper`, `codec()` abstrato | `BaseEntityBlock.java:35`, `BlockBehaviour.java:122` |
| `BlockEntityType` com construtor privado → `FabricBlockEntityTypeBuilder.create(Factory, Block...).build()` | `BlockEntityType.java:285`; `javap` em `fabric-object-builder-api-v1-23.1.1` |
| `EnumProperty.create(name, Class)`, `BooleanProperty.create(name)` | `EnumProperty.java:75`, `BooleanProperty.java:20` |
| `Item.Properties.useBlockDescriptionPrefix()` | `Item.java:636` |
| `ServerChunkCache.getChunkNow`, `LevelChunk.getBlockEntities()` | `ServerChunkCache.java:178`, `LevelChunk.java:558` |
| `BlockEntity.saveAdditional(ValueOutput)` / `loadAdditional(ValueInput)` | `BlockEntity.java:97/109` |
| Relógio no cliente (`ClientLevel.clockManager`, `handleSetTime`) e `MOON_PHASE` no cliente | `ClientLevel.java:674`, `ClientPacketListener.java:1111` |
| `ValueInput.getIntOr`, `ValueOutput.putInt` | `ValueInput.java:36`, `ValueOutput.java:22` |
| `Properties.pushReaction`, `isValidSpawn`, `lightLevel(ToIntFunction)`, `noLootTable` | `BlockBehaviour.java:1166/1176/1103/1131` |
| `BlockTags.WITHER_IMMUNE`, `DRAGON_IMMUNE` (arquivo do mod com `replace: false`) | `BlockTags.java:105/107` |
| `ItemStack.consume(int, LivingEntity)` não consome no criativo | `ItemStack.java:1077` |
| `useItemOn` → `TRY_WITH_EMPTY_HAND` → `useWithoutItem` (só mão principal; agachado pula) | `ServerPlayerGameMode.java:366-381` |
| Estrutura gira o blockstate (`state.rotate`) e cria/carrega a entidade de bloco com o NBT do template; ticker registrado quando o chunk fica pronto | `StructureTemplate.java:285-305`, `LevelChunk.java:683-720` |
| Fruta do coro só teleporta para espaço sem colisão com chão sólido | `LivingEntity.randomTeleport` (`noCollision`) |

## Arquivos (criar/alterar)
### comum (`src/main`)
- Criar: `registry/ModBlocks.java`, `registry/ModBlockEntities.java`, `block/PedestalSun.java`,
  `block/MuralPedestalBlock.java`, `block/LunarSealBlock.java`, `block/TrueMuralBlock.java`,
  `block/entity/LunarSealBlockEntity.java`, `world/LunarSecret.java`, `world/LunarSecretService.java`,
  `world/SecretTuning.java`.
- Alterar: `Fronteira.java` (init de blocos antes dos itens, entidades de bloco, serviço), `ModItems.java` (Pingente,
  aba), `ModTags.java`, `CombatTuning.java`.
### cliente (`src/client`)
- Alterar: `journal/JournalScreens.java` (linha da lua).
### recursos (`assets/`, `data/`)
- `assets/fronteira/blockstates/{sealed_stone,lunar_seal,mural_pedestal,true_mural}.json`,
  `models/block/*.json`, `items/{4 blocos,lunar_pendant}.json`, `models/item/lunar_pendant.json`,
  `textures/block/*.png`, `textures/item/lunar_pendant.png`, `lang/{pt_br,en_us}.json`.
- `data/fronteira/tags/item/mural_fragments.json`, `data/minecraft/tags/block/{wither_immune,dragon_immune}.json`,
  `data/fronteira/structure/buried_observatory/arena.nbt` (regenerado).
- `tools/structures/buried_observatory_0007.py`, `tools/textures/lunar_secret_0009.py`,
  `specs/features/0007-observatorio-soterrado/troca-de-nbt.md`.

## Ordem de execução
blocos + entidade de bloco + item + tags → regra da lua → pedestal → selo → mural → serviço do aviso → Diário (cliente)
→ texturas/modelos/lang → greybox da arena → guia de troca → build → teste no jogo.

## Como testar no jogo
1. `runClient`, mundo criativo novo. `/locate structure fronteira:buried_observatory` ou `/place structure` em chunk
   novo. Conferir na arena: 3 pedestais (entalhes certos), porta com o selo ao norte.
2. Sobrevivência: tentar quebrar Pedra Selada, pedestal, selo (não quebra). Cavar por fora do Cofre (casca inteira).
   Comer fruta do coro encostado na porta várias vezes: nunca cai dentro. `/tp` para dentro do Cofre fechado e clicar no
   Mural: "O mural está apagado".
3. Chegar perto do selo → anotação "Algo parece incompleto" com a contagem. `/time set 1000` e `/time add 24000`
   algumas vezes: a contagem no Diário muda.
4. `/give @s fronteira:mural_fragment_dawn` (e os outros). Clicar com mão vazia, fragmento errado e certo. Pedestal
   cheio brilha.
5. Encaixar os 3 de dia → "falta a luz certa". Pular para a noite de lua cheia (`/time set 13000`; `/time set night`
   avança uma noite mantendo a fase): partículas, aviso no chat (com fragmento no inventário ou a anotação), selo abre sozinho.
6. Entrar no Cofre, clicar no Mural → anotação + Pingente. Clicar de novo → "já copiou". Pingente na mão secundária:
   estamina volta mais rápido (tooltip mostra o bônus). Aviso da lua para de chegar.
7. Sair e voltar no mundo com 2 fragmentos encaixados: o estado do selo persiste.
8. `runServer` sobe sem crash (para na EULA).

## Riscos / rollback
- Arena regenerada muda o `.nbt`: rollback = reverter o arquivo e o script.
- Pedestal sem selo por perto (montado à mão): encaixa normalmente, só não abre nada.
