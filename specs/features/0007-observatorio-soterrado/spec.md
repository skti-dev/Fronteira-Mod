# [0007] Observatório Soterrado

- Status: concluída
- Tipo: feature
- Ato/Marco: v0.1

## Problema / motivação
O Diário já manda o jogador *"procurar ruínas dos Construtores; cúpulas rachadas em planícies e florestas"*, mas
essas ruínas ainda não existem. O Vigia de Pedra (0006) só nasce por ovo/comando e os Fragmentos de Mural (0005)
não aparecem em lugar nenhum. O Observatório Soterrado é o palco do Ato 1: junta Vigias, fragmentos e o espaço da
arena do Astrolábio (0008) e dos pedestais do segredo (0009).

Decidido no kickoff (2026-11-19):
- **Jigsaw de 3 peças:** cúpula + entrada (peça inicial), andar 1 (corredores), andar 2 (arena).
- **Greybox agora, final depois:** o Claude gera por script uma versão simples (blocos da paleta, salas nas medidas
  certas) para o worldgen, o Diário, os Vigias e os baús funcionarem e serem testados. O Augusto procura um schematic
  com licença que permita redistribuição; quando chegar, só os `.nbt` são trocados, **sem mexer em código**.
- **Vários Vigias** (3–4) no andar 1, encontrados 1–2 por vez (spec 0006).

Decidido no teste (2026-11-19): estrutura aprovada pelo Augusto. Pedido: mais luz embaixo (nasciam muitos
monstros em volta). O bloqueio de spawn só vale dentro das peças; cantos com luz 0 atraíam monstros de cavernas.
Agora há lanternas do mar no piso em grade (a cada 6 blocos) no andar 1 e na arena, e luzes ao lado das portas.
**Para a 0008:** a fase 3 ("arena escurece") deve escurecer por efeito no jogador, não removendo blocos de luz.

## Experiência do jogador
1. O Diário (objetivo atual) diz para procurar cúpulas rachadas em planícies e florestas.
2. Explorando planícies ou florestas, o jogador vê de longe uma **cúpula rachada** meio enterrada, com pontos de luz
   **ciano** no topo (visíveis também à noite).
3. Ao **entrar na estrutura**, o Diário atualiza (som de página + aviso "Diário atualizado") e o objetivo vira
   **"Explore o Observatório"**: *"Uma escada desce sob a cúpula. Vigias de Pedra ainda patrulham os corredores.
   Procure baús e fragmentos de mural."*
4. Desce a escada até o **andar 1**: corredores e salas bem iluminados (luz no piso e no teto), com 3–4 **Vigias de Pedra**
   espalhados (encontra 1–2 por vez). A primeira investida já dispara a dica e o bestiário (0006).
   Monstros comuns (zumbis, esqueletos) **não** nascem dentro do Observatório: os Vigias são os guardiões.
5. Em salas laterais, **3 baús**: cada um tem **um Fragmento de Mural garantido** (Aurora, Zênite, Ocaso) e
   alguns itens comuns. O tooltip do fragmento já diz *"Parece encaixar em algum lugar..."*.
6. Outra escada desce ao **andar 2**: uma **arena circular** ampla, ainda vazia, com 3 nichos vazios nas paredes
   (os pedestais chegam na 0009; o Astrolábio, na 0008).
7. Os Vigias da estrutura **não somem** quando o jogador se afasta (diferente dos de ovo/comando).

## Resultado esperado (critérios de aceite)
- [x] Estrutura `fronteira:buried_observatory` gerada naturalmente em mundos novos, em planícies e florestas,
      com espaçamento parecido com o de vilas (achável explorando, sem lotar o mapa).
- [x] 3 peças encaixadas por jigsaw na vertical: cúpula (parte acima do chão) → andar 1 → arena.
- [x] `/locate structure fronteira:buried_observatory` e `/place structure fronteira:buried_observatory` funcionam.
- [x] Ao entrar em qualquer peça da estrutura com o objetivo `act1/find_ruins`, o objetivo muda para
      `act1/explore_observatory` (uma vez; nunca regride um objetivo mais adiantado).
