# Aceite da Entrega 2

22/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

## Testes automáticos

`./gradlew clean build :common:test :fabric:runGameTest :fabric:runClientGameTest`: aprovado (7 JUnit, 79 GameTests, criaturas e travessias com cliente real).

## Servidor dedicado com dois clientes

Três processos separados, fora do ambiente de desenvolvimento: jogo original, Fabric Loader, Fabric API, GeckoLib e o jar de `fabric/build/libs/`. O servidor estava com voo proibido. Um mod auxiliar fazia as ações e media o resultado, então os cliques e a tela **não** foram exercitados.

| Verificação | Resultado |
|---|---|
| Carneiro tosado por A | os dois clientes veem o mesmo Carneiro sem lã |
| Sino de Mão perto do Allay | uma corrente |
| A e B na mesma corrente | os dois sobem 25,6 blocos, ninguém é expulso |
| Fim da corrente | os dois pousam com a vida cheia |
| Vagalume perto de quem segura um Relógio | espera à frente, no rumo do portal |
| Nascimento natural no Bosque e nos Campos | as três criaturas aparecem perto do ponto observado |
| Ritual, um de cada vez | A entra com o Relógio e B fica; depois B entra com o Apanhador |
| Volta pelo portal | cada um para a sua cama |

A primeira rodada reprovou: o Allay empurrava os jogadores para fora da coluna, e eles subiam só 7 blocos. Corrigido, com o teste `allayNaoAtrapalhaASubida`.

## O que não foi verificado

- **Partida em Sobrevivência** (meta de 40 minutos entre entrar e ter o Apanhador e o Sino): precisa de uma pessoa jogando.
- Cliques, sensação da subida e som.
- Um mundo real salvo na 0.1.0. O caso foi simulado em teste: a Clareira existente não é refeita.
- Servidor em Linux e jogadores com latência alta.
