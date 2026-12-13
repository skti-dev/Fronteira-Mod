# Plano — [0013] Maré de Areia

## Design técnico

### 1. `VestigeArena` (novo, `entity/boss/`): a parte "chefe de arena" sem ataques
Extraída do padrão do `Astrolabe` (que **não** é alterado nesta feature), para a Maré usar por composição:
- Campos: `List<ServerPlayer> fighters`, `Set<UUID> participants`, `ServerBossEvent bossEvent`, casa (`BlockPos`), raio,
  margem, altura, id do modificador de escala.
- Métodos: `refresh(level, onEnter)` (tira quem saiu/morreu → retorna se alguém morreu; adiciona quem entrou, chamando o
  callback para bestiário/objetivo), `isInArena(e)`, `nearestTarget(r)`, `allReading()`, `isValidTarget(e)` (estático),
  `updateHealthScale(mob, perFighter, max)`, `clearHealthScale(mob)`, `wake()` (adiciona todos à barra e aos
  participantes), `clear()` (barra, listas), `onStopSeen(player)`.
- Mesmos cuidados do Astrolábio: barra limpa em `onRemoval` e `stopSeenByPlayer`; loops por índice; escala de vida só
  quando a contagem sobe.

### 2. Entidade `SandTide extends Monster` (`entity/sandtide/`)
- `EntityType` 2,5 × 4,0, `fireImmune`, `clientTrackingRange 6`, sem `notInPeaceful` (no Pacífico o Coração só não a
  chama). Atributos em `SandTideTuning`: vida 300, armadura 6, `FOLLOW_RANGE` 32, `KNOCKBACK_RESISTANCE` 1.
- **Salva, mas descartada ao carregar** (crítica, ajuste 1): `shouldBeSaved false` NÃO serve: o gerenciador de seções
  só descarrega (e chama `onRemoval`) entidades salváveis (`PersistentEntitySectionManager.java:184-224`); a não salva
  ficaria fantasma no chunk e voltaria com a luta pela metade. Então: salva normal, `setPersistenceRequired()` no
  `finalizeSpawn`, `removeWhenFarAway → false` (sem despawn por distância, `Mob.java:653-677`), e flag transitória
  `loadedFromSave` em `readAdditionalSaveData` → `discard()` no primeiro tick. O descarregamento passa por `onRemoval`
  (limpa a barra), como o Astrolábio já faz.
- `noPhysics`/sem gravidade: `setNoGravity(true)`, `isPushable false`, sem dano de queda. Ela não anda: fica na casa
  (centro do poço) e só **muda de lugar mergulhada** (teleporte `setPos` enquanto submersa, invisível sob o piso).
- Dados sincronizados (`SynchedEntityData`, bytes): `DATA_PHASE` (`SLEEP/EMERGING/TIDE/BURROW/STORM`, `isFighting`),
  `DATA_ATTACK` (`NONE, FAN, WAVE, DIVE, BURST, EXPOSED, TIRED`). O cliente usa para animar (máscara cai, anéis param,
  corpo afunda). Partículas de aviso vão do servidor (`sendParticles`).
- `SandTidePhase`, `SandTideAttack` (enums), `SandTideTuning` (todos os números, arrays por fase `[maré, bote,
  tempestade]`), `SandTideCombat` (máquina de ataques, como `AstrolabeCombat`).
- `heartPos` (posição do Coração que a chamou; null se veio por `/summon`). `home` = onde nasceu.

### 3. Ataques (`SandTideCombat.tick`, só servidor, por fase)
Geometria barata contra `arena.fighters()` (≤ 4 na prática), sem `getEntities`:
- **FAN (leque):** no início guarda o ângulo-base até o alvo e N ângulos (3 ou 5, espalhados `FAN_SPREAD`); cossenos e
  senos em `double[]` pré-alocados (tamanho 5). Aviso `WINDUP[fase]` ticks: a cada 5 ticks, partículas ciano ao longo de
  cada linha (3 pontos por linha, contagem fixa). Disparo `BLAST_TICKS` (10): a cada tick, quem está a ≤ `FAN_HALF_WIDTH`
  da reta (distância ponto–segmento no plano XZ) e na altura do piso → `hurtServer(mobAttack)` + empurrão ao longo da
  linha (a invencibilidade vanilla segura o dano repetido).
