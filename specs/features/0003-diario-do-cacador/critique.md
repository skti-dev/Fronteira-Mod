# Crítica — [0003] Diário do Caçador (v1)

- Confiança: **alta** (premissas conferidas no código decompilado 26.1.2, JSON do jar e javap da Fabric API 0.155.3)
- Veredito: **GO com ajustes** (nenhuma invariante quebrada por design; 2 premissas ⚠️ estavam erradas/incompletas)

## Achados
1. **`playNotifySound` não existe no 26.1** (grep vazio em `.mc-sources`). E `player.playSound(...)` NÃO serve: `Player.java:396` chama
   `level().playSound(this, ...)`, que no servidor **exclui o próprio jogador** — ele seria o único a não ouvir.
   Ajuste: `player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BOOK_PAGE_TURN),
   SoundSource.PLAYERS, x, y, z, 1f, 1f, player.getRandom().nextLong()))` — construtor em `ClientboundSoundPacket.java:25`, padrão de `Raid.java:510`
   (`BOOK_PAGE_TURN` é `SoundEvent`, não `Holder`, por isso o `wrapAsHolder`).
2. **`IdentifierArgument` confirmado**: `net.minecraft.commands.arguments.IdentifierArgument.id()` / `getId(ctx, name)` (`IdentifierArgument.java:15,19`). ✅
3. **Mensagem de boas-vindas pode sumir**: action bar dura 60 ticks (`Gui.java:1187`) e o `Gui` tica mesmo com tela aberta (`Minecraft.java:1868`);
   `JOIN` dispara no RETURN de `placeNewPlayer` (mixin da Fabric), ainda com a tela de carregamento — em PC modesto o jogador não vê a instrução (invariante 1).
   Ajuste: boas-vindas no **chat** (`sendSystemMessage(c)` sem overlay, persiste) além da action bar; tooltip do item repete "botão direito para abrir".
4. **Página corta texto em silêncio**: `BookViewScreen.java:180,191` → largura 114 px, no máx. 14 linhas (128/9); excedente não pagina.
   Com título + linha em branco sobram ~11 linhas (~200 caracteres em pt_br). Ajuste: limite prático **≤200** no corpo e conferir pt_br no jogo.
   Estilo: `mergeStyles` só aplica preto/sem sombra como *fallback* da raiz; filhos com `withStyle(BOLD)`/cor mantêm o estilo. `\n` do lang quebra linha. ✅
5. **`ByteBufCodecs.list(64)` derruba o jogador** se passar de 64 anotações: `writeCount` lança `EncoderException` (`ByteBufCodecs.java:399`), e o
   `Codec` persistente não tem limite. Ajuste: limite maior (ex. 1024) ou `ByteBufCodecs.list()` + validação em `unlockEntry`.
6. **Igualdade/persistência**: `setAttached` só marca *dirty* e sincroniza se `!Objects.equals(old,new)` (javap `AttachmentTargetsMixin.setAttached`, bytecode 95–150).
   Record + `List.equals` funciona, mas mutar a lista no lugar = nem salva nem sincroniza. Ajuste: construtor compacto com `entries = List.copyOf(entries)`.
   `copyOnDeath`+`syncWith` juntos ok (Fabric registra `AFTER_RESPAWN` em `AttachmentEntrypoint`). Anexos são lidos em `Entity.load` antes do `JOIN` → `journalGiven` é confiável. ✅
7. **Item.use no cliente**: `MultiPlayerGameMode.useItem` (l.383) chama `use` no cliente e **sempre** manda `ServerboundUseItemPacket`; o servidor roda `use` com
   `isClientSide()==false` → sem abertura dupla. `InteractionResult.SUCCESS` ainda existe (`InteractionResult.java:11`). Ajuste: devolver `SUCCESS` nos **dois** lados,
   como `WrittenBookItem.java:19` (o plano só define o ramo do cliente).
8. **`BookViewScreen` sem item**: construtor público `(BookAccess)` (l.61) e `BookAccess(List<Component>)` (l.291) não dependem de `ItemStack`. ✅ No cliente, ler com
   `getAttachedOrElse(PLAYER_DATA, PlayerData.DEFAULT)` (não `getAttachedOrCreate`).
9. **Chave de lang ambígua**: `journal.fronteira.objective.<id>` com id `fronteira:act1/find_ruins` não é definida. Ajuste: `id.toLanguageKey("journal.objective")`
   → `journal.objective.fronteira.act1/find_ruins` (`Identifier.java:171`), idem `journal.entry.<ns>.<path>.title/.body`; usar `Component.translatableWithFallback`
   para ids de teste do comando. Falta chave do cabeçalho "Objetivo atual".
10. **Aba criativa**: pacote é `net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)`
    (`CreativeModeTabs.java:81`), callback `output.accept(ModItems.HUNTER_JOURNAL)`. ✅ Item model/texture conferidos com `writable_book`.
11. **Itens faltando nas tasks**: tooltip (`appendHoverText(ItemStack, TooltipContext, TooltipDisplay, Consumer<Component>, TooltipFlag)`, `Item.java:322`);
    injeção do `JournalClientBridge` no `FronteiraClient`; inventário cheio → `player.drop(stack, false)` (`Player.java:581`). Teste extra: morrer e abrir o diário.

## JSON verificados (26.1.2, copiados de `data/minecraft/recipe/writable_book.json` e `advancement/recipes/misc/writable_book.json`)
`data/fronteira/recipe/hunter_journal.json`:
```json
{ "type": "minecraft:crafting_shapeless", "category": "misc",
  "ingredients": ["minecraft:book", "minecraft:compass"],
  "result": { "id": "fronteira:hunter_journal" } }
```
`data/fronteira/advancement/recipes/misc/hunter_journal.json`:
```json
{ "parent": "minecraft:recipes/root",
  "criteria": {
    "has_book": { "trigger": "minecraft:inventory_changed", "conditions": { "items": [ { "items": "minecraft:book" } ] } },
    "has_the_recipe": { "trigger": "minecraft:recipe_unlocked", "conditions": { "recipe": "fronteira:hunter_journal" } } },
  "requirements": [ ["has_the_recipe", "has_book"] ],
  "rewards": { "recipes": ["fronteira:hunter_journal"] } }
```
Item: `items/hunter_journal.json` = `{"model":{"type":"minecraft:model","model":"fronteira:item/hunter_journal"}}`; modelo `{"parent":"minecraft:item/generated","textures":{"layer0":"fronteira:item/hunter_journal"}}`.

## Invariantes
Guiado: ok após ajuste 3. Servidor: ok (nenhum pacote C→S; só `JournalService` grava). Classes: ok. Performance: ok (sem tick; sync por equals). Dados/i18n: ok após ajuste 9.
