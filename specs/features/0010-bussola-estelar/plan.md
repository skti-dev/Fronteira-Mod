# Plano — [0010] Bússola Estelar

## Design técnico

### Alvo no item: o componente vanilla da bússola de magnetita
- O alvo mora no `DataComponents.LODESTONE_TRACKER` (`LodestoneTracker(Optional<GlobalPos> target, boolean tracked)`)
  do próprio `ItemStack`. É o que a propriedade de modelo `minecraft:compass` com `target: lodestone` lê no cliente
  (`CompassAngleState.CompassTarget.LODESTONE`). Já é persistente e sincronizado: **nenhum componente nem pacote novo**.
- Gravamos sempre com `tracked = false`. Quem limpa o alvo é o `CompassItem.inventoryTick` (procura uma magnetita no
  ponto); nosso item **não** estende `CompassItem`, então nada limpa o alvo, e `tracked = false` garante que nem o
  `LodestoneTracker.tick` faria isso.
- "Calibrada" = tem o componente com `target` presente. "Tentou e não achou" = componente com `target` vazio (não tenta
  de novo sozinha; o clique direito tenta). "Nunca calibrou" = sem componente.

### Item (`item/StarCompassItem extends LoreItem`)
- Registro em `ModItems.STAR_COMPASS`: `stacksTo(1)`, `fireResistant()`, `rarity(Rarity.RARE)`. Aba
  `TOOLS_AND_UTILITIES` (ao lado do Diário). O tooltip vem do `LoreItem` (`item.fronteira.star_compass.tooltip`).
- `inventoryTick(ItemStack, ServerLevel, Entity, EquipmentSlot)` (`Item:287`, só servidor):
  1. `owner` não é `ServerPlayer` → sai.
  2. Sem `LODESTONE_TRACKER` **e** `level.dimension() == Level.OVERWORLD` → `StarCompassService.calibrate(player,
     stack, level, false)`.
  3. A cada `CompassTuning.OBJECTIVE_CHECK_TICKS` (20, por `level.getGameTime()`): alvo presente **e** objetivo atual
     `== DEFEATED_OBJECTIVE` → `JournalService.setObjective(player, FOLLOW_OBJECTIVE)`. (Bússola emprestada também avança.)
- `use(Level, Player, InteractionHand)` (`Item:187`):
  - Cliente → `InteractionResult.SUCCESS` (balança o braço).
  - Servidor: fora do overworld → barra "As estrelas não alcançam este lugar." e `SUCCESS`, sem cooldown. Senão
    `calibrate(player, stack, level, true)` e `player.getCooldowns().addCooldown(stack,
    CompassTuning.RECALIBRATE_COOLDOWN_TICKS)` (`ItemCooldowns:54`; o vanilla sincroniza o cooldown e cinza o ícone).
    `SUCCESS`.

### Busca (`world/StarCompassService`)
- `calibrate(ServerPlayer, ItemStack, ServerLevel, boolean manual)`:
  1. `origin = new BlockPos(player.getBlockX(), CompassTuning.SAMPLE_Y, player.getBlockZ())` (altura fixa do nível do
     mar: superfície, nunca bioma de caverna).
  2. `level.findClosestBiome3d(holder -> holder.is(ModTags.STAR_COMPASS_TARGET), origin, SEARCH_RADIUS,
     SAMPLE_STEP, SAMPLE_VERTICAL)` (`ServerLevel:1431`; mesmo método do `/locate biome`, `LocateCommand:111`).
     Com `SEARCH_RADIUS = 4096`, `SAMPLE_STEP = 64` → espiral de raio 64 (129² ≈ 16,6 mil colunas no pior caso), e
     `SAMPLE_VERTICAL` maior que a altura do mundo → uma amostra por coluna. Lê só o gerador de biomas (ruído de
     clima): não carrega nem gera chunk.
  3. Achou → `stack.set(LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(level.dimension(), pos)),
     false))`, som `LODESTONE_COMPASS_LOCK` só para o jogador (pacote direto, padrão do `JournalService`), barra
     "A agulha aponta para as dunas: ~%1$s blocos a %2$s." (`%1$s` = distância horizontal arredondada a 100, porque a
     amostra tem passo de 64 blocos;
     `%2$s` = `direction.fronteira.<n|ne|e|se|s|sw|w|nw>`, a partir de `atan2(dx, -dz)` em 8 setores).
  4. Não achou → `stack.set(LODESTONE_TRACKER, new LodestoneTracker(Optional.empty(), false))` e barra
     "A agulha gira sem rumo. Nenhuma duna ao alcance.".
  5. Log `debug` com o tempo da busca (para medir no PC do Augusto).
