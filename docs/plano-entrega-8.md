# Somnium, Entrega 8 (Criaturas e trégua): plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Quatro criaturas novas, uma por bioma, que deixam em paz quem veste a armadura do minério do bioma delas.

**Architecture:** `TruceMob`, base das quatro, estende `NightmareMonster` e concentra alvo, quebra e cumprimento da trégua. `Truce` guarda a regra e a memória. As regras que dá para testar fora do jogo (`NoiseRules`) são código puro. Modelos, animações e ovos saem de `docs/ferramentas/criaturas.py`; sons, de `sons.py`.

**Tech Stack:** Java 25, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0+26.4.1, GeckoLib 5.6, JUnit 5, Fabric GameTest, Python 3 com Pillow e NumPy.

**Spec:** `desenho-entrega-8.md` e `somnium-1.1-especificacao.md` (seções 4, 5, 7 e 8). Onde divergirem, vale o desenho.

## Global Constraints

- `common/` nunca importa `net.fabricmc` nem `net.neoforged`.
- Todo texto visível vem de chave de tradução, em `pt_br` e `en_us`. Linha de descrição: até 56 caracteres.
- Nunca copiar nem recolorir textura do jogo. Sons sintetizados, com legenda e crédito em `docs/creditos-audio.md`.
- Todo aviso de ataque tem sinal visual **e** sonoro.
- Os quatro entram em `#somnium:oneiric`, têm ovo, 5 de XP, e somem no Pacífico. Saque soma até +1 por nível.
- Nenhum ID existente é removido ou renomeado.
- Trabalhar na branch `entrega-8`, numa worktree em `C:\dev\somnium-entrega-8`. Não tocar em `C:\dev\somnium\fabric\runs\client`.
- Durante a tarefa, rodar só a classe nova: `JAVA_TOOL_OPTIONS="-Dfabric-api.gametest.filter=somnium-test:<classe>*" ./gradlew :fabric:runGameTest`. A suíte completa (`./gradlew build :fabric:runGameTest`) roda antes de cada commit. Um Minecraft por vez.
- Toda classe de GameTest nova entra em `fabric/src/gametest/resources/fabric.mod.json`. Arenas de `NightmareArena.open`: 210 em diante, uma por teste.
- Publicar é ato do dono do projeto.

## Review Focus

1. Jogador em trégua troca, tira ou perde a peça **no meio** de uma investida, de um salto do Cuco ou de uma perseguição: vale na hora, nos dois sentidos. (Tarefas 2, 3 e 5)
2. Dois jogadores, um de Lunarita e outro sem: o Sonâmbulo ouve só quem não está em trégua, e a quebra de um não afeta o outro. (Tarefa 2)
3. Cuco morto, descarregado ou no Pacífico com o pássaro no ar: não sobra pássaro. Matar o pássaro mata o Cuco, uma vez só, com um só saque. (Tarefa 5)
4. Olho da Casca recarregado do disco: continua no tronco, na mesma face, e percebe se o tronco sumiu. (Tarefa 4)
5. Carneiro Insone salvo depois de revelado: volta revelado. Um rebanho gerado no Pacífico não traz Insone. (Tarefa 3)

## Decisões deste plano, para conferir

| Decisão | Motivo |
|---|---|
| Sonâmbulo nasce sozinho, peso 10, no Bosque. Cuco, peso 10, no Abismo, ao lado de Phantom (20) e Espectro (5) | A especificação não dá pesos |
| Orçamento de nascimento só para o Sonâmbulo: `charge` 1,0 e `energy_budget` 0,12 | É o único hostil do Sonho que o jogo sorteia. Pela conta, dá cerca de 2 a menos de 64 blocos; somando o Insone, uns 4, que é o teto da meta. A Tarefa 6 mede |
| Olho da Casca em 10% das árvores | Medido: cerca de 2,4 árvores por chunk. Dá uns 0,75 Olho a menos de 16 blocos de um ponto qualquer |
| Lágrima: 4 de dano, sem efeito extra | A especificação só fixa o dano |
| Investida do Insone: até 10 blocos ou 20 ticks | A especificação não dá alcance |
| Bater sem armadura também conta como quebra | Senão bastaria vestir a peça depois do primeiro golpe |

