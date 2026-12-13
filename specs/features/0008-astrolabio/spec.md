# [0008] Astrolábio

- Status: concluída
- Tipo: feature
- Ato/Marco: v0.1

## Problema / motivação
O Observatório Soterrado (0007) termina numa arena vazia. Falta o primeiro Vestígio, o **Astrolábio**: o chefe que
fecha o Ato 1 e ensina a mecânica central do mod, **aparar**. Sem ele, o Núcleo do Astrolábio (item da 0005) não
tem fonte e o caminho principal para no meio.

Decidido no kickoff (2026-11-19):
- **O Astrolábio vem dentro do `arena.nbt`**, adormecido no centro. Um por Observatório, sem estado extra no mundo.
  Se todos os jogadores morrem ou saem da arena, ele se cura e volta a dormir. O `.nbt` final do Augusto precisa
  incluir a entidade (fica no guia de troca).
- **A Bússola Estelar fica para uma spec própria** (ainda não teria para onde apontar). A 0008 termina com o drop do
  Núcleo e um objetivo de fim do Ato 1.
- Fase 3 escurece por **efeito no jogador** (Escuridão), sem remover as luzes do piso (decisão da 0007).

Decidido no teste (2026-11-19), pedidos do Augusto:
1. **Bug: barra presa e chefe sem reset ao morrer.** O jogador morreu, renasceu longe; o chunk do chefe descarregou e a
   barra antiga ficou na tela (o vanilla chama `onRemoval`, não `remove`). Correção: limpar a barra em `onRemoval` e
   `stopSeenByPlayer`; **quando o último jogador da arena morre, o chefe reseta na hora** (vida cheia, dorme).
2. **Tutorial com pausa:** as regras de cada fase (e as dicas principais de combate) abrem uma **tela que pausa o jogo**
   (singleplayer) com a explicação e um botão "Entendi". No multiplayer não dá para pausar: quem está lendo **não toma
   dano** (até 15 s) e o chefe segura os ataques se todos os lutadores estiverem lendo. A dica no chat e o Diário
   continuam. Telas: esquiva/aparar, investida do Vigia, primeiro parry, fase 1 (ao despertar), feixe, fase 2, fase 3.
3. **Cicatriz visível:** vira um **efeito permanente** (ícone "Cicatriz da Órbita", duração infinita) que volta sozinho
   depois da morte, do leite e do relog, enquanto a cicatriz existir.
4. **Recompensa sem morrer:** quem vence **sem a Cicatriz** (nunca morreu para ele) recebe também a relíquia
   **Lente Orbital** (mão secundária: janela de aparar maior, por `AttributeModifier`).

Decidido no 2º teste (2026-11-19):
5. **Feixes em X a partir da fase 2** (antes só na 3). A fase 3 fica com a escuridão e o ritmo mais rápido.
6. **Tooltips longos quebram linha** (o da Lente passava da tela; o vanilla não quebra): itens do mod quebram o
   texto do lang em linhas de até 40 caracteres.
7. **Descrição do efeito ao passar o mouse:** o vanilla só mostra nome e tempo; para os efeitos do mod o inventário
   mostra também `effect.fronteira.<id>.description` (primeiro mixin do mod, só cliente).

## Experiência do jogador
1. No andar 1, o objetivo é *"Explore o Observatório"*. Ao descer à arena, o Diário atualiza: **"Algo dorme no
   centro do Observatório"**: *"Uma esfera de anéis de bronze flutua imóvel no meio da arena. Os Construtores
   deixaram um guardião aqui. Aproxime-se preparado."*
2. O jogador vê o **Astrolábio adormecido**: núcleo apagado, anéis parados, flutuando baixo no centro.
3. Ao chegar perto do centro (ou bater nele), ele **desperta**: os anéis começam a girar, o núcleo acende, um som
   grave toca e aparece a **barra de chefe** "Astrolábio". O bestiário dele é liberado no Diário.
4. **Fase 1 (100%–50%): núcleo protegido.** Ele flutua alto e alterna dois ataques, sempre com aviso:
   - **Esferas:** um anel brilha e ele dispara 1–3 esferas lentas no jogador.
   - **Feixe:** uma linha fina de luz marca o caminho por ~1 s; depois um feixe forte passa por ela. Basta sair da
     linha (andar ou esquivar). Primeira vez: dica *"Uma linha de luz marca onde o feixe vai passar. Saia dela."*
   Golpes de espada **batem nos anéis e não causam dano** (som metálico + faíscas). Na primeira vez, dica:
   *"Os anéis protegem o núcleo. Apare as esferas que ele dispara: elas voltam contra ele."* Aparar uma esfera
   (parry da 0004) a manda de volta e ela **causa dano** ao Astrolábio.
