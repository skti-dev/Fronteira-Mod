# Plano — [0011] Polimento (fecha a v0.1)

## Design técnico

### A. Núcleo por lutador (`Astrolabe`)
- Novo campo `participants: Set<UUID>` (`HashSet`, só servidor, não salvo). Em `refreshFighters`, quando um jogador entra
  em `fighters` **com o chefe acordado**, e em `wake`, para todos os `fighters`: `participants.add(uuid)`.
  `resetToSleep` e `onRemoval` limpam o conjunto.
- `die()`: guarda contra repetição (`boolean already = this.dead || isRemoved(); super.die(source); if (already) return;`).
  Para cada UUID de `participants`, `level.getPlayerByUUID(uuid)` → se `ServerPlayer`, mesmo nível, não
  espectador: entrega o Núcleo (`giveCore`, igual a `giveFlawlessReward`: `inventory.add` ou `drop` aos pés + mensagem
  `entity.fronteira.astrolabe.core_received`), avança para `act1/astrolabe_defeated` **só se
  `!JournalPath.reached(atual, DEFEATED)`** (corrige regressão que já existia: quem está no Ato 2 e vence outro
  Astrolábio voltava etapa) e remove a Cicatriz da Órbita.
  Lente Orbital: continua no laço de `fighters` (vivo na arena, sem cicatriz), **antes** de tirar cicatrizes.
- Ninguém recebeu (`given == 0`): `spawnAtLocation(level, new ItemStack(ModItems.ASTROLABE_CORE))`. Ignora a gamerule
  `doMobLoot` de propósito: o Núcleo é item de progresso, como a Lente Orbital.
- `loot_table/entities/astrolabe.json`: remove o pool do Núcleo; fica só o dos Fragmentos.
- Lang: linha nova em `journal.objective.fronteira.act1.astrolabe_defeated.body` sobre outros Observatórios.

### B. Balanceamento e escala (`AstrolabeTuning` + `Astrolabe`)
- `MAX_HEALTH` 200 → 260; `EXPOSED_TICKS` `{60,60,40}` → `{50,50,35}`.
- Novos: `HEALTH_PER_EXTRA_FIGHTER = 0.5`, `MAX_SCALED_FIGHTERS = 4`.
- `Astrolabe.updateHealthScale()`: conta lutadores válidos (`isValidTarget`) em `fighters`, `n = clamp(count, 1, 4)`;
  se `n > scaledFighters` (campo int): guarda `ratio = health / maxHealth`, troca o modificador transitório
  `fronteira:astrolabe_party_scale` (`ADD_MULTIPLIED_BASE`, valor `(n-1) × 0.5`) via
  `getAttribute(MAX_HEALTH).removeModifier(id)` + `addTransientModifier`, e `setHealth(ratio × novoMax)`.
  Chamado em `wake` (logo após `refreshFighters`, então começa cheio) e no `slowCheck` acordado. Nunca diminui.
  `addModifier`/`addTransientModifier` lança erro com id repetido: sempre `removeModifier(id)` antes.
- `resetToSleep`: remove o modificador e zera `scaledFighters` **antes** do `setHealth(getMaxHealth())` (hoje a cura é a
  primeira linha; muda de lugar).
- Transitório = não vai para o save (`pack()` só guarda os permanentes); ao carregar ele volta dormindo e inteiro.
- **Mundos antigos:** o save guarda o `base_value` da vida (200). Em `readAdditionalSaveData`,
  `getAttribute(MAX_HEALTH).setBaseValue(AstrolabeTuning.MAX_HEALTH)` antes do `setHealth(getMaxHealth())`.

### C. Gatilho de advancement `fronteira:journal_progress`
- `journal/JournalProgressTrigger extends SimpleCriterionTrigger<Instance>`;
  `record Instance(Optional<ContextAwarePredicate> player, Optional<Identifier> objective, Optional<Identifier> entry)`,
  codec com `EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player")`, `Identifier.CODEC.optionalFieldOf(...)`.
