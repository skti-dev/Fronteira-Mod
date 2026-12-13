# [0010] Bússola Estelar

- Status: concluída
- Tipo: feature
- Ato/Marco: v0.1 (ponte para o Ato 2)

## Problema / motivação
Depois de vencer o Astrolábio (0008), o objetivo `act1/astrolabe_defeated` não leva a lugar nenhum: o Diário diz que o
núcleo "aponta para longe", mas o jogador não tem o que fazer com ele. O Augusto perguntou pelo "depois do chefe" no
teste da 0009. A visão (§2.3, §4.6) promete: **Núcleo do Astrolábio → craft da Bússola Estelar → aparece o objetivo do
Ato 2**, e a bússola aponta para o próximo Vestígio.

Decidido no kickoff (2026-11-19):
- Esta feature é a **0010**; o Polimento passa a ser a **0011** (fecha a v0.1). `roadmap.md` atualizado.
- O Vestígio 2 (**Maré de Areia**, no deserto) ainda não existe. Nesta versão a bússola aponta para o **deserto mais
  próximo**, procurado pelo servidor. Quando a Maré de Areia existir, o alvo passa a ser a estrutura dela.

## Experiência do jogador
1. O Astrolábio cai e deixa o **Núcleo do Astrolábio** (como hoje). O Diário vira *"Ato 1: O Núcleo do Astrolábio"*,
   e o texto agora diz o que fazer: juntar o núcleo a uma bússola comum e dois Fragmentos de Núcleo numa bancada. O
   tooltip do núcleo repete a pista, e a receita aparece no livro de receitas assim que o núcleo entra no inventário.
2. Ele crafta a **Bússola Estelar** (`F N F` / ` B `: Fragmento de Núcleo, Núcleo, Fragmento; bússola embaixo).
3. Com a bússola no inventário, no mundo normal, ela **se calibra sozinha**: a agulha para de girar e aponta para as
   dunas mais próximas. Na barra de ação: *"A agulha aponta para as dunas: ~1.240 blocos a sudoeste."* O Diário muda
   para o **Ato 2**: *"Ato 2: O Rastro dos Construtores. A Bússola Estelar aponta para as dunas mais próximas. Siga-a
   até o deserto: algo dos Construtores espera sob a areia."* (Mesmo sem a bússola, o texto já diz para onde ir.)
4. **Clique direito** recalibra a partir de onde ele está (útil depois de andar muito) e repete a distância e a direção.
   Há uma espera curta entre usos (a bússola fica acinzentada na barra, como qualquer item com cooldown).
5. No Nether ou no End, a agulha gira sem rumo; o clique direito diz *"As estrelas não alcançam este lugar."*
6. Se não houver deserto ao alcance da busca, a agulha gira e a barra de ação avisa: *"A agulha gira sem rumo. Nenhuma
   duna ao alcance."* Clicar de novo em outro lugar tenta outra vez.
7. Ao **entrar num deserto** com o objetivo do Ato 2, o Diário atualiza: *"As dunas. A agulha gira devagar sobre a
   areia, como se o que procura ainda dormisse fundo. Os Construtores passaram por aqui."* É o fim do conteúdo desta
   versão, dito dentro do mundo (a Maré de Areia chega na v0.2).

## Resultado esperado (critérios de aceite)
- [x] Item **Bússola Estelar** (`fronteira:star_compass`): 1 por pilha, não queima, raro, com tooltip que explica o uso
      (aponta para o próximo Vestígio; clique direito recalibra). Na aba Ferramentas do criativo.
- [x] Receita com forma `F N F` / ` B ` (2 Fragmentos de Núcleo, 1 Núcleo do Astrolábio, 1 bússola vanilla), liberada no
      livro de receitas ao pegar o Núcleo.
- [x] A agulha gira de verdade (32 quadros, como a bússola vanilla) e aponta para o alvo guardado no item; sem alvo, ou
      fora do mundo normal, ela gira sem rumo.
- [x] **Calibração automática**: a primeira vez que a bússola fica no inventário de um jogador no mundo normal sem alvo,
      o servidor procura o bioma da tag `fronteira:star_compass_target` (hoje só `minecraft:desert`) e grava o alvo no
      item. Mensagem com distância arredondada e uma de 8 direções.
- [x] **Recalibrar** com clique direito: nova busca a partir da posição atual, mesma mensagem, espera entre usos.
      Fora do mundo normal: mensagem "as estrelas não alcançam" e nenhuma busca.
- [x] Sem deserto ao alcance: alvo vazio gravado (não tenta de novo a cada tick), agulha gira, mensagem de "sem rumo".
- [x] Objetivo **`act2/follow_compass`** quando o jogador tem uma Bússola **calibrada** no inventário, só se o objetivo
      atual for `act1/astrolabe_defeated` (nunca pula nem volta etapas). Vale para bússola emprestada.
