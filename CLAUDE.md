# CLAUDE.md — Fronteira (mod de aventura, Fabric 26.1.2)

Mod de aventura inspirado no clima de Shangri-La Frontier, com conteúdo **original**.
Dono: Augusto (dev web fullstack, novo em Java; explique conceitos de Java/Minecraft quando surgirem).

## Regra de ouro
> Antes de qualquer feature, melhoria ou correção:
> 1. Leia `specs/system/invariantes.md` e `specs/system/arquitetura.md`.
> 2. Garanta uma `spec.md` **aprovada** em `specs/features/NNNN-slug/`.
> 3. Sem spec aprovada, rode `/spec-new` ou `/kickoff`.

## As 5 invariantes (detalhes em `specs/system/invariantes.md`)
1. **Jogador nunca perdido**: todo conteúdo tem caminho de descoberta (Diário, pista, dica, telegrafia).
2. **Servidor é a autoridade**: cliente só envia intenções; servidor valida tudo.
3. **Preparado para classes**: números do jogador são atributos; ações especiais são `Ability`.
4. **Performance**: PC alvo modesto. Nada pesado por tick/frame, zero alocação em caminho quente, sync só quando muda.
5. **Data-driven e traduzível**: texto via lang (`pt_br` + `en_us`), dados em JSON.

## Fluxo
`/kickoff "<task>"` (1 gate) ou `/spec-new` → `/spec-plan` → `/spec-tasks` (+ `/spec-critique`).
Sessão longa? `/handoff out` e continue numa sessão nova com `/handoff in`.

## Mapa
| Caminho | Papel |
|---|---|
| `specs/system/` | visão (história), invariantes, arquitetura, roadmap, arte, glossário |
| `specs/features/` | specs numeradas |
| `src/main/java/dev/fronteira/` | código comum (servidor + cliente) |
| `src/client/java/dev/fronteira/client/` | só cliente (render, HUD, input) |
| `src/main/resources/assets/fronteira/` | texturas, modelos, sons, lang |
| `src/main/resources/data/fronteira/` | receitas, loot, tags, advancements, worldgen |

## Minecraft 26.1: atenção
- **Sem ofuscação e sem Yarn**: usamos os nomes oficiais da Mojang. Tutoriais antigos usam outros nomes.
- Antes de usar uma API, **confirme que existe no 26.1** (fontes do Loom ou docs.fabricmc.net). Não chute.
- Dependências: `implementation`/`compileOnly` (não existe mais `modImplementation`).
- Requer **JDK 25**.

## Convenções
- Código (identificadores) em inglês; comentários, docs, specs e commits em PT-BR.
- Conventional Commits em PT-BR.
- Branches: `main` ← `staging` ← `feat|fix|chore/NNNN-slug` (criada a partir de `staging`).
- Commits na branch da feature durante a implementação: ok.
- Merge da feature em `staging` (`--no-ff`): **só depois que o Augusto testar e aprovar** a feature.
- Merge de `staging` em `main` e qualquer **push**: só com pedido explícito.

## Comandos
```bash
./gradlew build        # compila e gera o jar em build/libs
./gradlew runClient    # abre o jogo com o mod
./gradlew runServer    # servidor dedicado (testa separação cliente/servidor)
./gradlew genSources   # fontes do Minecraft para consultar APIs
```
