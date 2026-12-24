# Somnium, Entrega 9 (Estruturas): plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Oito lugares novos, dois por bioma, que nunca nascem um em cima do outro nem em cima dos atuais.

**Architecture:** Sete lugares são modelos `.nbt` gerados por `docs/ferramentas/estruturas.py` e colocados pelo tipo `somnium:island_template`, que já existe. O Labirinto é um tipo próprio: `MazeLayout` (código puro) desenha, `MazePiece` constrói. `RadialSpreadPlacement` ganha uma lista de conjuntos a evitar. A Sentinela ganha um disfarce de estátua.

**Tech Stack:** Java 25, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0+26.4.1, GeckoLib 5.6, JUnit 5, Fabric GameTest, Python 3.

**Spec:** `desenho-entrega-9.md` e `somnium-1.1-especificacao.md` (seções 6 e 8). Onde divergirem, vale o desenho.

## Global Constraints

- `common/` nunca importa `net.fabricmc` nem `net.neoforged`.
- Todo texto visível vem de chave de tradução, em `pt_br` e `en_us`.
- Nenhum ID existente é removido ou renomeado. Os seis `structure_set` atuais não mudam.
- Trabalhar em `C:\dev\somnium`, no ramo `entrega-9`, **sem criar outra pasta** (pedido do dono). Não tocar em `fabric\runs\client`. Nada vai para a `main` sem o aval dele.
- Durante a tarefa, rodar só a classe nova: `JAVA_TOOL_OPTIONS="-Dfabric-api.gametest.filter=somnium-test:<classe>*" ./gradlew :fabric:runGameTest`. A suíte completa (`./gradlew build :fabric:runGameTest`) roda antes de cada commit. Um Minecraft por vez.
- Classe de GameTest nova entra em `fabric/src/gametest/resources/fabric.mod.json`.
- Médias têm `spawn_overrides` de monstro vazio, com `bounding_box: piece`, como a Cripta. Pequenas, não.
- Publicar é ato do dono do projeto.

## Review Focus

1. Labirinto cortado pela divisa de chunks, ou metade gerada numa sessão e metade em outra: as paredes casam. (Tarefa 5)
2. Estátua empurrada, queimada, explodida, presa por coleira ou montada: não sai do lugar nem some; salva e recarregada, continua estátua. (Tarefa 2)
3. Sentinela verdadeira no Círculo com dois jogadores, um olhando e outro de costas a 5 blocos: não acorda enquanto alguém a olha. (Tarefa 2)
4. Olhos do Quarto em qualquer um dos quatro giros: presos ao tronco, sem cair no primeiro tick. (Tarefa 4)
5. Terreno mais alto que o piso, com árvore no meio: nenhum bloco de terra ou tronco fecha o corredor do Labirinto ou o interior do Quarto e da Oficina. (Tarefas 4 e 5)

## Decisões deste plano, para conferir

| Decisão | Motivo |
|---|---|
| A lista de conjuntos a evitar entra em `RadialSpreadPlacement`, e `min_radius` e `max_radius` ficam opcionais | Já é a nossa variação do sorteio do jogo, e as pequenas do Sonho precisam do raio mínimo |
| Afastamento em chunks: Observatório 4, Mostrador 6, Cripta 5, Torre 4, Gazebo 3, Moinho 3, médias 4, pequena do Sonho 3 | Cada lugar pode andar 16 blocos a partir do sorteio. Fora do afastamento, sobram pelo menos 32 blocos entre os centros, e a maior soma de metades é 21; com a Cripta, 64 e 33 |
| Ordem de prioridade: atuais, médias do Sonho, médias do Pesadelo, pequenas do Sonho, pequenas do Pesadelo. Cada um evita só os anteriores | Uma lista em círculo travaria o jogo |
| O disfarce é um campo da própria Sentinela, e não outra criatura | Mesmo modelo, mesma pose, mesmo nome: nada denuncia a verdadeira |
| Paredes do Labirinto com `persistent=true` | Senão as folhas longe de tronco caem |

