# Somnium, Entrega 3 (Pesadelo): plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Um jogador monta em sobrevivência o conjunto de Vigília, a espada, a picareta, a Ampulheta, o Pêndulo e o Manto.

**Architecture:** Conteúdo em `common/`, com registros privados pela ponte `Registrar`. As regras que mais de uma tarefa usa são peças próprias: `TimeZone` (Espectro, Ampulheta e, depois, o chefe), `LavenderWard` (os dois Phantoms), `Solidify` (Vex atordoado e Vex atingido pela espada) e `Penumbra` (picareta e conjunto). Manto e Passo de Nuvem rodam no cliente, dono do próprio movimento, sem pacote de rede.

**Tech Stack:** Java 25, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0+26.4.1, GeckoLib 5.6, JUnit 5, Fabric GameTest.

**Spec:** `somnium-especificacao.md` 1.4 (seções 5, 6, 7, 8, 9 e 13). Ordem e provas: `plano-entregas-2-a-6.md`. Medições: `prototipos.md`.

## Global Constraints

- `common/` nunca importa `net.fabricmc` nem `net.neoforged`. Mixin e MixinExtras são permitidos.
- Todo texto visível vem de chave de tradução, em `pt_br` e `en_us`.
- Toda decisão de jogo roda no servidor. Exceções: movimento do próprio jogador (Manto, Passo de Nuvem) e o contorno da Lucidez, que só existe na tela de quem usa.
- IDs, tempos e distâncias são os da especificação, sem arredondar.
- Antes de usar uma classe do jogo, abrir o código dela na 26.4.1.
- Trabalhar na branch `entrega-3`. **Mundo novo é obrigatório**: chunks já gerados não recebem minério, árvores nem Areia. Nunca tocar em `fabric/runs/client`.
- Toda receita tem seu avanço em `advancement/recipes/`. Todo bloco tem nome, modelo e loot. Toda madeira queima e serve de combustível como o carvalho. Os testes `todaReceitaAparece`, `blocosCompletos` e `combustivelEAdubo` já cobram isso.
- Código dos ramos `spike/*` ensina, não se copia.
- Não redistribuir nem recolorir texturas e sons do jogo. Som provisório aponta para um evento do jogo em `sounds.json`.
- Durante a tarefa, rodar só a classe nova, com `JAVA_TOOL_OPTIONS="-Dfabric-api.gametest.filter=somnium-test:<classe>*"`. A suíte completa roda antes de cada commit. Um Minecraft por vez.

## Review Focus

1. Dificuldade Pacífico: nenhum hostil do mod nasce nem permanece. Os Phantoms não herdam isso, é preciso declarar no tipo. (Tarefa 4)
2. Duas auras de Espectro sobrepostas e um deles morre: o efeito do outro continua, e nada fica preso. (Tarefa 8)
3. Jogador muda de dimensão ou sai do servidor dentro da aura: volta com velocidade normal. (Tarefa 8)
4. Vex atingido pela espada com o corpo dentro de uma parede: é empurrado para fora, sem sufocar. (Tarefa 9)
5. Ponto do Pêndulo salvo no meio de um pulo: o disparo automático volta àquele ponto exato, em vez de falhar por não haver chão. (Tarefa 10)

## Decisões deste plano, para conferir

| Decisão | Motivo |
|---|---|
| Picareta quebra Pedra de Insônia natural e Areia do Tempo **na hora** (velocidade 60) | "Velocidade máxima" não dizia quanto. A do Diamante já é 8. Tijolos e pedra polida ficam no ritmo normal |
| Aura do Espectro e bolha da Ampulheta são esferas | Uma regra só. O desenho da aura continua sendo um anel no chão |
| Zonas sobrepostas: vale o menor fator | Somar daria valores que ninguém previu |
| Pulo extra zera a queda acumulada | O jogo já faz isso no servidor sempre que o jogador sobe |
| Planar limita a descida a 0,1 bloco por tick e não acumula queda | A especificação não dava velocidade. São 6 blocos em 60 ticks |
| Ametista só é gasta se houver Vex Distorcido em raio 8 | Evita perder o item à toa |
| Só a Lavanda pequena repele | A tabela da especificação cita só ela |
| Sentinela conta como vista se pés, meio **ou** olhos dela estiverem livres. Vidro não esconde | Um muro baixo não pode torná-la invisível para a regra e visível para o jogador |
| Drops não exigem morte pelo jogador | A Essência trava a progressão; perder uma para a queda seria injusto |

## Fatos já conferidos no código da 26.4.1