- **Chegada** (`END_SERVER_TICK`, a cada `CompassTuning.ARRIVAL_CHECK_TICKS = 20`): loop por índice nos jogadores; só
  quem tem objetivo `FOLLOW_OBJECTIVE`, não é espectador e está no overworld paga
  `player.level().getBiome(player.blockPosition()).is(ModTags.STAR_COMPASS_TARGET)` (`LevelReader:42`, chunk do
  jogador já carregado) → `setObjective(player, DUNES_OBJECTIVE)`. Mesmo padrão do `ObservatoryService.tick`.
- Ids: `FOLLOW_OBJECTIVE = fronteira:act2/follow_compass`, `DUNES_OBJECTIVE = fronteira:act2/dunes_reached`.

### Constantes (`world/CompassTuning`)
`SEARCH_RADIUS = 4096`, `SAMPLE_STEP = 64`, `SAMPLE_Y = 63`, `SAMPLE_VERTICAL = 4096`,
`RECALIBRATE_COOLDOWN_TICKS = 60`, `OBJECTIVE_CHECK_TICKS = 20`, `ARRIVAL_CHECK_TICKS = 20`, `DISTANCE_ROUNDING = 100`.

### Tag do alvo
- `ModTags.STAR_COMPASS_TARGET` = `TagKey<Biome>` `fronteira:star_compass_target`, JSON em
  `data/fronteira/tags/worldgen/biome/star_compass_target.json` com `minecraft:desert`. Trocar o alvo do Ato 2 (ou
  aceitar biomas de outro mod) é só editar o JSON.

### Receita e livro de receitas
- `data/fronteira/recipe/star_compass.json` (`crafting_shaped`, categoria `equipment`): `["FNF", " B "]`, `F =
  fronteira:core_fragment`, `N = fronteira:astrolabe_core`, `B = minecraft:compass`. (O chefe solta 2–4 fragmentos
  para quem o mata, então o jogador sempre tem os 2.)
- `data/fronteira/advancement/recipes/tools/star_compass.json`: `inventory_changed` com `fronteira:astrolabe_core`
  libera a receita (mesmo padrão de `recipes/combat/breath_amulet.json`).

### Modelo e texturas (cliente/recursos)
- `assets/fronteira/items/star_compass.json`: `range_dispatch`, `property: minecraft:compass`, `target: lodestone`,
  `scale: 32`, 33 entradas com a **mesma tabela de quadros do `compass.json` vanilla** (limiar 0 → quadro 16, 0,5 →
  17 … 31,5 → 16). Sem alvo, a propriedade já devolve o giro aleatório (`getRandomlySpinningRotation`).
  `"hand_animation_on_swap": false` (`ClientItem.java:27`): trocar o alvo não faz a bússola "abaixar e subir" na mão.
- `models/item/star_compass_00..31.json` (`item/generated`, `layer0 = fronteira:item/star_compass_NN`).
- `tools/textures/star_compass_0010.py`: mostrador de bronze com borda escura, ponto central, agulha-estrela ciano com
  cauda bronze clara, 32 ângulos. **Mesma convenção dos PNGs vanilla** (conferida no critique, pivô `(8, 7)`):
  `compass_16` = agulha para cima (alvo à frente), `24` = direita, `00` = baixo, `08` = esquerda; N cresce no sentido
  horário.

### Textos
- Novo: nome + tooltip da bússola; mensagens (aponta, sem rumo, estrelas não alcançam); 8 direções; objetivos
  `act2.follow_compass` e `act2.dunes_reached` (título + corpo).
- Alterar: `journal.objective.fronteira.act1.astrolabe_defeated.body` (pista do craft) e
  `item.fronteira.astrolabe_core.tooltip` ("Junte-o a uma bússola e dois Fragmentos de Núcleo.").

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência (classe/arquivo/decisão) |
|---|---|---|
| Jogador guiado | Diário pós-chefe com o craft; tooltips; receita liberada ao pegar o núcleo; mensagem com distância/direção; Ato 2 diz "deserto"; chegada atualiza o Diário | lang, `recipes/tools/star_compass.json`, `StarCompassService` |
| Servidor autoridade | Busca, alvo, cooldown e objetivos no servidor; nenhum pacote novo (componente vanilla sincroniza o alvo) | `inventoryTick` recebe `ServerLevel`; `use` retorna cedo no cliente |
| Preparado para classes | Nenhum número do jogador envolvido | — |
| Performance | Busca só ao calibrar (1×/bússola ou clique com espera de 3 s), pior caso ~16,6 mil amostras de ruído, sem chunk; `inventoryTick` O(1); chegada a cada 20 ticks, só para quem tem o objetivo, O(1) por jogador; agulha pela propriedade vanilla | `CompassTuning`, loops por índice, log de tempo |
| Data-driven/i18n | Lang `pt_br` + `en_us`; receita, advancement, tag de bioma e modelos em JSON | `data/fronteira/...`, `assets/fronteira/...` |