## Fatos conferidos na 26.4.1

| Assunto | Fato |
|---|---|
| Alvo | `Mob.getTarget()` e `setTarget()` passam por `asValidTarget`, que chama `canAttack`. `TargetGoal.canContinueToUse` também. Sobrescrever `canAttack` basta, e o alvo cai no mesmo tick |
| Orçamento | `spawn_costs` soma `charge / distância` de cada mob não persistente e barra o nascimento se passar do `energy_budget`. Vale pelo bioma onde o mob **está** |
| Persistentes | Não contam no limite de monstros nem no orçamento. No Pacífico somem do mesmo jeito |
| Rebanho | `finalizeSpawn` roda para cada animal; o primeiro do grupo recebe `groupData` nulo. Motivos: `CHUNK_GENERATION` e `NATURAL` |
| Luz | O Plano exige luz de bloco 0 para monstro. Chão com luz 0: Campos 1,3%, Bosque 57%, Floresta 98% |
| Barulho | Quebrar e colocar bloco emitem `GameEvent.BLOCK_DESTROY` e `BLOCK_PLACE` com o jogador no contexto; `Entity.updateDynamicGameEventListener` registra o ouvinte. Correr, pular e andar se leem do jogador: `isSprinting`, `onGround`, `getKnownMovement` |
| Névoa | `LivingEntityMixin` já faz `hasLineOfSight` parar em Névoa Solidificada para todo `Enemy` |
| Aura do Espectro | `TimeZones.factorOf(entity)` dá o fator atual. O deslocamento já é escalado; contadores próprios, não |
| Teste `luz` | Sorteia nascimento de todo onírico serializável numa arena: precisa pular o Olho e o Insone, que não usam essa regra |

## Arquivos

| Arquivo | Papel |
|---|---|
| `common/.../entity/{Truce,TruceMob}.java` (novos) | Regra, memória e base da trégua |
| `common/.../entity/{NoiseRules,Sleepwalker}.java` (novos) | Sonâmbulo |
| `common/.../entity/SleeplessRam.java` (novo), `MistRam.java` | Insone; o comum ganha piscar e rebanho |
| `common/.../entity/{BarkEye,EyeTear}.java` (novos), `worldgen/ParalysisTreeFeature.java` | Olho, lágrima e nascimento na árvore |
| `common/.../entity/{Cuckoo,CuckooBird}.java` (novos) | Casa e pássaro |
| `common/.../entity/client/*Renderer.java`, `SomniumClient.java` | Renderizadores |
| `common/.../registry/{SomniumEntities,SomniumSounds,SomniumTriggers}.java` | Registro |
| `common/.../resources/data/somnium/` | Biomas, saque, tag, conquistas |
| `docs/ferramentas/{criaturas,sons,minerios}.py` | Modelos, ovos, sons, descrição das armaduras |
| `fabric/src/gametest/.../{Sleepwalker,Truce,SleeplessRam,BarkEye,Cuckoo}GameTest.java` (novos), `HostileMeasure.java` | Testes e medição |

---

### Task 1: Sonâmbulo e barulho (8.2)

**Files:** Create `NoiseRules`, `Sleepwalker`, `client/SleepwalkerRenderer`, `SleepwalkerGameTest`, `common/src/test/java/dev/somnium/entity/NoiseRulesTest.java`. Modify `SomniumEntities`, `SomniumSounds`, `SomniumClient`, tag, saque, idiomas, geradores.

**Interfaces — Produces:**
- `NoiseRules.LOUD = 12`, `WALK = 6`, `static double radius(boolean sneaking, boolean moving, boolean loud)`
- `Sleepwalker extends NightmareMonster`: `boolean isAwake()`, `void hear(Vec3 where)`

- [ ] **Step 1: Teste JUnit que falha**, `NoiseRulesTest`:

```java
assertEquals(12, NoiseRules.radius(false, true, true));
assertEquals(6, NoiseRules.radius(false, true, false));
assertEquals(0, NoiseRules.radius(false, false, false));
assertEquals(0, NoiseRules.radius(true, true, false));
```

