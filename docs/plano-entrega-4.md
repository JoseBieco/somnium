# Somnium, Entrega 4 (Estruturas): plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Um jogador explora as cinco estruturas, acha o Mapa do Mostrador Partido e chega à arena do chefe, ainda adormecida.

**Architecture:** Um tipo de estrutura próprio, `somnium:island_template`, procura chão e empilha modelos `.nbt`: serve a Gazebo, Moinho, Observatório e Torre só com dados. Cripta e Mostrador Partido são montados em código, porque um é labirinto e o outro é geometria. Os `.nbt` saem de um gerador em Python, como as texturas, e continuam editáveis no jogo com o bloco de estrutura.

**Tech Stack:** Java 25, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0+26.4.1, GeckoLib 5.6, JUnit 5, Fabric GameTest, Python 3 com Pillow.

**Spec:** `somnium-especificacao.md` 1.6 (seções 4.5, 8, 9, 10, 11.1 e 13). Ordem e provas: `plano-entregas-2-a-6.md`.

## Global Constraints

- `common/` nunca importa `net.fabricmc` nem `net.neoforged`.
- Todo texto visível vem de chave de tradução, em `pt_br` e `en_us`.
- Espaçamentos, tamanhos, quantidades e chances são os da especificação, sem arredondar.
- Visual da seção 4.5: silhueta forte, pouco ruído, brilho só em olhos, runas e relógios. No Pesadelo, brilho sem luz de bloco.
- Conferir o visual com poucas fotos, sem folhas de comparação.
- Antes de usar uma classe do jogo, abrir o código dela na 26.4.1.
- Trabalhar na branch `entrega-4`. **Mundo novo é obrigatório.** Nunca tocar em `fabric/runs/client`.
- Durante a tarefa, rodar só a classe nova, com `JAVA_TOOL_OPTIONS="-Dfabric-api.gametest.filter=somnium-test:<classe>*"`. A suíte completa roda antes de cada commit. Um Minecraft por vez.
- Todo sorteio de uma peça vem de uma semente salva nela. `postProcess` roda uma vez **por chunk**, com outro `random` a cada vez.

## Review Focus

1. Estrutura que cruza vários chunks: baús, mobs e paredes aparecem uma vez só, sem corte na divisa. (Tarefa 1)
2. Mundo salvo, fechado e reaberto com a estrutura pela metade: o resto nasce igual ao que nasceria sem a pausa. (Tarefas 1 e 5)
3. Gazebo ou Moinho perto do centro: a Clareira, construída depois, não pode cortá-los. (Tarefa 1)
4. Jogador que cai no fundo da Torre ou perde a escada: consegue voltar só com o que há nela. (Tarefa 7)
5. Primeira busca por estrutura no servidor: Vagalume, mapa e `/locate` não podem travar o jogo. (Tarefas 5 e 8)

## Decisões deste plano, para conferir

| Decisão | Motivo |
|---|---|
| Cripta feita em código, não com peças jigsaw | Peças sorteadas não garantem 4 baús nem que todos sejam alcançáveis. Um labirinto em árvore garante os dois. 13 células de 3 blocos mais 1 de parede dão exatamente 40 |
| Cada estrutura tenta 9 posições: o centro e 8 vizinhas a 16 blocos | Na primeira, só 24% dos pontos servem para a Cripta e 11% para a Torre. Com 9, sobem para 41% e 28% |
| Torre exige ilha com 4 a 40 blocos de espessura | Há ilhas de 80. O poço de entrada seria longo demais |
| A Torre se percorre por furo e escada de mão, em cantos alternados | Descer e subir sem item nenhum. O canto alternado obriga a cruzar cada andar |
| Nenhuma estrutura a menos de 64 blocos do centro | Um Gazebo chegou a cair a 25 blocos, dentro do raio que a Clareira limpa |
| Arena limpa o cilindro até Y 148, não 124 | A mesma lição da Clareira: o relevo vai até 124 e uma árvore passa mais 20 |
| Sem nascimento natural de hostis dentro de Cripta, Torre e arena | "Mortos, não voltam" só vale assim. Do lado de fora, nada muda |
| Casulo é um bloco indestrutível, `weaver_cocoon` | A Entrega 5 pode dar vida a ele sem exigir mundo novo |
| Pás do Moinho são uma entidade sem colisão | O caminho já existe (corrente de ar e GeckoLib). Bloco com renderizador próprio pediria outra ponte |
| Vagalumes guiam só a Gazebo e Moinho | Eles só procuram estrutura para quem está a até 64 blocos do portal, com alcance de 512. As outras ficam além disso |
| Baú final da Torre: Âncora Temporal **I a III** | A especificação garantia o livro sem dizer o nível, e o nível III não existia em lugar nenhum |
| Comida do Gazebo: 3 a 6 Frutas Brilhantes | "Comida" não dizia qual |

