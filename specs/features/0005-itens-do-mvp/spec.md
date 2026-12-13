# [0005] Itens do MVP

- Status: concluída
- Tipo: feature
- Ato/Marco: v0.1

## Problema / motivação
O Ato 1 precisa dos itens da tabela de `visao.md` antes do mob (0006), da estrutura (0007), do chefe (0008)
e do segredo (0009): eles vão **dropar** ou **guardar** estes itens. Aqui entram o registro, a textura,
a receita, o tooltip e o efeito de cada um. As fontes no mundo (drop, loot de baú, pedestal) chegam
com as features delas.

Itens desta feature (decidido no kickoff):

| Item | ID | Papel agora | Fonte (futura) |
|---|---|---|---|
| Fragmento de Núcleo | `core_fragment` | Material das receitas | Drop do Vigia de Pedra (0006) |
| Fragmento de Mural: Aurora / Zênite / Ocaso | `mural_fragment_dawn` / `_zenith` / `_dusk` | Lore no tooltip; chave do segredo (0009) | Baús/murais do Observatório (0007) |
| Núcleo do Astrolábio | `astrolabe_core` | Material (vira a Bússola na 0008) | Drop do Astrolábio (0008) |
| Lâmina Fendida | `cleft_blade` | Espada que **carrega** ao aparar | Receita (Fragmentos de Núcleo) |
| Amuleto de Fôlego | `breath_amulet` | Relíquia: +estamina máxima na mão secundária | Receita (Fragmento de Núcleo) |

**Fora:** Bússola Estelar (vai para a 0008, junto com o alvo para onde aponta).

## Experiência do jogador
1. Pega um **Fragmento de Núcleo** (hoje: criativo/comando; na 0006, do Vigia). O tooltip diz o que é e
   *"Cai dos Vigias de Pedra. Serve para forjar equipamento dos Construtores."*
2. O livro de receitas desbloqueia a **Lâmina Fendida** e o **Amuleto de Fôlego** assim que ele tem um
   Fragmento de Núcleo no inventário (mesmo padrão do Diário com o livro).
3. **Lâmina Fendida** (espada nível ferro, mais durável): o tooltip explica
   *"Aparar um golpe com ela na mão a carrega. O próximo golpe causa dano extra."*
   - Ele apara um golpe (corpo a corpo ou projétil) segurando a lâmina → a lâmina **acende**
     (textura muda: a fenda brilha em ciano) e toca um "tlim" curto só para ele.
     Na primeira vez, dica no chat: *"A Lâmina Fendida está carregada: o próximo golpe com ela causa dano extra."*
   - O tooltip da lâmina carregada mostra *"Carregada"* em ciano.
   - O próximo golpe que acerta um ser vivo com ela causa **+5 de dano** (2,5 corações), com faíscas
     e som de impacto; a lâmina apaga. A carga **não expira** e fica no item (trocar de item não perde).
   - Aparar de novo com a lâmina já carregada não acumula (no máximo 1 carga).
4. **Amuleto de Fôlego**: o tooltip diz *"Relíquia. Segure na mão secundária."* e, abaixo, o próprio jogo
   mostra *"Na mão secundária: +25 Estamina máxima"*. Na mão secundária, a barra de estamina cresce;
   tirando, volta ao normal.
5. **Fragmentos de Mural**: tooltip com uma linha de lore (cada um diferente) + *"Parece encaixar em algum
   lugar..."* (pista do segredo da 0009). **Núcleo do Astrolábio**: *"Ainda pulsa com energia estelar."*
6. No criativo: Lâmina e Amuleto na aba **Combate**; fragmentos e núcleo na aba **Ingredientes**.

## Resultado esperado (critérios de aceite)
- [x] 7 itens registrados com nome e tooltip em `pt_br` e `en_us`, textura 16×16 na paleta dos Construtores.
- [x] Receitas em JSON: Lâmina Fendida e Amuleto de Fôlego, desbloqueadas no livro ao ter um Fragmento de Núcleo.
- [x] Lâmina Fendida: espada (dano/velocidade de espada de ferro), durabilidade 400, reparável com
      Fragmento de Núcleo (tag de item em JSON).
- [x] Parry certo (corpo a corpo **ou** projétil) com a lâmina na mão principal → componente
      `fronteira:blade_charge` no item; textura acesa via modelo condicional; som só para o jogador.
- [x] Golpe que acerta um ser vivo com a lâmina carregada: +5 de dano, faíscas + som, remove a carga.
      Golpe que não causa dano (escudo, invulnerável) não gasta a carga.
- [x] Dica de primeira carga (uma vez por jogador, `hint.fronteira.first_blade_charge`).
- [x] Amuleto: `+25` em `fronteira:max_stamina` só na mão secundária (modificador de atributo do próprio item).
      A barra do HUD reflete o novo máximo; ao tirar, a estamina é limitada ao máximo normal.
- [x] Itens nas abas do criativo citadas acima.

## Escopo
- Dentro: os 7 itens acima, texturas (1ª versão por script), modelos, receitas + advancements de receita,
  tag de reparo, mecânica da Lâmina, bônus do Amuleto, dica, traduções.
- Fora: Bússola Estelar (0008); drops/loot/pedestais (0006–0009); slot próprio de relíquia; leitura de lore
  dos murais no Diário (0009); evolução da lâmina; carga em outras armas.

## Invariantes (obrigatório; ver system/invariantes.md)
- **Jogador guiado:** todo item tem tooltip dizendo para que serve e de onde vem; receitas aparecem no livro
  ao pegar o material; a lâmina muda de textura quando carregada e tem dica de primeira vez; o bônus do
  amuleto aparece no tooltip pelo próprio jogo; murais dão pista do segredo.
- **Servidor autoridade:** a carga é posta pelo `ParryService` (servidor) e gasta em `hurtEnemy`
  (só roda no servidor). O cliente só desenha a textura a partir do componente sincronizado. Sem pacote novo.
- **Preparado para classes:** o amuleto usa `AttributeModifier` em `fronteira:max_stamina` (nada fixo no jogador).
  O bônus de +5 é propriedade da **arma** (como o dano de uma espada), em `CombatTuning`, não do jogador.
- **Performance:** nenhum código por tick. A carga é 1 checagem a mais no parry (raro) e no golpe com a lâmina.
  O bônus do amuleto é aplicado pelo vanilla ao trocar o item da mão. Modelo condicional é resolvido pelo vanilla.
- **Data-driven/i18n:** receitas, advancements de receita, tag de reparo e modelos em JSON; todo texto via lang.

## Assets necessários
| Asset | Quem |
|---|---|
| 8 texturas 16×16 (7 itens + lâmina carregada) | Claude, por script Python/PIL (1ª versão); Augusto refina se quiser |
| Modelos de item (JSON) e definições em `items/` (lâmina com condição) | Claude |
| Sons | Vanilla (sem som novo) |

## Riscos / questões em aberto
- Números de balanceamento (+5 de dano, +25 de estamina, durabilidade 400) são palpites: calibrar no teste.
- A carga não exige golpe com força total: o `Player.attack` zera a força **antes** de chamar o bônus do item.
  Recompensa é pelo parry; aceito.
- Os itens só são obtidos no criativo/comando até a 0006–0008 existirem.
