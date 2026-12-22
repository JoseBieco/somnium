# Somnium, Entrega 2 (Sonho): plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Um jogador em sobrevivência faz o ritual, coleta tudo no Sonho e constrói a Cama do Pesadelo sem comandos.

**Architecture:** O conteúdo continua em `common/`, com o que o jogo mantém privado passando por `Registrar`. Vegetação e nascimento de mobs são dados; código só onde o jogo não oferece. A corrente de ar é uma entidade própria, que existe nos dois lados sem pacote de rede. Sinos de todo tipo passam por uma única função, `BellEffects.ring`.

**Tech Stack:** Java 25, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0+26.4.1, GeckoLib 5.6, JUnit 5, Fabric GameTest.

**Spec:** `somnium-especificacao.md` 1.3 (seções 5, 6.3, 7.1, 9 e 13). Ordem e provas: `plano-entregas-2-a-6.md`.

## Global Constraints

- `common/` nunca importa `net.fabricmc` nem `net.neoforged`. Mixin e MixinExtras são permitidos.
- Todo texto visível vem de chave de tradução, em `pt_br` e `en_us`.
- Toda decisão de jogo roda no servidor. Exceção: o empurrão da corrente de ar no próprio jogador, que é movimento e roda no cliente.
- IDs, tempos e distâncias são os da especificação, sem arredondar.
- Antes de usar uma classe do jogo, abrir o código dela na 26.4.1.
- Trabalhar na branch `entrega-2`. Os testes usam mundo novo; nunca tocar em `fabric/runs/client`, que é o mundo de quem testa à mão.
- Texturas e modelos podem ser provisórios para aceitar a tarefa. Os marcados como obrigatórios no roteiro são exigidos na Tarefa 8.

## Review Focus

1. A corrente acaba com o jogador a 24 blocos do chão: ele recebe Queda Lenta e não morre. (Tarefa 5)
2. Carneiro atacado na beira de uma ilha: nunca reaparece no vazio nem dentro de bloco. (Tarefa 4)
3. Quebrar o meio da Lavanda Gigante, que tem 3 blocos: some inteira e dropa 1. (Tarefa 2)
4. Quebrar a parede do Apanhador: ele cai como item e a proteção acaba na hora. (Tarefa 7)
5. Mundo da 0.1.0 aberto na 0.2.0: a Clareira e o que o jogador construiu continuam iguais. (Tarefa 3)

## Fatos já conferidos no código da 26.4.1

| Assunto | Fato |
|---|---|
| Registros privados em `common/` | `SpawnPlacements.register`, `PoiTypes.register`, `EntityRenderers.register`, `FireBlock.setFlammable`. O mapa de `DefaultAttributes` é imutável |
| Descascar | Não existe mais mapa no machado: é o dado `block_transformer/axe`. Não sobrescrever |
| Plantio | `VegetationBlock` aceita `#minecraft:supports_vegetation`, que inclui `#dirt` e `#grass_blocks` |
| Nascer em grama | Animais exigem `#minecraft:animals_spawnable_on`, só com `grass_block`, e luz acima de 8. A luz do céu na dimensão é sempre 15 |
| Grama que espalha | `SpreadingSnowyBlock(Properties, ResourceKey<Block> base)` já faz tudo |
| Árvore | `below_trunk_provider` padrão troca o solo por terra comum. `straight_trunk_placer` aceita altura base até 32 |
| Muda | `new TreeGrower(árvores, mega, floridas, menorTipo)` é público |
| Sino | `BellBlock.attemptToRing(Entity, Level, BlockPos, Direction)` devolve `true` ao tocar. O evento que emite é o genérico `BLOCK_CHANGE`: não serve para ouvir |
| Phantom | `PhantomSpawner.tick` confere o lugar com `NaturalSpawner.isValidEmptySpawnBlock` antes de criar |
| Aba do Criativo | `CreativeModeTab.builder(Row, int)` é público |

## Mapa de arquivos

