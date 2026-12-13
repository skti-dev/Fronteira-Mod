# [0003] Diário do Caçador (v1)

- Status: concluída
- Tipo: feature
- Ato/Marco: v0.1

## Problema / motivação
A invariante nº 1 (jogador nunca perdido) precisa de uma "fonte da verdade" do progresso.
O Diário é essa fonte: sempre diz **o que fazer agora** e guarda a lore descoberta.
As próximas features (Vigia, Observatório, Astrolábio) vão só chamar "muda objetivo" e "libera entrada".

## Experiência do jogador
1. Ao entrar no mundo pela primeira vez, o jogador recebe o **Diário do Caçador** no inventário e vê na
   action bar: *"Você recebeu o Diário do Caçador. Clique com o botão direito para abrir."*
2. Clique direito abre o diário (visual de livro do Minecraft):
   - **Página 1: Objetivo atual.** Ex.: *"Procure ruínas dos Construtores. Cúpulas rachadas costumam
     aparecer em planícies e florestas."*
   - **Páginas seguintes: anotações** desbloqueadas (lore), da mais recente para a mais antiga.
3. Quando o objetivo muda ou uma anotação nova é liberada: action bar *"Diário atualizado"* + som de página.
4. Perdeu o diário? Dá para craftar outro (livro + bússola) e o conteúdo é o mesmo, porque o progresso
   fica no jogador e não no item. A receita aparece no livro de receitas assim que o jogador pega um livro.

## Resultado esperado (critérios de aceite)
- [x] Item `fronteira:hunter_journal` (stack 1, textura própria), na aba "Ferramentas e utilidades" do criativo.
- [x] Entregue **uma vez** no primeiro login (sobrevive a morte e relog sem duplicar).
- [x] Clique direito abre a tela de livro com Objetivo atual + anotações desbloqueadas.
- [x] Progresso no `PlayerData` (servidor), sincronizado só com o próprio jogador, só quando muda.
- [x] `JournalService.setObjective` / `unlockEntry` notificam com action bar + som; desbloquear de novo não notifica.
- [x] Estado inicial: objetivo `act1/find_ruins`, anotação `intro` (a premissa dos Construtores).
- [x] Receita (livro + bússola) e advancement que a libera ao pegar um livro.
- [x] Comando de teste `/fronteira journal objective <id>` e `/fronteira journal unlock <id>` (operador).
- [x] Todo texto do diário via lang (`pt_br`/`en_us`).

## Escopo
- Dentro: item, entrega inicial, tela (reaproveitando a tela de livro vanilla), progresso, notificação, receita.
- Fora: tela customizada com abas/bestiário (depois da v0.1), dica "algo parece incompleto" para segredos (0009),
  aba de advancements da história (0010).

## Invariantes
- **Jogador guiado:** é a própria feature. Entrega automática + instrução de uso, objetivo sempre na página 1,
  notificação a cada mudança, receita de reposição.
- **Servidor autoridade:** objetivo/anotações só mudam via `JournalService` no servidor. Cliente só lê o
  `PlayerData` sincronizado para montar as páginas. Nenhum pacote cliente→servidor.
- **Preparado para classes:** `PlayerData` continua o lugar único do estado frio (vocação + diário).
- **Performance:** nada por tick. Sync só quando o progresso muda (raro). Páginas montadas só ao abrir o livro.
- **Data-driven/i18n:** conteúdo 100% em lang (`journal.fronteira.objective.<id>`, `journal.fronteira.entry.<id>.title/.body`).
  Receita e advancement em JSON.

## Assets necessários
- Textura 16×16 do diário (couro escuro + cantos de bronze + marcador ciano), gerada por script (arte.md).

## Riscos / questões em aberto
- Tela vanilla de livro limita o visual; aceitável na v1, tela própria depois.
- Textos longos podem passar do tamanho da página: manter entradas curtas (limite prático ~250 caracteres).

## Ajustes após o teste do Augusto
- Página do objetivo: "Objetivo atual" + título (ex.: "Ato 1: Ruínas dos Construtores") + descrição. Chaves `journal.objective.<ns>.<path com . no lugar de />.title|.body`; sem tradução vira texto legível ("Act 1: Find ruins"). Ver `JournalText`.
- Morte: o diário **dropa normalmente** (decisão do Augusto). Ele é resistente a fogo (não queima na lava) e, ao renascer sem ele, o chat avisa onde ficou e como craftar outro.
- O aviso do respawn aparece sempre que o diário não está no inventário, inclusive se estiver guardado num baú. Aceito pelo Augusto: é só um lembrete.
- Testado e aprovado pelo Augusto.