`loud` é correr ou pular. Quebrar e colocar bloco não passam por aqui: valem sempre 12, também agachado.

- [ ] **Step 2: Rodar** `./gradlew :common:test --tests '*NoiseRules*'`. Expected: não compila, `NoiseRules` não existe.
- [ ] **Step 3: Implementar `NoiseRules`** e rodar de novo. Expected: PASS.
- [ ] **Step 4: GameTests que falham**, `SleepwalkerGameTest`, em arena:
  - `atributos`: vida 26, dano 5, velocidade 0,32.
  - `andarAcorda`: jogador andando a 6 blocos acorda; a 7, não, em 40 ticks.
  - `correrAcorda`: correndo a 12 acorda; a 13, não.
  - `agachadoNao`: agachado e andando a 1 bloco, dormindo depois de 100 ticks.
  - `blocoAgachadoAcorda`: agachado, coloca um bloco a 10 blocos; acorda.
  - `vaiAoBarulho`: ouve num ponto; o jogador, parado e agachado a 5 blocos dali, não é atacado em 150 ticks.
  - `voltaADormir`: 200 ticks sem barulho, `isAwake()` é falso.
  - `ataca`: jogador parado no ponto do barulho leva 5 de dano.
- [ ] **Step 5: Rodar.** Expected: não compila.
- [ ] **Step 6: Implementar `Sleepwalker`.** Dormindo, vagueia a 0,4 da velocidade. Acordado, um objetivo próprio leva ao último ponto ouvido e golpeia, a cada 20 ticks, quem estiver ao alcance de um golpe e puder ser atacado. Espectador e Criativo não fazem barulho. `isAwake` é sincronizado: olhos abertos e braços baixos. Modelo `sleepwalker` (pijama, olhos fechados, braços à frente), animações `sleepwalk`, `run`, `attack`, `death`. Sons `ambient`, `wake`, `hurt`, `death`. Saque: 0 a 1 `raw_lunarite`, 5% de livro Passo de Nuvem I.
- [ ] **Step 7: Rodar a classe e a suíte.** Expected: PASS. `luz` e `pacifico` cobrem o novo tipo.
- [ ] **Step 8: Commit** `feat: sonambulo, que acorda com barulho`.

### Task 2: Trégua (8.1)

**Files:** Create `Truce`, `TruceMob`, `TruceGameTest`. Modify `Sleepwalker`, `SomniumTriggers`, idiomas, `minerios.py`.

**Interfaces — Produces:**
- `enum Truce { DREAM, NIGHTMARE }`: `OreGear gear()`, `boolean calms(LivingEntity target)`, `void breakFor(Player player)`; `BREAK_TICKS = 600`, `ALERT_RADIUS = 16`
- `abstract class TruceMob extends NightmareMonster`: construtor `(type, level, Truce truce)`; `Truce truce()`; `protected void provoked(Player player)`, por padrão `setTarget(player)`; no Sonâmbulo, `hear(player.position())`
- `SomniumTriggers.TRUCE`

- [ ] **Step 1: Testes que falham**, `TruceGameTest`, com Sonâmbulo:
  - `umaPecaAcalma`: só botas de Lunarita, correndo a 3 blocos por 100 ticks: não acorda.
  - `outroMinerioNao`: botas de Umbrita: acorda. Vigília completa: acorda.
  - `vestirNoMeio`: perseguido, veste a peça; em 20 ticks não é mais atacado. Tira; volta a ser.
  - `quebraEVolta`: em trégua, bate com a mão; o golpeado e outro a 16 blocos atacam, um a 17 não. 599 ticks depois `calms` é falso; 601 depois, verdadeiro.
  - `doisJogadores`: A e B em trégua, A bate: `calms(B)` continua verdadeiro.
  - `flechaConta`, `fogoNaoConta`.
  - `pecaQuebra`: peça com 1 de durabilidade se desfaz; o mob volta a atacar.
  - `antigosIgnoram`: Phantom Rastejante e Sentinela atacam quem veste as oito combinações de peça.
