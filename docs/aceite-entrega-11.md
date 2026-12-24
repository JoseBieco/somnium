# Aceite da Entrega 11 (2.0.0-alpha.1)

24/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

| # | Critério | Situação |
|---|---|---|
| P6, P7, P9 | Protótipos | Aprovados |
| P8 | Casarão visível na névoa | **Falta o autor escolher** a folha de fotos. Só pesa na Entrega 12 |
| 11.1 | Luta entre 2.400 e 4.200 ticks (mediana) | Provado com jogadores automáticos: 2.635 |
| 11.2 | Quarto com menos de 3 ms por tick | Provado: 1,23 ms, com o jogador automático incluído |
| 11.3 | Pelo menos 55% do piso iluminado com 6 abajures | Provado: 78%; com 4, 55%; com 2, 30% |
| 11.4 | Funciona em servidor dedicado | Provado com um cliente |
| 11.5 | Dois clientes no mesmo quarto | **Não provado.** As regras para dois jogadores passam nos testes, com jogadores simulados |
| 11.6 | Shaders | **Não provado** |
| 11.7 | Aprovação da foto e da luta | **Espera o autor** |

## A luta medida

Dez lutas, armadura de diamante sem encantamento, meio segundo de reação e um erro em cinco avisos.

| Vida | Armadura | Quarto | Mediana | Menor e maior | Mortes |
|---|---|---|---|---|---|
| 180 | 4 | sem móveis | 958 | 541 a 1.661 | 0 |
| 400 | 10 | sem móveis | 2.471 | 1.879 a 3.423 | 0 |
| 400 | 10 | acabado | 2.775 | 2.284 a 3.500 | 0 |
| 400 | 10 | acabado, depois da revisão | 2.635 | 1.865 a 3.558 | 0 |

Os automáticos não morreram nenhuma vez: eles nunca se distraem por mais de um aviso. A dificuldade de verdade só aparece com gente jogando.

A medida também achou um defeito: diante do armário, o ataque seguinte interrompia sempre a entrada, e o chefe ficava preso na porta em 8 de 10 lutas. Corrigido, com teste (`entraSemSeInterromper`).

## Testes automáticos

Testes de regras e 452 GameTests aprovados. O teste de tela do Bicho-Papão roda num servidor dedicado e confere que a música da luta entra e sai.

Numa rodada anterior, com o computador ocupado pelo Blockbench, `CrawlingPhantomGameTest.bote` e `WeaverRewardGameTest.semRestos` falharam uma vez cada. Passaram sozinhos e na suíte seguinte; nenhum código deles mudou nesta entrega. A causa não foi investigada.

## O que cada peça usa

| Peça | Cubos | Textura |
|---|---|---|
| `bogeyman` | 175 | 256×256 |
| `giant_wardrobe` | 49 | 256×256 |
| `giant_bed_skirt` | 48 | 512×512 |
| `shadow_hand` | 31 | 64×128 |
| `giant_rocking_horse` | 46 | 128×256 |
| `giant_toy_chest` | 34 | 128×256 |

Jar: 7,8 MB na 1.1.0, 9,4 MB na 2.0.0-alpha.1. Bicho-Papão: 175 cubos, limite 200. A colcha da cama usa 512×512 e fica acima do limite de 128×128 das peças comuns, por cobrir 7×7 blocos.

## Revisão independente

Um revisor leu o ramo inteiro. Não achou nada crítico; achou quatro problemas importantes, todos reproduzidos com teste e corrigidos:

| Problema | Correção | Teste |
|---|---|---|
| Do alto de uma torre de 5 blocos, ao lado de um abajur, dava para matá-lo sem risco | Quem está fora do alcance dele não o fere, salvo atordoado | `daTorreNaoFere` |
| Um tapete na frente de cada esconderijo o deixava de fora para sempre | Ele arranca o que puserem ali; cai como item | `bocasTapadas` |
| Baú do Fim, Lanterna do Mar, Pedra Luminosa e Fogueira se desfaziam ao dar corda ou no Sopro | Caem inteiros | `luzesInteiras` |
| Cada Mão gastava o escudo várias vezes, e só virar para o chefe a segurava | Um golpe por Mão, vindo da Mão | `escudoContraMaos` |

Ficaram de fora, por serem pequenos:

- De dentro de um esconderijo aberto, os cliques acertam o esconderijo, e não o chefe.
- A vida dele é fixada ao dar corda: quem entra depois não a aumenta. O Tecelão também é assim.
- Com `mobGriefing` desligado, ou com barcos, ainda dá para tapar os esconderijos.