## Fatos medidos e conferidos na 26.4.1

Medição em 6 mundos, com 25 pontos por base e desnível de até 6.

| Estrutura | Serve na 1ª tentativa | Serve com 9 | Mais perto do centro |
|---|---|---|---|
| Gazebo 9×9 | 51% | 84% | 25 a 161 |
| Moinho 13×13 | 40% | 79% | 111 a 418 |
| Observatório 17×17 | 40% | 74%, cerca de 17 por mundo | 600 a 696 |
| Cripta 40×40 | 24% | 41%, cerca de 13 até r = 2.500 | 681 a 926 |
| Torre 15×15, 48 livres, 4 a 40 de espessura | n/a | 28%, cerca de 2,4 por 1.500×1.500 de Abismo | 1.224 a 1.558 |
| Primeiro anel de arenas | n/a | 17 de 18 em Abismo | 1.389 a 2.763 |

| Assunto | Fato |
|---|---|
| Altura do terreno | `getFirstFreeHeight` custa cerca de 0,3 ms por coluna a quente e 1,4 ms a frio. Uma Cripta com 9 tentativas pode passar de 70 ms |
| Servidor de GameTest | Nasce com estruturas **desligadas** (`WorldOptions(0, false, false)`). Lá, nada gera sozinho e a busca devolve nulo |
| Cliente de teste | Também desliga. Religar com `adjustSettings(s -> s.setGenerateStructures(true))` |
| `JigsawStructure` | É `final` e não confere chão |
| Limite de raio | Precisa ficar em `applyAdditionalChunkRestrictions`. A busca não chama `isPlacementChunk`, então ali o limite seria ignorado |
| Distribuição própria | `codec()` devolve `MapCodec<RandomSpreadStructurePlacement>`: o codec da subclasse precisa ser convertido para esse tipo |
| `exclusion_zone` | Aceita um só vizinho, de 1 a 16 chunks |
| Anéis | A posição é um chunk. `locate_offset` de `[8, 0, 8]` põe o marcador no centro da arena |
| Mapa | `exploration_map` funciona em `filled_map`. Desenhar os biomas custa 75 ms a frio. `skip_existing_chunks` é `true` por padrão |
| Modelo `.nbt` | `placeInWorld` sorteia `LootTableSeed` de cada baú. Entidades são recolocadas com UUID novo |
| Mobs de estrutura | Precisam de `PersistenceRequired`, ou somem a 128 blocos do jogador |
| Nascimento | `spawn_overrides` vence o atributo do bioma. `monster` com lista vazia impede hostis |
| Ordem | Em cada etapa, estruturas vêm antes da vegetação. Árvores nascem na etapa 9 |
| Tamanhos | Sentinela 0,7×2,4; Espectro 0,8×2,2; Rastejante 1,1×0,6. Corredor de 2 por 3 de altura serve a todos |
| Livro | `set_enchantments` transforma `book` em livro encantado |
| Versão dos dados | `DataVersion` 5141 |

## Mapa de arquivos