- [ ] **Step 2: Rodar.** Expected: não compila.
- [ ] **Step 3: Implementar.** `canAttack` devolve falso para quem está em trégua. A quebra acontece em `hurtServer`, só se o dano entrou e `source.getEntity()` é jogador. Memória: mapa de chaves fracas por identidade de jogador, como em `TimeZones`, com o tick em que acaba. O barulho de quem está em trégua não acorda.
- [ ] **Step 4: Cumprimento e gatilho.** Em trégua com alguém a até 8 blocos, o mob olha para ele e toca `entity.<id>.truce`, no máximo a cada 200 ticks. `TRUCE` dispara com 100 ticks seguidos a até 4 blocos de um mob em trégua. Testes: `cumprimenta`, `conquistaEmCemTicks`.
- [ ] **Step 5: Descrições.** Segunda linha nas quatro armaduras: Lunarita "Acalma Sonâmbulos e Carneiros Insones" / "Calms Sleepwalkers and Sleepless Rams"; Umbrita "Acalma Olhos da Casca e Cucos" / "Calms Bark Eyes and Cuckoos".
- [ ] **Step 6: Classe e suíte.** Expected: PASS.
- [ ] **Step 7: Commit** `feat: tregua com a armadura do proprio bioma`.

### Task 3: Carneiro Insone (8.3)

**Files:** Create `SleeplessRam`, `client/SleeplessRamRenderer`, `SleeplessRamGameTest`. Modify `MistRam`, `MistRamRenderer`, `criaturas.py`.

**Interfaces — Consumes:** `TruceMob`, `Truce.DREAM`. **Produces:** `MistRam.isBlinking()`; `SleeplessRam.isRevealed()`.

- [ ] **Step 1: Testes que falham:**
  - `atributos`: vida 16, dano 6. `saque`: 1 a 3 Lã Onírica.
  - `comumPisca`: em 600 ticks, `isBlinking()` é verdadeiro ao menos uma vez. `insoneNunca`: em 600 ticks sobre Grama Onírica, a grama continua inteira e a animação de comer não dispara.
  - `revelaDePerto`: jogador a 3 blocos revela; a 4, não. `revelaComTesoura`: sem lã e sem gastar a tesoura.
  - `aviso`: nenhum dano nos 20 ticks após revelar. `investeEPara`: acerta em linha reta, depois fica 40 ticks parado.
  - `paraNaBorda`: investida contra jogador do outro lado de um vão; continua na ilha.
  - `emTregua`: com Lunarita, a 1 bloco e com tesoura, segue disfarçado e sem dar lã.
  - `vestirNoAviso`: veste a peça durante o aviso; não há investida.
  - `salvaRevelado`: gravado e lido, `isRevealed()` continua verdadeiro.
  - `rebanho`: 400 rebanhos simulados por `finalizeSpawn` a 300 blocos do centro: de 45% a 55% trazem 1 Insone. A 150 blocos, nenhum. No Pacífico, nenhum.
- [ ] **Step 2: Rodar.** Expected: não compila.
- [ ] **Step 3: `MistRam`.** `isBlinking()` sai de `tickCount` e do `id`, igual no servidor e no cliente: 4 ticks a cada 80 a 140. O renderizador fecha a pálpebra. Em `finalizeSpawn`, com `groupData` nulo e motivo `CHUNK_GENERATION` ou `NATURAL`, 50% de chance de pôr um Insone persistente no mesmo lugar.
- [ ] **Step 4: `SleeplessRam`.** Mesmo modelo, sons parados e movimentos do comum enquanto disfarçado. Revelado: animações `reveal` e `charge`, sons `reveal`, `charge`, `hurt`, `death`.
- [ ] **Step 5: Classe, `mist_ram*` e suíte.** Expected: PASS.
- [ ] **Step 6: Commit** `feat: carneiro insone no meio dos rebanhos`.

### Task 4: Olho da Casca (8.4)

**Files:** Create `BarkEye`, `EyeTear`, `client/BarkEyeRenderer`, `BarkEyeGameTest`. Modify `ParalysisTreeFeature`, `criaturas.py`.

