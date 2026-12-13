# Invariantes (não negociáveis)

Toda spec, plano e tarefa tem uma seção dizendo **como** cada invariante é respeitada.
Uma feature que viola uma delas não passa no `/spec-critique`.

## 1. O jogador nunca fica perdido
Todo conteúdo novo (mecânica, item, chefe, estrutura) tem um **caminho de descoberta**:
entrada no Diário, pista no mundo, dica contextual ou telegrafia visual/sonora.
- Chefe sem aviso de ataque = violação.
- Item que só é útil se o jogador ler o código/wiki = violação (tooltip ou Diário explicam).
- Segredos podem ser difíceis, mas o Diário sinaliza que existem.

## 2. Servidor é a autoridade
Lógica de jogo (dano, estamina, cooldown, drops, progresso) roda **no servidor**. O cliente só
renderiza, toca som e envia **intenções** (ex.: "quero dar dash").
- Todo pacote cliente→servidor é **validado** (cooldown, estamina, distância, estado).
- Nada de confiar no cliente para valores. Isso mantém o mod correto em multiplayer e em LAN.

## 3. Preparado para classes
Comportamento do jogador passa por **atributos** e **habilidades**, nunca por número fixo no código.
- Valores de gameplay do jogador = atributo registrado (`fronteira:max_stamina`, `fronteira:parry_window`...).
- Ações especiais = `Ability` registrada (dash, parry...). Ver [arquitetura.md](./arquitetura.md).
- Estado do jogador mora no `PlayerData` (attachment), em um só lugar.

## 4. Performance (o PC alvo é modesto)
- **Nada pesado por tick.** Lógica em `tick()` é O(1) e barata; checagens raras usam intervalo
  (`age % 20 == 0`) ou eventos.
- **Zero alocação em caminhos quentes** (render, tick, HUD): sem `new` por frame, sem streams/lambdas
  em loops de tick, sem `String.format` em render.
- **Sincronizar só quando muda** (dirty flag), nunca todo tick. Pacotes pequenos.
- **Sem varredura de mundo**: nada de iterar blocos/entidades em área grande; use ponteiros de
  estrutura, eventos e caches.
- **Partículas e efeitos com orçamento** e respeitando a config de partículas do jogador.
- **Worldgen enxuto**: estruturas com espaçamento generoso; nada de feature que roda em todo chunk.
- **IA de mobs**: goals com checagem espaçada; pathfinding só quando necessário.
- Primeiro funciona, depois otimiza, mas **sem débito óbvio**: se a versão simples já é lenta por
  design, faça a versão certa.

## 5. Data-driven e traduzível
- Texto visível ao jogador **sempre** via chave de tradução (`pt_br` e `en_us`). Nunca string literal.
- Receitas, loot, tags, advancements, worldgen e (futuramente) classes em **JSON**, não em código,
  sempre que o Minecraft/Fabric permitir.
