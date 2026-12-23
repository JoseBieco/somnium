# Aceite da Entrega 4

22/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

## Testes automáticos

`./gradlew clean build :common:test :fabric:runGameTest :fabric:runClientGameTest`: JUnit e 210 GameTests aprovados. Na rodada final os testes com cliente caíram uma vez por perda da placa de vídeo (`VK_ERROR_DEVICE_LOST`), logo depois de a janela mudar de tamanho; repetidos sozinhos sobre o mesmo jar, passaram.

## Servidor dedicado com dois clientes

Jar final de `fabric/build/libs/`, já com a correção da revisão, mundo novo. Um mod auxiliar fazia as ações e media.

| Verificação | Resultado |
|---|---|
| A abre o baú do mapa enquanto B anda | maior pausa do servidor: 64 ms (limite 2.000); B andou 20,8 blocos |
| Mapa do primeiro Observatório, 10 seeds | as 10 marcas caem no centro de uma arena, com 960 blocos onde pisar |
| Correntes da arena | os dois clientes veem as 6, e continuam 6 depois de reiniciar |
| Pás do Moinho | os dois clientes as recebem vivas; o giro foi provado por imagem no teste de cliente |
| Cripta, reiniciada pela metade | os mobs mortos não voltaram, os vivos são os mesmos, os 2 baús esvaziados continuam vazios |
| Torre gerada pelo jogo | 6 baús livres, 4 Espectros, 4 Vexes |

## Desempenho

| | 0.3.0 | 0.4.0 |
|---|---|---|
| Voo de 3.000 blocos a 20 por segundo | 20,00 TPS, p95 4,76 ms | 20,00 TPS, p95 4,23 ms |
| Bosque, quadros por segundo em 8 direções, 640×360, 6 chunks | 718 | 745 |

Uma medição por versão. O voo foi feito antes da correção da revisão, que só muda a ordem da geração. Esta placa de vídeo é folgada: os números comparam as versões, não preveem um computador fraco.

## Defeito que a revisão achou

A Névoa nascia depois da arena e podia cobrir o piso. Aconteceu em 1 das 10 seeds. A arena e a Torre passaram a ser as últimas a nascer (`DialGameTest.nadaVemDepois`), e a mesma seed foi conferida de novo.

## O que não foi verificado

- **Partida em Sobrevivência**, da Cripta à Torre e do Observatório à arena: precisa de uma pessoa jogando.
- Caminho da Cripta e da Torre depois da vegetação de verdade: o teste de caminhada constrói a estrutura num terreno já pronto.
- Servidor em Linux, latência alta, Sodium e Iris.
