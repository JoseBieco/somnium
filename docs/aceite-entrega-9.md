# Aceite da Entrega 9 (1.1.0-alpha.4)

24/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6. Faz parte da 1.1: ver `somnium-1.1-especificacao.md`, seção 6, e `desenho-entrega-9.md`.

## Testes automáticos

@SUITE@

| O que se prova | Onde |
|---|---|
| Baús: itens, quantidades e chances da especificação, em 40.000 sorteios cada | `ChestLootGameTest`, `pequenasDaUmPontoUm` e `mediasDaUmPontoUm` |
| O saque de cada lugar se alcança a pé; no Quarto Trancado, só de dentro | `PlacesGameTest` |
| Criaturas na conta certa, sem ficar presas e sem sumir com a distância | `PlacesGameTest` |
| Círculo: cinco estátuas e uma verdadeira, todas viradas para o baú; a verdadeira sai em qualquer das seis posições | `circuloDeEstatuas`, `qualquerEstatuaPodeSerAVerdadeira` |
| Estátua não sofre, não some no Pacífico e volta igual ao recarregar; a verdadeira só acorda a 5 blocos sem ninguém olhando, ou se apanhar | `StatueGameTest` |
| Labirinto: em 1.000 desenhos sempre se chega ao centro; mais de 900 são diferentes | `MazeLayoutTest` |
| Labirinto salvo pela metade e retomado fica igual | `MazeGameTest`, `retoma` |
| Terreno alto ou árvore não sobram dentro dos lugares médios | `interiorLivre`, `relevoAlto` |
| Hostis não nascem nos lugares médios | `semHostisNasMedias` |
| Nenhum lugar novo sobre outro; Cercado a mais de 200 blocos do centro | `SpacingGameTest`, `semSobrepor` |

## Frequência

Distância até o lugar mais próximo, mediana de 100 pontos em cada um de 6 mundos (11, 22, 33, 44, 55 e 66), partindo do bioma certo.

| Lugares | Mediana | Meta | Por mundo, até 2.000 blocos |
|---|---|---|---|
| Pequenos do Sonho | 159 | 200 | 48 |
| Pequenos do Pesadelo | 168 | 200 | 90 |
| Médios do Sonho | 365 | 400 | 10 |
| Médios do Pesadelo | 316 | 400 | 24 |
| Cripta | 409 | 500 | 9 |
| Torre | 604 | 700 | 7 |

Nenhuma sobreposição nos 6 mundos. Com o espaçamento do desenho (11), os pequenos do Pesadelo ficavam a 215; por isso usam 10.

## Natureza dentro dos lugares

As fotos mostraram árvores dentro do Berçário: elas nascem depois das estruturas, em qualquer grama. Na primeira medição, os 5 Berçários visitados tinham árvores dentro, um deles com 121 blocos fora do modelo; o Círculo, o Quarto, o Labirinto, a Cama e a Oficina também foram atingidos. Agora árvores, lagoas e engrenagens gigantes guardam distância de toda estrutura, antiga ou nova. Na medição final, 52 lugares e nenhum bloco fora do modelo (`StructureClientTest`, `clean`).

## Custo de geração

400 chunks novos em servidor dedicado, 6 medições de cada versão, alternadas: @CUSTO@ O limite era 10%.

## Mundo da 1.1.0-alpha.3

@VELHO@

## O que falta

- Partidas de pessoas: se os lugares aparecem na medida certa, se o Círculo assusta e se o Labirinto diverte.
- Linux e conexão lenta não foram testados.
