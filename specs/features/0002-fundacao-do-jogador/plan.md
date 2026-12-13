# Plano — [0002] Fundação do jogador

## Design técnico

### Atributos (`registry/ModAttributes`)
- `Registry.registerForHolder(BuiltInRegistries.ATTRIBUTE, id, new RangedAttribute(...).setSyncable(true))`
  - `max_stamina`: padrão 100, 1..1024
  - `stamina_regen`: padrão 20 (por segundo), 0..1024
- Adicionados ao jogador por `FabricDefaultAttributeRegistry.MODIFY` → `ctx.modify(EntityType.PLAYER, (type, builder) -> builder.add(...))`.
  Sem mixin.

### Estado do jogador (`player/`)
Dois attachments, separando dado **quente** de dado **frio**:

| Attachment | Tipo | Persistente | Sync | Pós-morte |
|---|---|---|---|---|
| `fronteira:stamina` | `Float` | sim (`persistent(Codec.FLOAT)`) | `ByteBufCodecs.FLOAT`, `targetOnly()` | não (volta cheia) |
| `fronteira:regen_resume_tick` | `Integer` | não | não | não |
| `fronteira:player_data` | record `PlayerData(Identifier vocation)` | sim (RecordCodecBuilder + `Identifier.CODEC`) | não (por enquanto) | sim (`copyOnDeath`) |

Ausência de `fronteira:stamina` = estamina cheia (evita escrever/sincronizar para quem nunca usou).
`stamina` **não tem initializer**; leitura sempre por `getAttachedOrElse(type, max)` (nunca `getAttachedOrCreate`,
que criaria e sincronizaria o valor para todo jogador).

### `StaminaService` (servidor)
- `get(player)`, `max(player)` (lê atributo), `trySpend(player, amount) → boolean`, `set(player, value)` (clamp 0..max).
- **Criativo/espectador:** `trySpend` retorna `true` sem gastar (igual à fome).
- `trySpend` grava `regen_resume_tick = server.getTickCount() + 20` (escrito **só** aqui).
- `tick(server)` via `ServerTickEvents.END_SERVER_TICK`, executa só quando `server.getTickCount() % 5 == 0`:
  para cada jogador **com** attachment `stamina`: se estamina > máx (máximo caiu), limita; senão, se
  `tickCount ≥ regen_resume_tick`, soma `regen * 0.25`. Ao chegar no máximo, **remove** o attachment e o
  `regen_resume_tick` (volta ao "cheio implícito"). Jogadores cheios custam só um `getAttached` nulo.
- `setAttached` só é chamado quando o valor efetivamente muda (a Fabric também ignora valor igual via `Objects.equals`).
- **Aumentar o máximo:** quem está cheio continua cheio (cheio implícito); quem não está recupera até o novo máximo.

### Habilidades (`ability/`)
- `interface Ability { float staminaCost(ServerPlayer p); int cooldownTicks(ServerPlayer p); boolean canUse(ServerPlayer p); void execute(ServerPlayer p); }`
  Custo/cooldown recebem o jogador para que atributos/vocação possam alterá-los no futuro.
- Registro `fronteira:ability` via `FabricRegistryBuilder.create(ResourceKey<Registry<Ability>>).buildAndRegister()`.
- `AbilityService.tryUse(player, ability)`: checa cooldown → `canUse` → `StaminaService.trySpend` → `execute` → grava cooldown.
  Cooldowns em attachment não persistente `fronteira:ability_cooldowns` (mapa id→tick de fim), criado só quando usado.
  **Decisão consciente:** cooldowns zeram ao sair/entrar no mundo (são curtos; persistir não vale o custo agora).

### HUD (`client/hud/StaminaHud`)
- Registrado no `FronteiraClient.onInitializeClient` (o registro de alturas congela no `CLIENT_STARTED`).
- `HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR, id, StaminaHud::extractRenderState)`.
- Altura **dinâmica** com `HudStatusBarHeightRegistry.addRight(id, player -> visível ? altura : 0)`
  (`StatusBarHeightProvider.getStatusBarHeight(Player)`), para as bolhas de ar não flutuarem sobre uma barra invisível.
  O y do desenho vem de `HudStatusBarHeightRegistry.getHeight(id)`.
- Desenho: `GuiGraphicsExtractor.fill` (fundo + preenchimento), 81×3 px alinhado à barra de fome.
- Valor real: `getAttachedOrElse(STAMINA, max)` (ausente = cheio); fração limitada a [0,1].
- Interpolação: `displayed` aproxima do valor real com lerp baseado em `deltaTracker.getRealtimeDeltaTicks()`
  (independente de FPS). Campos primitivos (`float`), sem alocação por frame.
- Visibilidade: timer `float` de 40 ticks após encher; não desenha em criativo/espectador.