## Fatos conferidos na 26.4.1

| Assunto | Fato |
|---|---|
| Sorteio | `isStructureChunk` chama `isPlacementChunk`, depois `applyAdditionalChunkRestrictions` e, por último, `applyInteractionsWithOtherStructures`, que é público. O jogo aceita uma só `ExclusionZone`; o registro e o codec dela são públicos |
| `/locate` e mapas | Só conhecem os tipos do jogo e suas subclasses. `RadialSpreadPlacement` já é subclasse |
| Conjunto com duas estruturas | O jogo sorteia uma; se ela não serve ali (bioma ou chão), tenta a outra |
| Entidade do modelo | Passa por `finalizeSpawn` com motivo `STRUCTURE` e gira junto. O Insone do rebanho só nasce com `CHUNK_GENERATION`: o Cercado não ganha um segundo |
| Olho da Casca | Sem o campo `Face`, procura tronco encostado no primeiro tick e se prende. O campo não gira com o modelo: não gravar |
| Pacífico | `Mob.checkDespawn` descarta o tipo marcado `notInPeaceful` |
| Teste | `StructureSite.region` dá um anel por estrutura, e a busca vai até 6.400 blocos |
| Lugares que servem | Bosque 5×5 92%, 15×15 74%; Campos 9×9 87%, 25×25 58%; Floresta 11×11 81%, 13×13 77%; Abismo 7×7 68%, 17×17 45% |

## Arquivos

| Arquivo | Papel |
|---|---|
| `common/.../worldgen/structure/RadialSpreadPlacement.java` | + campo `avoid` |
| `common/.../worldgen/structure/MazeLayout.java`, `MazePiece.java`, `MazeStructure.java` | Labirinto |
| `common/.../worldgen/structure/SomniumStructures.java` | Registro do Labirinto |
| `common/.../entity/ParalysisSentinel.java` | Disfarce |
| `docs/ferramentas/estruturas.py` | Sete modelos (o Círculo, seis vezes) |
| `data/somnium/worldgen/structure/*.json` (8), `structure_set/*.json` (4), `loot_table/chests/*.json` (8) | Dados |
| `data/somnium/tags/worldgen/structure/firefly_targets.json` | + `cloud_nursery`, `lavender_maze` |
| `fabric/src/gametest/.../StructureSite.java` | Anéis novos, busca até 800 chunks |
| Testes novos | `SpacingGameTest`, `StatueGameTest`, `SmallPlacesGameTest`, `MediumPlacesGameTest`, `MazeGameTest`; `MazeLayoutTest` (JUnit) |

---

### Task 1: um conjunto que evita vários

**Files:** Modify `RadialSpreadPlacement.java`; Test `SpacingGameTest.java`.

**Interfaces:** Produces: JSON `"type": "somnium:radial_spread"` com `min_radius` (padrão 0), `max_radius` (padrão 1.000.000) e `avoid` (padrão `[]`), lista de `{"other_set", "chunk_count"}`, no codec do próprio jogo. Construtor: `RadialSpreadPlacement(Vec3i, FrequencyReductionMethod, float, int salt, Optional<ExclusionZone>, int spacing, int separation, int minRadius, int maxRadius, List<ExclusionZone> avoid)`.

- [ ] Teste `evitaTodos`: estado com `ChunkGeneratorStructureState.createForNormal` na semente 5; colocação 6/2 que evita `allay_gazebo` e `hanging_windmill` por 3. Em ±200 chunks, nenhum chunk aceito tem chunk de um dos dois a 3 ou menos, e sobram mais de 100 aceitos. Teste `semLista`: um JSON sem `avoid` nem raios carrega, e o do Observatório continua com os mesmos chunks aceitos.
- [ ] Rodar `spacing_game_test`: falha de compilação (construtor).
- [ ] Implementar com `@Override applyInteractionsWithOtherStructures`: `super` e nenhum `state.hasStructureChunkInRange(zone.otherSet(), x, z, zone.chunkCount())`. Ajustar `StructureBaseGameTest.radial()`.
- [ ] Rodar `spacing_game_test` e `structure_base_game_test`: passam. Commit `feat: conjunto de estruturas que evita varios outros`.