- `matches(PlayerData data)`: `objective` presente → `JournalPath.reached(data.objective(), objective)`;
  `entry` presente → `data.entries().contains(entry)`; ambos precisam passar.
- `journal/JournalPath`: `List<Identifier> MAIN` na ordem do caminho
  (`find_ruins, explore_observatory, awaken_astrolabe, astrolabe_defeated, follow_compass, dunes_reached`), referenciando
  as constantes existentes. `reached(current, required)` = `indexOf(current) >= indexOf(required) >= 0` (lista de 6:
  O(1) prático, chamado só em eventos).
- Registro: `registry/ModCriteria` com `Registry.register(BuiltInRegistries.TRIGGER_TYPES, id("journal_progress"), ...)`.
- `JournalService`: `trigger(player)` no fim de `setObjective` e `unlockEntry` (quando mudou) e num
  `ServerPlayerEvents.JOIN` (depois de entregar o Diário) → recupera mundos antigos. No JOIN os prêmios saem **sem
  toast** (o primeiro `flushDirty` vai com `isFirstPacket` e o cliente pula toasts): é o desejado para a recuperação.

### D. Aba de advancements (`data/fronteira/advancement/fronteira/`)
| Arquivo | Pai | Critério | Ícone | Moldura |
|---|---|---|---|---|
| `root` | — | `inventory_changed` Diário **ou** `journal_progress` sem condição | Diário | task; fundo `fronteira:block/sealed_stone`; sem toast/chat |
| `act1/ruins` | root | objective `act1/explore_observatory` | pedra selada | task |
| `act1/awaken` | ruins | objective `act1/awaken_astrolabe` | Fragmento de Núcleo | task |
| `act1/first_vestige` | awaken | objective `act1/astrolabe_defeated` | Núcleo do Astrolábio | goal |
| `act2/star_compass` | first_vestige | objective `act2/follow_compass` | Bússola Estelar | task |
| `act2/dunes` | star_compass | objective `act2/dunes_reached` | areia | goal |
| `vestige/stone_sentinel` | root | `player_killed_entity` tipo `fronteira:stone_sentinel` | ovo do Vigia | task |
| `vestige/flawless_astrolabe` | stone_sentinel | `inventory_changed` Lente Orbital | Lente Orbital | challenge |
| `secret/incomplete` | root | entry `secret/lunar_vault` | Fragmento de Mural (aurora) | task |
| `secret/true_page` | incomplete | entry `secret/true_page_1` | Mural Verdadeiro | challenge, `hidden: true` |
| `secret/orbit_scar` | incomplete | entry `scar/orbit` | Esfera Astral | task |

Títulos/descrições: `advancements.fronteira.<caminho>.title|description` em `pt_br` e `en_us`.
`announce_to_chat`: só `goal`/`challenge` (padrão é `true`: escrever `false` nos `task`).
- Ids: arquivos em `advancement/fronteira/...` viram `fronteira:fronteira/...`; todo `parent` usa o id completo
  (ex.: `"fronteira:fronteira/act1/awaken"`).
- Raiz com dois critérios em OU: `"requirements": [["journal", "progress"]]` (sem isso o padrão é E).

### E. Sons (`registry/ModSounds` + `assets/fronteira/sounds.json`)
- `ModSounds`: `SoundEvent` via `Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id))`;
  música como `Holder.Reference` (`registerForHolder`), porque `Music` exige `Holder`.
- `sounds.json`: cada evento usa `{"name": "minecraft:<evento vanilla>", "type": "event", "pitch": x}` (o vanilla resolve
  evento → áudio, então não depende de nomes de arquivo) + `"subtitle": "subtitles.fronteira.<id>"`. O **tom sai do
  código para o JSON**; o código toca com tom 1,0 e mantém o volume (volume > 1 aumenta o alcance).
