---
name: spec-new
description: Cria a spec (spec.md) de uma nova feature/melhoria/correção do mod Fronteira. Use quando o usuário quer INICIAR um trabalho e ainda não existe spec. Lê o contexto do sistema, pergunta o essencial e gera specs/features/NNNN-slug/spec.md a partir do template. NÃO escreve código.
---

# spec-new

1. Leia `specs/system/visao.md`, `invariantes.md`, `glossario.md` e `roadmap.md`.
2. Entenda o pedido. Pergunte só o que for essencial e indecidível; não invente requisitos.
3. Descreva a **experiência do jogador** passo a passo (como ele descobre, entende e usa).
4. Preencha as **5 invariantes** (guiado, servidor, classes, performance, dados). O que não fechar vai para riscos.
5. Liste os **assets** necessários e quem produz (ver `arte.md`).
6. Número: maior `NNNN` em `specs/features/` + 1 (4 dígitos). Gere a partir de `specs/_templates/spec.md`, `Status: rascunho`.
7. Resuma e peça aprovação. Próximo: `/spec-plan`.

Regras: PT-BR; termos do glossário; nunca marque `aprovada` sozinho; uma feature por pasta.