**Interfaces — Consumes:** `TruceMob`, `Truce.NIGHTMARE`. **Produces:** `BarkEye.attach(BlockPos log, Direction face)`, `isOpen()`.

- [ ] **Step 1: Testes que falham:**
  - `atributos`: vida 18; a lágrima causa 4. `saque`: 0 a 2 `raw_umbrite`.
  - `abre`: jogador à frente, a 16 blocos, abre; a 17, não; atrás do tronco, não.
  - `nevoaTapa`: com Névoa Solidificada no meio, não abre em 100 ticks.
  - `ritmo`: primeira lágrima 20 ticks depois de abrir, as outras a cada 50.
  - `avisa`: Rastejante e Vex a 16 blocos passam a ter o jogador como alvo; a 17, não; Sentinela, não.
  - `troncoQuebrado`: some em até 20 ticks, sem saque. `naoSeMove`: empurrão e explosão não o deslocam.
  - `recarrega`: gravado e lido, mesma face e mesmo tronco.
  - `emTregua`: com Umbrita, fechado e sem avisar ninguém.
  - `dezPorCento`: 1.000 árvores geradas; de 8% a 12% têm um Olho, sempre com ar à frente, de 2 a 5 blocos do chão.
- [ ] **Step 2: Rodar.** Expected: não compila.
- [ ] **Step 3: Implementar.** Entidade no bloco de ar encostado ao tronco, sem gravidade e persistente. A face é gravada; o tronco é o bloco atrás dela. Na árvore, o sorteio vem **depois** de `webs()`, para não mudar a forma dela. Lágrima por `ThrowableItemProjectile`, como `SandBolt`, com item `minecraft:ghast_tear` só na aparência. Animações `closed`, `open`, `shoot`, `death`; sons `open`, `shoot`, `hurt`, `death`. Fechado não faz som, para não se entregar.
- [ ] **Step 4: Classe, `nightmare_gen*` e suíte.** Expected: PASS.
- [ ] **Step 5: Commit** `feat: olho da casca nas arvores paralisadas`.

### Task 5: Cuco (8.5)

**Files:** Create `Cuckoo`, `CuckooBird`, `client/{CuckooRenderer,CuckooBirdRenderer}`, `CuckooGameTest`. Modify `criaturas.py`, `broken_clock_abyss.json`.

**Interfaces — Consumes:** `TruceMob`, `Truce.NIGHTMARE`, `TimeZones.factorOf`. **Produces:** `Cuckoo.isOut()`, `CYCLE = 100`, `OUT = 40`, `WARNING = 20`; `CuckooBird` (categoria `MISC`, `noSave`, sem ovo).

- [ ] **Step 1: Testes que falham:**
  - `atributos`: vida 20, dano 6. `saque`: 0 a 1 `spectral_gear`.
  - `dano`: 10 vira 2,5 com a porta fechada e 10 com ela aberta; no pássaro, 10, tirados da vida da casa.
  - `ritmo`: sai a cada 100 ticks e fica 40 fora. `alcance`: salta contra jogador a 12 blocos; a 13, não.
  - `naAura`: com fator 1,3 e com 0,6, o ciclo leva 77 e 167 ticks, com 2 de folga.
  - `naoSobraPassaro`: casa morta ou removida com ele no ar; em 2 ticks não há `CuckooBird`.
  - `morrePeloPassaro`: matar o pássaro mata a casa, com um saque e 5 de XP.
  - `acertaUmaVez`: um salto causa no máximo um golpe por jogador.
  - `vestirNoSalto`: com o pássaro no ar, veste Umbrita; não é ferido.
- [ ] **Step 2: Rodar.** Expected: não compila.
- [ ] **Step 3: Implementar.** Casa imóvel, sem empurrão. O contador soma `factorOf(this)` por tick. Nos 20 ticks de aviso os ponteiros giram e o tique acelera. O pássaro vai em 10 ticks ao ponto onde o alvo estava, paira e volta; repassa o dano à casa. Sons `ambient` (tique), `warning`, `pop`, `hurt`, `death`.
- [ ] **Step 4: Bioma e teste `listas`.** Abismo: `cuckoo`, peso 10, 1. Expected do teste: `abyssal_phantom 1-2`, `pendulum_specter 1-1`, `cuckoo 1-1`.
- [ ] **Step 5: Classe e suíte.** Expected: PASS.
- [ ] **Step 6: Commit** `feat: cuco do abismo`.

