# [0011] Polimento (fecha a v0.1)

- Status: concluída
- Tipo: melhoria
- Ato/Marco: v0.1

## Problema / motivação
A v0.1 tem o caminho inteiro (Diário → Observatório → Vigias → Astrolábio → segredo → Bússola → dunas), mas:
- **Multiplayer quebra o Ato 1**: o Astrolábio solta **um** Núcleo; os outros lutadores ficam presos em
  `act1/astrolabe_defeated` (risco registrado na 0010). Quem perde o Núcleo não sabe que pode conseguir outro.
- **Não há mapa do caminho**: a visão (§2.5) promete uma aba de advancements própria (Atos → Vestígios → Segredos).
- **Sons são todos vanilla tocados direto**: sem legendas próprias, sem identidade, e trocar um som exige mexer em Java.
  A luta do chefe não tem música.
- **Balanceamento**: no teste o Astrolábio pareceu **fácil/curto**; o resto ficou bom. No multiplayer a vida dele não
  escala, então dois jogadores o derretem.

Decidido no kickoff (2026-11-20): os quatro itens entram (núcleo por lutador, aba de advancements, balanceamento, sons
e música). Sons = **vanilla re-tunado** com eventos próprios (sem downloads). Música do chefe **provisória** (faixa
vanilla) via evento próprio, trocável depois só no `sounds.json`.

## Experiência do jogador
1. **Núcleo por lutador.** Dois amigos vencem o Astrolábio juntos. Cada um recebe **o seu Núcleo** direto no inventário
   (cai aos pés se estiver cheio), com a mensagem *"O núcleo do Astrolábio pulsa na sua mão."*. Vale para quem lutou e
   morreu no meio da luta e já voltou: se ainda estiver no mesmo mundo, também recebe o Núcleo e o objetivo avança.
   Os Fragmentos de Núcleo continuam caindo no chão como hoje.
2. **Núcleo perdido.** O texto do Diário em *"O Núcleo do Astrolábio"* ganha uma linha: *"Perdeu o núcleo? Cada
   Observatório guarda o seu próprio Astrolábio."* (cada Observatório gerado já tem o seu chefe).
3. **Aba de advancements.** Desde o primeiro login a tela de advancements (L) tem a aba **Fronteira Partida** (a raiz
   é silenciosa, como as do vanilla); cada etapa seguinte aparece com toast na hora em que acontece. Três ramos saem da
   raiz:
   - **Atos**: Ruínas dos Construtores → Algo dorme no Observatório → O Primeiro Vestígio → Bússola Estelar → As dunas.
   - **Vestígios**: Vigia de Pedra (derrotar um) → Astrolábio sem cicatriz (desafio: Lente Orbital).
   - **Segredos**: Algo incompleto (perceber o segredo) → Página verdadeira (desafio, escondido: só aparece quando conquistado).
     Ao lado: Cicatriz da Órbita (morrer para o Astrolábio: "toda derrota ensina").
   Quem já tinha jogado antes recebe, ao entrar, todos os advancements do que já fez, **em silêncio** (o vanilla não
   mostra toasts no primeiro pacote do login).
4. **Sons.** Os mesmos momentos de hoje tocam sons próprios do mod, com **legendas** (opção "Mostrar legendas"):
   *"Astrolábio carrega um feixe"*, *"Vigia de Pedra prepara a investida"*, *"Aparar"*... Os avisos de ataque ficam
   mais distintos entre si (tom diferente por ataque).
5. **Música.** Quando o Astrolábio desperta, a música do mundo para e entra a **música do chefe**; quando a luta acaba
   (vitória, reset ou saída da arena), ela some e a música normal volta com o tempo.
6. **Balanceamento.** Sozinho, a luta fica um pouco mais longa (mais vida, janela de núcleo exposto mais curta). Com
   mais gente, a vida do chefe cresce por lutador e a barra continua cheia ao começar.

## Resultado esperado (critérios de aceite)
### Núcleo por lutador
- [x] O Núcleo sai da loot table do Astrolábio (os Fragmentos continuam nela).
- [x] Ao morrer, o Astrolábio entrega 1 Núcleo a cada **participante**: quem esteve na arena com ele acordado desde o
      despertar, está no mesmo nível e não é espectador. Inventário cheio → cai aos pés do jogador.
- [x] Participantes recebem também o objetivo `act1/astrolabe_defeated` **só se ainda não passaram dele** (quem já está
      no Ato 2 e vence outro Astrolábio não volta etapa) e perdem a Cicatriz da Órbita (hoje só os da arena). A Lente
      Orbital continua só para quem está **vivo na arena** e sem cicatriz.
- [x] A entrega acontece uma vez por morte (proteção contra `die` chamado duas vezes).
- [x] Ninguém para receber (ex.: `/kill` sem jogadores): 1 Núcleo cai no lugar do chefe.
- [x] Texto `act1/astrolabe_defeated` com a linha sobre outros Observatórios (`pt_br` + `en_us`).

### Aba de advancements
- [x] Aba própria com raiz "Fronteira Partida" (ícone: Diário; fundo: textura de pedra selada do mod).
- [x] Gatilho próprio `fronteira:journal_progress` com condições opcionais `objective` (vale se o objetivo atual do
      jogador está **nessa etapa ou depois** no caminho principal) e `entry` (vale se a anotação foi liberada).