- **WAVE (onda):** aviso: anel de partículas no raio 2. Depois o raio cresce `WAVE_SPEED` por tick até `ARENA_RADIUS`.
  Acerto: `|dist − r| ≤ WAVE_HALF_BAND`, `onGround()` (vem do cliente, `ServerGamePacketListenerImpl.java:1147`: mesmo
  limite já aceito no `DashAbility.canUse`; um cliente modificado escaparia da onda, não ganharia nada além disso), ainda
  não atingido nesta onda (`IntOpenHashSet` de ids, limpo no
  começo da onda, alocado uma vez) → dano + empurrão para fora + leve lançamento. Partículas da frente a cada 2 ticks
  (contagem fixa, 16 pontos no anel).
- **FAN usa o mesmo conjunto de "já atingidos"** da onda (um acerto por lutador por sopro), em vez de contar só com a
  invencibilidade (20 ticks com corte em 10: um sopro de 10 ticks podia acertar duas vezes; `LivingEntity.java:1189-1199`).
  Empurrão, lançamentos da onda e do bote: tudo em `SandTideTuning`.
- **DIVE → BURST (bote, fases 2–3):** `DIVE` 10 ticks (afunda, invulnerável), grava o centro = posição do alvo naquele
  instante (fixo: o aviso não persegue). Aviso `BURROW_WINDUP[fase]` com círculo ciano + areia no centro. No disparo:
  `setPos` no centro, quem está a ≤ `BURST_RADIUS` → dano + lançamento. Fase 3: um segundo círculo logo em seguida.
  Depois `BURST_LINGER` ticks parada; então volta mergulhando para a casa. **Esquiva perfeita no bote cancela o segundo
  círculo e a volta**: ela fica EXPOSED ali mesmo e só depois mergulha para casa.
- **EXPOSED / TIRED:** só aqui ela toma dano (`hurtServer` como o Astrolábio: `BYPASSES_INVULNERABILITY` passa; fora
  disso, chiado + dica). EXPOSED `EXPOSED_TICKS[fase]`; TIRED `TIRED_TICKS`. Contador `attacksSinceExposed` ≥
  `TIRE_AFTER` → TIRED.
- Pausa entre ataques `PAUSE_TICKS[fase]`. Escolha: fase 1 alterna FAN/WAVE; fase 2 FAN/DIVE; fase 3 FAN(5)/DIVE duplo.

### 4. Esquiva perfeita
- `ModAttachments.LAST_DASH` (não persistente): record `DashMark(int tick, double x, double z)` gravado pela
  `DashAbility.execute` no servidor (posição **antes** do impulso; um objeto por dash, fora de caminho quente).
- **Regra (crítica, ajuste 3: a versão "a ≤ 2 blocos da área" dava exposição de graça a quem esquivava do lado de fora):**
  esquiva perfeita = o dash foi nos últimos `PERFECT_WINDOW` (10) ticks antes do golpe, **a posição do dash estava DENTRO
  da área de perigo** (linha do leque, círculo do bote, faixa da onda projetada para o tick do dash, com folga de
  `PERFECT_SLACK` 0,5) e o jogador **não foi atingido** pelo golpe. "Atingido" é **geométrico** (estava na área), não o
  retorno do `hurtServer` (escudo, invencibilidade e Pacífico devolvem false e contariam como esquiva).
