# Plano — [0008] Astrolábio

## Design técnico

### Registro
- **`ModEntities`**:
  - `ASTROLABE = EntityType.Builder.of(Astrolabe::new, MobCategory.MONSTER).sized(2.0F, 2.0F).eyeHeight(1.0F)
    .fireImmune().clientTrackingRange(6)`. Atributos em `init()` via `FabricDefaultAttributeRegistry`.
    **Sem `notInPeaceful()`**: no Pacífico o `Mob.checkDespawn` (`Mob:654`) apagaria o único chefe da estrutura para
    sempre. No Pacífico ele fica **dormindo** (não desperta). `removeWhenFarAway` → `false` (vale também para `/summon`).
  - `ASTRAL_ORB = EntityType.Builder.<AstralOrb>of(AstralOrb::new, MobCategory.MISC).sized(0.5F, 0.5F)
    .clientTrackingRange(4).updateInterval(2)`.
- **`ModItems`**: `ASTRAL_ORB` (item interno só para o `ThrownItemRenderer` desenhar a esfera; fora das abas do criativo).
  Sem ovo do chefe (teste por `/summon`).

### Chefe (`entity/astrolabe/`)
- **`AstrolabeTuning`**: todos os números (vida 200, armadura 8, resistência a empurrão 1; esferas: dano 5,
  dano rebatido 14, velocidade 0,5, máx. 3 vivas, vida 100 ticks; feixe: aviso 25/15 ticks (fase 1–2 / fase 3),
  disparo 10 ticks, meia-largura 0,8, dano 8; golpe: aviso 20/15, alcance 3,5, dano 10; núcleo exposto 60/40 ticks;
  pausa entre ataques 40/30/20; raio da arena 12, altura 12; despertar a 7 blocos; reset após 200 ticks sem ninguém;
  XP 100). Tempos em ticks.
- **`AstrolabePhase`** (`SLEEPING, AWAKENING, RINGS, DIRECT, ECLIPSE`) e **`AstrolabeAttack`** (`NONE, ORBS_WINDUP,
  BEAM_WINDUP, BEAM_FIRE, SLAM_WINDUP, SLAM, EXPOSED, RECOVER`), cada um 1 byte (padrão do `SentinelState`).