| Assunto | Fato |
|---|---|
| Veio de minério | Tamanho 3 rende em média 0,46 bloco e passa de 3 em 0,3% dos casos (simulado, 6.000 veios). Com 28% de pedra, 3,4 por chunk pedem **26** tentativas |
| Dano | `hurtServer` → `actuallyHurt` → `getDamageAfterArmorAbsorb`. O jogador sobrescreve o segundo, mas os dois passam pelo terceiro |
| Escudo | `magic` e `indirect_magic` atravessam. `mob_projectile` é bloqueado |
| Bônus de arma | `Item.getAttackDamageBonus(Entity, float, DamageSource)`, somado depois da carga e antes do crítico |
| Morte | `checkTotemDeathProtection` devolve `false` primeiro para `bypasses_invulnerability` (vazio e `/kill`) |
| Efeitos | `addEffect(MobEffectInstance, Entity)` consulta `canBeAffected`, que é `final`. `withScaledDuration(float)` já trata duração infinita |
| Vazio | O jogo só machuca abaixo de `minY − 64` |
| Vex | `tick()` põe `noPhysics = true`, chama `super.tick()` e volta para `false` |
| Vex e Phantom | Não usam `MOVEMENT_SPEED`: somam velocidade direto. O atributo não os deixa lentos, mas tudo passa por `Entity.move` |
| Phantom | Objetivos e campos são privados. Estender traria o mergulho do jogo |
| Queimar ao sol | Só a tag `burn_in_daylight`. Tipo novo não queima |
| Nascimento | `Monster.checkMonsterSpawnRules` recusa luz de bloco acima de 0 (limite da nossa dimensão). A luz de céu, sempre 15, recusa cerca de metade das tentativas |
| Pulo no servidor | O cliente manda a tecla (`ServerboundPlayerInputPacket`) antes da posição. `ServerPlayer.getLastClientInput().jump()` diz se está segurando. Subir já zera a queda |
| Altura do pulo | Velocidade inicial 0,46 sobe 1,48 bloco |
| Ferraria | `minecraft:smithing_transform` copia os componentes da base: encantamento, nome e desgaste |
| Juntar gastos | Bancada, rebolo e bigorna juntam dois itens iguais que tenham `MAX_DAMAGE` |
| Teia | A regra de espada e tesoura vale só para o bloco `cobweb` |
| Material | `ToolMaterial` e `ArmorMaterial` são records públicos |
| Encantamentos | `areCompatible` olha o conjunto dos dois lados: basta declarar no nosso |
| Contorno | `Minecraft.shouldEntityAppearGlowing(Entity)`, só na tela local. O GeckoLib respeita |
| Transparência | `GeoEntityRenderer.getRenderColor` e `getRenderType` são sobrescrevíveis |
| Bloco em movimento | O estado vai no `ClientboundAddEntityPacket` como `Block.getId`. `FallingBlockRenderState` e `submitMovingBlock` são reutilizáveis |
| Projétil com aparência de item | `ThrowableItemProjectile` com `ThrownItemRenderer` |
| Árvore | Existem `forking_trunk_placer` e `random_spread_foliage_placer`. A folhagem aceita qualquer bloco |

## Mapa de arquivos

```
common/src/main/java/dev/somnium/
├─ block/{InsomniaStillness,SpectralCobwebBlock,SolidMistBlock,RisingBlock,StoneGearBlock}.java
├─ entity/{RisingBlockEntity,AbyssalPhantom,SandBolt,CrawlingPhantom,DistortedVex,ParalysisSentinel,PendulumSpecter}.java
├─ entity/{LavenderWard,Solidify,GazeRules}.java      regras sem dono único
├─ time/{TimeZone,TimeZones}.java                     zona e controle do que está afetado
├─ item/{WakefulnessItems,WakefulnessSword,WakefulnessPickaxe,Penumbra,DreamHourglass,ReturnPendulum}.java
├─ travel/Rewind.java                                 ponto salvo e disparo automático
├─ client/{CloudMovement,LucidityOutline}.java
├─ entity/client/                                     renderizadores
├─ worldgen/{MistBandFeature,GiantGearFeature}.java
└─ mixin/{LivingEntityMixin,EntityMixin,VexMixin,ServerLevelMixin,ItemMixin}.java
   mixin/client/{MinecraftMixin,LocalPlayerMixin}.java   lista "client" do somnium.mixins.json
fabric/src/gametest/java/dev/somnium/test/   um arquivo de teste por tarefa
```

---

### Task 1: Blocos de Pesadelo e minério

**Files:**
- Create: `block/{InsomniaStillness,SpectralCobwebBlock,StoneGearBlock}.java`; `worldgen/feature/wakefulness_ore.json` e o `placed_feature`; assets, loot, receitas e tags
- Modify: `registry/{SomniumBlocks,SomniumItems}.java`, `mixin/ServerPlayerMixin.java`, os dois biomas de Pesadelo, `docs/ferramentas/texturas.py`
- Test: `NightmareBlocksGameTest.java`

**Interfaces:**
- Produces, em `SomniumBlocks`: `PARALYSIS_LOG`, `_WOOD`, `_PLANKS`, `_STAIRS`, `_SLAB`, `_FENCE`; `POLISHED_INSOMNIA_STONE`, `INSOMNIA_BRICKS`, `INSOMNIA_BRICK_STAIRS`, `_SLAB`, `_WALL`; `SPECTRAL_COBWEB`, `STONE_GEAR`, `WAKEFULNESS_ORE: Block`
- Produces: `SomniumItems.WAKEFULNESS_CRYSTAL: Item`; tag de bioma `#somnium:nightmare`
- Produces: `InsomniaStillness.tick(ServerPlayer player): void`

- [ ] **Step 1: Criar a branch.** Run: `git switch -c entrega-3`.
- [ ] **Step 2: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `parado` | 60 ticks em `insomnia_stone`: Lentidão I por 60. Aos 59: nada |
| `tijoloSeguro` | 80 ticks em `insomnia_bricks` e em `polished_insomnia_stone`: nada |
| `andando` | 0,1 bloco a cada 30 ticks: nada em 120 |
| `minerio` | Picareta de pedra: 0 itens. De ferro: 1 Cristal e 3 a 7 de XP. Toque Suave: o bloco |
| `teia` | Espada: 1 Barbante. Tesoura: 1 `spectral_cobweb`. Mão: 0. Tempo de quebra com as duas: igual ao da teia comum |
| `veios` | 200 chunks de Pesadelo: média de 2 a 5 minérios. 50 de Sonho: 0. Se passar de 1 minuto, gerar só as etapas necessárias, sem reduzir a amostra |
| `receitas` | 1 `paralysis_log` → 4 tábuas. 4 `insomnia_stone` → 4 polidas. 4 polidas → 4 tijolos. Cortador de pedra para polida, tijolos, escada, laje e muro |

