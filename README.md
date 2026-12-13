# Fronteira Partida

Mod de aventura para Minecraft (Fabric) com chefes únicos, os Vestígios, segredos escondidos no mundo, combate de habilidade e uma história montada aos poucos no Diário do Caçador.

![Minecraft 26.1.2](https://img.shields.io/badge/Minecraft-26.1.2-62b47a)
![Fabric](https://img.shields.io/badge/Fabric-0.20.1-dbd0b4)
![Java 25](https://img.shields.io/badge/Java-25-ed8b00?logo=openjdk&logoColor=white)
[![Licença MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-blue)](LICENSE)

[Ver outros projetos no hub](https://skti-dev.github.io/portfolio-vue-3/)

## Sobre

Mod em desenvolvimento para quem gosta de exploração e chefes com mecânicas próprias. Não há jar publicado: para jogar é preciso compilar com o JDK 25 e instalar no Minecraft 26.1.2 com Fabric. A v0.1 (primeiro Vestígio) está fechada e a v0.2 (segundo Vestígio) está na reta final.

| Facilidade de uso | Status |
|---|---|
| Baixa e instala | Em andamento |

## Funcionalidades

- Estamina com barra no HUD, esquiva (`V`) e aparar com timing (`R`), validados no servidor.
- Diário do Caçador, recebido ao entrar no mundo, sempre mostra o objetivo atual e as pistas coletadas.
- Vigia de Pedra: inimigo com ataque avisado (som e visual) antes de bater.
- Observatório Soterrado e Cânion das Dunas: estruturas geradas no mundo.
- Dois chefes com fases, barra de chefe e Cicatriz (debuff com um lado bom): Astrolábio e Maré de Areia.
- Segredo ligado à lua cheia que abre uma sala escondida.
- Bússola Estelar que aponta para o próximo Vestígio, e Botas do Deslize (esquiva no ar e queda segura).
- Itens, receitas, aba de advancements própria, sons e música de chefe; textos em português e inglês.

## Como usar

### Rodar localmente

Requisitos: JDK 25 (ex.: Eclipse Temurin 25). O Gradle vem pelo wrapper e baixa o Minecraft, o Fabric Loader e a Fabric API.

```bash
git clone https://github.com/skti-dev/Fronteira-Mod.git
cd Fronteira-Mod
./gradlew runClient
```

Para jogar num launcher (ex.: Prism Launcher), gere o jar e copie `build/libs/fronteira-<versão>.jar` para a pasta `mods` de uma instância Minecraft 26.1.2 com Fabric Loader 0.20.1+ e Fabric API.

| Comando | O que faz |
|---|---|
| `./gradlew runClient` | Abre o jogo com o mod carregado |
| `./gradlew build` | Gera o jar em `build/libs/` |
| `./gradlew runServer` | Servidor dedicado (testa a separação cliente/servidor) |
| `python tools/textures/<arquivo>.py` | Gera as texturas 16x16 de uma feature (pixel art desenhada em código) |
| `python tools/structures/<arquivo>.py` | Gera os arquivos NBT das estruturas |

## Configuração

Não há variáveis de ambiente. As versões de Minecraft, Fabric e dependências ficam em `gradle.properties`.

## Stack

- Java 25 e Minecraft 26.1.2 (nomes oficiais, sem mappings)
- [Fabric](https://fabricmc.net/) Loader 0.20.1, Fabric API e Loom
- Gradle (wrapper)
- Python para gerar texturas e estruturas

## Estrutura

```
src/
├── main/java/dev/fronteira/     # código comum: registros, jogador, habilidades, combate, mundo
├── main/resources/              # texturas, modelos, sons, traduções, receitas, estruturas
└── client/java/dev/fronteira/   # só cliente: HUD, telas, teclas, renderização
specs/                           # visão, arquitetura e uma pasta por feature (spec, plano, tarefas)
tools/                           # scripts Python de texturas e estruturas
```

## Créditos e avisos

- Inspirado no clima de *Shangri-La Frontier*; nomes, criaturas e história do mod são originais.
- Minecraft é marca da Mojang/Microsoft. Mod de fã, sem vínculo com essas empresas.
- A pasta `specs/` descreve os segredos e chefes em detalhes: contém spoilers.

## Licença

Código sob a licença MIT. Veja [`LICENSE`](LICENSE).

---

Feito por [Augusto Seabra](https://github.com/skti-dev) · parte do [hub de projetos](https://skti-dev.github.io/portfolio-vue-3/)