- [x] 3–4 Vigias de Pedra no andar 1, **persistentes** (não somem longe do jogador), inclusive os que vierem no
      `.nbt` final do Augusto sem a tag de persistência.
- [x] 3 baús com loot table própria, cada um com 1 Fragmento de Mural garantido (um de cada) + loot comum.
- [x] Sem spawn natural de monstros comuns dentro das peças, e chão sem pontos escuros (luz de bloco ≥ 6) no andar 1
      e na arena, para monstros de cavernas vizinhas também não se acumularem.
- [x] Greybox gerado por script versionado (`tools/structures/`), reprodutível, com os blocos de jigsaw corretos.
- [x] Guia curto em `specs/features/0007-observatorio-soterrado/troca-de-nbt.md`: como trocar o greybox pela
      construção final (medidas, jigsaws, baús, Vigias).

## Escopo
- Dentro: worldgen (structure, structure_set, template_pools, tag de biomas), 3 `.nbt` greybox por script,
  loot tables dos baús, objetivo do Diário ao entrar, persistência dos Vigias da estrutura, bloqueio de spawn de
  monstros comuns, traduções, guia de troca.
- Fora: Astrolábio e objetivo *"Algo dorme no centro"* (0008); pedestais, lua cheia e sala secreta (0009);
  murais decorativos com lore na parede (0009/0010); construção final bonita (Augusto, depois, troca de `.nbt`);
  Bússola Estelar; sons próprios e balanceamento fino (0010); variações aleatórias de corredores.

## Invariantes (obrigatório; ver system/invariantes.md)
- **Jogador guiado:** o objetivo inicial do Diário já descreve o que procurar e onde (bioma + forma). A cúpula é
  visível de longe, com luz ciano no topo. Ao entrar, o Diário troca o objetivo e diz o que fazer lá dentro. Os
  Vigias já têm dica e bestiário (0006). O tooltip dos fragmentos aponta que eles se encaixam em algo.
- **Servidor autoridade:** geração, loot, persistência e mudança de objetivo rodam no servidor. Nenhum pacote novo;
  o Diário sincroniza pelo attachment existente (só quando muda).
- **Preparado para classes:** nada muda nos números do jogador. Sem atributos ou habilidades novas.
- **Performance:** a checagem "jogador dentro do Observatório" roda **a cada 20 ticks** e **só para jogadores com o
  objetivo `find_ruins`** (os demais saem no primeiro `if`). É uma consulta às referências de estrutura do chunk do
  jogador (sem varrer blocos ou entidades). Worldgen com espaçamento parecido com o de vilas, 3 peças fixas, sem
  feature por chunk. Vigias da estrutura são poucos (3–4) e usam a IA já espaçada da 0006.
- **Data-driven/i18n:** estrutura, conjunto, pools, tag de biomas e loot tables em JSON; peças em `.nbt` trocáveis
  sem código; textos do objetivo via lang (`pt_br` + `en_us`).

## Assets necessários
| Asset | Quem |
|---|---|
| 3 `.nbt` greybox (cúpula, andar 1, arena) | Claude, por script Python (sem dependências) |
| Construção final (substitui os `.nbt`) | Augusto (schematic com licença ok, salvo via Structure Block), depois |
| Blocos | Só vanilla, na paleta dos Construtores (pedra clara, cobre, ciano) |

## Riscos / questões em aberto
- **Terreno:** sem ajuste automático de terreno (`terrain_adaptation: none`), porque o `beard_thin` também escava em
  volta das peças subterrâneas. Em encosta, a cúpula pode ficar mais enterrada de um lado (combina com "soterrado")
  ou com a base aparecendo. O piso da cúpula fica 3 blocos abaixo do chão, o que disfarça desníveis pequenos.
- **Dificuldade Pacífico:** o jogo remove os monstros, inclusive os Vigias da estrutura, e eles não voltam
  (comportamento vanilla).
- **Água subterrânea:** aquíferos ou cavernas encostando nas salas podem vazar água para dentro. Avaliar no teste.
- **Raridade:** espaçamento é palpite (próximo de vilas). Se for difícil de achar, diminuir no teste ou na 0010.
- **Licença do schematic final:** precisa permitir redistribuição; créditos ao autor se pedidos.
