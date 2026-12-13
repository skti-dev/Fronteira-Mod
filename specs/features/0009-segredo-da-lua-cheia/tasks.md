# Tarefas — [0009] Segredo da lua cheia

> Primeira tarefa: criar a branch `feat/0009-segredo-da-lua-cheia` a partir de `staging`.

## Comum / servidor
- [x] Branch `feat/0009-segredo-da-lua-cheia` a partir de `staging` — `git branch --show-current` confere
- [x] `ModBlocks` com os 4 blocos e itens de bloco; registro antes do `ModItems` no `Fronteira` — `/give` funciona,
      aparecem na aba Blocos funcionais; não quebram no sobrevivência — invariante: dados
- [x] `PedestalSun` + `MuralPedestalBlock` (`SUN`, `FILLED`, luz quando cheio) — `/setblock ...[sun=dusk]` mostra o
      estado certo — invariante: dados
- [x] `ModBlockEntities.LUNAR_SEAL` + `LunarSealBlockEntity` (máscara salva) — sair/voltar mantém a máscara —
      invariante: servidor
- [x] `SecretTuning` + `LunarSecret` (`isFullMoonNight`, `nightsUntilFullMoon`, ids das anotações) — sem alocação;
      Nether/End nunca contam como lua cheia — invariante: performance
- [x] Encaixe no pedestal (`useItemOn`/`useWithoutItem`): certo/errado/mão vazia/cheio, consumo, som, busca do selo nos
      chunks vizinhos só no clique — mensagens certas; criativo não consome — invariante: servidor, guiado
- [x] Selo: ticker a cada 20 ticks (anotação por proximidade, abertura com 3 + lua cheia), `useWithoutItem`, `tryOpen`
      (plano 3×3 só `sealed_stone`, núcleo por último, mensagem a ≤32) — abre de noite cheia, não abre de dia nem em
      outra fase — invariante: servidor, performance
- [x] Abertura apaga as barreiras ligadas à porta (BFS, limite 512) — depois de aberto, corredor e Cofre andáveis;
      antes, fruta do coro nunca põe o jogador dentro — invariante: servidor
- [x] `TrueMuralBlock`: com o selo fechado só diz "apagado"; aberto → página verdadeira + Pingente uma vez por jogador —
      2º clique só avisa — invariante: guiado, servidor
- [x] `ModItems.LUNAR_PENDANT` (`+5 stamina_regen` na mão secundária, `CombatTuning`) e tag `mural_fragments` —
      tooltip vanilla mostra o bônus — invariante: classes
- [x] `LunarSecretService`: aviso no chat na virada para a noite de lua cheia, só para quem sabe ou carrega fragmento e
      não resolveu; zera em `SERVER_STARTED` — chega uma vez por noite — invariante: guiado, performance
- [x] Tags `minecraft:wither_immune` e `minecraft:dragon_immune` com os 4 blocos — invariante: dados

## Cliente
- [x] `animateTick` do pedestal e do selo: partículas só em noite de lua cheia — nada de dia/outras fases
- [x] `JournalScreens`: linha da lua na anotação do segredo (esta noite / N noites / 1 noite), some depois de resolvido

## Recursos
- [x] `tools/textures/lunar_secret_0009.py` + PNGs (8 de bloco, 1 de item) — rodar o script gera os arquivos
- [x] Blockstates, modelos de bloco e de item — nenhum bloco/item roxo-e-preto no jogo
- [x] Lang `pt_br` + `en_us`: 4 blocos, Pingente (nome + tooltip), mensagens, 2 anotações, 8 fases, aviso, abertura
- [x] Greybox: arena `27×14×36` com pedestais, porta, Cofre, casca, interior em barreira; `verify()` novo; `.nbt` regenerados — script roda
      sem erro e imprime as contagens
- [x] `troca-de-nbt.md` (0007): pedestais, selo + porta 3×3, casca, mural, medidas novas da arena

## Desvios do plano (implementação)
- Os entalhes dos pedestais repetem o **desenho do próprio fragmento** (sol nascendo, estrela, lua crescente), em vez de
  "sol no alto / sol se pondo": os ícones da 0005 já eram assim, e casar o desenho é a pista mais clara. A estrutura nasce
  girada ao acaso, então "leste/sul/oeste" vale só no greybox sem rotação; o que importa é o desenho.
- Partículas sem o sorteio extra de 1/2 (2 por chamada, 3 com o fragmento): o `animateTick` já sorteia pouco.
- Luzes do Cofre ficam por dentro (nos cantos), não no piso: um bloco quebrável na casca abriria um caminho por baixo.
- Teste do Augusto (2026-11-19): o selo não recebia o pedestal do Zênite (24,02 blocos, raio era 24) → raio 32, o script
  confere a distância, e clicar num pedestal cheio reavisa o selo. Pedido no teste: linha curta do segredo e da lua na
  página 1 do Diário, e aviso na hora ao descobrir o segredo numa noite de lua cheia (quem não carrega fragmento).

## Validação final (Definition of Done)
- [x] `./gradlew build` verde, sem novos warnings relevantes
- [x] `./gradlew runClient`: fluxo da spec validado no jogo (roteiro "Como testar" do plano) pelo Augusto
- [x] `./gradlew runServer` sobe sem crash (para na EULA)
- [x] Textos com tradução `pt_br` e `en_us`
- [x] Sem lógica pesada por tick/frame (invariante de performance revisada)
