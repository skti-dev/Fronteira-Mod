# Plano — [NNNN] <título>

## Design técnico

## Verificação das invariantes (evidências)
| Invariante | Como é garantida | Evidência (classe/arquivo/decisão) |
|---|---|---|
| Jogador guiado | | |
| Servidor autoridade | | |
| Preparado para classes | | |
| Performance | | |
| Data-driven/i18n | | |

## Verificação de premissas
Para cada API do Minecraft/Fabric usada, confirme que existe **nesta versão** (26.1.x): nome da
classe/método real (fonte descompilada no Loom, docs da Fabric). Premissa não confirmada vira risco.

## Arquivos (criar/alterar)
### comum (`src/main`)
### cliente (`src/client`)
### recursos (`assets/`, `data/`)

## Ordem de execução
registro/dados → lógica de servidor → rede → cliente (render/HUD/input) → assets → teste no jogo

## Como testar no jogo
Passos manuais com `runClient` (e `runServer` se envolver rede).

## Riscos / rollback
