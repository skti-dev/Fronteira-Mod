# [0009] Segredo da lua cheia

- Status: concluída
- Tipo: feature
- Ato/Marco: v0.1

## Problema / motivação
Os 3 Fragmentos de Mural (0005, achados nos baús da 0007) dizem *"Parece encaixar em algum lugar..."*, e a arena
(0007) tem 3 nichos vazios esperando pedestais. A visão (§4) promete o primeiro **Segredo** do mod: colocar os
fragmentos nos pedestais **durante a lua cheia** abre uma sala com uma relíquia extra e a primeira página
"verdadeira" do Diário. É o primeiro conteúdo opcional e mostra ao jogador que o mundo tem camadas escondidas.

Decidido no kickoff (2026-11-19):
- **Aviso da lua cheia no chat** quando ela nasce, só para quem já sabe do segredo ou carrega um fragmento.
- **Ninguém entra antes da hora:** casca inquebrável e interior cheio de barreira até o selo abrir (impedir, não só
  punir).
- Os pedestais **reagem à lua cheia** (partículas ciano) e o Diário mostra **quantas noites faltam** para a próxima.

## Experiência do jogador
1. Nos baús do andar 1, o jogador acha os 3 fragmentos: **Aurora**, **Zênite** e **Ocaso**. O tooltip do Ocaso já
   sugere: *"Sob a lua cheia, selamos o que criamos."*
2. Na arena, cada um dos 3 nichos (leste, sul, oeste) tem um **Pedestal do Mural** com um entalhe do sol: **nascendo**
   (leste), **no alto** (sul) e **se pondo** (oeste). Na parede **norte**, uma porta de **Pedra Selada** com um
   **Selo Lunar** no centro (desenho de lua cheia). Essas pedras não quebram.
3. Ao chegar perto do selo, ou ao clicar num pedestal ou no selo, o Diário libera a anotação
   **"Algo parece incompleto"** (som de página). O texto descreve os nichos, os entalhes e a porta da lua, e termina
   com a **lua de hoje e quantas noites faltam para a cheia** (calculado na hora em que o Diário abre).
4. Clicar com a mão vazia (ou outro item) num pedestal descreve o entalhe: *"Um entalhe do sol nascendo. Há um encaixe
   vazio no topo."* Com o **fragmento certo**, ele se encaixa (som, o topo passa a mostrar o fragmento e brilha) e é
   consumido. Com o fragmento errado: *"Este fragmento não encaixa. O entalhe mostra o sol nascendo."* Fragmento
   encaixado não sai mais.
5. Com os 3 no lugar fora da lua cheia: *"Os três fragmentos estão no lugar. Eles brilham fracamente... falta a luz
   certa."*
6. **Noite de lua cheia:** os pedestais e o selo soltam partículas ciano (pista visual). Quando a lua cheia nasce,
   chega no chat: *"A lua cheia nasce. Algo no Observatório desperta..."* (só para quem tem a anotação do segredo ou
   carrega um fragmento, e ainda não resolveu).
7. **Lua cheia + 3 fragmentos** (encaixados antes ou naquela noite): o selo se abre (som, partículas, a porta 3×3
   some). Quem está perto lê *"O selo lunar se abre."* A porta fica aberta para sempre.
8. Atrás da porta, um corredor curto leva ao **Cofre Lunar**: uma sala selada com o **Mural Verdadeiro** na parede.
   Clicar nele copia o mural para o Diário (anotação **"Página verdadeira: o Selo"**, primeira peça do mistério
   central) e entrega o **Pingente Lunar**, uma relíquia. Cada jogador recebe a sua uma vez. Depois disso, o aviso da lua
   cheia para de chegar e a contagem some do Diário.