```
common/src/main/java/dev/somnium/worldgen/structure/
├─ IslandSite.java              acha chão, usado por todas menos a arena
├─ IslandTemplateStructure.java, IslandTemplatePiece.java
├─ RadialSpreadPlacement.java   Observatório
├─ CryptLayout.java             labirinto puro, sem Minecraft
├─ CryptStructure.java, CryptPiece.java
├─ DialStructure.java, DialPiece.java
└─ SomniumStructures.java       registros
common/src/main/java/dev/somnium/entity/WindmillSails.java
common/src/main/resources/data/somnium/
├─ structure/{gazebo,windmill,observatory}.nbt, tower/{top,floor_1..5}_{a,b}.nbt
├─ worldgen/{structure,structure_set}/   um par por estrutura
├─ tags/worldgen/{biome/has_structure/,structure/}
└─ loot_table/chests/
docs/ferramentas/estruturas.py  gera os .nbt
fabric/src/gametest/java/dev/somnium/test/   um arquivo por tarefa, mais StructureSite.java
```

---

### Task 1: Base das estruturas

**Files:**
- Create: `IslandSite`, `IslandTemplateStructure`, `IslandTemplatePiece`, `RadialSpreadPlacement`, `SomniumStructures`; `docs/ferramentas/estruturas.py`
- Create, no teste: `StructureSite.java`, `StructureBaseGameTest.java`, modelo `somnium-test:marker.nbt`
- Modify: `Somnium.java`

**Interfaces:**
- Produces: `IslandSite.find(Structure.GenerationContext context, int footprint, int maxDrop): Optional<BlockPos>`, centro da base, com Y do piso
- Produces: `IslandSite.findHanging(context, int footprint, int freeBelow): Optional<Hanging>`, com `record Hanging(BlockPos surface, int underside)`
- Produces: tipo `somnium:island_template`, com os campos `layers` (lista de listas de modelos: um andar, suas variações), `footprint`, `sink` e `free_below` (0 para as que ficam no chão)
- Produces: tipo de distribuição `somnium:radial_spread`: os campos de `random_spread` mais `min_radius` e `max_radius`, em blocos
- Produces, no teste: `StructureSite.build(GameTestHelper helper, String id, int index): StructureStart`, que gera a `index`-ésima estrutura válida do Plano, em todos os chunks dela
- Produces, em Python: `Model(w, h, d)` com `set`, `fill`, `chest(pos, loot)`, `entity(pos, id, **nbt)` e `save(name)`

- [ ] **Step 1: Criar a branch.** Run: `git switch -c entrega-4`.
- [ ] **Step 2: Escrever os testes**, com uma estrutura de teste de 9×9.

| Teste | Afirma |
|---|---|
| `chao` | Em 200 candidatos aceitos, de 4 seeds: ao menos 90% das colunas da base com terreno acima de Y 64, desnível até 6, piso acima de Y 40 |
| `centroLivre` | Nenhum aceito a menos de 64 blocos do centro, em 20 seeds |
| `raio` | `RadialSpreadPlacement` 600 a 1.200: em 10.000 chunks, `applyAdditionalChunkRestrictions` é verdadeiro só dentro da faixa |
| `idaEVolta` | Os dois codecs leem o que escrevem, sem perder campo |
| `umaVezSo` | Modelo com 1 baú e 1 mob em cada canto, sobre a divisa de 4 chunks: 4 baús e 4 mobs, na ordem direta e na inversa de chunks |
| `retoma` | Salvar o `StructureStart` em NBT com metade dos chunks prontos e ler de volta: blocos iguais aos de uma geração sem pausa |
| `fundacao` | Coluna sem chão sob o piso: preenchida até o relevo com `dream_stone` no Sonho e `insomnia_stone` no Pesadelo, por no máximo 12 blocos |

- [ ] **Step 3: Rodar e ver falhar.** Run: `./gradlew :fabric:runGameTest`. Expected: não compila, classes inexistentes.
- [ ] **Step 4: Implementar.**
  - `IslandSite`: bioma primeiro, por ser barato. Depois 4 cantos e centro, e só então a grade 5×5. Sai na primeira reprovação. Piso na mediana das alturas.
  - A posição vem do sorteio do contexto; variação e rotação também, e ficam salvas na peça.
  - Peça: ar acima do piso é aplicado pelo próprio modelo, com `setKnownShape(true)` e `setFinalizeEntities(true)`.
  - Python: escritor de NBT próprio, comprimido com `gzip`, sem dependência nova.
- [ ] **Step 5: Rodar e ver passar.** Expected: PASS, com os 182 testes anteriores verdes.
- [ ] **Step 6: Commit.** `feat: base das estruturas`

