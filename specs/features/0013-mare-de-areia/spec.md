# [0013] Maré de Areia

- Status: concluída
- Tipo: feature
- Ato/Marco: v0.2 (Ato 2, Vestígio 2: parte 2 de 3)

## Problema / motivação
O Cânion das Dunas (0012) termina na câmara do poço, com o Coração de Areia e o texto "algo grande dorme embaixo".
Falta o **Vestígio 2, a Maré de Areia**: o chefe que ensina a **Esquiva**, assim como o Astrolábio ensinou a aparar. Os
Respiradouros do corredor já treinaram o ritmo de "esperar o aviso e cruzar na hora"; a luta cobra isso de verdade.

Decidido no kickoff (2026-11-20):
- **Quem chama a Maré é o Coração de Areia**, não um `.nbt` com a entidade dentro. Motivo: cânions gerados na 0012 já
  existem nos mundos de teste e nasceram sem chefe. O Coração guarda no mundo se ela já foi vencida (uma por cânion,
  como o Astrolábio é um por Observatório).
- **A luta não continua pela metade:** se todos saem ou morrem, a Maré afunda e some; o Coração a chama de novo quando
  alguém volta. Nada da luta vai para o save.
- **A regra da luta é a esquiva perfeita:** ela só fica vulnerável quando o jogador **esquiva (dash) no último instante**
  e escapa de um golpe. Para ninguém travar, ela também **cansa** depois de uma sequência de ataques sem ser punida
  (janela menor). Paralelo direto com o "apare o golpe" do Astrolábio.
- **Recompensa desta feature: o Núcleo da Maré** (item de progresso). As **Botas do Deslize** ficam para a 0014, que usa
  o núcleo. A 0013 fecha com o Diário dizendo o que vem, sem prometer o que não existe.
- Música de chefe: a mesma faixa provisória do Astrolábio (a escolha é por barra de chefe). Faixa própria fica no backlog.

## Experiência do jogador
1. No fundo do cânion, ao chegar a ≤ 8 blocos do Coração de Areia, a areia do poço ferve (partículas + som grave) e a
   **Maré de Areia emerge**: uma máscara de bronze com olhos ciano sobre uma coluna de anéis de arenito que giram. Barra
   de chefe "Maré de Areia". O Diário: **"A Maré de Areia"**: *"A areia do poço se ergueu como uma onda com rosto. Ela
   só se expõe quando erra: esquive no último instante."* Bestiário liberado.
2. **Tela de tutorial** (pausa no singleplayer, como na 0008): *"A Maré de Areia não sente golpes enquanto a areia a
   protege. Todo ataque dela avisa com luz ciano no chão. Espere até o último instante e use a esquiva (%1$s) para sair
   da área: uma esquiva perfeita a deixa atordoada e exposta. Se ela atacar muito sem errar, cansa e se expõe por pouco
   tempo."*
3. **Fase 1 (100%–50%): a maré.** Ela fica no centro e alterna, sempre com aviso de ~1 s (luz ciano no chão + som):
   - **Leque:** 3 linhas de areia saem dela em leque na direção do jogador. Luz ciano marca as linhas; depois um sopro
     contínuo de meio segundo (como os Respiradouros) fere e empurra quem estiver numa delas.
   - **Onda:** um anel de areia se espalha do centro até a parede. Um anel de luz no chão em volta dela avisa. A frente
     da onda fere e joga para trás quem está **no chão** quando ela passa: dá para pular por cima ou esquivar através.
   Golpes de espada em areia fazem só um chiado (som + partículas) e, na primeira vez, repetem a dica.
4. **Esquiva perfeita:** se o jogador estiver **dentro** da área marcada, der a esquiva até ~0,5 s antes do golpe e
   não for atingido, ouve-se um estalo, aparece um brilho ciano nele, e a Maré fica **exposta**: a máscara cai até o
   chão, os anéis param, ~3 s para bater. Primeira vez: dica *"Esquiva perfeita! Ela está exposta: ataque agora."*