- Quando resolve: FAN **no fim do sopro** (quem cruzou a linha no meio do sopro foi atingido); WAVE quando a frente passa
  pelo lutador; BURST no disparo. Por golpe, o primeiro lutador que esquivou expõe a Maré (`onPerfectDodge`: EXPOSED,
  som, partículas nele, dica `tide_dodge`).

### 5. Coração de Areia (alterar `SandHeartBlock` / `SandHeartBlockEntity`)
- Blockstate `spent` (boolean). Modelo apagado (`sand_heart_spent`); sem partículas no `animateTick` se `spent`.
- Entidade de bloco: salva `spent` (`ValueOutput`/`ValueInput`, padrão do `LunarSealBlockEntity`); campo transitório
  `activeTide` (UUID). No tick de 20 ticks (já existe): além do objetivo, se `!spent`, dificuldade ≠ Pacífico, um jogador
  válido a ≤ 8 blocos e **nenhuma Maré na caixa da câmara** → cria a Maré na posição do
  Coração + 1, `heartPos` = o Coração, `finalizeSpawn(TRIGGERED)`, `addFreshEntity`, emerge.
- A checagem de duplicata é uma busca `getEntitiesOfClass(SandTide, caixa do raio da arena)` **só quando há jogador a
  ≤ 8 blocos e o Coração não está vencido** (a cada 20 ticks): sobrevive ao recarregar o bloco (o `activeTide` transitório
  some junto) e enxerga uma Maré antiga que ainda vai se descartar. `activeTide` fica só como atalho (se a entidade
  existe, nem busca).
- Na morte, a Maré chama `markSpent()` no Coração (se o chunk estiver carregado) → `spent = true`, `setChanged`, troca o
  blockstate.

### 6. Fases, vida, reset, vitória
Como no Astrolábio (seções `slowCheck`, `wake`, `resetToSleep`, `die`), mas com `VestigeArena`:
- Checagem lenta (20 ticks): `arena.refresh`; sem ninguém → 10 s → **afunda e some** (`discard`), em vez de dormir; se o
  último lutador morreu → some na hora. Fases pela fração de vida: ≤ 0,5 → BURROW (dica `tide_burrow`), ≤ 0,2 → STORM
  (dica `tide_storm`, partículas de tempestade a cada 10 ticks com orçamento fixo).
- Ao emergir: barra, bestiário, dica/tutorial `tide_wake`, objetivo continua `canyon_depths` (texto novo da luta).
- `die`: Núcleo da Maré por participante (inventário cheio → cai aos pés; ninguém → cai no chão), objetivo
  `act2/tide_defeated` (só para frente, `JournalPath.reached`), `ScarService.remove(TIDE)`, Coração `markSpent`, XP pelo
  `getBaseExperienceReward`.

### 7. Cicatriz da Maré (alterar `ScarService`, `ModEffects`)
- `TIDE = id("tide")`, `TIDE_ENTRY = scar/tide`, efeito `ModEffects.TIDE_SCAR` (mesma classe `ScarEffect`, cor de areia).
- `AFTER_DEATH`: `source.getEntity() instanceof SandTide` → `add(TIDE)`.
- Tick de 20: se tem `TIDE` → efeito + modificadores permanentes (transitórios no atributo, recriados no relog):
  `MAX_STAMINA` −0,20 `ADD_MULTIPLIED_TOTAL`; `DASH_DISTANCE` +0,20 `ADD_MULTIPLIED_TOTAL`. `remove` tira os dois.
- O ataque usa `damageSources().mobAttack(this)` (fonte = a Maré).

### 8. Cliente
- `SandTideModel` (`EntityModel`, padrão do `AstrolabeModel`): máscara 12×12×3 com "queixo", 4 anéis (cubos achatados
  8/10/12/14 de largura) empilhados, olhos numa camada emissiva. `setupAnim`: anéis giram (velocidade por fase, acumulada
  no render state como os anéis do Astrolábio); EXPOSED/TIRED: máscara desce e inclina, anéis param; DIVE/BURROW
  submersa: o corpo todo desce `4 × progresso`.