### Comando de teste (`command/FronteiraCommands`)
- `CommandRegistrationCallback.EVENT` `(dispatcher, buildContext, selection)` → `/fronteira stamina spend <n>` e
  `/fronteira stamina set <n>` com `FloatArgumentType.floatArg(0)`.
- Permissão: `.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))` (API do 26.1; `hasPermission(int)` não existe mais).
- `spend` passa por `StaminaService.trySpend` (mesmo caminho das habilidades).

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência |
|---|---|---|
| Jogador guiado | Barra no lugar das barras de status, só quando relevante | `StaminaHud` + spec (dicas na 0004) |
| Servidor autoridade | Só `StaminaService`/`AbilityService` (servidor) escrevem; cliente lê attachment | sync `targetOnly`, nenhum payload C2S |
| Preparado para classes | Máximo/regen são atributos; `Ability` recebe o jogador; vocação no `PlayerData` | `ModAttributes`, `Ability`, `PlayerData` |
| Performance | Tick a cada 5, O(jogadores); sync só na mudança; remoção quando cheia; HUD sem alocação por frame. Cada mudança de estamina aloca um pacote pequeno (~4/s por jogador **só enquanto recupera**): custo desprezível | `StaminaService.tick`, `StaminaHud` |
| Data-driven/i18n | Chaves `attribute.name.fronteira.*` e `commands.fronteira.*` | `lang/pt_br.json`, `lang/en_us.json` |

## Verificação de premissas (26.1.2, confirmadas nas fontes)
- ✅ `Registry.registerForHolder` + `RangedAttribute(...).setSyncable(true)` — `Attributes.java:105`.
- ✅ `FabricDefaultAttributeRegistry.MODIFY` / `ModifyContext.modify(EntityType, ModifyConsumer)` — javap fabric-object-builder-api-v1 23.1.1.
- ✅ `AttachmentRegistry.create(id, builder -> builder.persistent().syncWith(StreamCodec, AttachmentSyncPredicate.targetOnly()).copyOnDeath().initializer())` — javap fabric-data-attachment-api-v1 2.2.10.
- ✅ `AttachmentTarget.getAttached/setAttached/removeAttached`-like (`setAttached(type, null)` remove) — javap.
- ✅ `ServerTickEvents.END_SERVER_TICK` — fabric-lifecycle-events-v1.
- ✅ `HudElementRegistry.attachElementAfter`, `HudElement.extractRenderState(GuiGraphicsExtractor, DeltaTracker)`, `VanillaHudElements.FOOD_BAR`, `HudStatusBarHeightRegistry.addRight` — javap fabric-rendering-v1 23.3.1.
- ✅ `GuiGraphicsExtractor.fill(int,int,int,int,int)`, `guiWidth()/guiHeight()` — `GuiGraphicsExtractor.java:139,192`.
- ✅ `FabricRegistryBuilder.create(ResourceKey)` — javap fabric-registry-sync-v0.
- ✅ `StatusBarHeightProvider.getStatusBarHeight(Player)`; `CommandRegistrationCallback.register(CommandDispatcher, CommandBuildContext, Commands.CommandSelection)`; `Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)` (`AttributeCommand.java:45`) — confirmados pela crítica.
- ✅ `removeAttached(type)` sincroniza a remoção; `setAttached` com valor igual não envia pacote; attachments sobrevivem à troca de dimensão — confirmados pela crítica.

## Arquivos
### comum (`src/main/java/dev/fronteira/`)
- `Fronteira.java` (chama os `init()`)
- `registry/ModAttributes.java`
- `player/ModAttachments.java`, `player/PlayerData.java`, `player/StaminaService.java`
- `ability/Ability.java`, `ability/ModAbilities.java` (registro), `ability/AbilityService.java`
- `command/FronteiraCommands.java`
### cliente (`src/client/java/dev/fronteira/client/`)
- `FronteiraClient.java`, `hud/StaminaHud.java`
### recursos
- `assets/fronteira/lang/pt_br.json`, `en_us.json`

## Ordem de execução
atributos → attachments/PlayerData → StaminaService (+ tick) → habilidades → comando → HUD → lang → teste no jogo.

## Como testar no jogo
1. `runClient`, mundo criativo com cheats → mudar para sobrevivência.
2. `/fronteira stamina spend 40` → barra aparece em 60%, espera 1 s, recupera até 100% em ~2 s, some após ~2 s.
3. `/attribute @s fronteira:max_stamina base set 50` com estamina cheia → nada aparece; gastar 10 → barra em 80%.
4. Gastar, sair e entrar no mundo → valor mantido. Gastar e morrer → volta cheia.
5. `runServer` sobe sem crash (separação cliente/servidor).

## Riscos / rollback
- Tudo novo e isolado; rollback = reverter a branch.
