# Aceite da Entrega 3

22/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

## Testes automáticos

`./gradlew clean build :common:test :fabric:runGameTest :fabric:runClientGameTest`: aprovado (JUnit, 182 GameTests, e com cliente real: criaturas, travessias, Manto, Passo de Nuvem e Lucidez).

## Servidor dedicado com dois clientes

Três processos separados, fora do ambiente de desenvolvimento, com o jar final de `fabric/build/libs/`, já com as correções da revisão, e mundo novo. Um mod auxiliar fazia as ações e media o resultado. As teclas do Manto foram apertadas no cliente; o resto foi acionado pelo servidor.

| Verificação | Resultado |
|---|---|
| Areia do Tempo | os dois clientes veem os 5 blocos subirem |
| Sentinela | congela 2 ticks depois do olhar de A ou de B e não se move nos 60 seguintes, no mesmo lugar para os dois (8 rodadas) |
| Lucidez II | quem usa vê o contorno do Rastejante; o outro não |
| Manto | sobe 2,66 blocos em dois pulos e plana a 0,100 bloco por tick, sem dano nem correção do servidor |
| Sentinela com espada de ferro, escudo e armadura de ferro | vencida duas vezes: 7 golpes com 14 de vida sobrando, 6 golpes com 20 |
| Aura do Espectro | um morre, o outro sai do servidor e volta: os dois com velocidade normal |
| 10 Espectros e 40 hostis | 3,90 e 2,65 ms por tick a mais em duas medições (limite 5) |
| Nascimento natural | os cinco hostis em 240 e em 100 segundos |

A verificação da Sentinela reprovou duas vezes antes da medição final:

- Na primeira, ela "não andou": o roteiro esperava 14 ticks, menos do que ela leva para escolher o alvo.
- Na segunda, andou 1,7 bloco depois de A ser virado. A explicação provável é atraso do cliente A na primeira virada, mas não foi provada. A medição tick a tick, com o mesmo jar, não repetiu o problema em 8 rodadas.

## O que não foi verificado

- **Partida em Sobrevivência** até o conjunto completo: precisa de uma pessoa jogando. A luta acima foi feita por script, com reação perfeita.
- Sensação do pulo e do planar, e som.
- Sodium e Iris: em 22/12/2026 não foi encontrada versão para a 26.4.1.
- Servidor em Linux e jogadores com latência alta.
