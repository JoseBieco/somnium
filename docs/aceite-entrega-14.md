# Aceite da Entrega 14 (2.0.0-alpha.5)

25/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

| Critério do desenho | Situação |
|---|---|
| A vida do Carneiro é a mesma depois de fechar e abrir o mundo | Provado: `RamReopenMeasure`, duas reaberturas, 8 de 8. O caso da Entrega 10 não se repetiu, e a causa dele não foi achada |
| Vence um vão de 12 blocos em 20 de 20 | Provado com teclado simulado: `RamClientTest` |
| Servidor dedicado com 150 ms de atraso, sem tremer nem puxar de volta | Provado: `RamLatencyMeasure`, recuo 0 |
| A volta em névoa nunca põe ninguém dentro de bloco | Só volta para onde os dois cabem; sem lugar, espera. `RamRidingGameTest.voltaEmNevoa` |
| Sair do jogo montado e voltar | Provado: `RamClientTest`, mesma vida, mesma sela, mesmo lugar |
| Carneiros sem dono se comportam como antes | `MistRamGameTest`, 10 testes da 1.1, sem mudança |
| A Coruja não empurra Allays nem Vagalumes para fora do limite | Medido, parado no Bosque: sem ela, 11,9 Allays e 3,9 Vagalumes em média; com ela, 9,1 e 11,0 Allays e 3,8 Vagalumes, em duas medidas, com 1 a 2 Corujas. O sorteio dela caiu de 8 para 3, porque com 8 os Allays iam a 7,1 |
| Coruja no ombro: sair, morrer e trocar de dimensão não a duplicam nem a perdem | Guarda do próprio jogo, conferida na revisão. `PillowOwlGameTest.ombro` prova pousar, cair, ser gravada e descer. Morrer e viajar não têm teste |
| Revisão independente | Feita, abaixo |
| Shaders; dois computadores | **Não provado** |
| Partida aprovada | Movimento do Carneiro aprovado. O resto **espera o autor** |

## Revisão independente

Um ponto crítico. Corrigido:

| Problema | Correção | Teste |
|---|---|---|
| O servidor caía se o dono da Coruja sumisse enquanto ela voava até ele | Ela confere o dono a cada passo | `donoSome`, derrubou o servidor antes |
| Tosado e selado, o Carneiro morria com a sela | Só a lã deixa de cair | `selaDoTosado` |
| A decolagem das Asas largava a Coruja, até sobre o vazio | Só desce em chão firme e sem as Asas | `soDesceNoChao` |
| Quem saltava fora no meio do vão perdia o Carneiro | Ele volta sozinho | `voltaSozinho` |
| Cada mundo visitado com a Coruja no ombro ficava na memória | O que se desenha fica no próprio jogador | Sem teste |
| Mandado ficar, o Carneiro não recuperava a lã | Pasta sem sair do lugar | `paradoAindaDaLa` |
| Sem lugar para voltar, a névoa punha os dois dentro de um bloco | Procura mais longe e, sem achar, espera | Sem teste |
| Um Insone que ganhou a Lavanda ficava manso para sempre | Cansa em 30 segundos | `insoneCansaDeEsperar` |
| A Coruja avisava de Phantoms do jogo, no Criativo e de quem está em trégua | Só hostis do mod, e só para quem corre perigo | Sem teste novo |
| Um papagaio no outro ombro deixava de descer nas quedas | Desce como sempre | Sem teste |

Só `donoSome` foi visto falhar antes da correção; os outros testes foram escritos junto com ela.

Ficam como estão:

- Qualquer um monta um Carneiro selado, como nos cavalos do jogo.
- Uma segunda queda no vazio em menos de um minuto mata.
- Com as Asas do Crepúsculo vestidas, a Coruja só desce na água ou ao dormir.
- Quem chega à luta do Despertador depois do primeiro Toque não vê o aviso; o halo, sim.

## Testes automáticos

547 GameTests e os testes de regras aprovados. `RamClientTest`, `OwlClientTest` e `CreatureClientTest` passam. Os outros testes de tela não foram repetidos. Depois da suíte só mudou o peso da Coruja no sorteio, conferido por `DreamSpawnGameTest`. Um teste antigo do Abajur de Cabeceira falhava às vezes por esperar pouco; agora espera a criatura chegar.