```
common/src/main/java/dev/somnium/
├─ platform/Registrar.java            + atributos, nascimento, inflamável, ponto de interesse
├─ platform/ClientRegistrar.java      renderizadores
├─ SomniumClient.java                 registro do lado do cliente
├─ registry/SomniumBlocks.java        blocos da entrega
├─ registry/SomniumItems.java         Sino de Mão, ovos, aba do Criativo
├─ registry/SomniumEntities.java      tipos, atributos, nascimento
├─ registry/SomniumFeatures.java      lago e borda de nuvem
├─ block/{StrippableLogBlock,DenseCloudBlock,SpectralLavenderBlock,GiantLavenderBlock,DreamCatcherBlock}.java
├─ worldgen/{ShallowPondFeature,CloudRimFeature}.java
├─ entity/{MistRam,CloudAllay,MemoryFirefly,Updraft}.java
├─ entity/client/                     renderizadores e modelos GeckoLib
├─ entity/FireflyGuide.java           escolha do destino, sem Minecraft
├─ sound/BellEffects.java             efeito de qualquer sino
├─ item/SpectralHandBellItem.java
└─ mixin/{BellBlockMixin,NoteBlockMixin,PhantomSpawnerMixin}.java
fabric/src/main/java/dev/somnium/fabric/SomniumFabricClient.java
fabric/src/gametest/java/dev/somnium/test/  um arquivo de teste por tarefa
```

---

### Task 1: Pontes, madeira onírica e aba do Criativo

**Files:**
- Modify: `platform/Registrar.java`, `Somnium.java`, `registry/SomniumBlocks.java`, `fabric/.../SomniumFabric.java`
- Create: `registry/SomniumItems.java`, `block/StrippableLogBlock.java`
- Create: modelos, estados, loot, receitas e tags dos 14 blocos novos; `advancement/recipes/nightmare_bed.json`
- Test: `WoodGameTest.java`

**Interfaces:**
- Produces, em `Registrar`:
  - `void flammable(Block block, int igniteOdds, int burnOdds)`
- Produces, em `SomniumBlocks`: `DREAM_LOG`, `STRIPPED_DREAM_LOG`, `DREAM_WOOD`, `STRIPPED_DREAM_WOOD`, `DREAM_STAIRS`, `DREAM_SLAB`, `DREAM_FENCE`, `DREAM_FENCE_GATE`, `DREAM_DOOR`, `DREAM_TRAPDOOR`, `DREAM_BUTTON`, `DREAM_PRESSURE_PLATE`, `DREAM_LEAVES`, `DREAM_SAPLING: Block`
- Produces: `StrippableLogBlock(Supplier<Block> stripped, Properties)`; `SomniumItems.register(Registrar): void`

- [ ] **Step 1: Criar a branch.** Run: `git switch -c entrega-2`.
- [ ] **Step 2: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `gravetos` | 2 `dream_planks` empilhadas → 4 `minecraft:stick` |
| `tabuas` | 1 `dream_log`, e também 1 `stripped_dream_wood` → 4 `dream_planks` |
| `descascar` | Machado em `dream_log` com `axis=x` → `stripped_dream_log` com `axis=x`, machado perde 1 de durabilidade. Mão vazia: nada muda |
| `folhasSomem` | Folha a 7 blocos de qualquer tronco some; a 6, fica. `random_tick_speed` alto só neste teste, restaurado ao fim |
| `camaQuebradaNoCriativo` | Quebrar qualquer metade da Cama no Criativo: 0 itens (pendência da 0.1.0) |
| `receitaDaCamaAparece` | Pegar `dream_wool` desbloqueia a receita `nightmare_bed` (pendência da 0.1.0) |