5. **Cansaço:** depois de 4 ataques sem ser exposta, ela se expõe sozinha por ~2 s (mais curto). O jogador sempre avança.
6. **Fase 2 (≤50%): o bote.** Tela de tutorial curta. Ela passa a **mergulhar** na areia (some sob o chão, não toma
   dano) e marca um círculo de luz ciano sob o jogador; ~1 s depois **irrompe** ali, fere e lança para cima quem estiver
   dentro. Esquiva perfeita no bote a deixa presa exposta no lugar. O Leque continua; a Onda some.
7. **Fase 3 (≤20%): tempestade.** Uma tempestade de areia sobe (partículas, dentro do orçamento), os avisos encurtam
   para ~0,75 s, o Leque ganha 5 linhas e o bote vem em dupla (dois círculos seguidos). Tela de tutorial curta.
8. **Vitória:** a máscara se parte, a coluna desaba em areia (partículas + som). Cada participante recebe um **Núcleo da
   Maré** e XP. O Coração de Areia se apaga (não chama mais ninguém). Diário: **"O Núcleo da Maré"**: *"Uma pedra
   quente que ainda escorre areia entre os dedos. Os Construtores forjavam algo com isto: falta descobrir onde."* Quem
   tinha a Cicatriz da Maré a perde.
9. **Derrota:** morrer para ela deixa a **Cicatriz da Maré**: ícone permanente, aviso e anotação no Diário. Efeito:
   **−20% de estamina máxima** e **+20% de alcance da esquiva**. Some ao vencê-la. Se todos morrem ou saem da câmara, ela
   afunda (som), a barra some e o Coração a chama de novo na volta, com vida cheia.

## Resultado esperado (critérios de aceite)
- [x] Entidade `fronteira:sand_tide` (2,5 × 4 blocos), chamada pelo Coração de Areia quando um jogador (sobrevivência/
      aventura, não espectador) chega a ≤ 8 blocos, se o Coração não estiver vencido e não houver Maré ativa dele. Fora do
      Pacífico. `/summon` também funciona (casa = onde nasceu; sem Coração, não marca vitória em bloco nenhum).
- [x] Não continua pela metade: ao ser carregada de um save ela some no primeiro tick (o Coração chama outra). Sem
      duplicatas: o Coração confere se já há uma Maré na câmara antes de chamar. Sem despawn por distância.
- [x] Barra de chefe (amarela, 10 marcas) só para jogadores na câmara; escala de vida no multiplayer igual à do Astrolábio.
- [x] Fase 1: Leque (3 linhas) e Onda, com aviso ≥ 1 s; dano corpo a corpo anulado com feedback.
- [x] Esquiva perfeita: dash nos últimos 10 ticks antes do golpe, **começando dentro da área de perigo**, sem ser
      atingido (geometricamente) → exposta por 60 ticks (40 na fase 3), dano normal. Esquivar do lado de fora não conta.
      Cansaço: 4 ataques sem exposição → exposta por 40 ticks.
- [x] Fase 2 em ≤ 50%: bote com círculo de aviso ≥ 1 s; mergulhada não toma dano; Leque continua.
- [x] Fase 3 em ≤ 20%: avisos ≥ 0,75 s, Leque de 5 linhas, bote duplo, tempestade de partículas com orçamento.
- [x] Todo ataque com aviso visual + sonoro.
- [x] Vitória: Núcleo da Maré (`fronteira:tide_core`) por participante (sem ninguém: cai no chão), XP, objetivo
      `act2/tide_defeated`, Coração vencido (blockstate `spent`, sem partículas), Cicatriz removida.
- [x] Derrota: Cicatriz da Maré (`tide`), efeito permanente `fronteira:tide_scar` com descrição, modificadores de atributo
      (`max_stamina` −20%, `dash_distance` +20%); reset imediato quando o último lutador morre; reset após 10 s sem ninguém.
- [x] Objetivos: `act2/canyon_depths` ganha o texto da luta; `act2/tide_defeated` novo. `JournalPath` atualizado.
- [x] Dicas/tutoriais: `tide_wake` (regra), `tide_dodge` (primeira esquiva perfeita), `tide_burrow` (fase 2),
      `tide_storm` (fase 3). Bestiário `bestiary/sand_tide`. Entrada `scar/tide`.
- [x] 2 advancements: **"Maré baixa"** (vencer) e um secreto **"Cicatriz da Maré"** (morrer para ela), no padrão da 0011.

