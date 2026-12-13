# [0012] Cânion das Dunas

- Status: concluída
- Tipo: feature
- Ato/Marco: v0.2 (Ato 2, Vestígio 2: parte 1 de 3)

## Problema / motivação
O Ato 2 termina hoje no objetivo `act2/dunes_reached`: a Bússola Estelar leva a um deserto qualquer e o Diário diz que "o
próximo Vestígio ainda não despertou". Não existe lugar dos Construtores nas dunas. A visão (§3) coloca o Vestígio 2,
**Maré de Areia**, num cânion de dunas no deserto, e o tema dele é a **Esquiva**.

Decidido no kickoff (2026-11-20):
- O Vestígio 2 se divide em **3 features**: **0012 Cânion das Dunas** (esta: estrutura, armadilhas, Diário, bússola),
  **0013 Maré de Areia** (o chefe + Cicatriz), **0014 Botas do Deslize** (a recompensa).
- **Sem mob comum** no cânion. Quem ensina a esquivar são **armadilhas telegrafadas**: os Respiradouros de Areia.
- Mesmo método da 0007: **greybox por script agora**; o Augusto pode trocar os `.nbt` depois sem mexer em código.

Decidido no teste (2026-11-20): **o caminho estava fácil demais.** O sopro durava 1 tick, então quem andava quase
nunca estava na linha naquele instante. Agora o sopro é **contínuo por 0,5 s** (fere e empurra enquanto durar), o ciclo
caiu de 3 s para **2,5 s** (aviso 1 s, sopro 0,5 s, calma 1 s), a onda ficou mais rápida (12 ticks por degrau) e o dano
subiu para **2 corações**. O aviso de 1 s não mudou (telegrafia). Textos do tutorial, dica e Diário atualizados.
Números em `CanyonTuning`. (O passo 5 da experiência abaixo descreve a versão original.)

## Experiência do jogador
1. Seguindo a Bússola Estelar (Ato 2), a agulha agora aponta para o **Cânion das Dunas** mais próximo, não para qualquer
   deserto. A barra de ação diz *"A agulha aponta para uma ruína nas dunas: ~1.300 blocos a sudoeste."* O Diário diz que
   ela leva a uma ruína dos Construtores **no deserto**.
2. Ao entrar no deserto, o Diário atualiza (*"As dunas"*): *"A agulha treme: a ruína está perto. Procure dois obeliscos com
   luz ciano entre as dunas. Se a agulha apontar para o nada, recalibre (clique direito)."* (Isso cobre bússolas
   calibradas antes desta versão, que miravam o deserto.)
3. Ele vê de longe **dois obeliscos** de pedra clara com topo de bronze e luz ciano (visíveis também à noite). Entre eles,
   uma rampa desce para dentro da areia.
4. Ao **entrar na estrutura**, o Diário atualiza: **"Explore o Cânion"**: *"Uma passagem desce entre paredes de arenito.
   Respiradouros dos Construtores sopram areia pelo corredor: observe o ritmo antes de atravessar."*
5. No corredor, nas paredes, há **Respiradouros de Areia** (bocas de bronze). Quando o jogador chega perto, eles começam um
   **ciclo fixo**: a boca brilha **ciano** e solta faíscas de areia por **1 s**, com um som de ar sendo puxado; então vem um
   **sopro** (clarão branco + nuvem de areia) que atravessa o corredor numa linha, causa dano leve e **empurra** quem está
   nela. Depois, **2 s** de calma. Respiradouros seguidos disparam **em onda** (um depois do outro), para o jogador ler o
   padrão e passar no intervalo, de preferência com a **Esquiva**.
6. No **primeiro aviso** de um Respiradouro perto dele, abre a **tela de tutorial** (pausa no singleplayer, como na 0008):
   *"Os Respiradouros brilham ciano antes de soprar. Espere o sopro passar e atravesse na calma, ou use a Esquiva (%s)
   para cruzar a linha a tempo."* A dica fica no chat e no Diário.
7. Em dois nichos laterais há **baús** com loot do deserto e Fragmentos de Núcleo.
8. O corredor termina numa **câmara circular** com um **poço de areia** no centro e o **Coração de Areia** (um bloco de
   arenito com veios ciano) no meio dele. Ao chegar perto, o Diário atualiza: **"O fundo do cânion"**: *"A areia do poço se
   move sozinha em volta de um coração de pedra. Algo grande dorme embaixo, mas ainda não desperta."* É o fim do conteúdo
   desta versão, dito dentro do mundo (a Maré de Areia chega na 0013).
