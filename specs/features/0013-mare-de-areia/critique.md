# Crítica — [0013] Maré de Areia · 2026-11-20

**Veredito: GO com ajustes** · Confiança: **alta** depois dos ajustes (a premissa errada foi achada e trocada).

Um subagente tentou falsificar o plano nas fontes do 26.1.2. **Uma premissa estava errada e causaria uma Maré
duplicada.** Os ajustes abaixo **já foram aplicados** em `spec.md`, `plan.md` e `tasks.md`.

## Ajustes aplicados
1. **`shouldBeSaved() = false` não servia (bloqueador).** O gerenciador de seções só descarrega, e só chama `onRemoval`,
   em entidades salváveis (`PersistentEntitySectionManager.java:184-224`). A Maré não salva ficaria fantasma no chunk e
   voltaria com a luta pela metade, enquanto o Coração (recarregado) chamaria outra. Agora ela **é salva**, tem
   `setPersistenceRequired` + `removeWhenFarAway false` (sem despawn, `Mob.java:653-677`) e **se descarta no primeiro tick
   ao ser carregada**.
2. **Duplicata:** o `activeTide` do Coração é transitório e some quando o bloco recarrega. A checagem agora é uma busca
   pela Maré na caixa da câmara, só com jogador perto e a cada 20 ticks.
3. **A esquiva perfeita dava exposição de graça:** "a ≤ 2 blocos da área" deixava esquivar do lado de fora (dash parado
   vai para trás). Agora a esquiva precisa **começar dentro da área**. "Atingido" é geométrico, porque o retorno do
   `hurtServer` é false com escudo, invencibilidade ou Pacífico. O leque resolve **no fim do sopro**.
4. **Acerto duplo:** a invencibilidade (20 ticks, corte em 10, `LivingEntity.java:1189-1199`) deixava um sopro de 10 ticks
   acertar duas vezes. Agora há um conjunto de "já atingidos" por golpe no leque e na onda.
5. **Esquiva perfeita no bote** cancela o segundo círculo e a volta para casa (a spec dizia "presa exposta no lugar"; o
   plano não dizia).
6. Lançamentos no tuning; dica `tide_shielded` com chave de lang; marca de dash alinhada (tick + posição) na spec e no plano.
7. **`onGround` vem do cliente** (`ServerGamePacketListenerImpl.java:1147`): limite aceito e documentado, igual ao que
   o `DashAbility.canUse` já aceita.

## Dimensões
- **Experiência:** OK. Tutorial com pausa por fase, avisos ≥ 1 s (≥ 0,75 s na fase 3), feedback na esquiva perfeita,
  cansaço garante progresso.
- **Servidor autoridade:** OK. A marca de dash é gravada pela `DashAbility` no servidor; nenhum pacote novo.
- **Classes:** OK. A esquiva usa a `DashAbility`; a Cicatriz usa `AttributeModifier`.
- **Performance:** OK. A Maré só existe na luta; acertos por geometria em poucos lutadores; busca de duplicata só com
  jogador perto. A busca em caixa aloca uma lista a cada 20 ticks, só nesse caso: aceitável.
- **Dados/i18n:** OK depois do ajuste 6.
- **Escopo / tasks↔plano:** coerentes (T8b adicionada).

## Riscos que ficam
- Leitura da janela da esquiva perfeita (10 ticks): medir no teste.
- `VestigeArena` nova convive com o código antigo do Astrolábio até um refactor futuro.