- [ ] **Step 3: Rodar e ver falhar.** Run: `./gradlew :fabric:runGameTest`. Expected: não compila, campos inexistentes.
- [ ] **Step 4: Implementar.**
  - `InsomniaStillness` guarda posição e contador por jogador, em memória, e ignora Espectador. Chamado em `doTick`.
  - Minério: `DropExperienceBlock` com `UniformInt.of(3, 7)`, tags `mineable/pickaxe` e `needs_iron_tool`, loot no formato de `diamond_ore`.
  - Geração: `minecraft:ore`, `size` 3, alvo `insomnia_stone`, `count` 26, altura uniforme de 70 a 170, filtro de bioma. Ajustar só `count`.
  - Teia: `SpectralCobwebBlock extends WebBlock`, sem exigir ferramenta. `getDestroyProgress` usa velocidade 15 com `#minecraft:swords` ou tesoura, e o loot confere a ferramenta. O jogo só reconhece as duas no bloco `cobweb` original.
  - Madeira paralisada: valores do carvalho. Sem versão descascada, que a especificação não tem.
- [ ] **Step 5: Rodar e ver passar.** Expected: PASS, com os 79 testes anteriores verdes.
- [ ] **Step 6: Commit.** `feat: blocos de pesadelo e minerio de vigilia`

### Task 2: Névoa e Areia do Tempo

**Files:**
- Create: `block/{SolidMistBlock,RisingBlock}.java`, `entity/RisingBlockEntity.java`, `entity/client/RisingBlockRenderer.java`, `worldgen/MistBandFeature.java`, `mixin/LivingEntityMixin.java`, dados de `mist_band` e `time_sand_columns`
- Modify: `SomniumBlocks`, `SomniumEntities`, `SomniumClient`, biomas de Pesadelo
- Test: `MistGameTest.java`, `RisingSandGameTest.java`, `CreatureClientTest.java`

**Interfaces:**
- Produces: `SOLID_MIST`, `TIME_SAND: Block`; `SomniumEntities.RISING_BLOCK: EntityType<RisingBlockEntity>`; `RisingBlockEntity.rise(ServerLevel, BlockPos, BlockState): void`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `naoVe` | Zumbi e jogador com 1 Névoa entre os olhos: `hasLineOfSight` falso. Sem ela: verdadeiro |
| `jogadorVe` | Do jogador para o zumbi, através dela: verdadeiro |
| `perdeOAlvo` | Zumbi já perseguindo: em até 80 ticks sem visão, `getTarget()` é nulo |
| `flechaPassa` | Flecha atravessa sem perder velocidade além do normal |
| `pontaDeCima` | Coluna de 40 sob um teto; quebrar o bloco de cima com pá: 1 item, e em 200 ticks os outros 39 estão 1 bloco acima |
| `semTeto` | 1 bloco solto: vira 1 item ao subir 64 |
| `tetoOcupado` | Tocha onde a areia iria parar: vira item, sem apagar a tocha |
| `recarrega` | Salvar e recarregar a entidade no meio da subida: mesmo bloco, mesma altura de partida |
| `colunas` | Em 50 chunks de Abismo: toda coluna gerada tem bloco sólido em cima, e há ao menos 10 |
| `faixas` | Névoa gerada só a até 8 blocos de uma troca entre Sonho e Pesadelo. Presente em ao menos 1 fronteira amostrada |

- [ ] **Step 2: Teste de cliente** `areiaVisivel`: foto com a Areia subindo; a cor dela aparece na área esperada.
- [ ] **Step 3: Rodar e ver falhar.** Expected: não compila.
- [ ] **Step 4: Implementar.**
  - Visão: `@ModifyReturnValue` em `hasLineOfSight(Entity)`, só quando quem olha é `Enemy`, com `BlockGetter.traverseBlocks`.
  - Areia: +0,04 por tick, atrito 0,98, para no teto. `getAddEntityPacket` e `recreateFromPacket` levam o estado, como em `FallingBlockEntity`.
  - Colunas, só dados: `height_range` uniforme, `environment_scan` para cima até sólido, `offset` −1 e `block_column` para baixo, de 6 a 20 blocos, só em ar.
  - `MistBandFeature`: em cada coluna do chunk, se a 6 blocos em algum eixo o bioma troca de lado, põe 4 de altura de Névoa sobre a superfície. Fica só nos biomas de Pesadelo: a fronteira sempre tem um.
- [ ] **Step 5: Rodar e ver passar.** Run: `./gradlew :fabric:runGameTest :fabric:runClientGameTest`. Expected: PASS.
- [ ] **Step 6: Commit.** `feat: nevoa solidificada e areia do tempo`

### Task 3: Vegetação do Pesadelo

