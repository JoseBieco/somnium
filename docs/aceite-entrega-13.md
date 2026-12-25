# Aceite da Entrega 13 (2.0.0-alpha.4)

25/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

| Critério do desenho | Situação |
|---|---|
| Do chão, a 64 blocos, lê-se uma torre de relógio | Conferido em foto |
| Do jardim ao mirante sem quebrar nem pôr bloco, nos quatro giros | Provado, já com a mobília: `DawnTowerGameTest.percurso` |
| Um sino só não cala; os dois em 99 ticks, sim; flecha vale | Provado: `WakerGameTest.doisSinosCalam` |
| Terceiro Toque: ao lado da cama de origem, com a mesma vida e os mesmos itens; a próxima chegada é na Relojoaria | Provado: `terceiroToqueAcorda` |
| Dois jogadores: quem acordou não derruba a luta do outro | Provado com jogadores simulados, no mesmo teste |
| Nenhum ataque joga para fora em 1.000 golpes | Provado: `WakerAttackGameTest` |
| Nenhum ataque passa de 25% em dez lutas | Provado: o mais comum, 15% |
| Mediana entre 2 e 3,5 minutos em dez lutas | Provado: 2.521 ticks, 2 min 6 s; de 1 min 52 s a 2 min 52 s, sem mortes. Um jogador foi acordado |
| Vencível sem som e sem partículas | Em parte: há legenda para cada golpe, olho e borda na tela, e as partículas de aviso aparecem mesmo no mínimo. Ninguém jogou assim |
| Seis mundos: nenhuma torre cortada, soterrada ou sobreposta | Provado: `DawnWorldsMeasure`, 0 vãos, 0 terreno dentro, 0 lugares por cima, mirante alcançado em todos |
| Mapa em metade dos baús do Labirinto | 21 de 40 baús, todos marcando uma Torre |
| Servidor dedicado | Os GameTests rodam num servidor sem tela. Não houve partida com cliente ligado a um servidor separado |
| Shaders; dois computadores | **Não provado** |
| Fotos e partida aprovadas | Aprovadas pelo autor em 25/12/2026 |

## Revisão independente

Nada crítico. Corrigido:

| Problema | Correção | Teste |
|---|---|---|
| A música da luta nunca tocava | A barra do chefe pede música | `TowerClientTest` confere a faixa |
| Sair pela porta no último instante livrava do Toque | O Toque alcança todos os da luta a até 32 blocos | `toqueAlcancaQuemSaiPelaPorta`, falhou antes |
| Em cima de três blocos, quase nada alcançava o jogador | A Mola e as Badaladas alcançam quem está apoiado, em qualquer altura | `molaAlcancaPoleiro`, `badaladasAlcancamPoleiro`, falharam antes |
| Engrenagens e cuco ainda feriam depois da vitória | Somem com o fim da luta | `nadaFereDepoisDaVitoria`, falhou antes |
| Vara de pescar, explosão e Levitação arrastavam o chefe | Só ele se move | `ninguemOArrasta`, falhou antes |
| De fora do mirante dava para acordá-lo com vida para menos gente | De fora, o golpe não conta | No mesmo teste |
| O cuco devolvido durante o Toque o fazia recomeçar, e podia encurtar um atordoamento | O Toque termina; vale o atordoamento maior | `cucoCalaOToque`, falhou antes |
| Um Wither podia apagar o miolo e o baú, com o prêmio guardado | Os dois entram nas listas de blocos imunes | Sem teste |

Ficam como estão:

- Quem chega ao mirante depois de a luta começar não aumenta a vida do chefe.
- As paredes e o piso da Torre se quebram; o miolo do mostrador e o baú, não.
- Quem lutou e saiu, morreu ou foi acordado também recebe a parte dele, se alguém vencer.
- As conquistas dos chefes novos ficam para a Entrega 17.

## Testes automáticos

529 GameTests e os testes de regras aprovados. `TowerClientTest` (fotos e música) e `CreatureClientTest` passam. Os outros testes de tela não foram repetidos nesta entrega. `WakerFightMeasure` e `DawnWorldsMeasure` rodam à parte, fora da suíte.