### Task 2: a Sentinela disfarçada

**Files:** Modify `ParalysisSentinel.java`; Test `StatueGameTest.java`.

**Interfaces:** Produces: `enum Guise { NONE, WAITING, STATUE }`, `Guise guise()`, `void setGuise(Guise)`; NBT `Guise` (`"waiting"`, `"statue"`; ausente = nenhum); `WAKE_RADIUS = 5`.

Regras: com disfarce, `isImmobile()` é verdadeiro, `FROZEN` fica ligado (pose de estátua), não escolhe alvo, não faz som ambiente e não é empurrada.
- `STATUE`: imune a tudo que não ignora invulnerabilidade; ignora `checkDespawn`; não aceita coleira nem montaria.
- `WAITING`: vira `NONE` quando um jogador em sobrevivência está a até 5 blocos **e** ninguém a olha há mais de 3 ticks (`GRACE`), ou quando recebe dano, que vale. Ao acordar, esse jogador vira o alvo.

- [ ] Testes: `estatuaNaoSofre` (flecha, fogo, explosão e espada de Vigília: vida cheia, mesma posição, nenhum item no chão), `estatuaFicaNoPacifico`, `estatuaRecarrega` (salva, carrega, segue `STATUE`), `verdadeiraEspera` (jogador de costas a 6 blocos por 60 ticks: parada), `verdadeiraAcorda` (de costas a 4: alvo é ele em até 10 ticks), `vistaNaoAcorda` (dois jogadores a 4, um olhando: parada por 60 ticks), `golpeAcorda` (dano aplicado e `NONE`).
- [ ] Rodar `statue_game_test`: falha de compilação.
- [ ] Implementar. Rodar de novo com `sentinel_game_test`: passam. Commit `feat: estatuas de Sentinela, inertes ou a espera`.

### Task 3: as quatro pequenas

**Files:** `estruturas.py`; estruturas, conjuntos e baús de `forgotten_bed`, `empty_pen`, `statue_circle`, `fallen_hand`; traduções; `StructureSite.java`; Test `SmallPlacesGameTest.java`, `ChestLootGameTest.java`.

**Interfaces:** Produces: em `Model`, `barrel(x, y, z, loot, facing='up')`; modelos `forgotten_bed` (5×5), `empty_pen` (9×9), `statue_circle_1` a `_6` (11×11), `fallen_hand` (7×7); conjuntos `dream_small` e `nightmare_small`, tipo `somnium:radial_spread`, `spacing` 11, `separation` 4, sais 1864210 e 1864212, pesos iguais; `dream_small` com `min_radius` 240.

| Modelo | Forma obrigatória | Entidades |
|---|---|---|
| `forgotten_bed` | Cama de casal: duas camas do jogo lado a lado, com a coberta de lã caída no chão; criado-mudo que é o barril, abajur: cerca com lanterna | nenhuma |
| `empty_pen` | Cerca onírica no contorno, portão **aberto** ao sul, capim e um barril no canto | 3 `mist_ram`, 1 `sleepless_ram` |
| `statue_circle_N` | Seis posições em círculo de raio 4, viradas para o baú do centro; a N-ésima é a verdadeira | 5 `paralysis_sentinel` `statue`, 1 `waiting` |
| `fallen_hand` | Ponteiro inclinado, de 14 a 16 blocos de altura, ponta cravada, engrenagem no eixo; barril na base | nenhuma |

Baús, exatamente como na 6.1 da especificação: `forgotten_bed` (Lunarita Bruta 1–3, Teia do jogo (`minecraft:cobweb`) 1–2, Relógio 20%, bilhete sempre), `empty_pen` (Lã Onírica 2–5, tesoura com 20% a 60% da durabilidade, Lunarita Bruta 1–2), `statue_circle` (Umbrita Bruta 1–3, 1 Essência, Despertar I–II 25%), `fallen_hand` (Umbrita Bruta 1–3, Areia do Tempo 1–3).