**Files:**
- Create: `worldgen/GiantGearFeature.java`, `worldgen/feature/{paralysis_tree,spectral_cobweb_patch,giant_gear}.json` e os `placed_feature`
- Modify: `paralysis_forest.json`, `broken_clock_abyss.json`
- Test: `NightmareGenGameTest.java`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `arvore` | Gerada em `insomnia_stone`: tronco de `paralysis_log`, nenhuma folha, chão continua `insomnia_stone` |
| `floresta` | Em 50 chunks: ao menos 1 tronco e 1 teia por chunk com chão, em média |
| `engrenagem` | Raio de 3 a 5, só `stone_gear`, apoiada em chão. Nenhuma no vazio |
| `sonhoLimpo` | 50 chunks de Sonho: nenhum bloco de Pesadelo além de Névoa |

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL, nada gerado.
- [ ] **Step 3: Implementar.** Árvore com `forking_trunk_placer` (altura 6 a 10), folhagem esparsa de `spectral_cobweb` em `random_spread_foliage_placer` e `below_trunk_provider` de `insomnia_stone`. Engrenagem: anel vertical com 8 dentes, em código.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: vegetacao do pesadelo`

### Task 4: Phantom Abissal

**Files:**
- Create: `entity/{AbyssalPhantom,SandBolt,LavenderWard}.java`, renderizador, modelo, animações, loot
- Modify: `SomniumEntities`, `SomniumItems`, `Somnium`, `broken_clock_abyss.json`, `tags/entity_type/oneiric.json`
- Test: `AbyssalPhantomGameTest.java`, `NightmareSpawnGameTest.java`

**Interfaces:**
- Consumes: `Registrar.pointOfInterest(ResourceKey<PoiType>, Block)`
- Produces: `SomniumEntities.ABYSSAL_PHANTOM`; `SomniumItems.STELLAR_MEMBRANE`
- Produces: `LavenderWard.blocks(ServerLevel level, Vec3 pos, double radius): boolean`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `disparo` | Areia em alvo sem armadura: 5 de dano e Lentidão I por 60. Um disparo a cada 60 ticks |
| `escudo` | Escudo erguido: 0 de dano e nenhum efeito |
| `lavanda` | Lavanda a 12 blocos do alvo: em 600 ticks a distância do Phantom a ela nunca fica abaixo de 12 |
| `saque` | 200 mortes com Saque III: máximo 5 Membranas, mínimo 0 |
| `naoQueima` | 200 ticks no Overworld de dia, a céu aberto: vida cheia, sem fogo |
| `pacifico` | Todo tipo `somnium` da tag `#somnium:oneiric` tem `isAllowedInPeaceful()` falso e some no Pacífico |
| `luz` | Regra de nascimento de cada um deles com luz de bloco 1: falsa em 100 tentativas. Com 0: verdadeira em alguma |
| `listas` | Abismo lista `abyssal_phantom` (1 a 2). Bosque e Campos não listam nenhum hostil |

- [ ] **Step 2: Rodar e ver falhar.** Expected: não compila.
- [ ] **Step 3: Implementar.**
  - `AbyssalPhantom extends Monster`, com `setNoGravity(true)`: herdar de `Phantom` traria o mergulho. Órbita de raio 16 e 10 blocos acima do alvo; se o próximo ponto está na Lavanda, usa o ponto mais perto fora dela. Alcance 64.
  - `SandBolt extends ThrowableItemProjectile`, item `time_sand`, dano `mob_projectile`. Lentidão só se o dano entrou.
  - `LavenderWard` consulta o ponto de interesse da Lavanda.
  - Vida 30, XP 8. Peso de nascimento 20, categoria `monster`, `.notInPeaceful()`.
  - A lista de `DreamSpawnGameTest` que exigia Pesadelo vazio sai de lá e passa para este arquivo.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Modelo no Blockbench** com voo, disparo e morte, no formato das criaturas da Entrega 2.
- [ ] **Step 6: Commit.** `feat: phantom abissal`

### Task 5: Phantom Rastejante

**Files:**
- Create: `entity/CrawlingPhantom.java`, renderizador, modelo, animações, loot
- Modify: `sound/BellEffects.java`, `SomniumEntities`, `paralysis_forest.json`, `oneiric.json`
- Test: `CrawlingPhantomGameTest.java`, `CreatureClientTest.java`

**Interfaces:**
- Consumes: `LavenderWard.blocks`
- Produces: `CrawlingPhantom.isCamouflaged(): boolean`, sincronizado

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `distancia` | Em pé a 4,1: não ataca em 40 ticks. A 3,9: ataca. Agachado a 1,6: não. A 1,4: ataca |
| `bote` | Dano 7. `isCamouflaged` falso por 60 ticks, depois verdadeiro se parado |
| `lavanda` | Não entra em raio 8 em 400 ticks, mesmo com alvo dentro |
| `sinos` | Sino e Sino de Mão a 16: brilho por 200 ticks. A 17: nada. Bloco Musical: nada |

- [ ] **Step 2: Teste de cliente** `camuflagem`: foto de perto; parado, a silhueta difere do fundo em 5% a 30% do contraste do modelo opaco.
- [ ] **Step 3: Rodar e ver falhar.** Expected: não compila.
- [ ] **Step 4: Implementar.** `extends Monster`, andando. Opacidade 38/255 em `getRenderColor`, com `entityTranslucent`. Contorno é o efeito Brilho do jogo. Vida 24, XP 5, peso 20.
- [ ] **Step 5: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 6: Sodium e Iris.** Conferir à mão se já houver versão para a 26.4. Sem versão, anotar no aceite.
- [ ] **Step 7: Commit.** `feat: phantom rastejante`

### Task 6: Vex Distorcido

**Files:**
- Create: `entity/{DistortedVex,Solidify}.java`, `mixin/{VexMixin,ItemMixin}.java`, renderizador, modelo, loot
- Modify: `BellEffects`, `CloudAllay`, `SomniumEntities`, `paralysis_forest.json`, `oneiric.json`
- Test: `DistortedVexGameTest.java`