- [x] Disparado ao mudar objetivo, ao liberar anotação e **ao entrar no mundo** (recupera o progresso de mundos antigos).
- [x] 11 advancements nos três ramos (lista no plano), com títulos e descrições em lang; Página verdadeira escondida (vanilla: `hidden` só aparece ao ser conquistado)
      até "Algo incompleto"; desafios com moldura `challenge`.

### Sons e música
- [x] `ModSounds` registra os eventos do mod; `assets/fronteira/sounds.json` aponta cada um para um áudio vanilla com
      tom/volume próprios e legenda em lang.
- [x] Todo `SoundEvents.*` tocado pelo mod (Astrolábio, Vigia, dash, parry, Lâmina, pedestal, selo, mural, Bússola) passa
      a usar um evento de `ModSounds`. Exceção: virar página do Diário (é o som de livro, faz sentido vanilla).
- [x] Barra do Astrolábio com `setPlayBossMusic(true)`; no cliente, fora do End, com essa barra na tela, toca
      `fronteira:music.astrolabe` (provisória: `music/game/end/boss` com tom mais grave) e substitui a música atual.

### Balanceamento
- [x] `AstrolabeTuning`: vida 200 → 260; núcleo exposto `{60, 60, 40}` → `{50, 50, 35}` ticks. Vale também para
      Astrolábios já gerados em mundos antigos (o valor-base salvo é reescrito ao carregar).
- [x] Escala no multiplayer: +50% de vida máxima por lutador além do primeiro, contando até 4 (máx. ×2,5). Aplicada ao
      despertar (vida cheia); se alguém entra na arena no meio da luta, a vida máxima sobe mantendo a porcentagem atual.
      Nunca desce no meio da luta. Some ao resetar e não é salva (modificador transitório).
- [x] Vigia, combate, segredo e Bússola sem mudança de número (o teste não apontou problema).

### Fechamento
- [x] `roadmap.md`: 0011 concluída = v0.1; candidatos que ficaram fora viram backlog da v0.2.

## Escopo
- Dentro: tudo acima.
- Fora (backlog v0.2): áudio próprio (.ogg) e música original; loot extra no Cofre Lunar; raridade do Observatório;
  partículas da lua cheia; config para desligar dicas/tutoriais; evolução de habilidades; dash no ar; parry de bolas de
  fogo; Bússola apontando para Observatórios para quem perdeu o Núcleo.

## Invariantes (obrigatório; ver system/invariantes.md)
- **Jogador guiado:** cada lutador recebe o próprio Núcleo com mensagem; o Diário diz onde achar outro; a aba de
  advancements mostra o caminho inteiro e sinaliza que segredos existem (o escondido aparece depois do primeiro passo);
  sons com legenda reforçam a telegrafia; a música marca início e fim da luta.
- **Servidor autoridade:** entrega de Núcleo, escala de vida, gatilho de advancement e todos os `playSound` no servidor.
  Nenhum pacote novo: advancements e barra de chefe usam a sincronização vanilla; o cliente só decide **qual música**
  tocar a partir da flag da barra que já recebe.
- **Preparado para classes:** nada muda nos números do jogador. A escala do chefe usa `AttributeModifier` (o mesmo
  mecanismo que classes vão usar), não um número fixo.
- **Performance:** participantes = conjunto de UUIDs preenchido no `slowCheck` (20 ticks), lido uma vez na morte. Escala
  recalculada só quando o número de lutadores muda. Gatilho só em eventos (mudança de objetivo/anotação, login), percorre
  só os ouvintes daquele jogador. Música: o vanilla já consulta a música situacional por tick; o mixin acrescenta uma
  checagem O(1) sem alocação (objeto `Music` estático). Sons: mesmo número de `playSound` de hoje.
- **Data-driven/i18n:** advancements em JSON; condições do gatilho em JSON; sons em `sounds.json` (trocar áudio = trocar
  JSON); títulos, descrições, legendas e mensagem do Núcleo em `pt_br` + `en_us`. Números em `AstrolabeTuning`.

## Assets necessários
| Asset | Quem |
|---|---|
| `sounds.json` com ~30 eventos apontando para áudios vanilla re-tunados | Claude |
| Fundo da aba: textura existente `fronteira:block/sealed_stone` | já existe |
| Música do chefe: provisória (`music/game/end/boss`, tom 0,85) | vanilla; faixa própria no backlog |

## Riscos / questões em aberto
- **Mundos antigos:** os advancements chegam em silêncio no primeiro login depois da atualização. Os de moldura
  `goal`/`challenge` ainda anunciam no chat do servidor nesse momento (uma vez por jogador). Aceitável.
- **Música vanilla no chefe:** é a faixa do dragão; pode soar "emprestada". Provisória por decisão do kickoff.
- **Participante longe:** quem lutou, morreu e renasceu em outra dimensão não recebe o Núcleo (o chefe só procura no
  próprio nível). Ele pode buscar outro Observatório ou pegar um emprestado; o Diário diz isso.
- **Números de balanceamento** são chute calibrado; ajustáveis no teste em `AstrolabeTuning`.
