# Resultado dos protótipos

O código de cada protótipo fica na branch `spike/...` e não entra em `main`.

## P2, Névoa que bloqueia só a visão dos mobs: APROVADO

Branch `spike/p2-nevoa`, 22/12/2026, Minecraft 26.4.1.

**Abordagem.** Mixin com `@ModifyReturnValue` em `LivingEntity#hasLineOfSight(Entity)`. Se o jogo diz que há visão e quem olha é `Enemy`, percorre os blocos entre os olhos com `BlockGetter.traverseBlocks` e nega se achar Névoa.

| Verificação | Resultado |
|---|---|
| Zumbi a 6 blocos, com Névoa no meio | não vê |
| Zumbi sem Névoa | vê |
| Aldeão com Névoa no meio | vê |
| Bloco sem colisão, atravessável | sim |
| Zumbi que já tinha o jogador como alvo | perde o alvo 62 ticks após a Névoa aparecer |

**Custo.** Servidor dedicado, 1 jogador, 100 zumbis, todos com alvo e visão livre (pior caso, cerca de 97 checagens por tick). 1.200 ticks por lado, alternados em blocos de 200. O tempo foi medido em cada tick, em vez de usar `/tick query`.

| | Média | Mediana | p95 |
|---|---|---|---|
| Sem mixin | 3,48 ms | 3,02 ms | 5,94 ms |
| Com mixin | 3,14 ms | 2,95 ms | 4,35 ms |

O custo ficou abaixo da variação da medição. O limite era 1 ms.

**Para a Entrega 3.** Os 60 ticks até perder o alvo já são o padrão do jogo e não precisam de código. Isso vale para alvos que exigem visão, como o jogador. Zumbis escolhem aldeões sem exigir visão, então a Névoa não os faz desistir de um aldeão.

## P3, Areia que sobe: APROVADO

Branch `spike/p3-areia`, 22/12/2026, Minecraft 26.4.1.

**Abordagem.** `RisingBlock extends Block` agenda tick como `FallingBlock`, mas testa o bloco de cima com `FallingBlock.isFree`. `RisingBlockEntity extends Entity` sobe com `+0,04` por tick e arrasto 0,98, vira bloco ao bater no teto e vira item após 64 blocos ou acima do limite do mundo.

| Verificação | Resultado |
|---|---|
| Areia em y=1, teto em y=6 | termina em y=5 |
| 5 areias em y=1..5, teto em y=12 | terminam em y=7..11, sem sobras |
| Sem teto | 1 item, nenhuma entidade restante |
| 20 colunas de 40, soltas no mesmo tick, metade com teto | 800 no início; 400 blocos + 400 itens no fim |

**Custo.** Pico de 600 entidades ao mesmo tempo. Tick: média 2,12 ms, p95 6,66 ms, máximo 28,56 ms. O limite de 18 TPS equivale a 55 ms. Medido no servidor de GameTest, sem cliente conectado.

**Para a Entrega 3.** Falta o renderizador no cliente (o de `FallingBlock` exige `FallingBlockEntity`, então será preciso um próprio, pequeno) e enviar o `BlockState` no pacote de criação.

## P5, projéteis lentos e congelados: APROVADO

Branch `spike/p5-tempo`, 22/12/2026, Minecraft 26.4.1. Vídeo (metade da velocidade): `prototipos/p5-flecha.mp4`.

**Abordagem.** Injeção no início de `ServerLevel#tickNonPassenger`, para qualquer `Projectile`. Ao entrar na bolha, guarda a velocidade e desliga a gravidade. A cada tick aplica `velocidade guardada × fator`. Ao sair, restaura as duas.

| Verificação | Resultado |
|---|---|
| Fator 0, 40 ticks | menos de 0,1 bloco |
| Direção ao soltar | produto escalar 0,992 (já inclui 2 ticks de gravidade) |
| Fator 0,15, 10 ticks | 14,8% do percurso livre |
| Cliente, fator 0 | nenhum giro, passo máximo de 0,02 bloco, desvio do servidor até 0,02 |
| Cliente, ao soltar | sem recuo. No primeiro tick avança 2,9 blocos em vez de 1,5 |
| Cliente, fator 0,15 | desvio do servidor até 0,34 bloco, com um ajuste de 0,5 bloco quando a posição é sincronizada |

**Para a Entrega 3.**
- Velocidade exatamente zero faz o jogo recalcular a rotação da flecha como `atan2(0, 0)` e virá-la. Por isso a velocidade mínima é 0,002.
- `hurtMarked` não existe mais na 26.4. O equivalente é `needsSync = true`, que envia posição e velocidade.
- O avanço extra ao soltar vem de o cliente simular a flecha um tick à frente do servidor.
- Com fator diferente de zero, o cliente aplica arrasto sobre a velocidade recebida e se atrasa até a próxima sincronização, a cada 20 ticks. Sincronizar a cada 5 ticks dentro da bolha deve bastar. Não foi testado.

## P1, biomas radiais e ilhas: APROVADO

Feito direto em `main` (Tarefa 5), 22/12/2026, Minecraft 26.4.1.