**Interfaces:**
- Produces: `interface Solidify { void somnium$solidify(int ticks); boolean somnium$isSolid(); }`, implementada em `Vex` pelo mixin
- Produces: `DistortedVex.stun(ServerLevel level, int ticks): void`; `DistortedVex.STUN_TICKS = 60`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `atordoado` | `stun(60)`: cai ao chão, não causa dano a jogador encostado e não atravessa parede. No tick 61 volta a voar |
| `dentroDaParede` | Atordoado dentro de pedra de 3 de espessura: em 1 tick está em espaço livre, vida cheia após 60 |
| `sinos` | Sino e Sino de Mão em raio 16 atordoam. Bloco Musical não |
| `ametista` | Vex a 8: gasta 1 Fragmento e atordoa. A 9, ou sem Vex: não gasta |
| `vexComum` | Sino não atordoa o Vex do jogo |
| `semPrazo` | 1.200 ticks: vida cheia |
| `allayFoge` | Vex a 15 blocos: em 100 ticks a distância aumenta. Allay preso na guia não a arrebenta |

- [ ] **Step 2: Rodar e ver falhar.** Expected: não compila.
- [ ] **Step 3: Implementar.**
  - `DistortedVex extends Vex`. O mixin troca o valor de `noPhysics = true` por `!somnium$isSolid()`. Ao solidificar dentro de bloco, vai ao espaço livre mais próximo em raio 4; se não houver, segue atravessando.
  - Atordoado: gravidade ligada e objetivos parados. O contador não é salvo.
  - `ItemMixin` em `Item.use`, só para `amethyst_shard`.
  - `CloudAllay`: `AvoidEntityGoal<DistortedVex>`, distância 16, prioridade 1.
  - Vida 14, dano 6, XP 3, grupo de 2 a 4, peso 10.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: vex distorcido`

### Task 7: Sentinela da Paralisia

**Files:**
- Create: `entity/{ParalysisSentinel,GazeRules}.java`, renderizador, modelo, animações, loot, tag de item `#somnium:wakefulness_weapons`
- Modify: `SomniumEntities`, `SomniumItems`, `sounds.json`, `paralysis_forest.json`, `oneiric.json`
- Test: `common/src/test/.../GazeRulesTest.java`, `SentinelGameTest.java`

**Interfaces:**
- Produces: `GazeRules.isSeen(Vec3 eye, Vec3 look, Vec3 point): boolean`, sem mundo; `GazeRules.RANGE = 32`, `HALF_ANGLE = 35`
- Produces: `ParalysisSentinel.isFrozen(): boolean`, `isRecovering(): boolean`; `SomniumItems.WAKEFULNESS_ESSENCE`

- [ ] **Step 1: Teste JUnit** `cone`: a 34° visto, a 36° não. A 32 blocos sim, a 33 não. Vale também olhando para cima.
- [ ] **Step 2: Escrever os testes no jogo.**

| Teste | Afirma |
|---|---|
| `umOlhando` | Um jogador olha, outro de costas: congelada, desloca menos de 0,01 em 40 ticks |
| `ninguem` | De costas a 10 blocos: chega e causa 10 de dano |
| `folga` | Olhar que cessa: ainda congelada por 3 ticks, livre no 4º |
| `obstaculos` | Atrás de pedra: não congela. Atrás de Névoa, de vidro ou de muro de 1 bloco: congela |
| `espectador` | Espectador e Criativo olhando: não congela |
| `reducao` | Congelada, 10 de dano viram 2,5 |
| `recuperacao` | Nos 30 ticks após atacar: parada, e 10 continuam 10, mesmo observada |
| `queda` | Congelada no ar: cai normalmente |
| `drop` | 1 Essência. Saque III: de 1 a 4 |

- [ ] **Step 3: Rodar e ver falhar.** Run: `./gradlew :common:test :fabric:runGameTest`. Expected: não compila.
- [ ] **Step 4: Implementar.** Três pontos (pés, meio, olhos) contra cada jogador em Sobrevivência ou Aventura; parede com `ClipContext.Block.VISUAL`. Congelada: zera navegação e velocidade horizontal. Redução em `hurtServer`, pela arma de `source.getWeaponItem()`. Vida 40, `MOVEMENT_SPEED` 0,42, XP 10, peso 10. Som de passos a cada 10 ticks enquanto avança, audível a 24 blocos.
- [ ] **Step 5: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 6: Luta real** com espada de ferro e escudo, no aceite da Tarefa 13. Se ninguém vencer em 3 tentativas, ajustar antes de fechar.
- [ ] **Step 7: Commit.** `feat: sentinela da paralisia`

### Task 8: Zona de tempo e Espectro do Pêndulo

**Files:**
- Create: `time/{TimeZone,TimeZones}.java`, `entity/PendulumSpecter.java`, `mixin/{ServerLevelMixin,EntityMixin}.java`, renderizador, modelo, loot
- Modify: `SomniumEntities`, `SomniumItems`, `broken_clock_abyss.json`, `oneiric.json`
- Test: `TimeZoneGameTest.java`, `SpecterGameTest.java`