Bilhete: `minecraft:paper` com nome `item.somnium.crumpled_note` e linhas `item.somnium.crumpled_note.1` e `.2`. Em português: "Bilhete amassado", "Eles andam dormindo. Não os acorde.", "Vista a prata daqui e será um deles."

- [ ] Testes em `ChestLootGameTest`: um método por baú, com `only`, `amount` e `chance`. Em `SmallPlacesGameTest`: por lugar, 4 construídos; recipiente com a tabela certa; dá para chegar nele andando (`walk` e `reaches`); entidades na conta certa e persistentes; `statue_circle`: 1 `WAITING` e 5 `STATUE`, todas viradas para o baú (erro de até 25°), e em 60 sorteios as seis posições saem.
- [ ] Em `StructureSite`: anéis de 400 blocos a partir de 5.200 para os oito IDs novos, e busca até `800 / step`.
- [ ] Rodar: falha com "Missing element" das estruturas.
- [ ] Desenhar os modelos, rodar `python docs/ferramentas/estruturas.py` (os modelos antigos devem sair idênticos: `git status` não os lista) e escrever os dados.
- [ ] Rodar as duas classes: passam. Commit `feat: Cama Esquecida, Cercado Vazio, Circulo de Estatuas e Ponteiro Caido`.

### Task 4: Berçário, Quarto e Oficina

**Files:** `estruturas.py`; estruturas e baús de `cloud_nursery`, `locked_room`, `watchmaker_workshop`; conjuntos `dream_medium` (só o Berçário, por enquanto) e `nightmare_medium` (22 e 8, sais 1864211 e 1864213); `cloud_nursery` na tag dos Vagalumes; Test `MediumPlacesGameTest.java`, `ChestLootGameTest.java`.

| Modelo | Forma obrigatória | Entidades |
|---|---|---|
| `cloud_nursery` 15×15 | Troncos ou arcos que seguram 4 a 6 berços de Nuvem Densa por Fios de Luz, em alturas crescentes; um Sino do jogo; baú no mais alto, alcançável por saltos de 1 bloco | 3 `cloud_allay` |
| `locked_room` 13×13 | Paredes e teto fechados, papel de parede claro, brinquedos de lã, cama gigante (vão de 1 bloco embaixo); dois troncos paralisados encostados por fora; sem porta | 2 `bark_eye` colados aos troncos, sem `Face`; 1 `crawling_phantom` no vão da cama |
| `watchmaker_workshop` 17×17 | Porta larga ao sul, bancadas, engrenagens, prateleiras; paredes com mostradores de madeira | 3 `cuckoo` em bases livres, com 2 blocos livres em volta |

Baús: `cloud_nursery` (Lã Onírica 2–4, Lingote de Lunarita 1–3, Passo de Nuvem I 30%), `locked_room` (Lingote de Umbrita 2–4, Cristal de Vigília 1–2, Lucidez I–II 30%), `watchmaker_workshop` (Engrenagem Espectral 1–3, Lingote de Umbrita 1–3, Membrana Estelar 1–2, Âncora Temporal I 30%).

- [ ] Testes: baús como na Tarefa 3. `bercario`: 3 Allays persistentes, o baú se alcança andando e pulando. `quarto`: do lado de fora **não** se alcança o baú; de dentro, sim; nos 4 giros, 40 ticks depois, os 2 Olhos continuam vivos e encostados em `paralysis_log`; o Rastejante está dentro. `oficina`: 3 Cucos com espaço para o pássaro; baú alcançável pela porta. `interiorLivre`: com o piso 6 blocos abaixo do relevo e um tronco no meio, nenhuma terra ou tronco natural sobra dentro. `semHostis`: `spawn_overrides` de monstro vazio em todas as médias; o Labirinto entra na lista na Tarefa 5.
- [ ] Rodar: falham por falta dos dados. Implementar. Rodar: passam.
- [ ] Commit `feat: Bercario de Nuvens, Quarto Trancado e Oficina do Relojoeiro`.