**Abordagem.** Função de densidade própria `somnium:radial_zone`, usada em `noise_router.temperature` (biomas, via `multi_noise`) e no relevo.

Porcentagens em cada anel, somando 200 seeds e 360 pontos por anel:

| r | Pesadelo | Alvo | Abismo dentro do Pesadelo | Alvo |
|---|---|---|---|---|
| 590 | 0,0% | 0% | n/a | n/a |
| 750 | 22,3% | 21,3% | 0,0% | 0% |
| 900 | 41,9% | 42,5% | 0,0% | 0% |
| 1.200 | 84,8% | 85,0% | 24,1% | 23,3% |
| 1.400 | 84,9% | 85,0% | 48,2% | 46,7% |
| 1.600 | 84,8% | 85,0% | 69,3% | 70,0% |
| 2.000 | 84,2% | 85,0% | 68,8% | 70,0% |

Bosque e Campos ficam entre 46% e 54% do Sonho em todos os anéis.

**Calibração.** Desvio medido em 1 milhão de amostras: 0,3275, usado em `sigma`. Em 64 chunks até r=2.000, 55 têm terra e todo bloco fica entre y=64 e y=176.

Mapa de 4.000×4.000, uma seed (azul: Bosque, lilás: Campos, preto: Floresta, vermelho: Abismo):

![Mapa de biomas](prototipos/p1-mapa.png)

Vistas de y=200 em r = 0, 900 e 2.000:

![r=0](prototipos/p1-r0.png)
![r=900](prototipos/p1-r900.png)
![r=2000](prototipos/p1-r2000.png)

**Ajuste em relação ao plano.** A dimensão copia a luz do End, que deixava o Sonho quase preto contra o céu claro. Cada bioma define também `sky_light_color` e `sky_light_factor` (0,8 no Sonho, 0,25 no Pesadelo). As capturas são anteriores a um leve clareamento da textura da Pedra de Insônia.

## P4, insônia lida antes de o jogo zerar: APROVADO

Feito direto em `main` (Tarefa 8), 22/12/2026, Minecraft 26.4.1. Repetível com `./gradlew :fabric:runClientGameTest`.

**Abordagem.** `@WrapMethod` em `ServerPlayer#startSleepInBed`: lê `time_since_rest`, deixa o jogo deitar o jogador e só então decide se o ritual começa. A contagem usa o `sleepTimer` do próprio jogo, conferido no fim de `ServerPlayer#doTick`.

| Verificação | Resultado |
|---|---|
| 72.000 ticks + Relógio, em qualquer mão | transporta em até 140 ticks, e continua noite |
| 71.999 ticks, ou sem Relógio | dorme normalmente |
| Levantar, sofrer dano ou sair do jogo no meio | cancela |

**Cuidado.** O gancho precisa ser em `doTick`, não em `tick`. O jogo aumenta o contador em `doTick` e checa se todos dormiram antes do `tick` seguinte: com o gancho em `tick`, a noite passaria.

## P6, estatísticas do jogo para o Diário: APROVADO

Ramo `spike/p6-p9-entrega-11` (os quatro juntos), 24/12/2026, Minecraft 26.4.1.

**Abordagem.** Duas entradas próprias em `BuiltInRegistries.CUSTOM_STAT` (`place/crypt`, `seen/mist_ram`), somadas com `awardStat`. O cliente pede com `ServerboundClientCommandPacket.REQUEST_STATS`, como a tela de Estatísticas.

| Verificação | Resultado |
|---|---|
| Depois de pedir | 3 e 7, como no servidor |
| Reabrir o mundo e pedir de novo | 3 e 7 |
| Sem pedir | 0 e 0: o Diário precisa pedir ao abrir |

Nenhum pacote próprio.

## P7, Carneiro montado com 150 ms de atraso: APROVADO, com outro número

Servidor dedicado e repetidor TCP com 75 ms em cada sentido, dentro do teste, a 20 ticks por segundo de verdade. Latência medida pelo servidor: 131 a 150 ms. Plataformas da mesma altura, vão de 12 blocos, 0,35 bloco por tick.

| Queda máxima ao planar | Travessias | Correções do servidor |
|---|---|---|
| 0,12 por tick (especificação) | 0 de 20 | 0 |
| 0,09 | 0 de 20 | 0 |
| **0,06** | **20 de 20** | **0** |

**Muda na Entrega da montaria:** 0,06 por tick, não 0,12. O impulso de 0,72 sobe 2,1 blocos; para os 2,5 pedidos será preciso mais, o que também alonga o voo.

## P8, o Casarão na névoa da Floresta: APROVADO COM 96

Fachada de 41×36 com janelas acesas, num corredor aberto. Folha: `prototipos/p8-nevoa.png`. A 64 blocos com a névoa atual (72), a casa quase some. Com 96, lê-se a silhueta e as janelas; com 128, fica nítida. **O dono escolheu 96** em 24/12/2026, e a Floresta já usa esse valor.

## P9, mostrador e quadro em 3×3: APROVADO

Nove estados de um bloco, cada um com um terço da mesma textura de 48×48, e um quadro do jogo (`painting_variant`) de 3×3. Sem emenda visível de frente nem em ângulo: `prototipos/p9-tres-por-tres.png`.