## Verificação de premissas
| Premissa | Confirmado em |
|---|---|
| `LodestoneTracker(Optional<GlobalPos>, boolean tracked)`; `tick` só limpa com `tracked = true` | `world/item/component/LodestoneTracker.java` |
| Propriedade `minecraft:compass` com `target: lodestone` lê `LODESTONE_TRACKER`; sem alvo ou outra dimensão → giro aleatório | `client/renderer/item/properties/numeric/CompassAngleState.java` |
| `compass.json` vanilla: `range_dispatch`, `scale 32`, 33 entradas começando no quadro 16 | `assets/minecraft/items/compass.json` (jar do cliente) |
| `CompassItem` é quem limpa/renomeia; não vamos estendê-lo | `world/item/CompassItem.java` |
| `ServerLevel.findClosestBiome3d(Predicate<Holder<Biome>>, BlockPos, int, int, int)` | `ServerLevel.java:1431`, `BiomeSource.java:82` |
| Altura amostrada com `Mth.outFromOrigin(origin, min, max, step)`; passo maior que a altura → 1 amostra | `BiomeSource.java:82`, `Mth.java:703` (**conferir no critique**) |
| `Item.inventoryTick(ItemStack, ServerLevel, Entity, EquipmentSlot)` só no servidor | `Item.java:287` |
| `Item.use(Level, Player, InteractionHand)` | `Item.java:187` |
| `Player.getCooldowns().addCooldown(ItemStack, int)` | `Player.java:1815`, `ItemCooldowns.java:54` |
| `LevelReader.getBiome(BlockPos)` | `LevelReader.java:42` |
| `SoundEvents.LODESTONE_COMPASS_LOCK` | `SoundEvents.java:942` |
| `CreativeModeTabs.TOOLS_AND_UTILITIES` | `CreativeModeTabs.java:81` |

## Arquivos (criar/alterar)
### comum (`src/main`)
- Criar: `item/StarCompassItem.java`, `world/StarCompassService.java`, `world/CompassTuning.java`.
- Alterar: `registry/ModItems.java` (item + aba), `registry/ModTags.java` (tag de bioma), `Fronteira.java`
  (`StarCompassService.init()`).
### cliente (`src/client`)
- Nada em Java (a agulha é toda pela propriedade de modelo vanilla).
### recursos (`assets/`, `data/`)
- `assets/fronteira/items/star_compass.json`, `models/item/star_compass_00..31.json`,
  `textures/item/star_compass_00..31.png`, `lang/{pt_br,en_us}.json`.
- `data/fronteira/recipe/star_compass.json`, `data/fronteira/advancement/recipes/tools/star_compass.json`,
  `data/fronteira/tags/worldgen/biome/star_compass_target.json`.
- `tools/textures/star_compass_0010.py`, `specs/system/roadmap.md`.

## Ordem de execução
roadmap → tag + constantes → item + registro → serviço (busca, mensagens, chegada) → receita + advancement → script de
texturas + modelos → lang → build → teste no jogo.

## Como testar no jogo
1. `runClient`, mundo novo. `/fronteira journal objective fronteira:act1/astrolabe_defeated` (ou vencer o chefe): o
   Diário explica o craft. `/give @s fronteira:astrolabe_core` → receita aparece no livro; tooltip do núcleo com a
   pista.
2. Craftar a bússola (com `/give` de 2 `core_fragment` e uma `compass`). Ao cair no inventário: mensagem com distância
   e direção, agulha para de girar, Diário vira Ato 2. Conferir com `/locate biome minecraft:desert` que distância e
   direção batem **aproximadamente** (o `/locate` usa passo de 32 e a altura do jogador; diferença de até ~100 blocos).
3. Andar e girar: a agulha acompanha. Clique direito: mensagem de novo e ícone com cooldown; clicar durante a espera
   não faz nada.
4. Ir ao Nether: agulha gira; clique → "as estrelas não alcançam". Voltar: aponta de novo.
5. `/give` de outra bússola num jogador com outro objetivo (ex.: `act1/find_ruins`): calibra, mas o Diário **não**
   pula para o Ato 2.
6. `/tp` para o deserto: Diário → "As dunas".
7. Mundo de bioma único (Planícies, em "Mundo personalizado/Bioma único"): mensagem "sem rumo", agulha gira, nada de
   travada perceptível; ver o tempo da busca no log (`debug`).
8. Sair e voltar: a bússola continua apontando para o mesmo lugar.
9. `runServer` sobe sem crash (para na EULA).

## Riscos / rollback
- Tudo é aditivo (item, receita, serviço novo). Rollback = remover os arquivos e as 2 linhas de registro.
- Se a busca travar no teste: diminuir `SEARCH_RADIUS` ou aumentar `SAMPLE_STEP` em `CompassTuning`.