### Task 2: Gazebo dos Allays

**Files:**
- Create: `structure/gazebo.nbt`, dados de `allay_gazebo`, `loot_table/chests/allay_gazebo.json`
- Test: `GazeboGameTest.java`

**Interfaces:**
- Consumes: `somnium:island_template`, `StructureSite.build`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `vinte` | 20 geradas: 1 Sino, 1 baú com loot, 2 Allays com `isPersistenceRequired()`, em todas |
| `firme` | Nas 20: nenhum bloco do piso sobre o vazio, e a entrada tem 2 blocos livres à altura do chão em ao menos um lado |
| `sinoFunciona` | Tocar o Sino central: um Allay cria a corrente de ar |

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL, estrutura inexistente.
- [ ] **Step 3: Implementar.** 9×9 de `dream_*`: 8 colunas, telhado curvo em camadas com `light_strand` nas bordas, lanternas, Sino no centro. Bioma `cloudgrove`, 12 / 5, `sink` 1.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: gazebo dos allays`

### Task 3: Moinho de Vento Suspenso

**Files:**
- Create: `structure/windmill.nbt`, `entity/WindmillSails.java`, renderizador, modelo e textura das pás, dados e loot de `hanging_windmill`
- Modify: `SomniumEntities`, `SomniumClient`, `docs/ferramentas/{criaturas,estruturas}.py`
- Test: `WindmillGameTest.java`, `StructureClientTest.java`

**Interfaces:**
- Produces: `SomniumEntities.WINDMILL_SAILS: EntityType<WindmillSails>`
- Produces: `StructureClientTest`, em mundo com estruturas ligadas. As Tarefas 4 e 5 acrescentam provas a ele

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `vinte` | 20 geradas: 1 baú no topo, 1 `windmill_sails`, 24 de altura |
| `sobe` | Da porta ao baú há caminho andando e por escada, sem quebrar blocos |
| `pasIntocaveis` | Jogador e flecha atravessam. Dano, empurrão e pistão não mudam nada. `/kill` remove |
| `custo` | 40 pás carregadas: menos de 0,1 ms por tick |
| `gira` (cliente) | A 100 blocos, as pás aparecem, e duas fotos com 20 ticks de diferença não são iguais na área delas |

- [ ] **Step 2: Rodar e ver falhar.** Expected: não compila.
- [ ] **Step 3: Implementar.** 13×13×24: torre afunilada, pás de 9 blocos de raio, plataformas de `dense_cloud` em volta, varanda no topo. Rotação por animação do GeckoLib, uma volta a cada 200 ticks. `shouldRenderAtSqrDistance` até 160 blocos. Bioma `spectral_lavender_fields`, 20 / 8.
- [ ] **Step 4: Rodar e ver passar.** Run: `./gradlew :fabric:runGameTest :fabric:runClientGameTest`. Expected: PASS.
- [ ] **Step 5: Commit.** `feat: moinho de vento suspenso`

### Task 4: Mostrador Partido, sem chefe

**Files:**
- Create: `DialStructure`, `DialPiece`; blocos `dial_stone`, `weaver_altar`, `weaver_cocoon`; dados de `broken_dial`
- Modify: `SomniumBlocks`, `texturas.py`, tags `wither_immune` e `dragon_immune`
- Test: `DialGameTest.java`, `StructureClientTest.java`

**Interfaces:**
- Consumes: `Updraft.spawn(level, base, Updraft.PERMANENT)` como referência. Na geração, usar `level.addFreshEntityWithPassengers`
- Produces: `SomniumBlocks.DIAL_STONE`, `WEAVER_ALTAR`, `WEAVER_COCOON: Block`; tag de estrutura `#somnium:on_dial_maps`
- Produces: `DialPiece.center(): BlockPos`, no piso, Y 100. A Entrega 5 conta com ele

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `aneis` | 10 seeds: 3 arenas entre 1.250 e 2.850 blocos, nenhuma a menos de 1.230, 19 no total |
| `forma` | Piso de raio 18 em Y 100. 12 pilares no raio 15, de 4 a 7 de altura. Altar no centro e casulo 5 blocos acima |
| `livre` | Arena forçada no meio de uma ilha: nenhum bloco além dos dela no raio 28, de Y 101 a 148 |
| `indestrutivel` | Explosão de força 10, pistão, Wither e picareta não tiram nenhum bloco de piso, pilar, altar ou casulo. Bloco posto por jogador sai normalmente |
| `ilhas` | 6 de `dense_cloud`, 4×4, topo em Y 94, cada uma com 1 corrente permanente. Depois de salvar e recarregar: continuam 6 |
| `semHostis` | `getMobsAt(MONSTER)` vazio dentro da arena |
| `volta` (cliente) | De cada ilha, o jogador sobe pela corrente e fica em pé no piso, sem dano |