- [ ] **Step 3: Rodar e ver falhar.** Run: `./gradlew :fabric:runGameTest`. Expected: não compila, campos inexistentes.
- [ ] **Step 4: Implementar.**
  - `StrippableLogBlock extends RotatedPillarBlock`: em `useItemOn`, se o item está em `ItemTags.AXES`, troca o bloco mantendo `AXIS`, toca o som de descascar e gasta 1 de durabilidade.
  - Porta, alçapão, botão, placa e portão usam `BlockSetType.DEFAULT_WOOD` e `WoodType.OAK`. Tipo próprio só existiria para placas, que a especificação não tem.
  - `flammable` com os valores do carvalho: tábuas e derivados 5/20, troncos 5/5, folhas 30/60.
  - `dream_leaves`: 5% de muda, como o carvalho.
  - Tags de bloco e item do jogo: `logs_that_burn`, `planks`, `wooden_stairs`, `wooden_slabs`, `wooden_fences`, `fence_gates`, `wooden_doors`, `wooden_trapdoors`, `wooden_buttons`, `wooden_pressure_plates`, `leaves`, `saplings`, `mineable/axe`, `mineable/hoe` (folhas).
  - A muda usa o `TreeGrower` com a chave `somnium:dream_tree`, criada na Tarefa 3.
  - Aba `somnium:somnium`, ícone `nightmare_bed`, com todo item do mod que tenha forma de item.
- [ ] **Step 5: Rodar e ver passar.** Expected: PASS, e os 23 testes anteriores continuam verdes.
- [ ] **Step 6: Commit.** `feat: madeira onirica, aba do criativo e pontes`

### Task 2: Grama, Nuvem Densa e Lavandas

**Files:**
- Modify: `registry/SomniumBlocks.java`
- Create: `block/{DenseCloudBlock,SpectralLavenderBlock,GiantLavenderBlock}.java`; `data/minecraft/tags/block/{dirt,grass_blocks,animals_spawnable_on}.json`; `data/somnium/tags/block/supports_spectral_lavender.json`
- Test: `NatureGameTest.java`

**Interfaces:**
- Produces: `SomniumBlocks.DENSE_CLOUD`, `SPECTRAL_LAVENDER`, `GIANT_SPECTRAL_LAVENDER: Block`; `GiantLavenderBlock.PART: IntegerProperty` (0 a 2); `GiantLavenderBlock.placeAt(LevelAccessor, BlockPos): void`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `nuvemAnulaQueda` | Porco solto de 30 blocos sobre `dense_cloud`: vida intacta e velocidade vertical nunca positiva depois do contato |
| `lavandaGigante` | Porco encostado: `SLOW_FALLING` com 80 ticks |
| `lavandaGiganteInteira` | Quebrar a parte 1: as 3 partes somem e cai 1 item |
| `plantio` | Lavanda sobrevive em `dream_grass_block`, `dream_dirt`, `minecraft:dirt` e `insomnia_stone`. Não em `minecraft:stone` nem em `dream_stone` |
| `mudaComumNaTerraOnirica` | `minecraft:oak_sapling` sobrevive em `dream_dirt`, e não em `insomnia_stone` |
| `gramaEspalha` | `dream_grass_block` ao lado de `dream_dirt`, com ar e luz: vira grama. Coberta por pedra: vira terra |
| `luz` | As duas Lavandas emitem 12 |

