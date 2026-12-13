# Tarefas — [0011] Polimento (fecha a v0.1)

> Primeira tarefa: criar a branch `feat/0011-polimento` a partir de `staging`.

## Comum / servidor
- [x] Branch `feat/0011-polimento` a partir de `staging` — `git branch --show-current` confere
- [x] **Balanceamento:** `AstrolabeTuning` vida 260, `EXPOSED_TICKS {50,50,35}`, `HEALTH_PER_EXTRA_FIGHTER 0.5`,
      `MAX_SCALED_FIGHTERS 4` — compila — invariante: dados
- [x] **Escala:** `Astrolabe.updateHealthScale()` com modificador transitório `ADD_MULTIPLIED_BASE`; chamado em `wake`
      e no `slowCheck` acordado; só cresce, mantém a porcentagem; `resetToSleep` remove e cura — 1 jogador: 260;
      2 jogadores: 390 e barra cheia; reset volta a 260 — invariante: classes (modificador), performance (só quando a
      contagem cresce). `resetToSleep` remove o modificador **antes** de curar; `readAdditionalSaveData` reescreve o
      `base_value` para 260 (Astrolábios de mundos antigos)
- [x] **Participantes:** `Set<UUID>` preenchido em `wake` e quando alguém entra em `fighters` acordado; limpo em
      `resetToSleep`/`onRemoval` — sem alocação por tick além do `add` (20 ticks) — invariante: performance
- [x] **Núcleo por lutador:** `die()` com guarda contra repetição; entrega Núcleo + mensagem + remove cicatriz para
      cada participante no mesmo nível (não espectador); objetivo só avança se `!JournalPath.reached(atual, DEFEATED)`;
      Lente Orbital continua no laço de `fighters` antes de tirar a cicatriz; ninguém recebeu → `spawnAtLocation` —
      2 jogadores = 2 Núcleos; `/kill` sem ninguém = 1 no chão; quem está no Ato 2 não volta etapa — invariante: servidor, guiado
- [x] `loot_table/entities/astrolabe.json` sem o pool do Núcleo — só Fragmentos caem — invariante: dados
- [x] **Gatilho:** `JournalPath` (ordem do caminho), `JournalProgressTrigger` (condições `objective`/`entry`),
      `ModCriteria` registrando em `TRIGGER_TYPES`; `Fronteira.java` chama `ModCriteria.init()` — compila; advancement com
      `"trigger": "fronteira:journal_progress"` carrega sem erro no log — invariante: dados
- [x] `JournalService`: dispara o gatilho ao mudar objetivo, ao liberar anotação e no `JOIN` — `/advancement revoke @s
      everything` + relog devolve o progresso — invariante: servidor, performance (só eventos)
- [x] **Sons:** `ModSounds` (eventos + `MUSIC_ASTROLABE` como `Holder`); `Fronteira.java` chama `ModSounds.init()`;
      todos os `SoundEvents.*` listados no plano trocados (tom → JSON, volume fica), exceto a página do Diário —
      `grep SoundEvents src/main` só mostra `BOOK_PAGE_TURN` — invariante: dados
- [x] **Música (servidor):** `bossEvent.setPlayBossMusic(true)` — flag chega ao cliente — invariante: servidor

## Cliente
- [x] `FronteiraMusic.ASTROLABE` (estático) + `MinecraftMusicMixin` em `getSituationalMusic` (HEAD, cancelável, fora do
      End, sem música de tela, barra pedindo música) + registro no `fronteira.client.mixins.json` — música troca ao
      despertar — invariante: performance (O(1), sem `new`)
- [x] `END_CLIENT_TICK` em `FronteiraClient`: para `ASTROLABE` quando a barra não pede mais música — vitória e reset
      param a música

## Recursos
- [x] `assets/fronteira/sounds.json` com todos os eventos (`type: event` + tom + legenda) e `music.astrolabe`
      (`minecraft:music/game/end/boss`, `stream: true`, tom 0,85); nenhum tom final abaixo de 0,5 — sem aviso de "Invalid sounds.json"/"Missing sound" no log
- [x] 11 advancements em `data/fronteira/advancement/fronteira/` conforme a tabela do plano (raiz com fundo
      `fronteira:block/sealed_stone` e `requirements` em OU, `parent` com id completo `fronteira:fronteira/...`,
      `true_page` escondido, desafios com `challenge`, `announce_to_chat: false` nos `task`) — aba aparece com 3 ramos
- [x] Lang `pt_br` + `en_us`: títulos/descrições dos advancements, `subtitles.fronteira.*`,
      `entity.fronteira.astrolabe.core_received`, linha nova no `act1.astrolabe_defeated.body` — nenhuma chave crua no jogo
- [x] `specs/system/roadmap.md`: 0011 entregue → v0.1; seção Backlog v0.2 — tabela atualizada

## Validação final (Definition of Done)
- [x] `./gradlew build` verde, sem novos warnings relevantes
- [x] `./gradlew runClient`: dados carregam sem erro, mundo antigo recupera os advancements e o Augusto jogou o roteiro "Como testar no jogo" do plano (escala, núcleo, advancements em mundo novo e antigo,
      sons com legenda, música)
- [x] `./gradlew runServer` sobe sem crash (mixin só no cliente; para no EULA)
- [x] Textos com tradução `pt_br` e `en_us`
- [x] Sem lógica pesada por tick/frame (invariante de performance revisada)
