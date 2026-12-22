# Aceite da Entrega 3

22/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

## Testes automáticos

`./gradlew clean build :common:test :fabric:runGameTest :fabric:runClientGameTest`: aprovado (JUnit, 178 GameTests, e com cliente real: criaturas, travessias, Manto, Passo de Nuvem e Lucidez).

## Servidor dedicado com dois clientes

Três processos separados, fora do ambiente de desenvolvimento, com o jar de `fabric/build/libs/` e mundo novo. Um mod auxiliar fazia as ações e media o resultado. As teclas do Manto foram apertadas no cliente; o resto foi acionado pelo servidor.

| Verificação | Resultado |
|---|---|
| Areia do Tempo | os dois clientes veem os 5 blocos subirem |
| Sentinela | anda sem ninguém olhar; para quando só A olha e quando só B olha, no mesmo lugar para os dois |
| Lucidez II | quem usa vê o contorno do Rastejante; o outro não |
| Manto | sobe 2,66 blocos em dois pulos e plana a 0,100 bloco por tick, sem dano nem correção do servidor |
| Sentinela com espada de ferro, escudo e armadura de ferro | vencida em 7 golpes e 173 ticks, sobrando 14 de 20 de vida |
| Aura do Espectro | um morre, o outro sai do servidor e volta: os dois com velocidade normal |
| 10 Espectros e 40 hostis | 6,72 ms por tick contra 2,82 sem eles: 3,90 a mais (limite 5) |
| Nascimento natural | os cinco hostis em 240 segundos |

Na primeira rodada a Sentinela "não andou": o teste esperava 14 ticks, menos do que ela leva para escolher o alvo. Com espera até ela andar, passou.

## O que não foi verificado

- **Partida em Sobrevivência** até o conjunto completo: precisa de uma pessoa jogando. A luta acima foi feita por script, com reação perfeita.
- Sensação do pulo e do planar, e som.
- Sodium e Iris: em 22/12/2026 não foi encontrada versão para a 26.4.1.
- Servidor em Linux e jogadores com latência alta.
