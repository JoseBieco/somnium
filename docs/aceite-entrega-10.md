# Aceite da Entrega 10 (1.1.0)

24/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6. Medido com o jar da `1.1.0-alpha.4`; a `1.1.0-rc.1` e a `1.1.0` só mudam o número da versão e os textos.

| # | Critério | Situação |
|---|---|---|
| 10.1 | Mundo da 1.0 abre na 1.1 sem perder nada | Provado |
| 10.2 | 5 jogadores acima de 18 TPS | Provado: 20,0 |
| 10.3 | Partida do zero ao Fuso | Não registrado. A `1.1.0` foi preparada a pedido do autor sem essa partida |
| 10.4 | README, página, imagens e histórico em dia | Provado: textos revistos frase a frase |
| – | Servidor com dois clientes nos lugares da Entrega 9 | Provado; não tinha sido feito na Entrega 9 |

## Mundo da 1.0

Ainda não existe uma `1.0.0`; o mundo foi criado com a `1.0.0-rc.4`, a mais recente, e aberto com a `1.1.0-alpha.4`, em servidor dedicado.

- **Iguais:** um exemplar de cada um dos 74 itens da rc.4 (os que se desgastam, com nome, encantamento e desgaste), os 53 blocos, as posições das arenas e 768 chunks já gerados, bloco a bloco.
- **Criaturas:** as 8 continuam lá. O Carneiro de Névoa voltou com 2 de vida em vez de 8, e o mesmo acontece reabrindo com a própria rc.4: não vem da atualização.
- **Áreas novas:** têm Lunarita, Umbrita e lugares novos.

## Cinco jogadores

Servidor dedicado com 1,5 GB, distância de visão 8, cinco jogadores simulados por 70 segundos: quatro andando por terreno novo, um em cada bioma, e um na arena com o Tecelão na fase 3.

| Versão e mundo | TPS médio | Pior trecho de 5 s | ms por tick | 95% dos ticks até |
|---|---|---|---|---|
| 1.1.0-alpha.4, mundo 11 | 20,0 | 19,8 | 32,1 | 40,6 ms |
| 1.1.0-alpha.4, mundo 22 | 20,0 | 19,9 | 26,5 | 35,9 ms |
| 1.0.0-rc.4, mundo 11 | 20,0 | 19,8 | 26,5 | 37,0 ms |

O limite para manter 20 TPS é 50 ms. Os simulados não gastam rede.

## Servidor com dois clientes

Servidor dedicado e dois clientes reais.

| Verificação | Resultado |
|---|---|
| Os oito lugares novos | os dois clientes recebem os mesmos blocos que o servidor, um por um |
| Círculo, com um jogador olhando e o outro de costas | a Sentinela verdadeira não se move; os dois veem seis figuras paradas |
| Círculo, com os dois de costas | ela acorda e ataca, e os dois clientes a veem acordar |
| Conexão | ninguém foi desconectado |

Na primeira rodada ela acordou antes da hora: o teste punha os jogadores no ar, perto dela, sem ninguém olhando. Com a ordem certa e um mundo novo, passou.

## Testes automáticos

`./gradlew build`, `:fabric:runGameTest` e `:fabric:runClientGameTest` na `1.1.0-rc.1` e de novo na `1.1.0`: testes de regras, 414 GameTests e todos os testes de tela aprovados.

Na primeira rodada da `1.1.0`, `StructureBaseGameTest.umaVezSo` falhou uma vez ("4 baús e 2 mobs"). O defeito era do teste: ele procurava as criaturas antes de a área terminar de carregar, com o computador ocupado por duas suítes. A busca agora espera a área; a suíte inteira passou em seguida.

O jar final também abriu num servidor dedicado com dois clientes, e as 6 conferências do Círculo de Estátuas passaram.

O jar da `1.1.0` tem os mesmos 1.514 arquivos do da rc.1, iguais byte a byte, menos os dois que guardam o número da versão.

## O que falta

- Uma partida completa de uma pessoa, do zero ao Fuso, com `guia-de-partida.md`. Só ela diz quanto demora o caminho e se a luta é justa. A `1.0.0` esperava pela mesma partida e não foi lançada; a `1.1.0` inclui tudo dela.
- Sodium, Iris, JEI, Xaero's Minimap e Mod Menu foram testados na 1.0, não na 1.1.
- Linux e conexão lenta não foram testados.