9. Monstros comuns (husks etc.) não nascem dentro do cânion: quem guarda o lugar são os Respiradouros.

## Resultado esperado (critérios de aceite)
- [x] Estrutura `fronteira:dune_canyon` gerada naturalmente em mundos novos (e em chunks novos de mundos antigos), só em
      biomas da tag `fronteira:has_structure/dune_canyon` (hoje `minecraft:desert`), espaçamento parecido com o do
      Observatório. `/locate` e `/place structure` funcionam.
- [x] 3 peças por jigsaw: **portal** (obeliscos + rampa, peça inicial) → **corredor** (Respiradouros + 2 baús) →
      **câmara** (poço + Coração de Areia).
- [x] Bloco **Respiradouro de Areia** (`fronteira:sand_vent`): frente horizontal, gira com a estrutura, indestrutível no
      modo sobrevivência (como a Pedra Selada), com **atraso** de 0 a 3 (blockstate) para montar ondas.
      - Ciclo de 3 s **só com jogador a ≤ 12 blocos**: 1 s de aviso (partículas ciano + som), sopro (clarão branco +
        partículas + som), 2 s de calma. Fora do alcance não faz nada.
      - O sopro atinge **só jogadores** dentro de uma linha de 5 blocos à frente (1×2 de seção): dano (tipo de dano
        próprio `fronteira:sand_blast`, com mensagem de morte traduzida) e empurrão na direção do sopro. Criativo e
        espectador não são atingidos.
- [x] Bloco **Coração de Areia** (`fronteira:sand_heart`): decorativo, indestrutível no sobrevivência, marca o centro da
      câmara (âncora do chefe na 0013).
- [x] Bússola Estelar mira a **estrutura**: a busca usa a tag de estrutura `fronteira:star_compass_target` (hoje só
      `fronteira:dune_canyon`). Mensagens de "aponta" e "sem rumo" falam da ruína. Recalibrar com clique direito continua
      igual. Bússolas antigas (calibradas para o deserto) passam a mirar o cânion na próxima recalibração.
- [x] Objetivos do Diário, sempre só para frente (nunca pula a etapa do Astrolábio nem volta):
      - `act2/follow_compass` e `act2/dunes_reached`: textos novos (ruína, obeliscos).
      - **`act2/explore_canyon`** ao entrar em qualquer peça do cânion com o objetivo `follow_compass` ou `dunes_reached`.
      - **`act2/canyon_depths`** ao chegar a ≤ 8 blocos do Coração de Areia com o objetivo `explore_canyon`.
- [x] Dica/tutorial **`first_sand_vent`** no primeiro aviso de um Respiradouro a ≤ 8 blocos do jogador; entrada no Diário.
- [x] 2 baús com loot table própria (`chests/dune_canyon/niche`).
- [x] Sem spawn natural de monstros dentro das peças; piso do corredor e da câmara sem pontos escuros (luz ≥ 6).
- [x] 2 advancements na aba do mod: **"O Cânion"** (entrar) e **"O fundo do cânion"** (chegar ao Coração).
- [x] Greybox por script versionado (`tools/structures/dune_canyon_0012.py`) e guia `troca-de-nbt.md` desta pasta.
- [x] `roadmap.md`: seção v0.2 com 0012, 0013, 0014.

## Escopo
- Dentro: worldgen (structure, structure_set, 3 pools, tag de biomas), 3 `.nbt` greybox, 2 blocos novos (+ entidade de
  bloco do Respiradouro), tipo de dano, partículas e sons (vanilla re-tunados), tag de estrutura da bússola e mudança da
  busca, 2 objetivos novos + textos revistos, dica/tutorial, loot, advancements, traduções, guia de troca, roadmap.
- Fora: o chefe Maré de Areia, a luta e a Cicatriz (0013); Botas do Deslize (0014); mob comum no cânion; areia movediça
  ou queda de areia de verdade (o "poço" é só decorativo); construção final bonita (Augusto, depois); sons `.ogg` próprios
  (backlog); bússola apontando para Observatórios.

## Invariantes (obrigatório; ver system/invariantes.md)
- **Jogador guiado:** a bússola aponta para a própria ruína, com distância e direção; o Diário diz "deserto" e
  "obeliscos com luz ciano" com todas as letras (sem bússola ainda dá para achar); obeliscos visíveis de longe e à noite;
  cada etapa (entrar, fundo) atualiza o Diário; o Respiradouro tem **1 s de telegrafia visual e sonora** (ciano → branco,
  como manda `arte.md`) e ritmo fixo; tutorial com pausa no primeiro aviso; o fim do conteúdo é dito dentro do mundo.