5. **Fase 2 (≤50%): ataque direto.** Ele desce, persegue o jogador devagar e prepara um **golpe** (anéis se
   fecham, núcleo pisca, som de carga). Dica (a da visão): *"O núcleo só abre quando você apara um golpe."*
   - **Aparar o golpe** atordoa o Astrolábio: os anéis se abrem e o **núcleo fica exposto** por alguns segundos.
     Aí espada causa dano normal (e a Lâmina Fendida carregada pelo parry brilha aqui).
   - Ele ainda solta feixes de vez em quando. Não dispara mais esferas.
6. **Fase 3 (≤20%): a arena escurece.** Quem está na arena recebe **Escuridão**: só os feixes e o núcleo brilham.
   O ritmo acelera (avisos mais curtos, dois feixes em X, núcleo exposto por menos tempo).
7. **Vitória:** o Astrolábio se desmonta (som + partículas), solta o **Núcleo do Astrolábio** e XP. A barra some.
   Para quem estava na luta: objetivo vira **"O Núcleo do Astrolábio"**: *"O núcleo ainda pulsa, como se
   apontasse para longe. Os Construtores deixaram outros guardiões."* (o gancho para a Bússola e o Ato 2).
   Quem tinha a Cicatriz da Órbita a perde, com aviso no chat.
8. **Derrota:** morrer para o Astrolábio deixa a **Cicatriz da Órbita**: aviso no chat e anotação no Diário.
   Efeito: **−10% de vida máxima à noite** e **+15% de dano sob lua cheia** (à noite). Some ao derrotá-lo.
   Sem ninguém na arena por 10 s, ele se cura, volta ao centro e dorme. O jogador pode voltar e tentar de novo.

## Resultado esperado (critérios de aceite)
- [x] Entidade `fronteira:astrolabe` gerada adormecida no centro da arena de todo Observatório novo; persistente.
      `/summon fronteira:astrolabe` também funciona (casa = onde nasceu).
- [x] Objetivo `act1/awaken_astrolabe` ao entrar na arena com o objetivo `act1/explore_observatory` (nunca regride).
- [x] Desperta ao jogador chegar perto do centro ou ao levar dano; barra de chefe (azul, 10 marcas) só acordado e
      só para jogadores na arena.
- [x] Fase 1: dano corpo a corpo anulado com feedback; esferas aparadas voltam e causam dano; feixes com aviso.
- [x] Fase 2 em ≤50%: golpe direto com aviso; parry no golpe → núcleo exposto (dano normal) por um tempo.
- [x] Fase 3 em ≤20%: Escuridão nos jogadores da arena enquanto durar; avisos mais curtos; feixes em X.
- [x] Todo ataque tem aviso visual + sonoro (≥ 0,75 s na fase 3).
- [x] Morte: drop do Núcleo do Astrolábio (loot table), XP, objetivo `act1/astrolabe_defeated` e remoção da
      Cicatriz para os jogadores da arena.
- [x] Morrer para ele aplica a Cicatriz da Órbita (salva, sobrevive à morte e ao relog); modificadores de atributo
      só à noite / lua cheia; some ao vencê-lo.
- [x] Reset: sem jogador válido na arena por 10 s → vida cheia, fase 1, volta ao centro, dorme, barra some.
- [x] Dicas de primeira vez (núcleo protegido, feixe, fase 2) e anotações do Diário (bestiário, cicatriz).
- [x] Greybox da arena regenerado pelo script com o Astrolábio no centro; guia de troca atualizado.
- [x] (teste) Barra some ao morrer/sair/descarregar; morte do último lutador reseta o chefe na hora.
- [x] (teste) Telas de tutorial com pausa (7) com teclas reais; sem dano enquanto lê no multiplayer; chefe segura ataques.
- [x] (teste) Efeito "Cicatriz da Órbita" infinito, reaplicado após morte/leite/relog; some ao vencer.
- [x] (teste) Lente Orbital entregue a quem vence sem a Cicatriz; tooltip explica.
- [x] (2º teste) Feixes em X desde a fase 2; tooltips de item quebrados em linhas; descrição da Cicatriz no mouse.