**Interfaces:**
- Produces: `record TimeZone(double radius, double entityFactor, double projectileFactor, Predicate<Entity> affects)`
- Produces: `TimeZones.apply(ServerLevel level, Vec3 center, TimeZone zone): void`, chamado a cada tick pelo dono; `TimeZones.place(ServerLevel level, Vec3 center, TimeZone zone, int ticks): void`, zona parada que o mundo renova sozinho
- Produces: `TimeZones.factorOf(Entity entity): double`; `SomniumEntities.PENDULUM_SPECTER`; `SomniumItems.SPECTRAL_GEAR`

- [ ] **Step 1: Testes da zona.**

| Teste | Afirma |
|---|---|
| `jogador` | Fator 0,6: velocidade e velocidade de ataque −40%. No tick seguinte à saída: valores originais |
| `voadores` | Vex e Phantom Abissal com fator 0,2 andam até 25% do que andam fora dela |
| `degrau` | Zumbi com fator 0,6 ainda sobe 1 bloco |
| `sobrepostas` | Fatores 0,6 e 1,3 juntos: vale 0,6. Dono do 0,6 some: vale 1,3 no tick seguinte |
| `dimensao` | Jogador muda de dimensão dentro da zona: sem modificador no tick seguinte |
| `naoSalva` | Dados salvos do jogador dentro da zona não contêm o modificador |
| `flecha` | Fatores 0, 0,4 e 1,3: velocidade medida bate com margem de 5%. Ao sair, retoma a original com margem de 1%, e a gravidade volta |
| `noChao` | Flecha cravada na zona continua cravada |

- [ ] **Step 2: Testes do Espectro.**

| Teste | Afirma |
|---|---|
| `alterna` | Troca a cada 80 ticks. Aviso verdadeiro só nos 20 anteriores |
| `pulso` | A cada troca, 6 em quem está a 5,9 blocos e 0 a 6,1. Armadura não reduz |
| `imune` | Fator do próprio Espectro: 1 |
| `morreDescarrega` | Espectro removido e, em outro teste, chunk descarregado: jogador livre no tick seguinte |

- [ ] **Step 3: Rodar e ver falhar.** Expected: não compila.
- [ ] **Step 4: Implementar.**
  - `TimeZones` guarda, por entidade, o menor fator do tick atual e o tick em que foi renovado. No fim do tick do servidor, quem não foi renovado é solto. Assim nenhum dono precisa avisar que sumiu.
  - Jogador: modificadores temporários em `MOVEMENT_SPEED` e `ATTACK_SPEED`, `ADD_MULTIPLIED_TOTAL`.
  - Outros seres vivos: `EntityMixin` multiplica o deslocamento em `Entity.move` com `MoverType.SELF`. Só na horizontal, e também na vertical quando não têm gravidade. O atributo não serviria para Vex e Phantom.
  - Projéteis: velocidade guardada ao entrar, gravidade desligada dentro, mínimo de 0,002 e sincronia a cada 5 ticks. Injeção no início de `tickNonPassenger`.
  - Pulso com dano `magic`. Anel no chão de partículas, com outra cor nos 20 ticks de aviso.
  - Vida 45, XP 10, peso 5. Drops: 1 a 2 Engrenagens e 0 a 2 Areias.
- [ ] **Step 5: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 6: Commit.** `feat: zona de tempo e espectro do pendulo`

### Task 9: Equipamento de Vigília

**Files:**
- Create: `item/{WakefulnessItems,WakefulnessSword,WakefulnessPickaxe,Penumbra}.java`, `equipment/wakefulness.json`, 6 receitas de ferraria, tags `#somnium:repairs_wakefulness`, `#somnium:no_flat_bonus` (vazia até o chefe), `#somnium:wakefulness_instant`
- Modify: `LivingEntityMixin`, `ServerPlayerMixin`, `InsomniaStillness`, `wakefulness_weapons`, tags de espada, picareta e armadura do jogo
- Test: `WakefulnessGameTest.java`

**Interfaces:**
- Consumes: `Solidify`, `#somnium:nightmare`, `#somnium:oneiric`
- Produces: `Penumbra.isAt(Level level, BlockPos pos): boolean`; `WakefulnessItems.{SWORD,PICKAXE,HELMET,CHESTPLATE,LEGGINGS,BOOTS}`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `ferraria` | As 6 receitas mantêm Inquebrável III, nome e 100 de desgaste, e gastam 1 Essência e 1 Cristal |
| `espada` | Carga cheia, sem crítico: 7 em porco, 10 em Phantom |
| `vexSolido` | Vex do jogo atingido: não atravessa blocos por 40 ticks. Atingido dentro da parede: sai dela sem sufocar |
| `elmo` | `addEffect` de Cegueira e de Escuridão: falso. Efeito que já estava ao vestir: some no próximo tick |
| `peitoral` | 10 de mob onírico chegam à armadura como 8. De zumbi: 10. Vale para o projétil do Abissal |
| `calcas` | Lentidão e Levitação de 100 ticks duram 50. Veneno: 100 |
| `botas` | 80 ticks na Pedra de Insônia: nada. Queda de 13 blocos: 7 de dano em vez de 10 |
| `picareta` | `insomnia_stone` e `time_sand`: 1 tick. `insomnia_bricks`: igual à de Diamante. Na penumbra: Pressa I por 60. Em Sonho com luz 8: não |
| `conjunto` | Sonho com luz 7: +10%. Luz 8: 0. Pesadelo a céu aberto: +10%. Sem uma peça: 0 no mesmo tick |
| `contraSentinela` | Sentinela congelada recebe dano cheio da Espada e da Picareta, pela tag `#somnium:wakefulness_weapons` |
| `reparo` | Bigorna aceita Cristal e recusa Diamante |

