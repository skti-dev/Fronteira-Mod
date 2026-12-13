# Tarefas — [0003] Diário do Caçador (v1)

- [x] Criar a branch `feat/0003-diario-do-cacador` (a partir de `feat/0002-fundacao-do-jogador`, que ainda não está na `main`)

## Comum / servidor
- [x] `PlayerData`: campos `journalGiven`, `objective`, `entries` (imutável, `List.copyOf`) com padrões e `optionalFieldOf`; métodos `with*`; `STREAM_CODEC` com `list(1024)` — invariante: dados/classes
- [x] `player_data` sincronizado com `targetOnly()` — invariante: servidor/performance
- [x] `JournalService`: setObjective/unlockEntry (sem notificação repetida, limite 1024), notificação action bar + som via `ClientboundSoundPacket` só para o jogador — invariante: guiado/servidor
- [x] `giveJournalIfNeeded` no `ServerPlayerEvents.JOIN`: inventário ou `drop`, boas-vindas no **chat** — invariante: guiado
- [x] `ModItems` + `HunterJournalItem` (`use` → `SUCCESS` nos dois lados; tooltip "clique direito") + `JournalClientBridge` + aba criativa — invariante: servidor/guiado
- [x] Comando `/fronteira journal objective|unlock <id>` com `IdentifierArgument` — invariante: dados

## Cliente
- [x] `JournalScreens`: páginas (cabeçalho + objetivo, anotações mais recentes primeiro) montadas só ao abrir, `translatableWithFallback`; abre `BookViewScreen` — invariante: performance/guiado
- [x] `FronteiraClient` liga o `JournalClientBridge` à tela

## Recursos
- [x] Item: `items/`, `models/item/`, textura 16×16 gerada por script — invariante: dados
- [x] Receita shapeless e advancement `recipes/misc/` (esqueletos da critique.md) — invariante: guiado
- [x] Lang `pt_br`/`en_us` (chaves via `toLanguageKey`, corpo ≤ ~200 caracteres): item, tooltip, cabeçalho, objetivo, anotação `intro`, mensagens — invariante: dados

## Validação final (Definition of Done)
- [x] `./gradlew build` verde
- [x] `./gradlew runClient`: roteiro do plan.md, incluindo morrer e abrir o diário depois
- [x] `./gradlew runServer` sobe sem crash
- [x] Textos com tradução `pt_br` e `en_us`
- [x] Nada roda por tick