- **`Astrolabe extends Monster implements Parryable`**:
  - `setNoGravity(true)`; sem pathfinding (arena plana e aberta): movimento por `setDeltaMovement` em direção a um ponto
    (casa + altura na fase 1, perto do alvo e baixo na fase 2–3). `isPushable()`/`causeFallDamage` desligados,
    `canBeAffected(MobEffectInstance)` recusa Escuridão/Lentidão (o parry vanilla daria Lentidão).
  - **Dados sincronizados** (`SynchedEntityData`): `DATA_PHASE` (byte), `DATA_ATTACK` (byte), `DATA_BEAM_YAW` (float,
    ângulo do 1º feixe; o 2º = +90° na fase 3). Só mudam na troca de estado (o vanilla só envia o que sujou).
  - **Casa** (`BlockPos home`): definida em `finalizeSpawn` (qualquer motivo; `STRUCTURE` → `setPersistenceRequired()`),
    salva em `addAdditionalSaveData(ValueOutput)` / `readAdditionalSaveData(ValueInput)` (assinatura confirmada em
    `Vex`). Ausente ao carregar → posição atual.
  - **Barra de chefe**: `ServerBossEvent(uuid, getDisplayName(), BossBarColor.BLUE, BossBarOverlay.NOTCHED_10)`
    (padrão do `WitherBoss`); `setVisible(false)` dormindo. Membros **não** pelo `startSeenByPlayer` (alcance de
    rastreio pegaria o andar 1): a cada 20 ticks, `syncBossBar()` adiciona quem está no cilindro da arena e remove
    quem saiu; `stopSeenByPlayer` também remove. `setProgress(vida/máx)` em `actuallyHurt`/`heal`.
  - **Membros da barra** espelhados num `ArrayList<ServerPlayer>` próprio (o `getPlayers()` do `ServerBossEvent` é
    uma visão imodificável; for-each alocaria iterador). Todos os loops por índice.
  - **Checagem lenta** (a cada 20 ticks, por `gameTime`): itera `((ServerLevel) level()).players()` por índice:
    - jogador no cilindro (raio 12 + 2 da casa, `y` de casa−1 até casa+13) com objetivo `act1/explore_observatory`
      → `JournalService.setObjective(..., AWAKEN_OBJECTIVE)` (vale dormindo ou acordado; nunca regride);
    - dormindo: jogador válido (não criativo/espectador) a ≤7 blocos da casa → `AWAKENING`;
    - acordado: conta ticks sem jogador válido no cilindro; ≥200 → `resetToSleep()` (vida cheia, fase 1, casa,
      barra oculta, esferas próprias descartadas);
    - fase 3: `addEffect(DARKNESS, 60 ticks, ambient, sem partículas)` nos membros da barra;
    - confere a fase pela vida (além do `actuallyHurt`): vida alterada por comando (`/data`) também troca a fase e a barra.
  - **`hurtServer`**: dormindo → acorda (e aplica o dano normalmente). `RINGS`, ou `DIRECT/ECLIPSE` fora de `EXPOSED`:
    só passa dano de `AstralOrb` cujo dono é jogador (rebatida) e `/kill` (`source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)`);
    o resto é anulado com som (`ANVIL_LAND` baixo) + faíscas + `HintService.show(..., CORE_SHIELDED)` se for jogador.
    Troca de fase em `actuallyHurt` por limiar (≤50% → `DIRECT` + dica `ASTROLABE_DIRECT`; ≤20% → `ECLIPSE`). Fases
    nunca regridem (só no reset).
  - **`die`**: `super.die` (loot `fronteira:entities/astrolabe`); para cada membro da barra:
    `setObjective(DEFEATED_OBJECTIVE)` e `ScarService.remove(player, ORBIT)`; `bossEvent.removeAllPlayers()`.
  - **`onParried(ServerPlayer)`**: em `SLAM` → `EXPOSED` (som `CREAKING_FREEZE`, partículas).
  - Sons vanilla re-tunados: despertar `BEACON_ACTIVATE`, esferas `BREEZE_SHOOT`, aviso do feixe `BEACON_POWER_SELECT`,
    feixe `GUARDIAN_ATTACK`, carga do golpe `WARDEN_SONIC_CHARGE` (tom alto), golpe `IRON_GOLEM_ATTACK`, exposto
    `CREAKING_FREEZE`, morte `BEACON_DEACTIVATE` + `GENERIC_EXPLODE` baixo. Escolha final no teste (0010 traz os próprios).
- **`AstrolabeCombatGoal extends Goal`** (flags `MOVE, LOOK`, `requiresUpdateEveryTick`, não interrompível): máquina de
  estados no padrão do `SentinelChargeGoal`, com alvo **capturado** no `start`. Escolha do próximo ataque após a pausa:
  - `RINGS`: alterna `ORBS_WINDUP` (15 ticks; dispara 1–3 `AstralOrb` mirando o alvo) e `BEAM_WINDUP`.
  - `DIRECT`/`ECLIPSE`: aproxima-se; a ≤3,5 blocos → `SLAM_WINDUP`; a cada 3º ataque, `BEAM_WINDUP`.
  - `BEAM_WINDUP`: trava `beamYaw` na direção do alvo no início (sincroniza uma vez); ao fim → `BEAM_FIRE`.
  - `BEAM_FIRE`: por tick, para cada membro da barra (lista do `ServerBossEvent`, sem varredura): distância horizontal
    do jogador à reta (casa, `beamYaw`) ≤ 0,8 e `y` do pé dentro de [casa, casa+2] → `hurtServer(indirectMagic(this, this), 8)`
    (fora da tag `parryable`: feixe se esquiva, não se apara). Os i-frames do vanilla evitam dano a cada tick.
    Na fase 3, testa também a reta perpendicular. Matemática com `double`, sem alocar.
  - `SLAM_WINDUP` → `SLAM` (1 tick): se o alvo está a ≤3,5 blocos, `hurtServer(mobAttack(this), 10)` (parryable; o
    `ParryService` chama `onParried` → `EXPOSED`). Não aparado → `RECOVER`.
  - `EXPOSED`: parado e baixo, anéis abertos; dura 60/40 ticks.
  - Dicas: no 1º `BEAM_WINDUP` contra um jogador, `HintService.show(..., FIRST_BEAM, tecla de esquiva)`.