## Escopo
- Dentro: entidade + modelo/renderer/texturas, ataques e fases, esquiva perfeita (marca de "último dash" no jogador),
  chamada/estado no Coração, Cicatriz da Maré (efeito + atributos), Núcleo da Maré (item, textura, tooltip), objetivos,
  dicas/tutoriais, bestiário, advancements, sons (vanilla re-tunados), traduções.
- Fora: Botas do Deslize e o uso do núcleo (0014); recompensa extra "sem cicatriz" (o Astrolábio tem a Lente; aqui fica
  para depois); música própria; refatorar o Astrolábio para dividir código com ela (ver riscos); construção final da câmara.

## Invariantes (obrigatório; ver system/invariantes.md)
- **Jogador guiado:** o Diário já levou até a câmara; ao emergir, Diário + tutorial com pausa explicam a regra; cada
  fase tem tutorial; todo ataque tem aviso visual (luz ciano no chão, a cor de alerta do mod) e sonoro com ≥ 1 s
  (≥ 0,75 s na fase 3); a esquiva perfeita tem feedback imediato (som + brilho + dica na primeira vez); o cansaço garante
  progresso mesmo sem dominar a esquiva; a Cicatriz e a vitória são explicadas no chat e no Diário.
- **Servidor autoridade:** IA, ataques, acertos, esquiva perfeita (a marca de dash é gravada no servidor pela
  `DashAbility`, nunca enviada pelo cliente), vida, fases, recompensa, cicatriz e objetivos rodam no servidor. Nenhum
  pacote novo: o cliente lê fase/ataque/submersão por dados sincronizados da entidade e desenha.
- **Preparado para classes:** a esquiva usada é a `DashAbility` (atributos `dash_*`); a Cicatriz mexe em `max_stamina` e
  `dash_distance` só por `AttributeModifier`. Números do chefe em `SandTideTuning`.
- **Performance:** a Maré só existe durante a luta. Checagem lenta (presença, barra, fase) a cada 20 ticks. Ataques:
  acerto por conta de geometria contra a lista de lutadores (poucos, loop por índice), sem `getEntities` nem varredura de
  blocos. Partículas de aviso a cada 5 ticks, com contagem fixa e opções constantes. O Coração continua a cada 20 ticks.
  A marca de dash (tick + posição) é um registro num attachment não persistente (uma escrita por dash).
- **Data-driven/i18n:** textos via lang; loot de XP por atributo; advancements, efeito (ícone), modelo do item e sons em
  JSON; números em `SandTideTuning`.

## Assets necessários
| Asset | Quem |
|---|---|
| Modelo da Maré (`EntityModel` em Java: máscara, coluna de 4 anéis, olhos) | Claude |
| Texturas: corpo, camada emissiva (olhos/veios), Núcleo da Maré, ícone da Cicatriz, Coração apagado | Claude, por script (`tools/textures/sand_tide_0013.py`) |
| Sons | Vanilla re-tunados no `sounds.json` (emergir, afundar, avisos, sopro, onda, bote, exposta, ferida, morte) |
| Música | A faixa provisória do Astrolábio |

## Riscos / questões em aberto
- **Esquiva perfeita difícil de ler:** a janela (10 ticks, ≤ 2 blocos) é palpite. Se ficar difícil, o cansaço segura o
  progresso; ajustar em `SandTideTuning` no teste.
- **Pular a Onda vs. a esquiva no chão:** o dash só funciona no chão; quem pula escapa da onda mas não ganha esquiva
  perfeita. Intencional: pular é a saída segura, esquivar é a saída que pune.
- **Código parecido com o do Astrolábio** (lutadores, barra, escala, reset): para não arriscar o Astrolábio, a 0013 tira
  essa parte para uma classe nova `VestigeArena` usada só pela Maré. Passar o Astrolábio para ela fica no backlog.
- **Chunk descarregado no meio da luta:** a Maré é salva com o chunk (para o descarregamento limpar a barra) e se
  descarta no primeiro tick ao carregar; o Coração chama outra e a luta recomeça. (O Astrolábio também recomeça do zero,
  mas por outro caminho: ele volta a dormir.)
- **Multiplayer:** escala de vida e um núcleo por participante, como o Astrolábio na 0011.
