# Aceite da Entrega 6 (1.0.0-rc.1)

23/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

## Testes automáticos

`./gradlew clean build :common:test :fabric:runGameTest :fabric:runClientGameTest`: testes de regras, 287 GameTests e testes de tela aprovados.

## Servidor dedicado com dois clientes

Jar final, num mundo criado na 0.5.0. Um cliente em português, outro em inglês. Um mod auxiliar fazia as ações e aplicava o dano: isto prova regras, rede e som tocado, não a dificuldade nem se o som agrada.

| Verificação | Resultado |
|---|---|
| Quem já estava no Plano na 0.5.0 | recebe a primeira conquista e a aba, sem sair |
| Música do lugar antes da luta | a do Pesadelo, nos dois |
| Música da luta | começa nos dois; para depois da vitória |
| Sons do Tecelão ao longo das três fases | os mesmos 14 nos dois clientes |
| Vitória com B fora do servidor | B volta, toca o altar e recebe o Fuso e "Fim da Insônia" |

Outros mods: ver `compatibilidade.md`. Cinco jogadores: idem.

## Defeitos achados aqui e na revisão independente, corrigidos

- Com o Sodium, a Névoa Solidificada não embaçava a visão.
- Com shader, os olhos das criaturas não acendiam.
- A voz do Tecelão tocava na metade da velocidade: a morte acabava depois de o corpo sumir.
- Sair do jogo durante a espera da Cama do Pesadelo salvava a tela escura.
- A página dizia que bastava guardar os itens antes de remover o mod. Eles somem.

## O que falta

- Partidas de pessoas, do zero ao Fuso, e lutas de verdade: `guia-de-partida.md`. A `1.0.0` só sai depois delas.
- JEI, Linux e latência alta não foram testados.