- **`AstralOrb extends ThrowableItemProjectile`**: `getDefaultGravity() = 0`, item padrão `ModItems.ASTRAL_ORB`,
  some após 100 ticks ou ao bater em bloco. `onHitEntity`: dano = dono jogador ? 14 : 5, fonte
  `damageSources().mobProjectile(this, dono vivo)` (tipo `mob_projectile`, já em `parryable.json`).
  **Só chama `discard()` se o `hurtServer` devolveu `true`**: aparada, ela precisa continuar viva até o fim do tick,
  quando o `ParryService` a rebate (ele ignora projéteis removidos). `canHitEntity` sobrescrito: não acerta um
  `Astrolabe` enquanto o dono não for jogador (o `Projectile.canHitEntity:318` libera o dono depois do `leftOwner`).
  O rebote é o do `ParryService` (`setOwner(player)` + `shoot`). Partícula `END_ROD` a cada 4 ticks no cliente.
- **`ParryService.rebound`**: a compensação de queda (`+ distância × 0,2`, linha 156) só quando
  `projectile.getGravity() != 0`. Sem isso a esfera rebatida passa ~1,6 bloco acima do chefe a 8 blocos.

### Parry generalizado (`combat/`)
- Nova interface **`Parryable { void onParried(ServerPlayer player); }`**. `StoneSentinel` passa a implementá-la
  (assinatura com o jogador; comportamento igual). `ParryService.onMeleeParry`: `if (attacker instanceof Parryable p)
  p.onParried(player)` no lugar do `instanceof StoneSentinel`.

### Cicatriz (`player/`)
- **`PlayerData`** ganha `scars: List<Identifier>` (codec `optionalFieldOf("scars", List.of())`; stream codec com
  `ByteBufCodecs.list(MAX_SCARS = 16)`), `withScar`/`withoutScar`. Mundos antigos carregam sem o campo.
