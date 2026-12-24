# Aceite da Entrega 8 (1.1.0-alpha.2)

23/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6. Faz parte da 1.1: ver `somnium-1.1-especificacao.md`, seções 4 e 5, e `desenho-entrega-8.md`.

## Testes automáticos

`./gradlew build :fabric:runGameTest :fabric:runClientGameTest`: testes de regras, 384 GameTests e testes de tela aprovados. As fotos mostram as quatro criaturas no jogo; o Insone disfarçado e o carneiro comum são indistinguíveis.

## Critérios da seção 4.3 (trégua)

| Critério | Prova (`TruceGameTest`) |
|---|---|
| Uma peça acalma; nenhuma, ou a do minério errado, não | `umaPecaAcalma`, `outroMinerioNao`, `vigiliaNao` |
| Só quem bateu perde a trégua; ela volta 600 ticks depois | `quebraEVolta`, `oQueQuebra` |
| Peça que quebra por desgaste: voltam a atacar | `pecaQuebra` |
| Sentinela e Phantoms atacam com qualquer armadura | `antigosIgnoram` |

## Critérios da seção 5.6 (criaturas)

| Critério | Prova |
|---|---|
| Sonâmbulo: andar a 6 blocos acorda, a 7 não; agachado a 1, não; correr a 12, sim, a 13, não | `SleepwalkerGameTest` |
| Carneiro Insone: em 600 ticks nunca pisca nem come; o comum pisca | `SleeplessRamGameTest`, `oQueOsDiferencia` |
| Olho atrás de Névoa não abre; o aviso não chega a Sentinelas | `BarkEyeGameTest`, `nevoaTapa` e `avisa` |
| Cuco: dano 10 vira 2,5 fechado e 10 aberto | `CuckooGameTest`, `dano` |
| Nenhum hostil a menos de 200 blocos do centro em 30 minutos simulados | 36.000 ticks em cada um de 3 mundos: nenhum. `longeDoCentro` |
| Até 4 hostis, em média, a menos de 64 blocos | média geral de 2,6; um dos seis pontos dá 4,7. Ver abaixo |
| 40 criaturas novas custam menos de 2 ms por tick | cerca de 1 ms. Ver abaixo |

## Quantidade no Sonho

Servidor dedicado, um jogador parado, 12.000 ticks, contagem a cada 200. O jogador era simulado no servidor, sem cliente aberto.

| Mundo | Bosque | Campos |
|---|---|---|
| 11 | 1,8 | 4,0 |
| 22 | 1,2 | 1,0 |
| 33 | 4,7 | 2,8 |

A primeira medição, com o Insone em metade dos rebanhos e orçamento 0,12, deu média geral de 3,4 e um ponto em 8,2, com um Insone para cada 4 carneiros. Agora são um terço dos rebanhos e orçamento 0,10. Numa contagem maior, em 16 áreas de 2 mundos, há 31 Insones para 264 carneiros: um para cada 8,5, abaixo do um para cada 6 do desenho. O teto de hostis pesou mais. O ponto de 4,7 tinha 22 carneiros à volta e 3 Insones, que só atacam quem chega perto.

## Desempenho

10 de cada criatura junto de um jogador, 600 ticks, contra a mesma arena vazia, em 4 rodadas: diferença média de 1,0 ms por tick. A primeira rodada, com o servidor ainda frio, deu 2,5; as outras, de 0,4 a 0,6.

## Mundo da 1.1.0-alpha.1

Criado com o jar da `1.1.0-alpha.1` e aberto com o novo, em servidor dedicado.

- Quatro peças com encantamento, nome e desgaste continuam idênticas.
- As áreas já geradas têm os mesmos 34 carneiros, e nenhum Olho nem Insone. Nas áreas novas: 19 Olhos em 11×11 chunks de Floresta, e um Insone nos Campos.

## Servidor dedicado com dois clientes

O jogador A usava um elmo de Lunarita; o B, nada. Um mod auxiliar colocava as criaturas e anotava o que cada cliente via.

| Verificação | Resultado |
|---|---|
| Sonâmbulo acordado junto dos dois | fere só o B |
| Insone revelado | os dois veem |
| Olho aberto, lágrima e pássaro no ar | os dois veem |
| Conexão | ninguém foi desconectado |

## Revisão independente

Nenhum defeito grave. Corrigidos: o Insone revelado fechava a boca e parecia disfarçado de novo; Insone e Olho nasciam com a regra `spawn_monsters` desligada; o Insone também vinha em rebanhos nascidos depois, em áreas já exploradas; e o README errava o que acorda o Sonâmbulo.

## O que falta

- Partidas de pessoas: se o Sonâmbulo dá chance de escapar, se o Insone engana e se a quantidade agrada.
- O jogador das medições fica parado. Quem anda encontra mais criaturas do que a tabela mostra.
- Numa rodada da suíte, um segundo depois da morte do Cuco, o teste não achou o XP no chão. Em 24 repetições isoladas ele caiu sempre, e a revisão não achou causa no mod. O teste agora confere no tick da morte.
- Um Sonâmbulo acordado que não consegue chegar ao barulho recalcula o caminho com frequência. Esse caso não foi medido à parte.
- Linux e latência alta não foram testados.

## Ajuste depois da partida (1.1.0-alpha.3)

O usuário andou pelos biomas e quase não encontrou criaturas. O teto de 4 hostis no Sonho deixou de valer, a pedido dele. A medição agora usa um jogador que anda a passo normal por 5 minutos em cada bioma, nos mundos 11, 22 e 33, e conta criaturas diferentes à vista, a até 48 blocos.

| À vista, soma dos 3 mundos | alpha.2 | alpha.3 |
|---|---|---|
| Sonâmbulos no Bosque | 21 | 73 |
| Insones nos Campos | 14 | 65 (com 20% de chance de rebanho; a versão final usa 15%) |
| Cucos no Abismo | 18 | 55 |

- Bosque: `energy_budget` de 0,10 para 0,35 e grupos de 1 a 3. Dá em média 7 a 11 hostis a até 64 blocos; eram 2 a 3 onde não havia Pesadelo por perto.
- Campos: chance de rebanho por chunk de 10% para 15%, e Insone em metade deles.
- Abismo: Cuco com peso 20 e grupos de 1 a 2, Phantom Abissal de 1 a 3, Espectro com peso 10.
- Floresta: sem mudança. Já tem de 20 a 35 hostis a até 64 blocos.