### Task 5: o Labirinto

**Files:** Create `MazeLayout.java`, `MazePiece.java`, `MazeStructure.java`; Modify `SomniumStructures.java`; dados de `lavender_maze`, que entra em `dream_medium` e na tag dos Vagalumes; Test `common/src/test/.../worldgen/MazeLayoutTest.java`, `MazeGameTest.java`.

**Interfaces:** Produces: `MazeLayout.generate(long seed)`, `boolean isWall(int x, int z)`, `SIZE = 25`, `CENTER = 12`; entrada em `(1, 24)`, lado sul. Corredor de 1 bloco, células nos ímpares, busca em profundidade com `java.util.Random(seed)`, praça de 3×3 no centro.

- [ ] `MazeLayoutTest`: em 1.000 sementes, o centro se alcança da entrada; toda célula ímpar se alcança; a borda é fechada, menos a entrada; mesma semente, mesmo desenho; mais de 900 desenhos diferentes.
- [ ] Rodar `./gradlew :common:test --tests '*MazeLayoutTest'`: falha de compilação. Implementar `MazeLayout`. Passa.
- [ ] `MazeGameTest`: `alcanca` (3 construídos, chunk a chunk, `walk` da entrada chega ao baú), `paredes` (folhas `persistent=true`, 3 de altura, nada andável em cima a partir de dentro), `retoma` (2 chunks, salva, recarrega, mais 2: igual ao inteiro), `relevoAlto` (6 blocos de terra acima do piso: corredor livre), `lavanda` (no chão, sem fechar passagem).
- [ ] `MazePiece` guarda a semente e o piso, e usa `IslandTemplatePiece.support` para a fundação. Piso de Grama Onírica. Baú: Lingote de Lunarita 2–4, 1 Queda Lenta, Lucidez I 40%.
- [ ] Rodar as duas classes e a de baús: passam. Commit `feat: Labirinto de Lavanda`.

### Task 6: frequência e sobreposição

**Files:** os 4 `structure_set`; Test `SpacingGameTest.java`.

- [ ] Preencher `avoid` pela tabela de decisões.
- [ ] Teste `semSobrepor`: 2 mundos (sementes 11 e 22), até 2.000 blocos: gera o começo de todas as estruturas dos 10 conjuntos e compara as caixas no plano; nenhuma se cruza quando uma delas é nova. Teste `centroCalmo`: nenhum `empty_pen` a menos de 200 blocos do centro em 6 mundos.
- [ ] Medir fora da suíte, em 6 mundos (11, 22, 33, 44, 55, 66), 100 pontos cada: medianas até 200, 200, 400 e 400, e zero sobreposições. Se passar da meta, baixar `spacing` em 1 e medir de novo.
- [ ] Medir o custo: tempo para gerar 400 chunks novos, antes e depois, diferença de até 10%.
- [ ] Commit `feat: frequencia das estruturas novas`.

### Task 7: textos, versão e aceite

- [ ] Versão `1.1.0-alpha.4`; `CHANGELOG.md` com "só em áreas novas"; README com os oito lugares; `docs/pagina-do-mod.md` e `docs/guia-de-partida.md`.
- [ ] Uma foto de cada lugar pelo `StructureClientTest`, olhada uma a uma; o que estiver feio volta para o modelo. As melhores vão para o README.
- [ ] Suíte completa e testes de tela.
- [ ] Mundo da alpha.3 aberto na alpha.4: tudo igual, e os lugares só em área nova.
- [ ] `docs/aceite-entrega-9.md` com todas as medições; documentos copiados para a pasta do usuário.
- [ ] Revisão independente do ramo inteiro. Corrigir o que for importante e rodar tudo de novo.