- Eventos (id → vanilla, tom):
  | id | vanilla | tom | quem toca hoje |
  |---|---|---|---|
  | `entity.astrolabe.wake` | block.beacon.activate | 0.6 | `wake` |
  | `entity.astrolabe.sleep` | block.beacon.deactivate | 0.6 | `resetToSleep` |
  | `entity.astrolabe.phase_direct` | block.beacon.power_select | 0.5 | `enterPhase` |
  | `entity.astrolabe.phase_eclipse` | entity.warden.sonic_charge | 0.5 | `enterPhase` |
  | `entity.astrolabe.shield` | block.anvil.land | 1.6 | `shieldFeedback` |
  | `entity.astrolabe.exposed` | entity.creaking.freeze | 0.7 | `onParried` |
  | `entity.astrolabe.defeated` + `entity.astrolabe.shatter` | block.beacon.deactivate (0.5) + entity.generic.explode (0.6) | — | `die` (dois eventos: o `sounds.json` sorteia um som por evento, não sobrepõe) |
  | `entity.astrolabe.hurt` / `death` / `ambient` | iron_golem.hurt / iron_golem.death / beacon.ambient | 1.0 (tom vem do `getVoicePitch` 0,6) | sobrescritas de som |
  | `entity.astrolabe.orbs_windup`, `orbs_fire`, `beam_windup`, `beam_fire`, `slam_windup`, `slam` | os de `AstrolabeCombat` (guardian.attack, breeze.shoot, beacon.power_select, warden.sonic_charge, iron_golem.attack) | os tons atuais | `AstrolabeCombat` (mapear linha a linha na implementação) |
  | `entity.stone_sentinel.windup`, `charge`, `hit`, `wall`, `stunned`, `punch`, `hurt`, `death`, `step` | beacon.power_select, ravager.attack, iron_golem.attack, anvil.land, creaking.freeze, iron_golem.attack, iron_golem.hurt, iron_golem.death, iron_golem.step | tons atuais | `SentinelChargeGoal`, `StoneSentinel` |
  | `player.dash`, `player.parry`, `player.parry_success` | breeze.jump, player.attack.sweep, shield.block | 1.3, 1.6, 1.4 | habilidades, `ParryService` |
  | `item.cleft_blade.charged`, `item.cleft_blade.release` | amethyst_block.chime, trident.hit | atuais | `CleftBladeItem` |
  | `block.mural_pedestal.place`, `block.lunar_seal.open`, `block.lunar_seal.grind`, `block.true_mural.read` | end_portal_frame.fill, beacon.activate, piston.contract, amethyst_block.chime | atuais | blocos do segredo |
  | `item.star_compass.calibrate` | item.lodestone_compass.lock | 1.0 | `StarCompassService` |
  | `music.astrolabe` | `music/game/end/boss` (arquivo, `stream: true`) | 0.85 | mixin de música |
- Legendas próprias para todos (`subtitles.fronteira.*`), em `pt_br` e `en_us` (a legenda do nosso evento é a usada).
- **Piso de tom:** o motor limita o tom final a 0,5–2,0. Nenhuma entrada abaixo de 0,5 no produto (nosso tom × tom do
  evento vanilla); as de 0,5 ficam no piso, aceitável.
- `music.astrolabe`: nome sem namespace resolve para `minecraft:`; mesmo assim escrever `minecraft:music/game/end/boss`.
- O som de página do Diário continua vanilla (decisão da spec).

### F. Música do chefe (cliente)
- Servidor: `bossEvent.setPlayBossMusic(true)` na criação. A flag já viaja no pacote da barra (`FLAG_MUSIC`).
- `client/mixin/MinecraftMusicMixin` em `Minecraft.getSituationalMusic`, `@Inject(HEAD, cancellable)`: se
  `screen == null || screen.getBackgroundMusic() == null`, `player != null`, dimensão ≠ End e
  `gui.getBossOverlay().shouldPlayMusic()` → `cir.setReturnValue(FronteiraMusic.ASTROLABE)`.
  `FronteiraMusic.ASTROLABE = new Music(ModSounds.MUSIC_ASTROLABE, 0, 0, true)` (estático, criado uma vez).
