# Plano — [0003] Diário do Caçador (v1)

## Design técnico

### Estado (`player/PlayerData`)
Record imutável, ganha campos (com padrões para mundos antigos via `optionalFieldOf`):
```
PlayerData(Identifier vocation, boolean journalGiven, Identifier objective, List<Identifier> entries)
```
- Padrão: `adventurer`, `false`, `fronteira:act1/find_ruins`, `[fronteira:intro]`.
- Métodos `withJournalGiven()`, `withObjective(id)`, `withEntry(id)` devolvem cópias (a Fabric detecta mudança por `equals`).
- Attachment `player_data` passa a ter `syncWith(STREAM_CODEC, targetOnly())`.
  `STREAM_CODEC` = `StreamCodec.composite` (4 campos) com `Identifier.STREAM_CODEC`, `ByteBufCodecs.BOOL` e
  `Identifier.STREAM_CODEC.apply(ByteBufCodecs.list(64))`.

### `journal/JournalService` (servidor)
- `setObjective(player, id)`: se diferente, grava e notifica.
- `unlockEntry(player, id)`: se ainda não tem, grava e notifica.
- `giveJournalIfNeeded(player)`: se `!journalGiven`, dá o item (`Inventory.add`, senão dropa no chão), marca e
  envia a mensagem de boas-vindas.
- Notificação: `player.sendSystemMessage(Component.translatable("journal.fronteira.updated"), true)` (action bar) +
  `playNotifySound(SoundEvents.BOOK_PAGE_TURN, ...)` só para o jogador.
- Gatilho do primeiro login: `ServerPlayerEvents.JOIN` → `giveJournalIfNeeded`.

### Item (`item/HunterJournalItem`, `registry/ModItems`)
- Registro como no vanilla: `ResourceKey<Item>`, `new Item.Properties().setId(key).stacksTo(1)`, `Registry.register(BuiltInRegistries.ITEM, key, item)`.
- `use(level, player, hand)`: se `level.isClientSide()`, chama `JournalClientBridge.open()` e retorna `InteractionResult.SUCCESS`.
- `JournalClientBridge` (comum) guarda um `Runnable` estático, no-op por padrão; o cliente injeta a abertura da tela.
  Assim o item não referencia classe de cliente (servidor dedicado continua seguro).
- Aba criativa: `CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)`.

### Tela (`client/journal/JournalScreens`)
- Monta `List<Component>` só ao abrir: página do objetivo (título + texto) + uma página por anotação (mais recente primeiro).
- Abre `new BookViewScreen(new BookViewScreen.BookAccess(pages))` via `Minecraft.getInstance().setScreen`.

### Recursos
- `assets/fronteira/items/hunter_journal.json` → `models/item/hunter_journal.json` (parent `item/generated`) → `textures/item/hunter_journal.png`.
- `data/fronteira/recipe/hunter_journal.json` (shapeless: livro + bússola).
- `data/fronteira/advancement/recipes/hunter_journal.json` (libera receita ao ter livro).
- Lang: nome do item, tooltip, objetivo, anotação `intro`, mensagens.

### Comando
- `/fronteira journal objective <id>` e `/fronteira journal unlock <id>` (`IdentifierArgument`), operador, via `JournalService`.

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência |
|---|---|---|
| Jogador guiado | Entrega + instrução, objetivo na página 1, notificação, receita de reposição | `JournalService`, lang |
| Servidor autoridade | Só `JournalService` grava; cliente lê sync `targetOnly` | `PlayerData` sync |
| Preparado para classes | Estado frio centralizado no `PlayerData` | `PlayerData` |
| Performance | Sem tick; sync só na mudança; páginas montadas ao abrir | — |
| Data-driven/i18n | Conteúdo em lang; receita/advancement em JSON | `assets/`, `data/` |

