# Tarefas — [0013] Maré de Areia

> Primeira tarefa: criar a branch `feat/0013-mare-de-areia` a partir de `staging`.

## Comum / servidor
- [x] T1 Branch `feat/0013-mare-de-areia`; spec `em implementação`.
- [x] T2 `SandTideTuning`, `SandTidePhase`, `SandTideAttack` — nenhum número da luta fora do tuning — invariante: classes, dados.
- [x] T3 `VestigeArena` (lutadores, participantes, barra, escala de vida, leitura de tutorial) — sem tocar no
      `Astrolabe` — invariante: performance (loops por índice, escala só quando sobe).
- [x] T4 Registros: `ModEntities.SAND_TIDE` (+ atributos), `ModItems.TIDE_CORE`, `ModEffects.TIDE_SCAR`, sons,
      `ModAttachments.LAST_DASH` — compila.
- [x] T5 `SandTide`: dados sincronizados, salva + descarte ao carregar + `setPersistenceRequired`, casa/heartPos, checagem lenta, fases por vida, emergir,
      afundar/sumir (10 s sem ninguém ou último lutador morto), `hurtServer` só em EXPOSED/TIRED, `die` com núcleo por
      participante + objetivo + `markSpent` + tirar cicatriz, `onRemoval`/`stopSeenByPlayer` limpam a barra —
      invariante: servidor, guiado.
- [x] T6 `SandTideCombat`: FAN (3/5 linhas, sopro de 10 ticks), WAVE (anel, só no chão, 1 acerto por onda), DIVE/BURST
      (círculo fixo, duplo na fase 3), EXPOSED/TIRED, pausas e escolha por fase; avisos ≥ 20 ticks (≥ 15 na fase 3) —
      invariante: guiado (telegrafia), performance (buffers pré-alocados, contagem fixa de partículas).
- [x] T7 Esquiva perfeita: `DashAbility` grava `LAST_DASH` (tick + posição); resolução por golpe com a regra "dentro da área ao esquivar, fora no golpe" (geométrica);
      `onPerfectDodge` (EXPOSED, som, partículas, dica) — invariante: servidor, classes.
- [x] T8 Coração: blockstate `spent`, salvar `spent`, chamar a Maré (≤ 8 blocos, não Pacífico, nenhuma Maré na caixa da
      câmara: busca só com jogador perto), `markSpent`; sem partículas apagado — invariante: performance (mesmo intervalo
      de 20 ticks).
- [x] T8b FAN e WAVE com conjunto de "já atingidos" por golpe (um acerto por lutador); esquiva perfeita no bote cancela o
      segundo círculo e a volta; lançamentos e empurrões no tuning; dica `tide_shielded` (golpe na areia) — invariante:
      guiado, dados.
- [x] T9 Cicatriz da Maré em `ScarService` (morte por `SandTide`, efeito, `max_stamina` −20%, `dash_distance` +20%,
      remover) — invariante: classes.
- [x] T10 Diário/dicas: `act2/tide_defeated` + `JournalPath`; `HintService` (wake, dodge, burrow, storm, bestiário);
      `TutorialService` (wake, burrow, storm) — invariante: guiado.

## Cliente
- [x] T11 `SandTideModel` + `SandTideRenderState` + `SandTideRenderer` (camada emissiva nos olhos; giro dos anéis;
      máscara cai em EXPOSED/TIRED; corpo afunda em DIVE e ao sumir); registro do renderer e do layer — a Maré aparece e
      anima nas fases.

## Recursos
- [x] T12 Texturas por script `tools/textures/sand_tide_0013.py` (corpo, emissiva, núcleo, ícone da cicatriz, Coração
      apagado) + modelos/itens/blockstate `spent`.
- [x] T13 Sons (14 eventos, vanilla re-tunados, tom final ≥ 0,5) + legendas.
- [x] T14 Lang `pt_br` + `en_us`: entidade, barra, objetivos (texto novo de `canyon_depths`, `tide_defeated`), dicas,
      tutoriais, bestiário, cicatriz (ganhou/perdeu, Diário, efeito + descrição), item + tooltip, mensagens de
      núcleo/esquiva, advancements, legendas — nenhuma chave crua.
- [x] T15 Advancements `vestige/sand_tide` e `secret/tide_scar`.

## Validação final (Definition of Done)
- [x] `./gradlew build` verde, sem novos warnings relevantes
- [x] Teste automático: mundo de teste com datapack que coloca o cânion, põe um jogador perto do Coração e confere no
      log que a Maré foi chamada uma vez só (sem erro de dados/registro)
- [x] `./gradlew runClient`: fluxo da spec validado no jogo pelo Augusto
- [x] Textos com tradução `pt_br` e `en_us`
- [x] Sem lógica pesada por tick/frame (invariante de performance revisada)
- [x] Augusto testou e aprovou → merge `--no-ff` em `staging`