- **`ScarService`**:
  - `ORBIT = fronteira:orbit`. `init()`: `ServerLivingEntityEvents.AFTER_DEATH` → jogador morto com
    `source.getEntity() instanceof Astrolabe` → `add(ORBIT)`: `withScar`, mensagem no chat, `unlockEntry(scar/orbit)`.
    Roda antes do respawn; o `PLAYER_DATA` é `copyOnDeath`, então vai junto.
  - `END_SERVER_TICK` a cada 20 ticks: só jogadores com `scars` não vazio. Para `ORBIT`:
    noite = `level.isDarkOutside()`; lua cheia = `level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE,
    player.position()) == MoonPhase.FULL_MOON` (padrão de `ServerLevel:684`).
    - noite → `MAX_HEALTH.addOrUpdateTransientModifier(orbit_night, −0,10, ADD_MULTIPLIED_TOTAL)`, senão `removeModifier`
      (o vanilla já corta a vida atual ao novo máximo, `LivingEntity.onAttributeUpdated:1105`).
      `isDarkOutside` também é verdadeiro em tempestade de dia (`skyDarken` ≈ 5): **aceito** ("o céu escuro desperta a
      cicatriz"), explicado na anotação do Diário.
    - noite e lua cheia → `ATTACK_DAMAGE.addOrUpdateTransientModifier(orbit_full_moon, +0,15, ADD_MULTIPLIED_TOTAL)`, senão remove.
    Só chama add/remove quando o estado muda (`hasModifier`), evitando sujar atributos à toa. Os modificadores são
    transitórios: não vão para o save; a checagem os recria ao relogar.
  - `remove(player, ORBIT)`: `withoutScar` + remove os dois modificadores + mensagem no chat.

### Diário e dicas
- `ObservatoryService`: constantes `AWAKEN_OBJECTIVE = act1/awaken_astrolabe`, `DEFEATED_OBJECTIVE = act1/astrolabe_defeated`.
- `HintService`: `CORE_SHIELDED`, `FIRST_BEAM`, `ASTROLABE_DIRECT`; anotações `bestiary/astrolabe` (ao despertar,
  para membros da barra) e `scar/orbit`.

### Estrutura
- `tools/structures/buried_observatory_0007.py`: `t.astrolabe(c, 1, c)` no centro da arena (`id fronteira:astrolabe`,
  `PersistenceRequired: 1b`); `verify` passa a esperar 1 entidade na arena. Regenerar os 3 `.nbt` (dome/halls iguais).
- `troca-de-nbt.md`: a arena final precisa ter **um** Astrolábio no centro, ≥12 blocos de raio livres e ≥8 de altura.

### Cliente (`client/entity/`)
- **`AstrolabeModel`** (`EntityModel<AstrolabeRenderState>`): `core` (cubo 10 px) + `ring_a/b/c` (4 barras finas cada,
  quadrados de 28/36/44 px), girando em eixos diferentes pelo `ageInTicks` (velocidade por fase; parados dormindo).
  Em `EXPOSED` os anéis se afastam do núcleo. Camada `LAYER` e `GLOW_LAYER` em `ModelLayerRegistry`.
- **`AstrolabeRenderer extends MobRenderer`**: camada emissiva (`RenderTypes.eyes`) do núcleo e dos anéis quando acordado;
  **feixe** em `submit` com `submitCustomGeometry` (padrão do `GuardianRenderer:112`): aviso = quad fino translúcido,
  disparo = quad largo emissivo, do centro até a parede (2 × raio). `shouldRender` sobrescrito como no
  `GuardianRenderer:39-55`: só **com feixe ativo** testa também a caixa do feixe no frustum (o feixe não some com o chefe
  fora da tela; sem feixe, custo vanilla). O lambda do `submitCustomGeometry` aloca como no vanilla, só com feixe ativo.
- **`AstrolabeRenderState`**: fase, ataque, idade no ataque, `beamYaw`.
- `ThrownItemRenderer(ctx, 1.0F, true)` (fullbright) para `ASTRAL_ORB`.

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência (classe/arquivo/decisão) |
|---|---|---|
| Jogador guiado | Objetivo ao chegar na arena; despertar com som + barra; bestiário; aviso visual+sonoro em todo ataque (≥15 ticks); dicas por fase; Cicatriz no chat e no Diário; objetivo pós-vitória | `Astrolabe` (checagem lenta), `AstrolabeCombatGoal` (estados `*_WINDUP`), `HintService`, `ScarService`, lang |
| Servidor autoridade | IA, fases, acertos de feixe/golpe/esfera, Cicatriz e objetivos no servidor; nenhum payload novo | `Astrolabe`, `AstrolabeCombatGoal`, `AstralOrb.onHitEntity`, `ScarService` |
| Preparado para classes | Cicatriz = `AttributeModifier` transitório em `max_health`/`attack_damage`; parry continua `Ability` | `ScarService`, `ParryService` + `Parryable` |
| Performance | Checagens a cada 20 ticks sobre `level.players()`; por tick só o estado atual; feixe testa só membros da barra com conta de reta; ≤3 esferas; sync só ao mudar; feixe desenhado no cliente sem pacotes; Cicatriz só para quem tem | `Astrolabe.slowCheck`, `AstrolabeCombatGoal.tickBeam`, `ScarService.tick` |
| Data-driven/i18n | Loot JSON; chefe no `.nbt`; textos em `pt_br`/`en_us`; números em `AstrolabeTuning` | `loot_table/entities/astrolabe.json`, `arena.nbt`, lang |

## Verificação de premissas
| Premissa | Confirmação (26.1.2) |
|---|---|
| Barra de chefe | `ServerBossEvent(UUID, Component, BossBarColor, BossBarOverlay)`, `addPlayer/removePlayer/setVisible/setProgress/getPlayers` (`server/level/ServerBossEvent.java:20-138`); uso em `WitherBoss:75,343,364` |
| Escuridão | `MobEffects.DARKNESS` (`MobEffects.java:106`) |
| Noite | `Level.isDarkOutside()` (`Level.java:386`) |
| Fase da lua | `MoonPhase` enum (`world/level/MoonPhase.java`), lida com `environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, Vec3)` (default de `EnvironmentAttributeReader:28`; uso com `BlockPos` em `ServerLevel:684`) |
| Modificadores | `AttributeInstance.addOrUpdateTransientModifier`, `removeModifier(Identifier)`, `hasModifier` (`AttributeInstance.java:68-120`) |
| Projétil sem gravidade | `ThrowableItemProjectile` (`getDefaultItem` abstrato) e `getDefaultGravity()` sobrescrevível (`ThrowableProjectile.java:100`) |
| Fontes de dano | `DamageSources.mobProjectile(Entity, LivingEntity)`, `indirectMagic(Entity, Entity)` (`DamageSources.java:230,258`) |
| Save da entidade | `addAdditionalSaveData(ValueOutput)` / `readAdditionalSaveData(ValueInput)` (`Vex.java:107,123`) |
| Morte | Fabric `ServerLivingEntityEvents.AFTER_DEATH` (javap, `fabric-entity-events-v1 5.0.2`) |
| Feixe | `SubmitNodeCollector.submitCustomGeometry` em `GuardianRenderer:112`; `RenderTypes.eyes/entityTranslucentEmissive/beaconBeam` (`RenderTypes.java:474-498`) |
| Item no projétil | `ThrownItemRenderer(ctx, float scale, boolean fullBright)` (`ThrownItemRenderer.java:19`) |
| Sem `FlyingMob` | Removido no 26.1: chefe flutua com `setNoGravity` (padrão `Vex:76`) |

| Assinaturas do mob | `hurtServer(ServerLevel, DamageSource, float)` `LivingEntity:1148`; `actuallyHurt(ServerLevel, DamageSource, float)` :1915; `die(DamageSource)` :1417; `canBeAffected(MobEffectInstance)` :1007; `causeFallDamage(double, float, DamageSource)` :1741 |
| Entidade do `.nbt` | `StructureTemplate.placeEntities:492` chama `finalizeSpawn(..., STRUCTURE, null)` com `finalizeEntities` (ligado pelo `SinglePoolElement:173`) |
| Casa no save | `output.store("home_pos", BlockPos.CODEC, pos)` (`Turtle:120`); `input.read(..., BlockPos.CODEC)` (`Vex:109`) |
| Sons | Todos `SoundEvent` em `SoundEvents`, exceto `GENERIC_EXPLODE` (`Holder.Reference`, usar `.value()`) |

Premissas verificadas por subagente adversarial (ver `critique.md`).

## Arquivos (criar/alterar)
### comum (`src/main`)
- criar `entity/astrolabe/{Astrolabe, AstrolabeTuning, AstrolabePhase, AstrolabeAttack, AstralOrb}.java`,
  `entity/astrolabe/ai/AstrolabeCombatGoal.java`, `combat/Parryable.java`, `player/ScarService.java`
- alterar `registry/ModEntities`, `registry/ModItems`, `combat/ParryService`, `entity/StoneSentinel`,
  `player/PlayerData`, `hint/HintService`, `world/ObservatoryService`, `Fronteira` (init do `ScarService`)
### cliente (`src/client`)
- criar `client/entity/{AstrolabeModel, AstrolabeRenderState, AstrolabeRenderer}.java`
- alterar `client/entity/ModEntityRenderers`
### recursos
- `data/fronteira/loot_table/entities/astrolabe.json` (1 Núcleo do Astrolábio + 2–4 Fragmentos de Núcleo)
- `data/fronteira/structure/buried_observatory/arena.nbt` (regenerado) + `tools/structures/buried_observatory_0007.py`
- `assets/fronteira/textures/entity/astrolabe/{astrolabe,astrolabe_glow}.png`, `textures/item/astral_orb.png`,
  `items/astral_orb.json` + `models/item/astral_orb.json`
- `lang/pt_br.json`, `lang/en_us.json`
- `specs/features/0007-observatorio-soterrado/troca-de-nbt.md`

## Ordem de execução
registro (entidades, item) → `Parryable` + Vigia → chefe (dados, fases, checagem lenta, barra, dano) → goal de combate
→ esfera → Cicatriz (`PlayerData` + `ScarService`) → Diário/dicas/lang → loot → `.nbt` → cliente (modelo, renderer,
feixe, esfera) → texturas → build → teste no jogo

## Como testar no jogo
1. `./gradlew build` verde. `./gradlew runClient`, mundo criativo plano: `/summon fronteira:astrolabe ~ ~1 ~`
   e trocar para sobrevivência. Dormindo: sem barra. Aproximar → desperta, barra aparece, bestiário.
2. Fase 1: espada não causa dano (som + dica 1×); aparar esfera (R) → ela volta e tira vida; feixe: linha de aviso,
   sair dela evita dano, ficar nela dói. Dica do feixe 1×.
3. `/data merge entity @e[type=fronteira:astrolabe,limit=1] {Health:100f}` → em até 1 s, fase 2 (a checagem lenta confere a vida): dica; golpe com aviso; aparar →
   núcleo exposto, espada causa dano; não aparar → dano e recuperação.
4. Vida ≤40 → fase 3: Escuridão, feixes em X, avisos mais curtos.
5. Morrer para ele → Cicatriz (chat + Diário). `/time set night` → vida máxima −10%; `/time set day` → volta.
   Lua cheia (`/time set 13000` no dia 0, 8, 16...) → dano +15%. Relogar: efeitos voltam.
6. Sair da arena por 10 s → vida cheia, dorme, barra some.
7. Vencer → Núcleo + fragmentos + XP; objetivo de vitória; Cicatriz removida com aviso.
8. Mundo novo: `/locate structure fronteira:buried_observatory`, ir até lá: objetivo ao entrar na arena, Astrolábio
   dormindo no centro, persistente após sair e voltar.
9. `./gradlew runServer` sobe sem crash (parar na EULA).
10. (ajustes do teste) Morrer para ele e renascer longe: nenhuma barra presa; voltar: ele está dormindo e inteiro.
    Sair da arena no meio da luta (andando, teleportando, desconectando): a barra some (até 1 s andando).
11. Telas de tutorial pausam o jogo: ao despertar (fase 1), primeiro feixe, fase 2, fase 3, primeiro golpe de monstro,
    primeira investida do Vigia, primeiro parry. Teclas reais no texto. Para rever: `/fronteira hints reset`.
12. Com a Cicatriz: ícone "Cicatriz da Órbita" permanente; volta após morrer, beber leite e relogar.
13. Vencer sem a Cicatriz: Lente Orbital no inventário + mensagem; com a Cicatriz: só o loot normal e a cicatriz some.

## Riscos / rollback
- Balanceamento e escuridão: ajustar em `AstrolabeTuning`; Escuridão → Cegueira curta se ficar ilegível.
- Feixe no renderer complicado → plano B partículas só no disparo.
- Jogador preso na arena por bug de reset: `/kill @e[type=fronteira:astrolabe]` recupera; o `.nbt` não regera o chefe
  (aceito: um por Observatório).
- Rollback: a feature vive na branch `feat/0008-astrolabio`; `staging` fica intacta até o teste aprovar.

## Desvios na implementação (2026-11-19)
- **`AstrolabeCombat` em vez de `AstrolabeCombatGoal`**: a máquina de estados é tocada direto pelo
  `customServerAiStep`. Movimento e alvo já são próprios (sem pathfinding nem `targetSelector`); um `Goal` não
  acrescentava nada. Mesmo custo por tick.
- **Ao carregar, ele volta dormindo e com vida cheia** (`readAdditionalSaveData`): a luta não continua pela metade
  depois de um relog. Fase e ataque não são salvos.
- **Golpe no Astrolábio dormindo** o desperta, mas não causa dano (nada de "atacar dormindo").
- Ids das dicas: `astrolabe_shielded`, `astrolabe_beam`, `astrolabe_direct` (no plano: `core_shielded`, `first_beam`).
- Giro dos anéis acumulado no cliente (`Astrolabe.ringSpin`), para a troca de velocidade entre fases não dar "pulo".
- Texturas por `tools/textures/astrolabe_0008.py` (128×64 + brilho, feixe 16×16, esfera 16×16).

## Ajustes do teste (2026-11-19)
- **Barra/reset:** `Astrolabe.onRemoval` (chamado também no descarregamento de chunk, via `Entity.setRemoved:3859`) e
  `stopSeenByPlayer` tiram a barra; `remove()` deixa de ser sobrescrito. Na checagem lenta, se um lutador saiu por
  **morte** e não sobrou alvo válido, `resetToSleep()` na hora.
- **Tutorial:** `tutorial/TutorialService` (comum): conjunto de dicas que viram tela; `ShowTutorialPayload(id)`
  servidor→cliente e `TutorialClosedPayload` cliente→servidor (só intenção). Attachment só do servidor
  `TUTORIAL_UNTIL` (tick limite, 300 = 15 s, limpo ao fechar). `ALLOW_DAMAGE`: jogador lendo não toma dano (exceto
  `/kill`). `Astrolabe`: se todos os lutadores válidos estão lendo, o combate não avança. `HintService.show` abre a
  tela quando a dica está no conjunto. Cliente: `TutorialScreen extends AlertScreen` (vanilla: título, texto
  quebrado e botão; `isPauseScreen` = true pausa o singleplayer), fila para várias telas seguidas. Texto em
  `tutorial.fronteira.<id>.title/.body`, com `%1$s` = tecla de esquiva e `%2$s` = tecla de aparar (montadas no cliente).
  A dica da fase 1 passa a sair **ao despertar** (antes dos ataques); nova dica `astrolabe_eclipse` na fase 3.
- **Efeito da Cicatriz:** `ModEffects.ORBIT_SCAR` (`ScarEffect extends MobEffect`, construtor protegido no vanilla),
  ícone `textures/mob_effect/orbit_scar.png`. `ScarService.tick` (20 ticks) reaplica `MobEffectInstance(..., -1
  (infinito), 0, ambient, sem partículas, com ícone)` se faltar; `AFTER_RESPAWN` aplica na hora; `remove` tira.
  O efeito é só o aviso visual: os números continuam nos modificadores condicionais.
- **Lente Orbital:** `ModItems.ORBITAL_LENS` (`LoreItem`, épico, 1 por pilha) com `PARRY_WINDOW +4` ticks na mão
  secundária (`CombatTuning.ORBITAL_LENS_PARRY_WINDOW`). `Astrolabe.die`: antes de tirar a cicatriz, cada lutador
  válido **sem** ela recebe a Lente (inventário, ou cai aos pés) + mensagem no chat.

## Ajustes do 2º teste (2026-11-19)
- **Feixes em X desde a fase 2:** `AstrolabeCombat.hitBeam(level, phase != RINGS)` e `AstrolabeRenderer`
  (`beamCross` em `DIRECT` e `ECLIPSE`). Textos da fase 2/3 e bestiário atualizados.
- **Tooltips:** `item/TooltipText.addWrapped(chave, estilo, builder)` lê o lang (`Language.getInstance()`), quebra por
  palavra em até 40 caracteres e respeita `\n`. Usado no `LoreItem` (todas as relíquias/materiais) e no Diário.
  Roda só com o tooltip aberto.
- **Descrição de efeito:** mixin de cliente `EffectsInInventoryMixin` (`@Inject` no fim de
  `EffectsInInventory.extractText`) chama `client/hud/EffectTooltips`: com o mouse sobre um efeito `effect.fronteira.*`
  que tenha `.description` no lang, troca o tooltip (sobrescrita `setTooltipForNextFrame(..., replaceExisting = true)`)
  por nome + descrição (quebrada pela fonte em 200 px) + duração. Config `fronteira.client.mixins.json`
  (`src/client/resources`), registrada no `fabric.mod.json` com `environment: client`.
