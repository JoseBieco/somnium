# Resultado dos protótipos

O código de cada protótipo fica na branch `spike/...` e não entra em `main`.

## P2, Névoa que bloqueia só a visão dos mobs: APROVADO

Branch `spike/p2-nevoa`, 22/12/2026, Minecraft 26.4.1.

**Abordagem.** Mixin com `@ModifyReturnValue` em `LivingEntity#hasLineOfSight(Entity)`. Se o jogo diz que há visão e quem olha é `Enemy`, percorre os blocos entre os olhos com `BlockGetter.traverseBlocks` e nega se achar Névoa.

| Verificação | Resultado |
|---|---|
| Zumbi a 6 blocos, com Névoa no meio | não vê |
| Zumbi sem Névoa | vê |
| Aldeão com Névoa no meio | vê |
| Bloco sem colisão, atravessável | sim |
| Zumbi que já tinha o jogador como alvo | perde o alvo 62 ticks após a Névoa aparecer |

**Custo.** Servidor dedicado, 1 jogador, 100 zumbis, todos com alvo e visão livre (pior caso, cerca de 97 checagens por tick). 1.200 ticks por lado, alternados em blocos de 200. O tempo foi medido em cada tick, em vez de usar `/tick query`.

| | Média | Mediana | p95 |
|---|---|---|---|
| Sem mixin | 3,48 ms | 3,02 ms | 5,94 ms |
| Com mixin | 3,14 ms | 2,95 ms | 4,35 ms |

O custo ficou abaixo da variação da medição. O limite era 1 ms.

**Para a Entrega 3.** Os 60 ticks até perder o alvo já são o padrão do jogo e não precisam de código. Isso vale para alvos que exigem visão, como o jogador. Zumbis escolhem aldeões sem exigir visão, então a Névoa não os faz desistir de um aldeão.