- `SandTideRenderer` + `SandTideRenderState`; registrar em `ModEntityRenderers` e o layer em `FronteiraClient`.

### 9. Diário, dicas, itens, advancements, sons
- Objetivo novo `act2/tide_defeated` em `CanyonService` (constante) e em `JournalPath.MAIN`.
- `HintService`: `TIDE_WAKE`, `TIDE_DODGE`, `TIDE_BURROW`, `TIDE_STORM`, `TIDE_SHIELDED` (golpe na areia protegida,
  só chat: repete a regra), `BESTIARY_SAND_TIDE`; `TutorialService`: wake,
  burrow, storm (tela); dodge só no chat (ela acontece no meio do golpe: não pausar).
- Item `tide_core` (`LoreItem`, raro, 16 por pilha, tooltip "algo para forjar"). Textura por script.
- Advancements `vestige/sand_tide.json` (vencer, `frame: challenge`, gatilho `journal_progress` → `tide_defeated`) e
  `secret/tide_scar.json` (pai `secret/incomplete`, gatilho `journal_progress` com `"entry": "fronteira:scar/tide"`,
  igual ao `orbit_scar`).
- Sons (`ModSounds` + `sounds.json`): `entity.sand_tide.{emerge,sink,ambient,hurt,death,defeated,fan_windup,fan_blast,
  wave_windup,wave,dive,burst,exposed,perfect_dodge}` re-tunados (tom final ≥ 0,5).

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência (classe/arquivo/decisão) |
|---|---|---|
| Jogador guiado | Diário ao emergir, tutoriais por fase, aviso ≥ 1 s (≥ 0,75 na fase 3) visual + sonoro em todo ataque, feedback da esquiva perfeita, cansaço garante progresso | `SandTideCombat`, `HintService`, `TutorialService`, `SandTideTuning` |
| Servidor autoridade | Tudo no servidor; marca de dash gravada pela `DashAbility` (servidor); zero pacote novo | `ModAttachments.LAST_DASH_TICK`, dados sincronizados da entidade |
| Preparado para classes | Esquiva = `DashAbility` e seus atributos; Cicatriz por `AttributeModifier` em `max_stamina`/`dash_distance` | `ScarService` |
| Performance | Entidade só durante a luta; checagem lenta 20 ticks; acertos por geometria em ≤ poucos lutadores; buffers pré-alocados; partículas com contagem fixa e intervalo | seções 3, 4, 6 |
| Data-driven/i18n | Lang, JSON de advancements/sons/modelos de item, números em `SandTideTuning` | `assets/`, `data/` |

## Verificação de premissas
| API (26.1.2) | Onde foi confirmada |
|---|---|
| Descarregar chunk chama `onRemoval` só em entidade salvável | `PersistentEntitySectionManager.java:184-224` (por isso **não** usamos `shouldBeSaved false`) |
| `Mob.checkDespawn` / `removeWhenFarAway` | `Mob.java:644,653-677` |
| Spawn a partir de ticker de entidade de bloco | `TrialSpawner.java:224` faz o mesmo |
| `BossEvent.BossBarColor.YELLOW`, `BossBarOverlay.NOTCHED_10` | `world/BossEvent.java:95,125` |
| `ServerBossEvent`, `SynchedEntityData`, `Monster`, `hurtServer`, `die`, `onRemoval`, `stopSeenByPlayer` | `Astrolabe.java` (0008/0011) |
| `AttachmentRegistry.create(id)` não persistente | `ModAttachments.TUTORIAL_UNTIL` |
| `EntityModel`/`MobRenderer`/`LivingEntityEmissiveLayer`/`ModelLayerLocation` | `AstrolabeModel`, `AstrolabeRenderer` |
| `Level.getEntity(UUID)` → `@Nullable Entity` | `world/level/Level.java:859` |
| `IntOpenHashSet` (fastutil, dependência do próprio Minecraft) | usado em `client/gui/font/FontManager.java`; a lib vai no classpath comum |
| `EntitySpawnReason.TRIGGERED` (chamado por bloco/evento) | `world/entity/EntitySpawnReason.java:14` |
| Advancement de cicatriz | `secret/orbit_scar.json`: gatilho `journal_progress` com `"entry": "fronteira:scar/orbit"` → o da Maré usa `scar/tide` |

