# Aceite da Entrega 7 (1.1.0-alpha.1)

23/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6. Faz parte da 1.1: ver `somnium-1.1-especificacao.md`, seção 3.

## Testes automáticos

`./gradlew build :fabric:runGameTest :fabric:runClientGameTest`: testes de regras, 318 GameTests e testes de tela aprovados.

## Critérios da seção 3.4

| Critério | Prova |
|---|---|
| Dano da espada: 6,5, e 8,5 contra oníricos no bioma oposto | `OreStrengthGameTest`, com porco no lugar do zumbi |
| Efeito liga e desliga ao cruzar a fronteira; nada fica preso | `OreStrengthGameTest`; em servidor, o próprio cliente recebe +25% só com Lunarita no Pesadelo |
| Ferraria aceita as duas bases, mantém encantamento, nome e desgaste, recusa Diamante | `ProgressionGameTest` e `WakefulnessGameTest` |
| Mundo da `1.0.0-rc.3` abre com tudo igual | ver abaixo |
| Luta com Vigília sem encantamento: 4 minutos ou mais | mediana de 4,4 minutos; ver abaixo |

## Veios

200 chunks por bioma. Média de blocos por chunk:

| | Bosque | Campos | Floresta | Abismo |
|---|---|---|---|---|
| Lunarita | 13,3 | 8,9 | – | – |
| Umbrita | – | – | 12,3 | 10,1 |
| Vigília, igual a antes | – | – | 4,8 | 3,4 |

## Mundo da rc.3

Criado com o jar da `1.0.0-rc.3` e aberto com o jar final, em servidor dedicado.

- As 6 peças de Vigília, com encantamento, nome e desgaste, continuam idênticas.
- Os 98 chunks já gerados ficam sem minério novo. Em 98 chunks novos: 400 de Lunarita e 688 de Umbrita.

## Servidor dedicado com dois clientes

Jar final, no mesmo mundo. Um mod auxiliar vestia os jogadores e media o que cada cliente via.

| Verificação | Resultado |
|---|---|
| Armadura e lança de um jogador | o outro cliente vê as cinco peças |
| Contorno do Tecelão, 70 ticks depois da divisão | só o verdadeiro, e só para quem usa o elmo de Vigília |
| Contorno com os clones recém-surgidos | nenhum |
| Conexão | ninguém foi desconectado |

## Duração da luta

Lutador automático, Vigília completa sem encantamento. Bônus das armas contra o Tecelão:

| Bônus | Lutas | Minutos, em ordem | Mediana |
|---|---|---|---|
| +25%, 1ª medição | 5 | 3,5 · 3,7 · 3,8 · 4,0 · 5,7 | 3,8 |
| +20% | 10 | 3,6 · 4,0 · 4,3 · 4,4 · 4,4 · 4,7 · 5,0 · 5,1 · 5,2 · 7,0 | 4,55 |
| +25%, 2ª medição | 10 | 3,3 · 3,9 · 4,3 · 4,4 · 4,4 · 4,4 · 4,4 · 4,7 · 4,7 · 6,9 | 4,4 |

O bônus ficou em +25%: as 15 lutas juntas têm mediana de 4,4. Cerca de um terço termina antes dos 4 minutos. O lutador usa o elmo, mas não mira pelo contorno: quem mirar deve vencer um pouco mais cedo. Se as partidas de pessoas acharem a luta curta, +20% é o próximo passo.

## O que falta

- Partidas de pessoas com os minérios: se a quantidade agrada e se a escolha entre os dois conjuntos aparece no jogo.
- O contorno foi conferido pelo estado no cliente, e não por foto.
- O mod auxiliar e o registro do mundo da rc.3 e dos dois clientes não ficam no repositório, só os resultados acima.
- Linux e latência alta não foram testados.
