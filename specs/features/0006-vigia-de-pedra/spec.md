# [0006] Vigia de Pedra

- Status: concluída
- Tipo: feature
- Ato/Marco: v0.1

## Problema / motivação
O Observatório (0007) precisa de um inimigo que **ensine** a esquiva e o aparar antes do Astrolábio (0008).
O Vigia de Pedra é esse professor: um constructo lento cuja investida é forte, mas **sempre avisada**.
Ele também é a fonte do **Fragmento de Núcleo** (material da Lâmina Fendida e do Amuleto de Fôlego, 0005),
cujo tooltip já promete *"Cai dos Vigias de Pedra"*.

Decidido no kickoff:
- **Spawn:** só ovo (criativo) e `/summon` nesta feature. Na 0007 ele passa a nascer dentro do Observatório.
  Sem spawn natural solto.
- **Parry na investida:** atordoa de verdade (~2 s parado, olhos apagados): janela para bater.

## Experiência do jogador
1. Encontra um Vigia (hoje: ovo/comando; na 0007, no Observatório). Constructo de pedra clara com placas de
   bronze e dois olhos ciano apagados. Anda devagar, passos pesados de pedra.
2. **De perto** (≤ ~3 blocos) ele dá socos comuns: fracos, com o balanço de braço do vanilla.
3. **De média distância** (~4 a 12 blocos, com linha de visão) ele prepara a **investida**:
   - **Aviso (1 s):** para, encara o jogador, os **olhos acendem** (ciano → branco), recua um passo e
     aparecem faíscas ciano; toca um som agudo de alerta. A direção da investida **trava no fim do aviso**.
   - **Investida (até ~0,75 s):** dispara em linha reta. Se encostar no jogador: dano forte + empurrão.
   - **Fim:** fica ~1 s parado se errou (janela para contra-atacar). Se bater numa parede, fica **tonto**
     (~1,5 s) com estrelinhas: errar a investida é castigado.
4. **Como reagir** (o jogo ensina):
   - Na **primeira vez** que um Vigia prepara a investida contra ele: dica no chat
     *"Os olhos do Vigia brilham: ele vai investir em linha reta. Esquive para o lado (V) ou apare (R) na hora do impacto."*
     e o Diário ganha a anotação **"Vigia de Pedra"** (bestiário) para reler depois.
   - **Esquivar** para o lado: a investida passa reto (direção travada).
   - **Aparar** no impacto: o golpe é anulado (como hoje) e o Vigia fica **atordoado ~2 s**: olhos apagam,
     cabeça baixa, partículas de atordoamento, não anda nem ataca. Carrega a Lâmina Fendida (já funciona).
5. Ao morrer pelo jogador: **1 Fragmento de Núcleo** (+0–1 com Pilhagem) e XP. A anotação do Diário menciona o drop.
6. No criativo: **Ovo de Vigia de Pedra** na aba de ovos.

## Resultado esperado (critérios de aceite)
- [x] Entidade `fronteira:stone_sentinel` registrada, hostil, com atributos próprios (vida 30, armadura 6,
      dano 4, resistência a empurrão média, lenta) e nome traduzido.
- [x] Soco comum de perto (sem aviso especial, dano fraco).
- [x] Investida com 3 etapas visíveis: aviso de 1 s (olhos acesos + recuo + faíscas + som) → investida reta com
      direção travada → recuperação. Dano forte só se encostar no alvo durante a investida.
- [x] Bater na parede durante a investida → tonto ~1,5 s.
- [x] Parry na investida → atordoado ~2 s (sem IA, olhos apagados, partículas). Parry no soco comum mantém o
      efeito atual (empurrão + lentidão).
- [x] Dica `hint.fronteira.first_sentinel_charge` (uma vez por jogador) + anotação `fronteira:bestiary/stone_sentinel`
      liberadas na primeira investida preparada contra o jogador.
- [x] Loot table em JSON: 1 Fragmento de Núcleo (+0–1 por nível de Pilhagem), só se morto pelo jogador
      (parry conta como golpe do jogador, já existe).
- [x] Modelo próprio (Java) + textura 64×64 na paleta dos Construtores; olhos emissivos acesos só no aviso/investida.
- [x] Animações simples: andar, aviso (inclina para trás), investida (inclina para frente), atordoado (cabeça baixa).
- [x] Ovo de spawn com textura própria, na aba de ovos do criativo.
- [x] Sons vanilla re-tunados (passos, dano, morte, aviso, impacto).

## Escopo
- Dentro: entidade, IA (soco + investida + tontura + atordoamento por parry), modelo, renderer, camada dos olhos,
  textura e ovo por script, loot table, sons vanilla, dica, anotação do bestiário, traduções.
- Fora: spawn natural e no Observatório (0007); variações de Vigia; sons próprios (0010); objetivo do Diário
  "Explore o Observatório" (0007); balanceamento fino (0010); config para desligar dicas (backlog).

## Invariantes (obrigatório; ver system/invariantes.md)
- **Jogador guiado:** a investida tem telegrafia de 1 s (olhos, recuo, faíscas, som). A primeira vez gera dica com
  as teclas e anotação no Diário (bestiário) explicando o padrão, a resposta (esquiva lateral ou aparar) e o drop.
  Errar a investida tem consequência visível (tontura). O tooltip do Fragmento de Núcleo já aponta para o Vigia.
- **Servidor autoridade:** IA, estados, dano, atordoamento, loot, dica e Diário rodam no servidor. O cliente só
  recebe o **estado** (1 byte sincronizado) e desenha olhos/animações. Nenhum pacote novo cliente→servidor.
- **Preparado para classes:** nada de número fixo **no jogador**: a defesa é o parry/dash existentes (atributos de
  janela, custo e cooldown). Números do Vigia são atributos vanilla de mob + constantes num só lugar (`SentinelTuning`).
- **Performance:** a investida só checa colisão com o **próprio alvo** (1 caixa, sem varrer entidades) e só durante a
  investida (≤ 15 ticks). Goal de investida checa condições a cada ~10 ticks. Estado sincronizado só ao mudar.
  Partículas com orçamento (poucas, só nas transições/aviso). Render sem alocação por frame.
- **Data-driven/i18n:** loot table em JSON; nome, ovo, dica e anotação via lang (`pt_br` + `en_us`).

## Assets necessários
| Asset | Quem |
|---|---|
| Modelo do Vigia (`EntityModel` em Java) | Claude |
| Textura 64×64 do Vigia + textura dos olhos (emissiva) | Claude, por script Python/PIL (1ª versão); Augusto refina se quiser |
| Textura 16×16 do ovo | Claude, por script |
| Sons | Vanilla re-tunados (sem arquivo novo) |

## Riscos / questões em aberto
- Números (vida 30, dano 4/9, tempos de 1 s / 2 s) são palpites: calibrar no teste e na 0010.
- A investida usa movimento direto (não pathfinding): pode subir degraus de 1 bloco mal ou parar em quinas. Aceito
  (parar = "bateu na parede" = tontura).
- Sem spawn natural, só dá para testar no criativo até a 0007.
- **Para a 0007 (decidido no teste, 2026-11-19):** o Observatório tem **vários** Vigias (3–4, espalhados pelos
  corredores do andar 1, encontrados 1–2 por vez). Os números atuais (vida 30, dano 4/9) foram aprovados para isso.
  Se a 0007 acabar com **um só** Vigia, subir vida e dano em `SentinelTuning`.