- Parar ao fim da luta: `ClientTickEvents.END_CLIENT_TICK` → se `musicManager.isPlayingMusic(ASTROLABE)` e a barra não
  pede música, `musicManager.stopPlaying(ASTROLABE)` (a música de jogo vanilla não substitui a atual sozinha).

### G. Roadmap
- 0011 marcada como entregue (→ v0.1); seção "Backlog v0.2" com os itens fora do escopo da spec.

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência (classe/arquivo/decisão) |
|---|---|---|
| Jogador guiado | Núcleo + mensagem para cada participante; Diário aponta outros Observatórios; aba mostra o caminho e sinaliza segredos; legendas em todo som do mod; música marca a luta | `Astrolabe.die`, lang, `advancement/fronteira/*`, `sounds.json` |
| Servidor autoridade | Entrega, escala, gatilho e sons no servidor; nenhum pacote novo; cliente só escolhe a música a partir da flag vanilla | `Astrolabe`, `JournalProgressTrigger`, `MinecraftMusicMixin` |
| Preparado para classes | Nenhum número do jogador muda; escala do chefe por `AttributeModifier` | `Astrolabe.updateHealthScale` |
| Performance | Participantes: 1 `HashSet.add` por entrada na arena (20 ticks); escala só quando a contagem cresce; gatilho só em eventos; mixin O(1): o `@Inject` cancelável cria um `CallbackInfoReturnable` por tick do cliente (custo do Mixin, desprezível) e o `values()` do overlay só itera quando há barra, ou seja, só em luta; stop de música = 1 checagem por tick do cliente | ver design A–F |
| Data-driven/i18n | Advancements e condições em JSON; sons em `sounds.json`; textos em lang; números em `AstrolabeTuning` | arquivos listados abaixo |

## Verificação de premissas
| API (26.1.2) | Conferido em |
|---|---|
| `SimpleCriterionTrigger<T>` + `SimpleInstance.player()`; `codec()`; `trigger(player, Predicate)` | `advancements/criterion/SimpleCriterionTrigger.java`, `PlayerTrigger.java:13-25` |
| `BuiltInRegistries.TRIGGER_TYPES` (registro de gatilhos) | `BuiltInRegistries.java:290` |
| Ouvintes de advancement registrados na construção de `PlayerAdvancements` (vale no `JOIN`) | `PlayerAdvancements.java:63-73` |
| `DisplayInfo`: `icon` (`{"id"}`), `title`, `description`, `background` (textura sem `textures/`/`.png`), `frame`, `hidden` | `DisplayInfo.java:14-20`; `story/root.json` vanilla |
| `player_killed_entity` com `entity_properties` | `end/kill_dragon.json` vanilla |
| `AttributeInstance.addTransientModifier` / `removeModifier(Identifier)`; `Operation.ADD_MULTIPLIED_BASE` | `AttributeInstance.java:90`, `AttributeModifier.java:40` |
| `Entity.spawnAtLocation(ServerLevel, ItemStack)` | `Entity.java:2128` |
| `SoundEvent.createVariableRangeEvent`; `Registry.registerForHolder` | `SoundEvent.java:38`, `Registry.java:119-124` |
| `BossEvent.setPlayBossMusic`; flag sincronizada | `BossEvent.java:76`; `ClientboundBossEventPacket.java:18,72,127` |
| `Minecraft.getSituationalMusic` (só toca música de chefe no End); `gui`, `screen`, `player` públicos | `Minecraft.java:2676-2694, 314, 363, 378` |
| `MusicManager.isPlayingMusic(Music)` / `stopPlaying(Music)`; música de jogo não substitui a atual | `MusicManager.java:89-94, 137`, `canReplace` |
| `Music(Holder<SoundEvent>, int, int, boolean)` | `sounds/Music.java:8` |
| `sounds.json` com `"type": "event"`; volume e tom do nosso JSON **multiplicam** os do evento vanilla | `Sound.java:95-97`; `SoundManager.java:291-316` (`MultipliedFloats`) |
| `level.getPlayerByUUID(UUID)` | `EntityGetter.java:113` |
| `AttributeInstance.removeModifier(Identifier)` | `AttributeInstance.java:120` |