## Arquivos (criar/alterar)
### comum (`src/main`)
- Novos: `entity/boss/VestigeArena.java`; `entity/sandtide/{SandTide,SandTideCombat,SandTidePhase,SandTideAttack,SandTideTuning}.java`.
- Alterados: `registry/ModEntities.java`, `ModItems.java`, `ModSounds.java`, `ModEffects.java`; `player/ModAttachments.java`,
  `ScarService.java`; `ability/DashAbility.java`; `block/SandHeartBlock.java`, `block/entity/SandHeartBlockEntity.java`;
  `world/CanyonService.java`; `journal/JournalPath.java`; `hint/HintService.java`; `tutorial/TutorialService.java`.
### cliente (`src/client`)
- Novos: `entity/{SandTideModel,SandTideRenderer,SandTideRenderState}.java`. Alterados: `ModEntityRenderers`, `FronteiraClient`.
### recursos
- Texturas (script `tools/textures/sand_tide_0013.py`): `entity/sand_tide/{sand_tide,sand_tide_glow}.png`,
  `item/tide_core.png`, `mob_effect/tide_scar.png`, `block/sand_heart_spent.png`.
- Modelos: `items/tide_core.json`, `models/item/tide_core.json`, `models/block/sand_heart_spent.json`, blockstate
  `sand_heart.json` com `spent`.
- `sounds.json`, lang `pt_br`/`en_us`, advancements, `roadmap.md` (nada a mudar além de marcar a 0013 ao fechar).

## Ordem de execução
1. Branch `feat/0013-mare-de-areia`. 2. Registros + `VestigeArena` + tuning/enums. 3. `SandTide` + `SandTideCombat`.
4. Esquiva perfeita (attachment + DashAbility). 5. Coração (chamar/spent). 6. Cicatriz. 7. Diário/dicas/advancements.
8. Cliente (modelo/renderer). 9. Assets (texturas, sons, lang). 10. Build + teste automático (datapack que coloca o
cânion e confere a chamada) + teste manual do Augusto.

## Como testar no jogo
1. `/place structure fronteira:dune_canyon` num deserto, ou um cânion da 0012. Sobrevivência. Objetivo:
   `/fronteira journal objective fronteira:act2/explore_canyon`.
2. Chegar ao Coração: Maré emerge, barra, tutorial com pausa, Diário "A Maré de Areia".
3. Fase 1: Leque e Onda com aviso; espada sem efeito (chiado + dica); esquiva no último instante → "Esquiva perfeita!",
   exposta, dano entra. Não esquivar: depois de 4 ataques, cansa.
4. `/data`/comando de vida não existe para chefe: bater até 50% → bote; até 20% → tempestade.
5. Morrer → Cicatriz (ícone, estamina menor, dash mais longo), Maré some, volta cheia ao voltar.
6. Vencer → Núcleo, Diário, advancement, Coração apagado e sem chamar mais; Cicatriz removida.
7. Sair da câmara 10 s → ela afunda. Sair do mundo no meio → ao voltar, luta do zero, sem barra presa, sem duas Marés.

## Riscos / rollback
- **Leitura da esquiva perfeita**: medir no teste; janelas em `SandTideTuning`.
- **Duplicata**: coberta por descarte-ao-carregar + busca em caixa no Coração (seção 5).
- **`onGround` vem do cliente** (onda): limite aceito, documentado acima.
- **Rollback**: feature aditiva; o único comportamento alterado fora dela é a `DashAbility` gravar a marca (1 escrita).
