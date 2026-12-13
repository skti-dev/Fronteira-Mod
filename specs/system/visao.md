# Visão — Fronteira Partida (nome provisório)

> Mod de aventura para Minecraft 26.1.x (Fabric), **inspirado no clima** de Shangri-La Frontier:
> monstros únicos com lore, cenários secretos, combate que recompensa habilidade e um mistério
> montado aos poucos. **Nomes, criaturas e história são originais.**

Mod ID: `fronteira` · Outras ideias de nome: *Horizonte Partido*, *Vestígios*.

---

## 1. Pilares

| Pilar | No nosso mod |
|---|---|
| **Vestígios** (monstros únicos) | 7 chefes-guardiões, cada um com bioma, regras e mecânica próprias |
| **Segredos** (cenários ocultos) | Eventos escondidos (horário, lua, item, ação incomum) que liberam salas, NPCs e itens |
| **Combate com skill** | Esquiva (dash), aparar (parry) com timing, estamina e ataques com aviso visual |
| **Mundo com mistério** | Diário do Caçador que se preenche com murais, memórias e anotações |
| **Equipamento esquisito** | Relíquias com efeitos ativos e trade-offs |
| **Cicatrizes** | Sobreviver (ou perder) para um Vestígio deixa uma marca: debuff com um lado bom |
| **Jogador guiado** | O jogador **nunca fica perdido**. Ver seção 2 |
| **Classes** (futuro) | Estilos de jogo que modificam atributos e liberam habilidades. Ver seção 5 |

---

## 2. Princípio: o jogador nunca fica perdido

Segredos podem ser difíceis de *achar*, mas o jogador sempre sabe **o que fazer a seguir** no
caminho principal. Ferramentas (em ordem de intrusividade):

1. **Diário do Caçador**: sempre mostra o **Objetivo atual** do caminho principal e as pistas já
   coletadas. É a "fonte da verdade" do progresso.
2. **Pistas no mundo**: murais, partículas, sons e estruturas visíveis de longe guiam sem texto.
3. **Bússola Estelar**: aponta para o próximo Vestígio depois de cada chefe.
4. **Toasts/dicas contextuais**: na primeira vez que algo acontece (primeira estamina zerada, primeiro
   parry, primeiro contato com um Vestígio). Uma vez só, desligáveis na config.
5. **Aba de advancements própria**: árvore visual do caminho (Atos → Vestígios → Segredos).
6. **Telegrafia em combate**: todo ataque forte tem aviso (som + visual) com tempo para reagir.
   Morrer tem que parecer justo.

**Segredos:** o Diário registra "*Algo neste lugar parece incompleto...*" quando o jogador passa
perto de um segredo ainda não resolvido. Ele sabe que *existe*, mas precisa descobrir *como*.

---

## 3. A história

### Premissa
Muito antes dos aldeões existiu a **Era dos Construtores**, uma civilização que mapeava as estrelas
e moldava a terra. Ela desapareceu deixando sete **Vestígios**: guardiões construídos (ou
corrompidos) para proteger algo. Cada Vestígio guarda um **Fragmento de Memória**. Juntando os sete,
o jogador reconstrói o mapa do **Horizonte Partido**, a cidade flutuante para onde os Construtores
foram.

Mistério central (revelado aos poucos): *os Construtores não sumiram, eles se selaram junto com algo
que eles mesmos criaram.*

### Os 7 Vestígios

| # | Vestígio | Onde | Mecânica que ensina | Recompensa-chave |
|---|---|---|---|---|
| 1 | **Astrolábio** | Observatório Soterrado (planícies/floresta) | **Aparar** | Bússola Estelar |
| 2 | **Maré de Areia** | Deserto, cânion de dunas | **Esquiva** | Botas do Deslize |
| 3 | **Coro Abissal** | Ruínas no oceano profundo | **Gestão de fôlego** | Guelra de Cristal |
| 4 | **Ferreiro Congelado** | Picos nevados, forja abandonada | **Equipamento** (rouba e reforja armas) | Bigorna Antiga |
| 5 | **Juiz das Cinzas** | Nether, tribunal de basalto | **Regras** (cada fase proíbe algo) | Selo do Veredito |
| 6 | **O Silêncio** | Deep Dark | **Furtividade** | Manto Mudo |
| 7 | **O Arquiteto** | Dimensão Horizonte Partido | Tudo junto | Final |

