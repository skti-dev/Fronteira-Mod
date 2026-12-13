# Crítica — [0014] Botas do Deslize · 2026-11-23

**Veredito: GO com ajustes** · Confiança: **alta** (feature pequena; todas as APIs conferidas nas fontes do 26.1.2 e no
jar da Fabric: ver a tabela de premissas do plano).

Feita direto nesta sessão, sem subagente: as premissas são poucas e já foram conferidas uma a uma (`Item.java:547`,
`ArmorMaterial.java:15-24`, `EquipmentAssets.java:11`, `Attributes.java:73`, `EntityEquipment.java:48-53`,
`EquipmentSlotGroup.java:19`, `javap` da API de attachments, `iron.json` do jar do cliente).

## Tentativas de falsificar
1. **A bota vestida recebe `inventoryTick`?** Sim: `EntityEquipment.tick` chama com o slot (`FEET`). O `Inventory.tick`
   só passa pelos itens da mochila, com slot `MAINHAND`/null; por isso o `SlideBootsItem` filtra `slot == FEET`.
2. **`.attributes()` depois do `humanoidArmor` apaga a armadura?** Sim, substitui o componente. Ajuste já no plano: o
   builder repete a armadura com o id vanilla `armor.boots`.
3. **Exploit: esquiva no ar para anular dano de queda?** A esquiva zera a velocidade vertical, mas a distância de queda é
   contada pela posição, não pela velocidade. Não anula; só a botas dão +3 de queda segura (intencional).
4. **Cliente mentindo `onGround` para esquivas infinitas no ar?** Já é possível hoje no chão (o mesmo limite aceito na
   0004/0013). Sem pacote novo, nada piora.
5. **Recarga no laço do `StaminaService`:** O(1) por jogador, sem alocação (só remove o attachment ao pousar). OK.
6. **Distância no ar:** sem o atrito do chão, o fator do chão (0,454) daria ~15 blocos. O plano usa um fator próprio
   (`AIR_DASH_DISTANCE_TO_SPEED`, começando em 0,12) para ajustar no teste. Risco de balanceamento, não de invariante.
7. **Jogador guiado:** receita no livro + Diário + tooltip do núcleo + tooltip das botas + dica ao calçar; o fim da v0.2
   é dito no Diário. OK.
8. **Dados/i18n:** receita, advancements, equipamento e textos em JSON/lang. OK.

## Ajustes aplicados
- Repetir a armadura no builder de atributos (item 2).
- Filtrar o tick das botas pelo slot `FEET` (item 1).

## Riscos que ficam
- Distância da esquiva no ar e sensação de "flutuar" (a velocidade vertical zera): ajustar no teste.