## Escopo
- Dentro: entidade do chefe (IA de 3 fases, boss bar, modelo, renderer, texturas), projétil Esfera Astral, feixes,
  Cicatriz da Órbita (dados + modificadores), objetivos/anotações/dicas, loot table, `arena.nbt` com a entidade,
  generalizar o "fui aparado" (Vigia e Astrolábio), traduções.
- Fora: Bússola Estelar (spec própria); sons próprios e música (0010); advancements (0010); escala de vida por
  número de jogadores; balanceamento fino (0010); pedestais/segredo (0009); config para desligar dicas.

## Invariantes (obrigatório; ver system/invariantes.md)
- **Jogador guiado:** objetivo ao chegar na arena; despertar com som + barra; bestiário ao despertar; toda investida,
  esfera e feixe com aviso; dicas de primeira vez explicando a regra de cada fase (núcleo protegido → apare as
  esferas; feixe → saia da linha; fase 2 → apare o golpe); Cicatriz explicada no chat e no Diário; objetivo pós-vitória.
- **Servidor autoridade:** IA, dano, fases, feixes (checagem de acerto), Cicatriz, objetivos e loot no servidor.
  Nenhum pacote novo: o cliente recebe só dados sincronizados da entidade (fase, ataque, ângulo do feixe) e o
  `PlayerData` existente.
- **Preparado para classes:** a Cicatriz altera o jogador **só por `AttributeModifier`** (`max_health`,
  `attack_damage`). O parry continua sendo a `Ability` da 0004; janela/custo seguem como atributos.
- **Performance:** checagens de presença/objetivo/reset a cada 10–20 ticks, iterando só `level.players()` (poucos)
  com teste de cilindro barato. Por tick: só a máquina de estados do ataque atual; acerto do feixe = distância
  ponto-reta para os jogadores da barra (sem varrer entidades). Máx. 3 esferas vivas, vida curta. Escuridão
  reaplicada a cada 20 ticks. Cicatriz checada a cada 20 ticks só para quem tem cicatriz. Feixe desenhado no cliente
  a partir de dados sincronizados (sem rajada de pacotes de partícula).
- **Data-driven/i18n:** loot em JSON; entidade no `.nbt`; todos os textos (nome, objetivos, dicas, bestiário,
  cicatriz) em `pt_br` e `en_us`. Números do chefe em `AstrolabeTuning` (como `SentinelTuning`).

## Assets necessários
| Asset | Quem |
|---|---|
| Modelo do Astrolábio (núcleo + 3 anéis, `EntityModel` em Java) | Claude |
| Textura do Astrolábio (bronze/cobre + ciano) + camada emissiva (núcleo/anéis acesos) | Claude, por script (como na 0006); Augusto refina se quiser |
| Textura 16×16 da Esfera Astral (item interno, fora do criativo) | Claude, por script |
| Feixe | Desenhado pelo renderer (quad emissivo), sem textura nova se possível |
| `arena.nbt` com a entidade no centro | Claude, regenerando pelo script da 0007 |
| Sons | Vanilla re-tunados (próprios na 0010) |

## Riscos / questões em aberto
- **Balanceamento** (vida 200, dano das esferas/feixe/golpe, janelas): palpites; calibrar no teste em `AstrolabeTuning`.
- **Desenho do feixe no renderer (26.1, render states + `submit`)**: se o quad emissivo complicar, plano B é
  partícula com orçamento (só no disparo, não no aviso inteiro).
- **Escuridão pulsa** (efeito do Warden): pode ficar escuro demais. Plano B: Cegueira fraca, ou duração curta.
- **Multiplayer:** sem escala de vida por jogador; vários jogadores tornam a luta mais fácil. Fica para a 0010.
- **Cicatriz no Nether/End:** "noite" não existe lá (`isDarkOutside` = falso): sem efeito fora do Overworld. Aceito.
- **Pacífico:** diferente dos Vigias, o chefe **não some** (sumiria para sempre da estrutura): fica dormindo e só
  desperta fora do Pacífico.
- **Tempestade de dia** conta como "noite" para a Cicatriz (céu escuro). Aceito e explicado no Diário.
- **Escuridão** limita a névoa a ~15 blocos: a arena tem 24 de diâmetro, o lado oposto some. Avaliar no teste.