### Atos
- **Ato 1: O Primeiro Vestígio** (MVP): descobrir o Observatório e entender que existe algo maior.
- **Ato 2: Rastro dos Construtores**: Vestígios 2 a 4, NPC Cartógrafa Errante, upgrades.
- **Ato 3: O Julgamento**: Vestígios 5 e 6, a verdade aparece no Diário. *(Bom momento para liberar classes.)*
- **Ato 4: Horizonte Partido**: reparar o portal, nova dimensão, chefe final.

---

## 4. MVP (v0.1): "O Primeiro Vestígio"

### Fluxo guiado do jogador
1. Ao entrar no mundo pela primeira vez, o jogador recebe o **Diário do Caçador**.
   Objetivo: *"Procure ruínas dos Construtores. Cúpulas rachadas costumam aparecer em planícies e florestas."*
2. Vê a cúpula de longe e entra. O Diário atualiza: *"Explore o Observatório."*
3. Enfrenta **Vigias de Pedra**. Primeiro contato: dica de esquiva e parry.
4. Acha murais (lore) e chega à arena. Diário: *"Algo dorme no centro do Observatório."*
5. Luta contra o **Astrolábio**. Na fase 2, dica: *"O núcleo só abre quando você apara um golpe."*
6. Vitória: **Núcleo do Astrolábio** → crafta a **Bússola Estelar**. Objetivo do Ato 2 aparece.

### Estrutura: Observatório Soterrado
- Ruína meio enterrada em planícies e florestas; cúpula rachada visível de longe.
- Andar 1: corredores, murais (lore) e baús. Andar 2: arena circular com o Astrolábio adormecido.
- **Segredo:** colocar os 3 *Fragmentos de Mural* nos pedestais **durante a lua cheia** abre uma sala
  com uma relíquia extra e a primeira página "verdadeira" do Diário.

### Mob: Vigia de Pedra
- Constructo que patrulha o Observatório. Ataque com aviso (olhos brilham, ele recua, investe).
- Drop: *Fragmento de Núcleo*.

### Chefe: Astrolábio
- **Fase 1:** anéis disparam feixes em padrões; núcleo protegido.
- **Fase 2 (≤50%):** ataca direto; um **parry** atordoa e expõe o núcleo.
- **Fase 3 (≤20%):** arena escurece, só os feixes iluminam, ritmo acelera.
- **Cicatriz da Órbita** (morrer para ele): −10% de vida máxima à noite, +15% de dano sob lua cheia.
  Some ao derrotá-lo.

### Itens
| Item | Função |
|---|---|
| Diário do Caçador | Objetivo atual, lore, bestiário |
| Fragmento de Mural (×3) | Lore + chave do segredo |
| Fragmento de Núcleo | Material de craft |
| Lâmina Fendida | Espada; parry perfeito recarrega um golpe carregado |
| Amuleto de Fôlego | Relíquia: +estamina máxima |
| Núcleo do Astrolábio | Drop do chefe |
| Bússola Estelar | Aponta para o próximo Vestígio |

---

## 5. Classes (futuro, mas a arquitetura já prevê)

Ideia: no Ato 3 o jogador escolhe uma **Vocação** (nome provisório). Exemplos: *Duelista* (parry
mais largo), *Batedor* (dash extra, menos vida), *Guardião* (bloqueio consome menos estamina),
*Arcanista* (relíquias recarregam mais rápido).

Como o código já se prepara (detalhes em [arquitetura.md](./arquitetura.md)):
- Todo número do jogador (estamina, janela de parry, alcance do dash...) é um **atributo** modificável.
- Dash e parry são **habilidades** registradas, não código fixo. Uma classe só "concede" habilidades.
- Classes serão **data-driven** (JSON): adicionar uma classe nova não exige mexer no núcleo.
- Hoje todo jogador tem a vocação implícita **Aventureiro** (sem bônus).