- [ ] **Step 2: Rodar e ver falhar.** Run: `./gradlew :fabric:runGameTest`. Expected: não compila.
- [ ] **Step 3: Implementar.**
  - `DREAM_GRASS_BLOCK` passa a `SpreadingSnowyBlock` com base `dream_dirt`. O bloco ganha a propriedade `snowy`: atualizar o arquivo de estados.
  - `DenseCloudBlock.fallOn` chama `causeFallDamage` com multiplicador 0.
  - `SpectralLavenderBlock.mayPlaceOn` consulta `#somnium:supports_spectral_lavender`, com `#minecraft:supports_vegetation` e `insomnia_stone`. A Gigante usa a mesma tag. A tag do jogo não recebe `insomnia_stone`, senão qualquer flor cresceria no Pesadelo.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: grama que espalha, nuvem densa e lavandas`

### Task 3: Árvores, lagos e campos

**Files:**
- Create: `registry/SomniumFeatures.java`, `worldgen/{ShallowPondFeature,CloudRimFeature}.java`; `data/somnium/worldgen/feature/{dream_tree,shallow_pond,cloud_rim,lavender_patch,giant_lavender_patch}.json` e os `placed_feature` de cada um
- Modify: `worldgen/biome/{cloudgrove,spectral_lavender_fields}.json`, `travel/Clearing.java`
- Test: `VegetationGameTest.java`, `ClearingGameTest.java`

**Interfaces:**
- Consumes: Tarefas 1 e 2
- Produces: chave `somnium:dream_tree`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `mudaCresce` | Em 20 crescimentos de `dream_tree`, com sementes diferentes: tronco de 12 a 20 blocos sempre, e o bloco sob o tronco é `dream_dirt`, nunca `minecraft:dirt` |
| `clareiraNovaTemArvores` | Há `dream_log` em (±14, 101, ±14) |
| `clareiraAntigaIntacta` | Com `isClearingPlaced()` já verdadeiro e um bloco de ouro em (14, 101, 14): `ensurePlaced` não muda nada |
| `lagoSoEmChaoFirme` | Em 32 chunks de Bosque gerados: toda água tem bloco sólido embaixo e, nos 4 lados, água ou bloco sólido |
| `bordasDeNuvem` | Nos mesmos chunks: existe `dense_cloud`, e nenhuma coluna passa de 3 blocos para fora da ilha |

- [ ] **Step 2: Rodar e ver falhar.** Expected: `mudaCresce` falha por característica inexistente.
- [ ] **Step 3: Implementar.**
  - `dream_tree`: tipo `minecraft:tree`, `straight_trunk_placer` com base 12 e `height_rand_a` 8, copa `blob` de raio 3, `below_trunk_provider` com `dream_dirt`.
  - `ShallowPondFeature`: disco de raio 3 a 5 e 1 de profundidade. Só coloca se, até raio + 2, todas as colunas têm a mesma altura e 2 blocos sólidos por baixo.
  - `CloudRimFeature`: em coluna de superfície com vizinha horizontal sem chão a até 8 blocos abaixo, estende `dense_cloud` de 1 a 3 blocos para fora, na altura da superfície menos 1. Não escreve fora dos chunks que o jogo permite.
  - Densidade inicial: Bosque com 6 árvores por chunk, lago em 1 de 8 chunks. Campos com 4 manchas de Lavanda por chunk e 1 Gigante em 1 de 2.
  - `Clearing.ensurePlaced` coloca as 4 árvores antes de `markClearingPlaced`. Se uma não couber, segue sem ela.
- [ ] **Step 4: Rodar e ver passar.** Run: `./gradlew :common:test :fabric:runGameTest`. Expected: PASS.
- [ ] **Step 5: Conferir à mão.** Mundo novo, voo de 600 blocos em cada bioma de Sonho. Expected: nenhuma árvore cortada em borda de chunk, nenhum lago escorrendo. Guardar 2 capturas em `docs/`.
- [ ] **Step 6: Commit.** `feat: arvores, lagos, bordas de nuvem e campos de lavanda`

### Task 4: Base das criaturas e Carneiro de Névoa

**Files:**
- Modify: `gradle.properties`, `common/build.gradle`, `fabric/build.gradle`, `fabric.mod.json`, `platform/Registrar.java`
- Create: `platform/ClientRegistrar.java`, `SomniumClient.java`, `SomniumFabricClient.java`, `registry/SomniumEntities.java`, `entity/MistRam.java`, `entity/client/MistRamRenderer.java`; loot `entities/mist_ram`, `shearing/mist_ram`; tags `item/mist_ram_food`, `entity_type/oneiric` (Phantom e Vex)
- Test: `MistRamGameTest.java`, `CreatureClientTest.java`

**Interfaces:**
- Produces, em `Registrar`:
  - `<T extends LivingEntity> void attributes(EntityType<T> type, AttributeSupplier.Builder attributes)`
  - `<T extends Mob> void spawnPlacement(EntityType<T>, SpawnPlacementType, Heightmap.Types, SpawnPlacements.SpawnPredicate<T>)`
- Produces: `ClientRegistrar.renderer(EntityType<? extends T>, EntityRendererProvider<T>): void`; `SomniumClient.init(ClientRegistrar): void`; `SomniumEntities.MIST_RAM: EntityType<MistRam>`; `MistRam.isSheared(): boolean`

- [ ] **Step 1: Adicionar o GeckoLib.** Repositório `https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/`, restrito ao grupo `com.geckolib`. `compileOnly 'com.geckolib:geckolib-common-26.4.1:5.6'` em `common`, `implementation 'com.geckolib:geckolib-fabric-26.4.1:5.6'` em `fabric`, dependência `geckolib >=5.6` em `fabric.mod.json`. Run: `./gradlew build`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 2: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `tosquia` | Tesoura: 1 a 3 `dream_wool`, tesoura perde 1. De novo, sem comer: 0 |
| `comeERecupera` | Tosado sobre `dream_grass_block`, objetivo de comer forçado: bloco vira `dream_dirt` e `isSheared()` é falso |
| `dissolve` | Atacado por jogador, com 40 blocos de chão em volta: distância de 4 a 8 do ponto original, pés em ar, chão sólido |
| `ilhaPequena` | Ilha de 3×3 no vazio: atacado, fica onde está |
| `recarga` | Dois ataques em 100 ticks: um só deslocamento. No tick 101, desloca de novo |
| `quedaNaoDissolve` | Dano de queda não o faz reaparecer |
| `reproduz` | Dois alimentados com `spectral_lavender`: nasce 1 filhote. Trigo: não aceitam |
| `atributos` | 8 de vida |

- [ ] **Step 3: Rodar e ver falhar.** Run: `./gradlew :fabric:runGameTest`. Expected: não compila.
- [ ] **Step 4: Implementar.** `MistRam extends Animal`. O objetivo de comer do jogo só conhece a grama comum, então é próprio, com o mesmo ritmo do da ovelha. A dissolução acontece depois do dano, se ele sobreviveu e a causa é uma entidade; tenta 16 posições. Loot: 1 `dream_wool` ao morrer com lã, 0 se tosado. Ovo na aba do Criativo.
- [ ] **Step 5: Modelo no Blockbench.** Com e sem lã; animações `idle`, `walk`, `eat`, `dissolve`. Salvar o `.bbmodel` em `docs/modelos/`. É ele que fixa o estilo das outras criaturas: mostrar ao dono do projeto antes da Tarefa 5.
- [ ] **Step 6: Teste de cliente.** Carneiro a 4 blocos do jogador: captura sem textura ausente, log sem erro. Run: `./gradlew :fabric:runClientGameTest`. Expected: PASS.
- [ ] **Step 7: Servidor dedicado.** Run: `./gradlew :fabric:runServer`, com um Carneiro invocado. Expected: sem `ClassNotFoundException` de classe de cliente.
- [ ] **Step 8: Commit.** `feat: carneiro de nevoa e base das criaturas`

### Task 5: Corrente de ar, sinos e Allay de Nuvem

**Files:**
- Create: `entity/{Updraft,CloudAllay}.java`, renderizadores, `sound/BellEffects.java`, `mixin/{BellBlockMixin,NoteBlockMixin}.java`
- Modify: `registry/SomniumEntities.java`, `somnium.mixins.json`
- Test: `UpdraftGameTest.java`, `UpdraftClientTest.java`

**Interfaces:**
- Produces:
  - `Updraft.spawn(ServerLevel level, Vec3 base, int lifetimeTicks): Updraft`, com `Updraft.PERMANENT = -1` para as ilhas da arena; constantes `RADIUS = 1.5`, `HEIGHT = 24`
  - `BellEffects.Source { BELL, HAND_BELL, NOTE_BLOCK }`
  - `BellEffects.ring(ServerLevel level, Vec3 pos, Source source): void`, raio 16. A Entrega 3 acrescenta Vex e Rastejante aqui; `NOTE_BLOCK` só afeta Allays

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `sinoADistancia` | Allay a 16 blocos: nasce 1 corrente. A 17: nenhuma |
| `blocoMusical` | Bloco Musical tocado a 10 blocos: nasce 1 corrente |
| `recargaDoAllay` | Segundo toque em 599 ticks: nada. Em 600: nova corrente |
| `coluna` | Caixa de 3×24×3; existe no tick 159 e não no 161 |
| `semQueda` | Porco que cai de 30 blocos dentro da coluna: vida intacta |
| `acabaComAlguemDentro` | Porco a 20 blocos do chão quando a coluna acaba: `SLOW_FALLING` com 120 ticks |
| `semChao` | Allay sobre o vazio: a base nasce na altura dele |

- [ ] **Step 2: Escrever o teste de cliente** `sobeECaiDeVolta`: o jogador entra na base, passa de 23 blocos de altura em até 120 ticks, sai pelo topo, cai de volta e mantém 20 de vida. A altura nunca recua mais de 0,1 entre ticks durante a subida.
- [ ] **Step 3: Rodar e ver falhar.** Expected: não compila.
- [ ] **Step 4: Implementar.** `Updraft extends Entity`, sem colisão, imune a dano, não salvo se temporário. No `tick`, para cada entidade na caixa e a até 1,5 do eixo: velocidade vertical `min(vy + 0,1, 0,5)` e queda zerada. No cliente age só no jogador local; no servidor, em todo o resto, e zera a queda dos jogadores. `CloudAllay`: 20 de vida, voo lento em volta do ponto onde nasceu. A fuga do Vex fica para a 3.6.
- [ ] **Step 5: Rodar e ver passar.** Run: `./gradlew :fabric:runGameTest :fabric:runClientGameTest`. Expected: PASS.
- [ ] **Step 6: Modelo e partículas**, no estilo aprovado na Tarefa 4.
- [ ] **Step 7: Commit.** `feat: correntes de ar e allay de nuvem`

### Task 6: Vagalume de Memória

**Files:**
- Create: `entity/{MemoryFirefly,FireflyGuide}.java`, renderizador; tag de estrutura `firefly_targets`, vazia
- Test: `common/src/test/.../FireflyGuideTest.java`, `FireflyGameTest.java`

**Interfaces:**
- Produces: `FireflyGuide.pick(double distanceToPortal, OptionalDouble distanceToStructure): Target`, com `Target { PORTAL, STRUCTURE, NONE }`

- [ ] **Step 1: Escrever os testes de JUnit.** `pick(300, vazio)` e `pick(64, 100)` → `PORTAL`; `pick(63.9, 512)` → `STRUCTURE`; `pick(63.9, 513)` e `pick(63.9, vazio)` → `NONE`.
- [ ] **Step 2: Escrever os GameTests.**

| Teste | Afirma |
|---|---|
| `guia` | Jogador a 300 blocos do centro, Relógio na mão secundária: em 200 ticks a distância do bando ao portal cai ao menos 5 blocos |
| `esperaOJogador` | Jogador parado: o bando nunca passa de 12 blocos dele |
| `maoPrincipal` | Relógio só na principal: não guia |
| `intocavel` | Ataque, explosão e pistão: nem dano nem deslocamento por empurrão. `/kill`: remove |
| `custo` | 40 bandos carregados: média abaixo de 1 ms por tick a mais, em 200 ticks |

- [ ] **Step 3: Rodar e ver falhar.** Run: `./gradlew :common:test :fabric:runGameTest`. Expected: não compila.
- [ ] **Step 4: Implementar.** Com a tag vazia, não buscar. Com conteúdo, `findNearestMapStructure` com raio **1**, que conta células de espaçamento, a cada 200 ticks e só para bando que está guiando.
- [ ] **Step 5: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 6: Commit.** `feat: vagalume de memoria`

### Task 7: Apanhador de Sonhos e Sino de Mão

**Files:**
- Create: `block/DreamCatcherBlock.java`, `item/SpectralHandBellItem.java`, `mixin/PhantomSpawnerMixin.java`, receitas `dream_catcher` e `spectral_hand_bell`
- Modify: `platform/Registrar.java`, `tags/item/ritual_focus.json`
- Test: `DreamCatcherGameTest.java`, `HandBellGameTest.java`, `TravelClientTest.java`

**Interfaces:**
- Consumes: `BellEffects.ring`
- Produces: `Registrar.pointOfInterest(Identifier id, Set<BlockState> states): void`; `DreamCatcherBlock.protects(ServerLevel level, BlockPos pos): boolean`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `raio` | `protects` a 64 blocos: verdadeiro. A 65: falso. Medido em linha reta, também na vertical |
| `foraDoOverworld` | Mesmo bloco no Plano da Insônia: `protects` é falso |
| `phantomNaoNasce` | Noite, jogador em Y 100 a céu aberto, `time_since_rest` no máximo, 200 `PhantomSpawner` novos com um `tick` cada: 0 Phantoms com o Apanhador, mais de 0 sem ele |
| `ovoFunciona` | Ovo de Phantom ao lado do Apanhador: nasce |
| `paredeQuebrada` | Sem o bloco de apoio: cai 1 item e `protects` passa a falso no mesmo tick |
| `sinoDeMao` | Uso com Allay a 16: 1 corrente e recarga de 120 ticks |
| `receitas` | As duas da especificação 7.1 |

- [ ] **Step 2: Teste de cliente** `ritualComApanhador`: o ritual da 0.1.0 com `dream_catcher` na mão transporta.
- [ ] **Step 3: Rodar e ver falhar.** Expected: não compila.
- [ ] **Step 4: Implementar.** `protects` consulta o gerenciador de pontos de interesse e devolve falso fora de `Level.OVERWORLD`. O mixin usa `@ModifyExpressionValue` em `NaturalSpawner.isValidEmptySpawnBlock`, dentro de `PhantomSpawner.tick`, com a posição de nascimento.
- [ ] **Step 5: Rodar e ver passar.** Run: `./gradlew :fabric:runGameTest :fabric:runClientGameTest`. Expected: PASS.
- [ ] **Step 6: Commit.** `feat: apanhador de sonhos e sino de mao`

### Task 8: Nascimento, portal protegido e aceite

**Files:**
- Modify: `worldgen/biome/{cloudgrove,spectral_lavender_fields}.json`, `data/minecraft/tags/block/invalid_spawn_inside.json`, `gradle.properties` (versão 0.2.0)
- Create: `docs/aceite-entrega-2.md`
- Test: `DreamSpawnGameTest.java`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `carneiroNasce` | `SpawnPlacements.checkSpawnRules` do Carneiro: verdadeiro em `dream_grass_block`, falso em `dream_stone` |
| `listas` | Bosque lista `cloud_allay` (1 a 2) e `memory_firefly` (1). Campos listam `mist_ram` (2 a 4) e `memory_firefly`. Nenhum dos quatro biomas lista monstro |
| `chegadaForaDoPortal` | Última Cama encostada no arco e cercada: a chegada não fica dentro de `awakening_portal` (pendência da 0.1.0) |

- [ ] **Step 2: Rodar, ver falhar, implementar e ver passar.** Listas em `minecraft:gameplay/natural_mob_spawns`, com `"modifier": "overlay"`, no formato de `plains.json`. Carneiro em `creature`; Allay e Vagalume em `ambient`, para não ocuparem a cota dos animais.
- [ ] **Step 3: Suíte completa.** Run: `./gradlew clean build :common:test :fabric:runGameTest :fabric:runClientGameTest`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 4: Servidor dedicado com dois clientes**, com o jar final. Expected: os dois veem o mesmo Carneiro tosado, sobem na mesma corrente e fazem o ritual um de cada vez.
- [ ] **Step 5: Partida em sobrevivência.** Feita por uma pessoa, do ritual à Cama, sem comandos. Anotar em `aceite-entrega-2.md` o tempo depois da chegada (meta: 40 minutos), o que travou e os ajustes. A Membrana de Phantom é pega antes de entrar.
- [ ] **Step 6: Conferir os assets obrigatórios** das tarefas 2.1, 2.4, 2.5 e 2.7 do roteiro. Sem eles a entrega não fecha.
- [ ] **Step 7: Revisão final, junção na `main` e tag `v0.2.0`.**

---

## O que esta entrega não faz

- Efeitos de sino em Vex, Rastejante e clones: Entregas 3 e 5.
- Destino de estrutura dos Vagalumes: a tag recebe conteúdo na 4.8.
- Sons definitivos e partículas de folhas e pólen: Entrega 6.