- [ ] **Step 2: Rodar e ver falhar.** Expected: não compila.
- [ ] **Step 3: Implementar.**
  - `concentric_rings`: `distance` 32, `spread` 3, `count` 19, preferência pelo Abismo, `locate_offset` `[8, 0, 8]`, os quatro biomas permitidos.
  - Centro no meio do chunk. Etapa `top_layer_modification`, depois das árvores, para o corte da vegetação ser limpo. Limpar de Y 90 a 148 antes de construir.
  - Ilhas com centro no raio 21: a corrente, de raio 1,5, fica fora do piso.
  - Piso com mostrador: 12 marcas acesas, ponteiros partidos e engrenagens, em variações de `dial_stone`.
  - `spawn_overrides`: `monster` vazio, `bounding_box: full`.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: arena do mostrador partido`

### Task 5: Observatório e mapa

**Files:**
- Create: `structure/observatory.nbt`, dados e loot de `forgotten_observatory`
- Modify: `structure_set` de `allay_gazebo` e `hanging_windmill`
- Test: `ObservatoryGameTest.java`, `StructureClientTest.java`

**Interfaces:**
- Consumes: `somnium:radial_spread`, `#somnium:on_dial_maps`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `faixa` | 10 seeds: ao menos 5 por mundo, todos entre 600 e 1.200 blocos |
| `metades` | De um lado `spectral_lavender`; do outro `insomnia_stone`. 1 baú |
| `mapa` (cliente) | O baú gera 1 mapa cujo marcador fica a até 16 blocos do centro de uma arena real, a mais próxima. Dois baús iguais: o mesmo marcador |
| `rapido` (cliente) | Primeira abertura num mundo novo: menos de 2 segundos |
| `localiza` (cliente) | `/locate` acha as cinco estruturas de distribuição aleatória e a arena, cada uma em menos de 5 segundos. A posição tem mesmo a estrutura |
| `reabre` (cliente) | Fechar o mundo com metade do Observatório carregada e reabrir: 1 baú, nenhuma parede faltando |

