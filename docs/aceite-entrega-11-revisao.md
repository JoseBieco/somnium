# Aceite da segunda rodada da Entrega 11 (2.0.0-alpha.2)

24/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

| Critério do desenho | Situação |
|---|---|
| Dez lutas automáticas, todos os ataques aparecem e nenhum passa de 25% | Provado: os nove aparecem, o mais comum com 17% |
| Mediana entre 2 e 3,5 minutos (2.400 a 4.200 ticks) | Provado: 2.469, de 2.259 a 2.759, sem mortes |
| Teste para cada ataque novo | Provado: `BogeymanTricksGameTest`, 13 testes |
| Os cinco esconderijos trancam com ele dentro | Provado |
| O prêmio não se perde nem se duplica ao reabrir o mundo | Provado: `BogeymanRewardGameTest` |
| Avisos visíveis no escuro total | Conferido em foto |
| Luz do piso | 6 abajures 79%, 4 56%, 2 30%, nenhum 0% |
| Shaders; dois computadores no mesmo quarto | **Não provado** |
| Luta e fachada aprovadas | Aprovadas pelo autor em 24/12/2026 |

## Ataques em dez lutas

| | Antes | Agora |
|---|---|---|
| Ataques diferentes | 4 | 9 |
| O mais comum | 46% (Varrida, em 28 ataques) | 17% (Sopro) |

Contagem de agora: Bote 20, Varrida 34, Mãos 32, Sopro 42, Puxão 15, Caixa-surpresa 17, Cabides 36, Do teto 30, Esconde-esconde 20. A Coragem esteve ativa em 24% do tempo.

## O que a medida achou

- **O Puxão nunca saía.** O colchão avança um bloco além da colcha e tapava a saída da cama. Os testes não viam porque começavam o ataque à força. Corrigido, com teste (`revezaAsSaidas`): armário, cama e baú agora se revezam.
- Os olhos na fresta do armário não apareciam no escuro. As portas se abrem mais e os botões cresceram.

## Custo

3,0 ms por tick e por quarto com os jogadores automáticos incluídos (1,23 ms na alpha.1). É a medida de dez quartos ao mesmo tempo e varia: a rodada anterior deu 2,24 ms.

## Testes automáticos

Testes de regras e 472 GameTests aprovados. O teste de tela passa num servidor dedicado, com fotos da fachada, dos ataques e do prêmio. Jar: 9,8 MB.

## Revisão independente

Um revisor leu o código da rodada. Nada crítico. Corrigido, cada um com teste que falhou antes, salvo onde dito:

| Problema | Correção | Teste |
|---|---|---|
| O Cabide do jogador se perdia no vazio se ele voasse mais rápido que ele, ou trocasse de dimensão | Volta ao inventário do dono onde ele estiver; só cai no chão se o dono morreu ou saiu do jogo | `cabideSegueODono`, `cabideDeQuemSaiuCai`, `cabideVoltaDoVazio` |
| Na volta, feria a própria montaria e quem estivesse atrás de paredes | Poupa a montaria e quem o dono não vê | `cabideVoltaSemFerirQuemNaoDeve` |
| O Abajur de Cabeceira anulava os Vexes do Tecelão | Não vale para os que servem ao chefe | `vexDoTecelaoIgnoraOAbajur` |
| O próprio Cabide no ar atrapalhava a mira | O jogador não acerta mais o dele | Sem teste |
| Trancar o baú movia quem só encostava nele | Só move quem está dentro | Sem teste |

Ficam como estão:

- Se a vida dele cair de mais de 60% para menos de 30% entre dois ataques, só há um Esconde-esconde.
- Se o dono morre ou sai do jogo com o Cabide sobre o vazio, ele se perde.
- Quartos colocados na alpha.1 abrem, mas não servem para a luta: os móveis mudaram de lugar.