## Verificação de premissas (26.1.2)
- ✅ `Item.Properties.setId(ResourceKey)` + `Registry.register(BuiltInRegistries.ITEM, ...)` — `Items.java:2363`.
- ✅ `Item.use(Level, Player, InteractionHand) → InteractionResult` — `Item.java:187`.
- ✅ `BookViewScreen(BookViewScreen.BookAccess)`, `record BookAccess(List<Component> pages)` — `BookViewScreen.java:61,291`.
- ✅ `SoundEvents.BOOK_PAGE_TURN` — `SoundEvents.java:216`.
- ✅ `ServerPlayer.sendSystemMessage(Component, boolean overlay)` — `ServerPlayer.java:1776`.
- ✅ `CreativeModeTabEvents.modifyOutputEvent(ResourceKey)`, `CreativeModeTabs.TOOLS_AND_UTILITIES`.
- ✅ Formato de item: `items/<id>.json` com `{"model":{"type":"minecraft:model","model":...}}` — conferido no jar do cliente.
- ✅ `Identifier.STREAM_CODEC`, `ByteBufCodecs.BOOL`, `ByteBufCodecs.list(int)`, `StreamCodec.composite` de 4 campos.
- ✅ `ServerPlayerEvents.JOIN` — fabric-entity-events-v1.
- ⚠️ Formato JSON de receita shapeless e advancement de receita no 26.1: copiar de um vanilla equivalente no jar.
- ⚠️ `playNotifySound` e `IdentifierArgument` no 26.1: confirmar na implementação.

## Arquivos
### comum
`player/PlayerData.java` (alterar), `player/ModAttachments.java` (sync do player_data), `journal/JournalService.java`,
`journal/JournalClientBridge.java`, `item/HunterJournalItem.java`, `registry/ModItems.java`, `command/FronteiraCommands.java` (alterar), `Fronteira.java`.
### cliente
`client/journal/JournalScreens.java`, `FronteiraClient.java`.
### recursos
items/models/textura, receita, advancement, lang.

## Ordem de execução
PlayerData + sync → JournalService + JOIN → item + bridge + aba → tela → recursos → comando → teste.

## Como testar no jogo
1. Mundo novo (sobrevivência, cheats): diário no inventário + mensagem na action bar.
2. Abrir: página 1 com "Procure ruínas...", página 2 com a anotação de introdução.
3. `/fronteira journal objective fronteira:test` → "Diário atualizado" + som; repetir o mesmo id → nada.
4. `/fronteira journal unlock fronteira:test_entry` → notificação; nova página aparece primeiro.
5. Morrer e relogar → não recebe outro diário; progresso mantido.
6. Jogar o diário fora, pegar um livro → receita aparece; craftar com bússola → mesmo conteúdo.
7. `runServer` sobe sem crash.

## Ajustes da crítica (incorporados; ver critique.md)
1. **Som só para o jogador:** `playNotifySound` não existe no 26.1 e `player.playSound` no servidor toca para todos **menos** ele.
   Usar `player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BOOK_PAGE_TURN), SoundSource.PLAYERS, x, y, z, 1f, 1f, seed))` (padrão do vanilla em `Raid.java:510`).
2. **Boas-vindas não pode se perder:** a action bar dura ~3 s e pode expirar atrás da tela de carregamento.
   Boas-vindas vai para o **chat**; atualizações continuam na action bar + som. Tooltip do item: "Clique direito para abrir" (`appendHoverText` com `TooltipDisplay` no 26.1).
3. **Limite de anotações:** `ByteBufCodecs.list(1024)` e `unlockEntry` recusa acima do limite (evita desconectar o jogador).
4. **Página do livro:** 114 px × 14 linhas, o excesso é cortado. Corpo de cada texto ≤ ~200 caracteres.
5. **Chaves de tradução:** `id.toLanguageKey("journal.objective")` → `journal.objective.fronteira.act1.find_ruins`;
   `id.toLanguageKey("journal.entry")` + `.title`/`.body`; cabeçalho `journal.fronteira.current_objective`.
   Usar `Component.translatableWithFallback` para ids de teste sem tradução.
6. `entries` imutável (`List.copyOf` no construtor do record); cliente lê com `getAttachedOrElse(PLAYER_DATA, DEFAULT)`.
7. Inventário cheio: `player.drop(stack, false)`. `use` retorna `SUCCESS` nos dois lados (como `WrittenBookItem`).
8. Comando usa `IdentifierArgument.id()` / `IdentifierArgument.getId(ctx, name)`.
9. Receita: `data/fronteira/recipe/hunter_journal.json` (`crafting_shapeless`, `ingredients` como strings de id, `result: {"id": ...}`).
   Advancement: `data/fronteira/advancement/recipes/misc/hunter_journal.json` (parent `minecraft:recipes/root`,
   `inventory_changed` com livro + `recipe_unlocked`, `rewards.recipes`). Esqueletos exatos em critique.md.

## Riscos / rollback
Mudar o `PlayerData` altera o formato salvo: campos novos com padrão via `optionalFieldOf` mantêm mundos da 0002 válidos.