## Arquivos (criar/alterar)
### comum (`src/main`)
- criar `registry/ModSounds.java`, `registry/ModCriteria.java`, `journal/JournalProgressTrigger.java`, `journal/JournalPath.java`
- alterar `Fronteira.java` (init de `ModSounds`, `ModCriteria`), `journal/JournalService.java` (disparos + JOIN)
- alterar `entity/astrolabe/Astrolabe.java` (participantes, núcleo, escala, música, sons), `AstrolabeTuning.java`, `AstrolabeCombat.java` (sons)
- alterar sons em `StoneSentinel.java`, `ai/SentinelChargeGoal.java`, `ability/DashAbility.java`, `ability/ParryAbility.java`,
  `combat/ParryService.java`, `item/CleftBladeItem.java`, `block/MuralPedestalBlock.java`, `block/TrueMuralBlock.java`,
  `block/entity/LunarSealBlockEntity.java`, `world/StarCompassService.java`
### cliente (`src/client`)
- criar `client/mixin/MinecraftMusicMixin.java`, `client/sound/FronteiraMusic.java` (constante + tick de parada)
- alterar `fronteira.client.mixins.json`, `FronteiraClient.java`
### recursos
- criar `assets/fronteira/sounds.json`, `data/fronteira/advancement/fronteira/**` (11 arquivos)
- alterar `loot_table/entities/astrolabe.json`, `lang/pt_br.json`, `lang/en_us.json`
- alterar `specs/system/roadmap.md`

## Ordem de execução
1. Balanceamento + escala (só `Astrolabe`/`Tuning`) → build.
2. Núcleo por lutador + loot + lang → build.
3. `ModCriteria` + gatilho + `JournalPath` + disparos → advancements JSON + lang → build.
4. `ModSounds` + `sounds.json` + troca dos `SoundEvents.*` + legendas → build.
5. Música: flag na barra, mixin, parada no tick → build.
6. Roadmap; `runClient` com o roteiro abaixo; `runServer` sobe.

## Como testar no jogo
1. **Escala:** abrir LAN com 2 jogadores (ou `runClient` ×2), entrar na arena: barra cheia, `/data get entity @e[type=fronteira:astrolabe,limit=1] Health` ≈ 390. Sozinho: 260.
2. **Núcleo por lutador:** vencer com 2 jogadores → cada um recebe 1 Núcleo e a mensagem; um que morreu e voltou a pé
   também recebe. `/kill @e[type=fronteira:astrolabe]` sozinho fora da luta → 1 Núcleo no chão.
3. **Advancements:** mundo novo: a aba existe ao abrir L; seguir o caminho e ver o toast de cada etapa. Mundo antigo
   (save do teste da 0010): ao entrar, a aba já mostra o progresso atual (sem toasts). `/advancement revoke @s
   everything` + relog → volta tudo pelo JOIN. Astrolábio antigo: `/data get` mostra vida máxima 260.
   Ato 2 + vencer outro Astrolábio → objetivo continua no Ato 2.
4. **Sons:** ligar legendas; ouvir cada ataque do Astrolábio e do Vigia, dash, parry, Lâmina, pedestal, selo, mural, Bússola.
5. **Música:** despertar o Astrolábio → música do chefe; sair da arena até resetar → para; vencer → para.
6. `runServer` sobe sem crash (mixin é só cliente).

## Riscos / rollback
- **Tom dobrado:** sons de voz (`getHurtSound`/`getDeathSound`/`getAmbientSound`) já recebem `getVoicePitch()` do mob;
  para eles o JSON fica com tom 1,0 e a sobrescrita de `getVoicePitch` continua. Só os `playSound` explícitos movem o
  tom para o JSON.
- **Mixin em `getSituationalMusic`**: barra de chefe de outro mod com música fora do End tocaria a nossa. Aceitável.
- **Recuperação no login** sem toasts; `goal`/`challenge` anunciam no chat do servidor uma vez.
- Rollback: cada bloco (A–F) é um commit; reverter um não quebra os outros.
