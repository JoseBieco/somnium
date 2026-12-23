# Aceite da Entrega 5

23/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

## Testes automáticos

`./gradlew clean build :common:test :fabric:runGameTest :fabric:runClientGameTest`: JUnit, 262 GameTests e testes de tela aprovados.

`MistRamGameTest.recarga` falhou uma vez em três rodadas: batia no carneiro antes de o chunk começar a rodar. O teste agora espera; o mob não mudou.

## Servidor dedicado com dois clientes

Jar final, num mundo criado na 0.4.0. Um mod auxiliar fazia as ações e media. O dano era aplicado por ele: isto prova regras e rede, não a dificuldade.

| Verificação | Resultado |
|---|---|
| Altar gerado na 0.4.0 | desperta com a Ampulheta; 525 de vida para dois |
| Barra | igual nos dois clientes |
| Clones | os dois clientes veem 1 verdadeiro e 2 cópias |
| B cai na fase 2 e volta | mesmo chefe, mesma vida, barra de volta |
| Os dois morrem e voltam | chefe dormiu e curou de 341 para 511; acorda sem outra Ampulheta |
| Servidor derrubado na fase 3 e religado | 1 chefe, 158 de 525, fase 3 |
| Vitória | 1 Fuso para cada; nenhum resto na arena; barra some |
| Fase 3 com dois jogadores | 20,00 TPS, 1,06 ms por tick; quadros do cliente A de 1.603 para 1.636 |

O cliente B rodava em segundo plano, limitado a 30 quadros. Esta placa de vídeo é folgada.

## Duração da luta

Jogador automático no servidor, 5 lutas por grupo, conjunto de Diamante com Proteção IV.

| Dano em voo | Pairar | Espada e arco simples | Afiação V, Força II, Poder V |
|---|---|---|---|
| 0,5 | 70 ticks | 3,3 min | 1,6 min |
| 0,25 | 70 ticks | 4,0 min | 2,1 min |
| **0,25** | **50 ticks** | **4,5 min (4,3 a 5,8)** | **2,6 min (2,0 a 2,8)** |

O jogador automático não morreu em nenhuma luta. Com esse conjunto, um Mergulho de 12 tira cerca de 1,4 de vida.

## Defeitos achados aqui e na revisão, corrigidos

| Defeito | Prova |
|---|---|
| Com todos longe, a arena descarregava e a luta congelava: o chefe não dormia nem curava | `WeaverAltarGameTest.areaDescarregada` |
| A primeira correção fazia a luta se perder ao religar o servidor | `WeaverAltarGameTest.servidorReligado` |
| Parado na beira, o Mergulho nunca acertava e ainda abria o chefe | `WeaverPhaseOneGameTest.paradoNaBeira` |
| Clones podiam surgir na fase 3 | `WeaverPhaseTwoGameTest.avisoInterrompido` |
| A barra parava em 30% durante a morte | conferida nos clientes, sem teste próprio |

## O que não foi verificado

- **Lutas de pessoas**: 10 sozinho e 3 em trio. Só elas dizem se a luta é justa, legível e divertida.
- Partidas em Sobrevivência das Entregas 2 a 4.
- O sentido do giro das engrenagens, verdadeiro contra cópias, visto em dois clientes ao mesmo tempo. A regra está no código do modelo.
- Servidor em Linux, latência alta, Sodium e Iris.
