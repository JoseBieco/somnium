# Aceite da Entrega 1

22/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0.

## Testes automáticos

`./gradlew clean build :common:test :fabric:runGameTest :fabric:runClientGameTest`: aprovado (5 JUnit, 23 GameTests, travessias com cliente real).

## Servidor dedicado com dois clientes

Três processos separados, fora do ambiente de desenvolvimento: jogo original, Fabric Loader, Fabric API e o jar de `fabric/build/libs/`. Os jogadores A e B eram clientes de verdade, conectados por rede local. Um mod auxiliar no servidor fazia as ações (deitar, usar a Cama, posicionar) e media o resultado, então os cliques e a tela **não** foram exercitados.

| Verificação | Resultado |
|---|---|
| A e B entram no mesmo tick, em mundo novo | uma Clareira só (11 molduras, 9 portais), os dois em pé, vida cheia, continua noite |
| Os dois saem pelo portal | cada um ao lado da própria cama |
| Ritual de A com B dormindo | A é transportado, B continua dormindo, a noite não passa |
| Entrar a partir de X=50.000 | chega em (0,5; 101; 8,5) |
| Reiniciar o servidor com A no Plano | A continua no Plano e sai pelo portal ao lado da cama em X=50.000 |
| Entrar pela Cama do Pesadelo, de dia | transportado |
| Morrer no Plano | renasce no Overworld sem os itens; os 7 de 7 estão onde morreu |
| 3.000 blocos em linha reta a 30 blocos/s | média de 20,00 TPS, pior trecho de 5 s com 19,98, 2,0 ms por tick. Distância de visão 8 |

## O que não foi verificado

- Jogar à mão: cliques, sensação da travessia, som. As aparências foram conferidas por captura de tela em ambiente de desenvolvimento.
- Instalação pelo launcher oficial. O jogo foi aberto por linha de comando, com o mesmo jar.
- Servidor em Linux e jogadores com latência alta.

Depois da revisão final, o portal passou a resistir a baldes e ao Wither, e o ponto de chegada se refaz se for cavado ou enterrado. Com o jar final, repetimos os testes automáticos e as verificações com A e B, inclusive a de X=50.000. Reinício, morte e voo foram medidos no jar anterior a essas correções.