- [ ] **Step 2: Rodar e ver falhar.** Expected: não compila.
- [ ] **Step 3: Implementar.**
  - Materiais com os números do Diamante e reparo próprio. Durabilidade 1.561 e multiplicador de armadura 33.
  - Espada: `getAttackDamageBonus` devolve 3 se o alvo é onírico e não está em `no_flat_bonus`; `hurtEnemy` chama `somnium$solidify(40)`.
  - Picareta: regra de `Tool` com velocidade 60 para `#somnium:wakefulness_instant`, antes da regra comum.
  - `LivingEntityMixin`: `addEffect` (elmo e calças) e o argumento de dano de `getDamageAfterArmorAbsorb` (peitoral, por `source.getEntity()`).
  - Botas: −30% é o atributo `fall_damage_multiplier`, só dado.
  - `Penumbra`: `getMaxLocalRawBrightness` ≤ 7 ou bioma `#somnium:nightmare`.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Ícones e textura vestida** no gerador `texturas.py`; foto do conjunto no teste de cliente.
- [ ] **Step 6: Commit.** `feat: equipamento de vigilia`

### Task 10: Ampulheta e Pêndulo de Retorno

**Files:**
- Create: `item/{DreamHourglass,ReturnPendulum}.java`, `travel/Rewind.java`, 2 receitas
- Modify: `LivingEntityMixin`, `ServerPlayerMixin`, `SomniumItems`
- Test: `HourglassGameTest.java`, `PendulumGameTest.java`

**Interfaces:**
- Consumes: `TimeZones.place`, `SafeSpot.near(ServerLevel, BlockPos): Optional<Vec3>`
- Produces: `Rewind.save(ServerPlayer)`, `Rewind.manual(ServerPlayer, ItemStack): boolean`, `Rewind.rescue(ServerPlayer): boolean`, `Rewind.tick(ServerPlayer)`

- [ ] **Step 1: Testes da Ampulheta.**

| Teste | Afirma |
|---|---|
| `bolha` | Raio 5 por 80 ticks. Zumbi com fator 0,2, flecha parada. No tick 81: tudo solto |
| `naoAfeta` | Jogador e mob de `#c:bosses` (Wither): fator 1 |
| `oitoUsos` | 8 usos e quebra. Recarga de 900. Duas gastas não se juntam na bancada, no rebolo nem na bigorna |

- [ ] **Step 2: Testes do Pêndulo.**

| Teste | Afirma |
|---|---|
| `manual` | Volta ao ponto, gasta 1, queda zerada, recarga de 600. No tick 101: não volta e a recarga começa |
| `golpeFatal` | Com ponto: vida 4, gasta 4. Sem ponto: morre |
| `vazio` | De Y 170, vida cheia: volta. Sem ponto: morre |
| `kill` | `/kill` com ponto: morre |
| `dimensao` | Mudou de dimensão: nem manual nem automático |
| `poucaDurabilidade` | Restam 3: salva e o item quebra |
| `comTotem` | Totem na mão e Pêndulo ativo: o Totem continua |
| `obstruido` | Ponto tapado: usa lugar livre a 1 bloco. Tudo tapado: não dispara |
| `noAr` | Ponto salvo a 1 bloco do chão, no meio do pulo: o disparo volta exatamente ali |
| `receitas` | Ampulheta e Pêndulo da especificação 7.1 |
| `montado` | Em um barco: desmonta e volta |

- [ ] **Step 3: Rodar e ver falhar.** Expected: não compila.
- [ ] **Step 4: Implementar.**
  - `Rewind` guarda o ponto em memória, por jogador. Destino: o ponto exato se o corpo cabe ali; senão `SafeSpot`.
  - Golpe fatal: início de `checkTotemDeathProtection`, exceto `bypasses_invulnerability`. Vazio: em `doTick`, ao passar abaixo de `level.getMinY()`, fora de Criativo e Espectador.
  - Gasta o primeiro Pêndulo do inventário. A recarga é do item, não da pilha.
  - Ampulheta: a bolha fica onde foi usada e é renovada pelo mundo, não pelo jogador. Sair do servidor não a congela para sempre: ela termina sozinha.
  - Usos da Ampulheta em um componente próprio, `somnium:hourglass_uses` (inteiro, de 8 a 1), com a barra desenhada por `isBarVisible`, `getBarWidth` e `getBarColor`. Com durabilidade comum, bancada, rebolo e bigorna juntariam duas gastas.
- [ ] **Step 5: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 6: Commit.** `feat: ampulheta onirica e pendulo de retorno`

### Task 11: Manto de Nuvem

**Files:**
- Create: `client/CloudMovement.java`, `mixin/client/LocalPlayerMixin.java`, receita, `equipment/cloud_mantle.json`
- Modify: `SomniumItems`, `ServerPlayerMixin`, `somnium.mixins.json` (lista `client`)
- Test: `MantleGameTest.java`, `MantleClientTest.java`

**Interfaces:**
- Produces: `SomniumItems.CLOUD_MANTLE`; `CloudMovement.tick(LocalPlayer player, boolean wasJumping): void`

- [ ] **Step 1: Testes de cliente.**

| Teste | Afirma |
|---|---|
| `puloExtra` | O segundo pulo sobe de 1,4 a 1,6 bloco. O terceiro, no ar, não faz nada. Tocar o chão recarrega |
| `planar` | Segurando pulo na queda: no máximo 0,1 bloco por tick por 60 ticks, depois queda normal |
| `semManto` | Pulo no ar: nada. Com Elytra: abre a Elytra |
| `criativo` | Pulo duplo no Criativo ainda liga o voo |