- [x] Objetivo **`act2/dunes_reached`** ao entrar num bioma da mesma tag com o objetivo `act2/follow_compass`.
- [x] Texto de `act1/astrolabe_defeated` e tooltip do Núcleo atualizados com a pista do craft.
- [x] `roadmap.md`: 0010 = Bússola Estelar, 0011 = Polimento.

## Escopo
- Dentro: item, receita + advancement de receita, calibração (automática e no clique), mensagens, 2 objetivos novos do
  Ato 2, detecção de chegada ao deserto, tag de bioma do alvo, 32 texturas da agulha por script, modelo de item com a
  propriedade `minecraft:compass`, traduções, roadmap.
- Fora: a Maré de Areia e qualquer estrutura do Ato 2; advancements de progresso (0011); sons próprios (0011); um núcleo
  por lutador no multiplayer (hoje o chefe solta 1, ver riscos); bússola que muda de alvo por Vestígio (vem com o
  Vestígio 2); mostrar a distância continuamente na HUD.

## Invariantes (obrigatório; ver system/invariantes.md)
- **Jogador guiado:** o Diário depois do chefe diz como craftar; tooltip do Núcleo e da Bússola; receita liberada no
  livro de receitas; mensagem com distância e direção ao calibrar; objetivo do Ato 2 diz "deserto" com todas as letras
  (quem perder a bússola ainda sabe para onde ir); a chegada atualiza o Diário e fecha a versão sem deixar o jogador
  esperando algo que não existe.
- **Servidor autoridade:** busca do bioma, gravação do alvo no item, cooldown, objetivos e detecção de chegada rodam no
  servidor (`inventoryTick` é só do servidor no 26.1; `use` só age no servidor). **Nenhum pacote novo**: o alvo vai
  para o cliente pelo componente do item (sync padrão do inventário) e o Diário pelo attachment existente. O cliente só
  desenha a agulha.
- **Preparado para classes:** a bússola não mexe em números do jogador; nenhum atributo ou habilidade novo.
- **Performance:** a busca do bioma é cara (amostra o gerador de biomas em espiral), então roda **só ao calibrar** (uma
  vez por bússola, ou no clique com espera), numa só altura e com passo largo: no pior caso ~16,6 mil amostras, sem
  carregar chunks. O `inventoryTick` só confere se o componente existe (O(1)). A chegada ao deserto é checada a cada
  20 ticks e só para quem tem o objetivo `act2/follow_compass` (lê o bioma do chunk carregado, O(1)). A agulha usa a
  propriedade de modelo vanilla (nada nosso por frame).
- **Data-driven/i18n:** textos via lang (`pt_br` + `en_us`), incluindo as 8 direções. Receita, advancement de receita,
  tag de bioma do alvo, modelos e texturas em JSON/PNG. Números da busca em `CompassTuning`.

## Assets necessários
| Asset | Quem |
|---|---|
| 32 texturas 16×16 da Bússola Estelar (mostrador de bronze, agulha-estrela ciano, uma por ângulo) | Claude, por script (`tools/textures/star_compass_0010.py`, paleta dos Construtores) |
| Modelo de item com `range_dispatch` + `minecraft:compass` e 32 modelos de quadro | Claude |
| Sons | Vanilla (`LODESTONE_COMPASS_LOCK` ao calibrar; próprios na 0011) |

## Riscos / questões em aberto
- **Multiplayer:** o Astrolábio solta **um** Núcleo; só quem o pega crafta a bússola. Os outros lutadores ficam com o
  objetivo "O Núcleo do Astrolábio" e o texto do Ato 2 não chega para eles. Mitigação nesta versão: quem tem a bússola
  pode emprestá-la (ela avança o objetivo de quem estiver com o objetivo certo). Correção de verdade (um núcleo por
  lutador) vai para a 0011, junto com a escala de vida do chefe no multiplayer.
- **Busca no pior caso:** num mundo sem deserto por perto (ex.: preset de bioma único), a busca percorre o raio
  inteiro uma vez por calibração (~16,6 mil amostras, estimado em 100–300 ms num PC modesto: um engasgo visível). Aceitável porque é rara e tem espera.
  Se travar no teste, reduzir o raio em `CompassTuning`.
- **Alvo fixo:** a bússola aponta para o deserto mais próximo **de onde foi calibrada**. Quem andar muito pode passar
  por outro deserto antes; a chegada vale em qualquer deserto, e o clique direito recalibra.
- **Mundos antigos:** quem já venceu o Astrolábio continua com `act1/astrolabe_defeated`, agora com o texto do craft. Se
  o núcleo já foi perdido, não há outro (o chefe não renasce): fica registrado para a 0011.