- **Servidor autoridade:** ciclo, dano, empurrão, objetivos, dica e busca da bússola rodam no servidor (ticker de entidade
  de bloco só no servidor). **Nenhum pacote novo**: partículas e sons vão pelos pacotes vanilla; o Diário pelo attachment
  existente; o alvo da bússola pelo componente do item; a tela de tutorial pelo `ShowTutorialPayload` existente.
- **Preparado para classes:** nenhum número do jogador muda; nenhum atributo ou habilidade novo. O Respiradouro é ambiente:
  seus números ficam em `CanyonTuning`. A Esquiva usada é a `DashAbility` existente (com seus atributos).
- **Performance:**
  - Respiradouro: o ticker roda todo tick por bloco carregado, mas sai na primeira conta (`(tempo + atraso) % 60`) fora dos
    5 ticks-chave do ciclo. No tick 0 do ciclo confere jogadores perto (loop por índice na lista de jogadores do mundo,
    distância ao quadrado; sem `getEntities`, sem alocação). Aviso: 4 envios de poucas partículas; sopro: 1 envio + teste
    de caixa contra os jogadores, com a caixa **guardada** na entidade (criada uma vez). Ordem de grandeza: ~12
    Respiradouros por cânion, e só os perto de alguém fazem algo.
  - Coração de Areia: confere jogadores a cada 20 ticks (com deslocamento pelo hash da posição), só como a 0009.
  - Entrada no cânion: 1× por segundo, só para quem tem `follow_compass`/`dunes_reached` (consulta às referências de
    estrutura do chunk, como a 0007).
  - Bússola: a busca de estrutura (a mesma do `/locate` e dos mapas de exploração) só roda ao calibrar; nunca por tick.
  - Worldgen: espaçamento parecido com o do Observatório, 3 peças fixas, nada por chunk.
- **Data-driven/i18n:** estrutura, conjunto, pools, tags de bioma e de estrutura, loot, tipo de dano, advancements e
  blockstates em JSON; peças em `.nbt` trocáveis; todos os textos (objetivos, dica, tooltips, nomes de bloco, mensagens
  da bússola, morte) via lang `pt_br` + `en_us`.

## Assets necessários
| Asset | Quem |
|---|---|
| 3 `.nbt` greybox (portal, corredor, câmara) | Claude, por script Python (`tools/structures/`, reaproveita `nbt.py`) |
| Texturas 16×16: Respiradouro (frente bronze com boca, frente acesa ciano, lados arenito), Coração de Areia | Claude, por script (`tools/textures/dune_canyon_0012.py`, paleta dos Construtores) |
| Modelos de bloco/item e blockstates | Claude |
| Sons | Vanilla re-tunados no `sounds.json` (aviso: ar sendo puxado; sopro: areia/vento) |
| Construção final (substitui os `.nbt`) | Augusto, depois |

## Riscos / questões em aberto
- **Busca de estrutura pode engasgar:** a busca do `/locate` gera o início das estruturas nos chunks candidatos que ainda
  não existem (monta as peças do jigsaw de cada candidato). O raio é em setores de 32 chunks: 24 setores ≈ 12 mil
  blocos. Perto de deserto é rápida; longe de qualquer deserto a primeira calibração pode engasgar visivelmente.
  Mitigação: só roda ao calibrar, há espera de 3 s no clique, o tempo vai para o log em `debug` e o raio fica em
  `CompassTuning`.
- **Mundos antigos:** o cânion só nasce em chunks novos. Quem já está em `act2/dunes_reached` num deserto explorado
  precisa recalibrar e andar até um cânion em área nova. O texto novo de `dunes_reached` já manda procurar os obeliscos.
- **Areia em volta:** desertos têm dunas e areia solta; a rampa do portal pode ficar meio coberta. `terrain_adaptation:
  beard_thin` só na peça do portal seria bom, mas o tipo jigsaw aplica um valor para a estrutura inteira. Começar com
  `none` (como a 0007) e avaliar no teste.
- **Dano do sopro:** valor é palpite (3 de dano = 1,5 coração, empurrão leve). Ajustar no teste em `CanyonTuning`.
- **Licença do `.nbt` final:** a mesma regra da 0007.