- [ ] **Step 2: Testes no servidor.**

| Teste | Afirma |
|---|---|
| `quedaPlanando` | Pulo segurado e Manto vestido por 60 ticks: queda acumulada 0. No 61º volta a contar |
| `semMantoCai` | Pulo segurado sem Manto: queda acumula |
| `item` | 3 de defesa, durabilidade 240, reparo com Membrana, receita da especificação 7.1 |

- [ ] **Step 3: Rodar e ver falhar.** Expected: não compila.
- [ ] **Step 4: Implementar.** Pulo extra: velocidade vertical 0,46 na borda de subida da tecla, fora do chão, da água, de escada e do voo. O servidor não precisa de aviso: lê a tecla em `getLastClientInput()` para o planar e já zera a queda de quem sobe. Por isso **não há pacote nem ponte de rede**.
- [ ] **Step 5: Rodar e ver passar.** Expected: PASS, e nenhum `moved wrongly` nem `moved too quickly` no log.
- [ ] **Step 6: Commit.** `feat: manto de nuvem`

### Task 12: Encantamentos

**Files:**
- Create: `data/somnium/enchantment/{lucidity,cloud_step,awakening,temporal_anchor}.json`, tags de exclusão e de itens, `client/LucidityOutline.java`, `mixin/client/MinecraftMixin.java`
- Modify: `LivingEntityMixin`, `TimeZones`, `CloudMovement`, tags `treasure` e `tooltip_order` do jogo
- Test: `EnchantmentGameTest.java`, `EnchantmentClientTest.java`

**Interfaces:**
- Consumes: `CrawlingPhantom.isCamouflaged`, `TimeZones`

- [ ] **Step 1: Testes no servidor.**

| Teste | Afirma |
|---|---|
| `despertar` | Nível V contra Phantom: +12,5 na espada, +7,5 na flecha. Contra porco: 0 |
| `exclusoes` | Incompatível com Afiação, Julgamento, Ruína dos Artrópodes e Força, nos dois sentidos |
| `lucidez` | Nível II: Lentidão, Náusea e Escuridão de 100 ticks duram 50. Com as Calças, Lentidão dura 25 |
| `ancora` | Empurrão −20/40/60%. Nível III: fator da zona 1. Nível I na fase lenta: 0,732 |
| `soTesouro` | Os quatro em `treasure`; nenhum em `in_enchanting_table`, `tradeable` nem `on_random_loot` |

- [ ] **Step 2: Testes de cliente.**

| Teste | Afirma |
|---|---|
| `passoDeNuvem` | Nível II: 12 ticks sem cair ao andar da borda. Nível I: 6. Pular da borda: 0. Recarrega no chão |
| `contorno` | Rastejante camuflado a 15 blocos: `shouldEntityAppearGlowing` verdadeiro com Lucidez II, falso sem ela. A 17: falso. O servidor não marca brilho, então outro jogador não vê |

- [ ] **Step 3: Rodar e ver falhar.** Expected: FAIL, encantamentos inexistentes.
- [ ] **Step 4: Implementar.** Despertar e o empurrão da Âncora são só dados. Despertar tem duas entradas em `minecraft:damage`: 2,5 por nível se o atacante direto não é `#minecraft:arrows`, 1,5 se é; as duas excluem `#somnium:no_flat_bonus`. Fator com Âncora: `1 + (f − 1) × (1 − ignora)`.
- [ ] **Step 5: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 6: Commit.** `feat: encantamentos do somnium`

### Task 13: Aceite

**Files:**
- Modify: `gradle.properties` (versão 0.3.0)
- Create: `docs/aceite-entrega-3.md`

- [ ] **Step 1: Suíte completa.** Run: `./gradlew clean build :common:test :fabric:runGameTest :fabric:runClientGameTest`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 2: Servidor dedicado com dois clientes**, com o jar final. Expected:
  - Os dois veem a Areia subir e a Sentinela parar quando qualquer um olha.
  - Só quem tem Lucidez vê o contorno do Rastejante.
  - Pulo extra e planar sem o jogador ser puxado de volta.
  - Um morre e o outro sai do servidor dentro da aura: os dois voltam com velocidade normal.
  - Quatro tipos de hostil nascem sozinhos no Pesadelo em 10 minutos.
- [ ] **Step 3: Desempenho.** 10 Espectros e 40 hostis carregados: média abaixo de 5 ms por tick a mais, em 200 ticks.
- [ ] **Step 4: Assets obrigatórios.** Texturas dos blocos; modelos do Abissal e da Sentinela com animações; som de aproximação da Sentinela; 6 ícones de Vigília, Manto e os dois vestidos.
- [ ] **Step 5: Revisão independente**, correções com teste que falha antes, junção na `main` e tag `v0.3.0`.
- [ ] **Step 6: Partida em sobrevivência**, feita por uma pessoa, até o conjunto completo. Anotar Sentinelas mortas, minérios achados, mortes e tempo. A primeira Sentinela deve cair com espada de ferro e escudo. Ajustar os números antes da Entrega 4.

---

## O que esta entrega não faz

- Livros dos encantamentos em baús: Entrega 4. Até lá, só por comando.
- Ampulheta no altar, clones e o Tecelão na tag onírica: Entrega 5.
- Sentinelas da Cripta, Vexes e Espectros da Torre: Entrega 4.
- Sons próprios e partículas finais: Entrega 6.
