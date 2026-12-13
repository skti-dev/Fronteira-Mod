# Arquitetura

## Stack
| Item | Versão | Observação |
|---|---|---|
| Minecraft | 26.1.2 | Primeira linha **sem ofuscação**: nomes oficiais da Mojang, sem mappings |
| Java | **25** (JDK) | Obrigatório a partir do 26.1 |
| Fabric Loader | 0.20.1 | |
| Fabric API | 0.155.3+26.1.2 | |
| Fabric Loom | 1.19 | Plugin `net.fabricmc.fabric-loom` (não-remap) |
| Gradle | 9.8.2 (wrapper) | |

Versões ficam em `gradle.properties`. Para atualizar: <https://fabricmc.net/develop>.

## Mapa do código

```
src/main/java/dev/fronteira/          # código comum (roda no servidor e no cliente)
  Fronteira.java                      # entrypoint: só chama os registros, nada de lógica
  registry/                           # ModItems, ModBlocks, ModEntities, ModAttributes, ModSounds...
  player/                             # PlayerData (attachment), estamina, cicatrizes
  ability/                            # Ability (interface), ModAbilities (registro), lógica no servidor
  vocation/                           # (futuro) classes data-driven
  combat/                             # parry, telegrafia, dano
  journal/                            # progresso/objetivos do Diário
  network/                            # payloads (records) cliente↔servidor
  entity/  item/  block/  world/      # conteúdo
src/client/java/dev/fronteira/client/ # só cliente: render, HUD, keybinds, telas
src/main/resources/
  fabric.mod.json
  assets/fronteira/                   # texturas, modelos, sons, lang (pt_br, en_us)
  data/fronteira/                     # receitas, loot, tags, advancements, worldgen
```

`splitEnvironmentSourceSets()` separa `main` e `client`: código de cliente **não compila** se
for referenciado no comum. Isso evita o crash clássico de servidor dedicado.

## Fluxo cliente ↔ servidor (padrão para toda ação do jogador)

```
[cliente] tecla dash → envia DashIntentPayload (sem valores, só a intenção)
[servidor] valida (cooldown? estamina? vivo?) → aplica movimento + gasta estamina
[servidor] PlayerData marca dirty → sincroniza estamina só se mudou
[cliente] HUD lê o valor sincronizado e desenha
```

## Base para classes

1. **Atributos** (`ModAttributes`): `max_stamina`, `stamina_regen`, `parry_window`, `dash_distance`...
   Relíquias, cicatrizes e classes alteram com `AttributeModifier`. O Minecraft já empilha, salva e
   sincroniza modificadores, então não reinventamos isso.
2. **Habilidades** (`Ability` + registro `fronteira:ability`): cada ação especial é uma habilidade com
   id, custo, cooldown e `canUse/execute` no servidor. A tecla do cliente envia "usar habilidade X".
3. **PlayerData** (Fabric Data Attachment API): estamina atual, cooldowns, cicatrizes, progresso do
   Diário, vocação (`fronteira:adventurer` por padrão). Persistente e sincronizado só ao mudar.
4. **Vocações** (futuro): JSON em `data/fronteira/vocation/*.json` com modificadores de atributo +
   lista de habilidades concedidas. Nenhuma mudança no núcleo para criar uma nova.

## Convenções
- **Identificadores de código em inglês** (combina com a API do Minecraft e com tutoriais).
  **Comentários, docs, specs e commits em PT-BR.** Texto do jogo via lang (`pt_br` + `en_us`).
- Uma classe de registro por tipo (`ModItems`, `ModEntities`...); entrypoint enxuto.
- Constantes de gameplay que não são atributos ficam centralizadas (ex.: `CombatTuning`).
- Logs com o `LOGGER` do mod e em nível `debug` para coisas frequentes.

## Para quem vem do web
| Minecraft/Fabric | Equivalente web |
|---|---|
| Registry | Registrar rotas/componentes no boot |
| Eventos da Fabric API | Event listeners |
| Servidor × cliente | Back × front (servidor é a fonte da verdade) |
| Payloads de rede | Chamadas de API (valide tudo no back) |
| Data Attachment | Estado do usuário persistido + sincronizado |
| Mixin | Monkey-patch controlado (usar com parcimônia) |
| JSON em `data/` | Configuração/seed declarativa |