### Task 6: Nascimento no Sonho e desempenho (8.6)

**Files:** Modify `SomniumEntities`, `cloudgrove.json`, `NightmareSpawnGameTest`. Create `HostileMeasure` (fora da suíte).

- [ ] **Step 1: Testes que falham:** `listas` passa a exigir `sleepwalker 1-1` no Bosque e nada nos Campos; `orcamento`: `charge` 1,0 e `energy_budget` 0,12 no Bosque; `longeDoCentro`: em 2.000 sorteios no escuro, zero a 199 blocos e mais de zero a 201.
- [ ] **Step 2: Rodar.** Expected: FAIL nos três.
- [ ] **Step 3: Implementar.** Constante `DREAM_SAFE_RADIUS = 200`, na regra de nascimento do Sonâmbulo e no rebanho da Tarefa 3. Ovo e comando ignoram.
- [ ] **Step 4: Classe e suíte.** Expected: PASS.
- [ ] **Step 5: Medir**, em servidor dedicado com um cliente parado e `tick sprint 12000`, em 3 sementes, um ponto no Bosque e um nos Campos. Contar hostis a menos de 64 blocos a cada 200 ticks. Expected: média até 4 em cada ponto. Fora disso, mexer só no `energy_budget` e na fração de rebanhos, medir de novo e anotar.
- [ ] **Step 6: Medir 36.000 ticks a 100 blocos do centro.** Expected: nenhum hostil nascido a menos de 200.
- [ ] **Step 7: `HostileMeasure`**: 10 de cada criatura com um jogador perto, 600 ticks, contra a mesma arena vazia. Expected: diferença abaixo de 2 ms por tick.
- [ ] **Step 8: Commit** `feat: sonambulos no Bosque, longe do centro e com orcamento`.

### Task 7: Conquistas, textos e aceite (8.7)

**Files:** Create `advancement/{truce,black_sheep}.json`, `docs/aceite-entrega-8.md`. Modify `AdvancementGameTest`, `CreatureClientTest`, `ShowcaseClientTest`, `vitrine.py`, README, `pagina-do-mod.md`, `guia-de-partida.md`, `CHANGELOG.md`, `gradle.properties`.

- [ ] **Step 1: Testes que falham:** 18 conquistas; `truce` ("Um dos Nossos", objetivo, pai `root`) e `black_sheep` ("Ovelha Negra", tarefa, pai `root`) dados pelo caminho normal do jogo.
- [ ] **Step 2: Criar as duas** e rodar `advancement*`. Expected: PASS.
- [ ] **Step 3: Tela.** `CreatureClientTest` confere modelo, textura e renderizador dos quatro e fotografa cada um uma vez, e o Insone ao lado de um comum. Conferir a olho: indistinguíveis, salvo o piscar.
- [ ] **Step 4: Textos.** O README deixa de prometer 128 blocos (passa a 200) e de tratar o Sonho como só pacífico; ganha as quatro criaturas, a trégua e as conquistas. Versão `1.1.0-alpha.2`.
- [ ] **Step 5: Suíte completa e testes de tela.** Expected: tudo aprovado.
- [ ] **Step 6: Mundo da `1.1.0-alpha.1`** aberto na nova versão: nada some; áreas antigas sem Olho e sem Insone.
- [ ] **Step 7: Servidor dedicado com dois clientes**, um de Lunarita e um sem: o Sonâmbulo ataca só o segundo; os dois veem o Insone revelado, o Olho aberto e o pássaro no ar; ninguém é desconectado.
- [ ] **Step 8: `docs/aceite-entrega-8.md`** com cada critério das seções 4.3 e 5.6, as medições e o que não foi provado. Commit `release: 1.1.0-alpha.2`.
