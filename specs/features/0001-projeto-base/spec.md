# [0001] Projeto base

- Status: concluída
- Tipo: feature
- Ato/Marco: v0.1

## Problema / motivação
Ter o esqueleto do mod compilando e carregando no Minecraft 26.1.2, com a estrutura de pastas
e o fluxo SDD prontos para as próximas features.

## Experiência do jogador
Nenhuma ainda: o mod aparece na lista de mods e o jogo abre sem erro.

## Resultado esperado (critérios de aceite)
- [x] Projeto Gradle/Loom para 26.1.2 com `splitEnvironmentSourceSets`
- [x] Entrypoints `Fronteira` (comum) e `FronteiraClient` (cliente), sem lógica
- [x] `fabric.mod.json`, ícone, lang `pt_br`/`en_us`
- [x] `./gradlew build` verde
- [x] `./gradlew runClient` abre o jogo com o mod listado

## Escopo
- Dentro: build, entrypoints, recursos mínimos, docs SDD.
- Fora: qualquer conteúdo de jogo (começa na 0002).

## Invariantes
- **Jogador guiado / classes / dados:** n/a nesta feature.
- **Servidor autoridade:** separação `main`/`client` garantida pelo Loom.
- **Performance:** nenhum código por tick.

## Riscos / questões em aberto
- Loom `1.19-SNAPSHOT` (resolve 1.19.4) é o que o template oficial usa.
- Aviso inofensivo no runClient: "Class path entries reference missing files: build/resources/client". Some quando existirem recursos só de cliente.