Escrever `localiza` com a lista de estruturas em um só lugar; Cripta e Torre entram nas Tarefas 6 e 7.

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL.
- [ ] **Step 3: Implementar.**
  - 17×17, cúpula aberta rachada ao meio, telescópio de `stone_gear`, estantes, `clock_hand`, Apanhador entre teias. 24 / 8, faixa de 600 a 1.200.
  - Dar ao Gazebo e ao Moinho `exclusion_zone` de 4 chunks com o Observatório. Só agora, porque o jogo não carrega referência a um conjunto que não existe.
  - Mapa: `filled_map` com `exploration_map` (`destination` `#somnium:on_dial_maps`, `skip_existing_chunks` falso, `decoration` `red_x`) e nome traduzido `filled_map.somnium.broken_dial`. Se a busca falhar, `filtered` descarta o item vazio, como em `shipwreck_map`.
  - Se `rapido` reprovar: reduzir `count` das arenas, não o alcance.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: observatorio esquecido e mapa da arena`

### Task 6: Cripta da Paralisia

**Files:**
- Create: `CryptLayout`, `CryptStructure`, `CryptPiece`, dados e loot de `paralysis_crypt`
- Test: `common/src/test/.../CryptLayoutTest.java`, `CryptGameTest.java`

**Interfaces:**
- Produces: `CryptLayout.generate(long seed): CryptLayout`, com `boolean isWall(int x, int z)` em 40×40, `Spot entrance()`, `List<Room> rooms()`, `List<Spot> mist()`, `List<Spot> sentinels()`, `List<Spot> crawlers()`; os tipos auxiliares são records dele

- [ ] **Step 1: Testes de lógica (JUnit), em 2.000 seeds.**

| Teste | Afirma |
|---|---|
| `alcancavel` | Toda célula livre se alcança da entrada andando |
| `salas` | 4 salas de 5×5, uma por quadrante, cada uma com uma só porta |
| `corredores` | Todo corredor tem 2 de largura |
| `quantidades` | 4 a 6 Sentinelas, 3 a 5 Rastejantes, nenhum a menos de 8 blocos da entrada |
| `repete` | Mesma seed, mesmo resultado |

- [ ] **Step 2: Testes no jogo.**

| Teste | Afirma |
|---|---|
| `vinte` | 20 geradas: 4 baús com loot, mobs nas quantidades do `CryptLayout`, todos persistentes e com espaço para ficar em pé |
| `percurso` | Nas 20: da superfície, um jogador chega aos 4 baús sem quebrar nem pular mais de 1 bloco |
| `naoVoltam` | Mobs mortos, chunk descarregado e recarregado: continuam 0. `getMobsAt(MONSTER)` vazio dentro |
| `lavanda` | Lavanda plantada no corredor: em 400 ticks nenhum Rastejante chega a menos de 8 blocos dela |

- [ ] **Step 3: Rodar e ver falhar.** Expected: não compila.
- [ ] **Step 4: Implementar.**
  - Malha de 13×13 células, 3 blocos cada. As salas ocupam 2×2 células e entram como folhas de uma busca em profundidade. Depois, abrir 10% das paredes entre corredores, para haver voltas. Nunca abrir parede de sala.
  - Interior de 3 de altura, piso 3 abaixo da superfície, teto 1 acima. Entrada central com escadaria.
  - `insomnia_bricks`, 30% do piso de `insomnia_stone` natural em manchas, `solid_mist` de lado a lado a cada 5 a 8 células, `paralysis_*` nas salas.
  - Bioma `paralysis_forest`, 28 / 10, `monster` vazio com `bounding_box: piece`.
- [ ] **Step 5: Rodar e ver passar.** Run: `./gradlew :common:test :fabric:runGameTest`. Expected: PASS.
- [ ] **Step 6: Commit.** `feat: cripta da paralisia`

### Task 7: Torre do Pêndulo Invertida

**Files:**
- Create: `structure/tower/*.nbt`, dados e loot (`inverted_tower_floor`, `inverted_tower_final`)
- Modify: `estruturas.py`, `IslandTemplatePiece` (poço de entrada)
- Test: `TowerGameTest.java`

**Interfaces:**
- Consumes: `IslandSite.findHanging`, `layers` com 5 andares e 2 variações

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `espaco` | 20 geradas: 48 blocos livres sob a ilha no centro e nos 4 cantos, espessura de 4 a 40, nenhum bloco de outra ilha dentro dela |
| `conteudo` | 5 andares de 9 blocos. 1 Espectro do 2º ao 5º. 2 a 4 Vexes no 3º e no 5º. 5 baús de andar e 1 final |
| `desceESobe` | Nas 20: há caminho andando e por escada da superfície ao baú final, **e de volta**, sem quebrar blocos |
| `areiaFica` | 200 ticks depois de gerada: toda Areia do Tempo no lugar, nenhum item no chão |
| `frequencia` | 5 seeds: ao menos 1 a cada 1.500×1.500 blocos de Abismo, em média |
| `variacoes` | Em 20 torres, as duas variações de cada andar aparecem |

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL.
- [ ] **Step 3: Implementar.**
  - 15×15, em `insomnia_bricks` e `stone_gear`, com pêndulo central e colunas de Areia presas ao teto. Boca do poço na superfície, com um arco que se veja de longe.
  - Poço de 3×3 com escada de mão pela espessura da ilha. O topo das paredes sobe até encostar na rocha, porque a base da ilha é irregular.
  - Furo de saída de cada andar no canto oposto ao da chegada, com escada e `dense_cloud` embaixo. Quem cai não se machuca e sobe pela escada.
  - Janelas estreitas: o Vex atravessa paredes, mas quem luta não pode ser empurrado para o vazio.
  - Bioma `broken_clock_abyss`, 32 / 12, `free_below` 48, `monster` vazio, `exclusion_zone` de 8 chunks com `broken_dial`.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: torre do pendulo invertida`

### Task 8: Loot e Vagalumes

**Files:**
- Modify: as 6 tabelas em `loot_table/chests/`, `tags/worldgen/structure/firefly_targets.json`
- Test: `ChestLootGameTest.java`, `StructureClientTest.java`

**Interfaces:**
- Consumes: todas as estruturas

- [ ] **Step 1: Escrever os testes.** Cada tabela é sorteada 40.000 vezes, com semente fixa. Com as 10.000 do roteiro, uma chance de 50% oscila 0,5 ponto e o teste falharia sozinho 1 vez em 20.

| Teste | Afirma, com até 1 ponto de diferença |
|---|---|
| `gazebo` | 2 a 5 Lã Onírica, 1 a 4 Ametista, 3 a 6 Frutas Brilhantes. Relógio 25% |
| `moinho` | 1 a 2 Poções de Queda Lenta, 1 a 3 Membranas de Phantom. Passo de Nuvem I 40% |
| `observatorio` | 1 a 3 livros comuns. O mapa fica de fora desta contagem: 40.000 buscas levariam minutos. A Tarefa 5 já o prova |
| `cripta` | 1 a 3 Cristais. Essência 50%. Livro 25%: Lucidez I ou Despertar I a III |
| `torre` | Andar: 1 a 2 Engrenagens, 0 a 2 Membranas Estelares, Âncora I a II 20%. Final: Ampulheta inteira 50%, Âncora I a III 100% |
| `soNosBaus` | Nenhum dos quatro encantamentos sai em mesa, aldeão ou loot do jogo |
| `vagalume` (cliente) | Jogador a 40 blocos do portal, com Relógio na mão secundária: o bando leva a um Gazebo ou Moinho a até 512 blocos. A pior busca leva menos de 100 ms |

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL nas chances, tag vazia.
- [ ] **Step 3: Implementar.** Só dados. Se `vagalume` passar de 100 ms, buscar uma estrutura por vez, alternando a cada busca.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: loot das estruturas e guia dos vagalumes`

### Task 9: Aceite

**Files:**
- Modify: `gradle.properties` (versão 0.4.0)
- Create: `docs/aceite-entrega-4.md`

- [ ] **Step 1: Suíte completa.** Run: `./gradlew clean build :common:test :fabric:runGameTest :fabric:runClientGameTest --continue`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 2: Servidor dedicado com dois clientes**, com o jar final e mundo novo. Expected:
  - Em 10 seeds, o mapa do primeiro Observatório leva a uma arena onde se consegue pisar.
  - Os dois veem as pás girar e as correntes da arena.
  - Um abre o baú do mapa enquanto o outro se move: o servidor não passa de 2 segundos parado.
  - Reiniciar no meio da Cripta: mobs mortos continuam mortos, baús abertos continuam vazios.
- [ ] **Step 3: Desempenho.** Voo reto de 3.000 blocos em Espectador: acima de 18 TPS. Comparar com a 0.3.0 no mesmo mundo. Aproveitar para medir o Bosque, que ganhou folhas e luzes na revisão de arte.
- [ ] **Step 4: Assets obrigatórios.** As 6 estruturas, texturas dos 3 blocos, modelo das pás. Uma foto de cada estrutura.
- [ ] **Step 5: Revisão independente**, correções com teste que falha antes, junção na `main` e tag `v0.4.0`.
- [ ] **Step 6: Partida em sobrevivência**, feita por uma pessoa, da Cripta à Torre e do Observatório à arena. Anotar mortes, tempo e o que não se entendeu. Ajustar os números antes da Entrega 5.

---

## O que esta entrega não faz

- Altar funcional, casulo vivo e o Tecelão: Entrega 5.
- Conquista por obter o mapa e sons próprios: Entrega 6.
- Impedir que uma Cripta nasça encostada numa arena: a zona de exclusão aceita um só vizinho. Estimativa de 2% por arena; nesse caso a arena corta a beira da Cripta.