## Resultado esperado (critérios de aceite)
- [x] 4 blocos novos (primeiros blocos do mod), todos inquebráveis no sobrevivência, imunes a explosão, pistão, Wither e
      dragão: **Pedra Selada**, **Selo Lunar** (com estado salvo), **Pedestal do Mural** (3 entalhes, vazio/cheio) e
      **Mural Verdadeiro**. Todos com item de bloco no criativo (para montar o `.nbt` final).
- [x] Arena do greybox com 3 pedestais (Aurora a leste, Zênite ao sul, Ocaso a oeste), porta 3×3 com o Selo Lunar na
      parede norte e o Cofre Lunar atrás dela, tudo dentro de uma casca de Pedra Selada (não dá para cavar por fora).
- [x] **Sem atalho para dentro:** enquanto o selo está fechado, o corredor e o Cofre ficam preenchidos com **barreira**
      (bloco invisível e inquebrável do vanilla), então nem cavar, nem fruta do coro, nem pérola do Ender colocam o
      jogador lá dentro. A abertura troca essas barreiras por ar. Reforço: o Mural Verdadeiro só funciona com o selo
      aberto (quem entrar por comando ou criativo antes não ganha nada: *"O mural está apagado. O selo ainda está
      fechado."*).
- [x] Encaixe: só o fragmento do entalhe certo encaixa, consome 1 e não volta. Mão vazia, outro item ou fragmento errado
      dão a mensagem certa na barra de ação. Pedestal cheio emite luz.
- [x] O selo abre **só** com os 3 encaixados **e** em noite de lua cheia no mundo normal, e abre sozinho se os fragmentos
      foram encaixados de dia e a lua cheia chega depois (com o jogador por perto, chunk carregado).
- [x] Anotação `secret/lunar_vault` liberada ao chegar perto do selo ou clicar num pedestal ou no selo. No Diário ela
      mostra a lua de hoje e as noites que faltam (ou "esta noite"), até o jogador resolver o segredo.
- [x] Aviso no chat ao nascer da lua cheia, uma vez por noite, só para quem tem a anotação do segredo ou carrega um
      fragmento e ainda não tem a página verdadeira.
- [x] Partículas ciano nos pedestais e no selo só em noite de lua cheia (só no cliente, respeitando a config de
      partículas).
- [x] Mural Verdadeiro: anotação `secret/true_page_1` + Pingente Lunar, uma vez por jogador. Clicar de novo só diz que
      ele já copiou o mural.
- [x] **Pingente Lunar**: relíquia na mão secundária, `+5` de `fronteira:stamina_regen` (base 20), por
      `AttributeModifier` no item (mesmo padrão do Amuleto e da Lente).
- [x] `troca-de-nbt.md` (0007) atualizado: o que a construção final precisa ter para o segredo funcionar.

## Escopo
- Dentro: 4 blocos + entidade de bloco do selo, lógica do encaixe e da abertura, checagem de lua cheia, aviso no chat,
  2 anotações do Diário com a contagem da lua, Pingente Lunar, partículas, greybox da arena ampliado (script),
  tags de imunidade, texturas por script, traduções, guia de troca do `.nbt`.
- Fora: Bússola Estelar (spec própria); murais decorativos com lore nas paredes (0010/construção final); config para
  desligar avisos (backlog); sons próprios (0010); fechar o selo de novo; tirar fragmento do pedestal; segredos em outros
  Vestígios; recompensa justa para o 2º jogador além do mural (cada um já ganha o seu Pingente).

## Invariantes (obrigatório; ver system/invariantes.md)
- **Jogador guiado:** tooltips dos fragmentos ("encaixa em algum lugar", "sob a lua cheia"); entalhes do sol nos
  pedestais com descrição ao clicar; porta com desenho de lua; anotação "Algo parece incompleto" (o Diário sinaliza que
  o segredo existe, como pede a visão §2) com a contagem de noites; partículas na lua cheia; aviso no chat quando ela
  nasce; mensagens de encaixe certo/errado e de "falta a luz certa".
- **Servidor autoridade:** encaixe, consumo do fragmento, estado do selo, checagem da lua, abertura, anotações e entrega
  do Pingente rodam no servidor (`useItemOn`/`useWithoutItem` e o ticker do selo, só no servidor). **Nenhum pacote
  novo**: o Diário sincroniza pelo attachment existente. O cliente só desenha partículas e calcula a contagem ao abrir o
  Diário (texto, sem efeito de jogo).
- **Preparado para classes:** o Pingente usa o atributo `stamina_regen` por `AttributeModifier`. Sem número fixo do
  jogador no código.
- **Performance:** o selo tem um ticker que trabalha **a cada 20 ticks** (um por Observatório, só com o chunk
  carregado): lê a hora e a lua (O(1)) e passa pelos jogadores do mundo (poucos) para liberar a anotação. O serviço do
  aviso lê hora + lua a cada 20 ticks e só percorre os jogadores **uma vez por noite de lua cheia** (1 a cada 8 dias).
  Clicar num pedestal procura o selo nas entidades de bloco dos chunks vizinhos já carregados (≤ 4×4 chunks, só no
  clique, sem varrer blocos). Partículas pelo `animateTick` do vanilla (amostragem aleatória perto do jogador, só no
  cliente). A contagem do Diário é calculada só ao abrir a tela. Pedestais não têm entidade de bloco (estado no
  blockstate).
- **Data-driven/i18n:** textos via lang (`pt_br` + `en_us`), incluindo os nomes das 8 fases da lua. Tags JSON
  (`fronteira:mural_fragments`, `minecraft:wither_immune`, `minecraft:dragon_immune`), blockstates/modelos JSON, arena em
  `.nbt` trocável. Números (janela da noite, raios, bônus do Pingente) centralizados em `SecretTuning`/`CombatTuning`.

## Assets necessários
| Asset | Quem |
|---|---|
| Texturas 16×16: Pedra Selada, Selo Lunar (frente com lua), Pedestal (3 laterais com sol, topo vazio, topo cheio), Mural Verdadeiro, Pingente Lunar | Claude, por script (paleta dos Construtores: pedra clara, bronze, ciano; lua em ciano claro) |
| Blockstates, modelos de bloco e de item (JSON) | Claude |
| Arena ampliada com pedestais, porta e Cofre (`.nbt` greybox) | Claude, pelo script da 0007 |
| Construção final | Augusto, depois (guia `troca-de-nbt.md` atualizado) |
| Sons | Vanilla re-tunados (próprios na 0010) |

## Riscos / questões em aberto
- **Mundos já gerados:** Observatórios gerados antes da 0009 não têm pedestais nem Cofre. Só chunks novos (ou
  `/place structure`) recebem a arena nova.
- **Noite pelo relógio:** "noite" = hora do dia entre 12600 e 23400 ticks (mesma janela em que o vanilla acorda o
  Creaking e fecha as colmeias). Datapack que mude o relógio ou as fases da lua pode desalinhar a contagem do Diário
  (o selo continua certo, porque lê a fase de verdade).
- **Dormir pula a noite:** se o jogador dormir na noite de lua cheia sem estar no Observatório, perde aquela noite.
  A contagem do Diário deixa isso claro (próxima em 8 noites).
- **Ninguém por perto na lua cheia:** o selo só abre com o chunk carregado. Basta estar na arena naquela noite, e o
  aviso no chat avisa a tempo.
- **Barreiras na construção final:** a abertura apaga as barreiras ligadas à porta (no máximo 512). Se o Augusto usar
  barreira em outro lugar encostado no Cofre, ela some junto. O guia de troca avisa.
- **Arena maior:** a peça cresce para o norte (27×14×36). O encaixe por jigsaw continua vertical, sem sobrepor o
  andar 1. Conferir no teste se nada vaza para cavernas vizinhas.
- **Lore da página verdadeira:** texto proposto pelo Claude; o Augusto ajusta à vontade no lang.
