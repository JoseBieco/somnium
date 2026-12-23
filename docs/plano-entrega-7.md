# Somnium, Entrega 7 (Minérios e equipamento): plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Dois minérios novos, Lunarita e Umbrita, dão o primeiro equipamento do Plano, forte no bioma oposto e base para forjar Vigília.

**Architecture:** Uma classe nova, `OreGear`, guarda os itens de um minério e as três regras de força (dano, proteção, mineração). Ela entra nos ganchos que `WakefulnessItems` já usa. Receitas, modelos, loot e tags dos 30 IDs saem de um gerador em Python, como as texturas.

**Tech Stack:** Java 25, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0+26.4.1, GeckoLib 5.6, JUnit 5, Fabric GameTest, Python 3 com Pillow.

**Spec:** `desenho-entrega-7.md` e `somnium-1.1-especificacao.md` (seções 2, 3, 7, 8 e 9). Onde divergirem, vale o desenho.

## Global Constraints

- `common/` nunca importa `net.fabricmc` nem `net.neoforged`.
- Todo texto visível vem de chave de tradução, em `pt_br` e `en_us`. Linha de descrição: até 56 caracteres.
- Nunca copiar nem recolorir textura do jogo.
- Nenhum ID existente é removido ou renomeado.
- Fora do Plano da Insônia, os itens novos não têm efeito nenhum.
- Trabalhar na branch `entrega-7`, numa worktree em `C:\dev\somnium-entrega-7`. O checkout `C:\dev\somnium` tem mudanças da Sentinela em andamento: não tocar nele nem em `fabric/runs/client`.
- Durante a tarefa, rodar só a classe nova: `JAVA_TOOL_OPTIONS="-Dfabric-api.gametest.filter=somnium-test:<classe>*" ./gradlew :fabric:runGameTest`. A suíte completa (`./gradlew build :common:test :fabric:runGameTest`) roda antes de cada commit. Um Minecraft por vez.
- Toda classe de GameTest nova entra em `fabric/src/gametest/resources/fabric.mod.json`.
- Publicar é ato do dono do projeto.

## Review Focus

1. Golpe de **lança**: o jogo não consulta o bônus do item nesse golpe. O +2 e o +3 precisam valer mesmo assim. (Tarefas 3 e 4)
2. Trocar de ferramenta, morrer ou sair do servidor no bioma oposto: nenhum bônus de velocidade fica preso. (Tarefa 3)
3. Vigília com Despertar depois de o bônus cair: não pode ficar mais fraca que Diamante com Despertar. (Tarefa 5)
4. Armadura misturada (Lunarita, Umbrita e Vigília): cada peça vale só pelo que é, e as reduções se combinam. (Tarefas 3 e 4)
5. Peça de Vigília feita na `1.0.0-rc.3`, encantada e gasta: abre igual. (Tarefa 7)

## Decisões deste plano, para conferir

| Decisão | Motivo |
|---|---|
| Machado 9 de dano e velocidade 1,0; picareta, pá e enxada com os números do jogo para esta faixa | A especificação só fixa a espada (6,5). Ferro e Diamante têm os dois 9 no machado |
| Lança a meio caminho entre as de Ferro e Diamante; a de Vigília com os números da de Diamante | A especificação não dá números para ela |
| Machado e lança de Vigília têm só o +3. Impedir de atravessar paredes continua exclusivo da espada | É o que a especificação descreve |
| A queda "após a Inversão" é a primeira dentro de 140 ticks do golpe | Subida de 40 ticks, queda de uns 30 e folga para quem está no alto |
| A luta forte (Afiação V, Força II, Poder V) já dura 2,6 min com Diamante e fica fora da meta de 4 min | A especificação só cobra Vigília **sem encantamento**. O número sai no relatório |

## Fatos conferidos na 26.4.1

| Assunto | Fato |
|---|---|
| Machado, pá e enxada | Não há mais `AxeItem`, `ShovelItem` nem `HoeItem`: tudo é `Item` com `Properties.axe/shovel/hoe(ToolMaterial, dano, velocidade)` |
| Lança | `Properties.spear(ToolMaterial, 9 floats)`. Ferro: 0,95 · 0,95 · 0,6 · 2,5 · 11 · 6,75 · 5,1 · 11,25 · 4,6. Diamante: 1,05 · 1,075 · 0,5 · 3 · 10 · 6,5 · 5,1 · 10 · 4,6 |
| Dano da lança | `Player.stabAttack` não chama `Item.getAttackDamageBonus`; só `Player.attack` chama. O golpe termina em `Entity.hurtOrSimulate(source, dano)` |
| Modelo da lança | Dois: ícone 16×16 e `_in_hand` 32×32 com pai `minecraft:item/spear_in_hand`. O arquivo em `items/` escolhe por `display_context` e leva `swap_animation_scale` 1,95 |
| Ferraria | `base` é um `Ingredient`: aceita lista de itens. Uma receita serve às duas bases e o ID não muda |
| `getDamageAfterArmorAbsorb` | Roda para todo dano, inclusive queda. É onde o Peitoral já atua |
| Clone do Tecelão | É outro tipo de entidade (`WEAVER_CLONE`). O cliente já sabe qual é o verdadeiro, sem pacote novo |
| Ordem de geração | O sorteio de cada minério depende da posição na lista. Umbrita **depois** de Vigília mantém os veios de Vigília onde estão |
| Distância do Pesadelo | Não existe a menos de 600 blocos do centro. Lá é sempre Sonho |

## Arquivos

| Arquivo | Papel |
|---|---|
| `common/.../item/OreGear.java` (novo) | Itens de um minério e as regras de força |
| `common/.../mixin/PlayerMixin.java` (novo) | Leva o bônus do item ao golpe de lança |
| `common/.../item/WakefulnessItems.java` | Quatro peças, efeitos contra o Tecelão |
| `common/.../boss/{NightmareWeaver,TemporalWeb}.java`, `boss/attack/Inversion.java` | Bônus separado, calças, botas |
| `common/.../client/LucidityOutline.java` | Contorno do verdadeiro |
| `common/.../registry/{SomniumBlocks,SomniumItems}.java`, `Somnium.java` | Registro e tag do Sonho |
| `docs/ferramentas/minerios.py` (novo) | Gera os JSON dos dois minérios |
| `docs/ferramentas/texturas.py` | Texturas novas |
| `fabric/src/gametest/.../{OreGearGameTest,OreGenGameTest}.java` (novos) | Testes |

---

### Task 1: Blocos, materiais e fundição (7.1)

**Files:**
- Create: `common/.../item/OreGear.java`, `docs/ferramentas/minerios.py`, `data/somnium/tags/worldgen/biome/dream.json`, `OreGearGameTest.java`
- Modify: `Somnium.java`, `SomniumBlocks.java`, `SomniumItems.java`, `texturas.py`, `lang/{pt_br,en_us}.json`, tags `blocks_motion_no_leaves`, `mineable/pickaxe`, `needs_stone_tool` (nova), `needs_iron_tool`

**Interfaces:**
- Produces: `Somnium.DREAM` (`TagKey<Biome>`, `#somnium:dream` = `cloudgrove`, `spectral_lavender_fields`); `SomniumBlocks.{LUNARITE,UMBRITE}_ORE`, `RAW_{LUNARITE,UMBRITE}_BLOCK`, `{LUNARITE,UMBRITE}_BLOCK`; `OreGear.LUNARITE`, `OreGear.UMBRITE` com campos públicos `raw`, `ingot`; `OreGear.register(Registrar)`.

- [ ] **Step 1: Criar a worktree.** `git -C /c/dev/somnium worktree add /c/dev/somnium-entrega-7 -b entrega-7 main`. Copiar para `docs/` este plano, o desenho e a especificação 1.1. Rodar a suíte completa uma vez: tudo aprovado antes de começar.
- [ ] **Step 2: Escrever os testes em `OreGearGameTest`**

| Teste | Asserção |
|---|---|
| `mineracao` | Lunarita: picareta de madeira 0 itens, de pedra 1 `raw_lunarite`. Umbrita: de pedra 0, de ferro 1 `raw_umbrite`. Toque Suave: o próprio minério. Fortuna III em 200 quebras: média entre 1,8 e 2,6 |
| `fundicao` | `raw_X` e `X_ore`, na fornalha (200 ticks) e no alto-forno (100), dão 1 `X_ingot` com 0,7 de XP |
| `blocosDeMetal` | 9 lingotes ↔ 1 `X_block`; 9 brutos ↔ 1 `raw_X_block`, ida e volta |

- [ ] **Step 3: Rodar com o filtro da classe.** Falha: classe não compila.
- [ ] **Step 4: Registrar.** Minérios com a força de `WAKEFULNESS_ORE` (3, 3) e **sem XP**, como o Ferro; `DREAM_STONE` e `insomnia()` dão a cor. Blocos de metal: 5, 6, som de metal; brutos: 5, 6, som de pedra. Os seis em `mineable/pickaxe` e em `blocks_motion_no_leaves`; os três de Lunarita em `needs_stone_tool`, os três de Umbrita em `needs_iron_tool`.
- [ ] **Step 5: `minerios.py`** escreve, para cada minério: `blockstates`, `models`, `items`, loot (formato de `wakefulness_ore.json`), as 18 receitas (4 de armadura, 6 de ferramenta, bloco e volta, bruto e volta, 4 de fornalha) e uma `advancement/recipes` por receita, desbloqueada por `raw_X` ou `X_ingot`. Desenhos do jogo: 24 lingotes na armadura, 12 nas ferramentas. Rodar duas vezes não muda nada (`git status` limpo). As receitas de ferramenta e armadura entram na Tarefa 2, quando os itens existem.
- [ ] **Step 6: Texturas e nomes.** `ore`, `block`, `raw_block`, `raw`, `ingot` por minério, com paletas `LUNARITE` (prata azulada) e `UMBRITE` (roxo-negro, veios vermelhos).

| ID | pt_br | en_us |
|---|---|---|
| `X_ore` | Minério de Lunarita / de Umbrita | Lunarite Ore / Umbrite Ore |
| `raw_X`, `raw_X_block` | Lunarita Bruta, Bloco de Lunarita Bruta | Raw Lunarite, Block of Raw Lunarite |
| `X_ingot`, `X_block` | Lingote de Lunarita, Bloco de Lunarita | Lunarite Ingot, Block of Lunarite |

- [ ] **Step 7: Rodar a classe e a suíte completa.** Tudo aprovado.
- [ ] **Step 8: Commit** `feat: blocos e materiais de lunarita e umbrita`

---

### Task 2: Ferramentas, armaduras e geração (7.2 e 7.3)

**Files:**
- Modify: `OreGear.java`, `minerios.py`, `texturas.py`, `lang/*`, tags de item (`swords`, `pickaxes`, `head_armor`, `chest_armor`, `leg_armor`, `foot_armor`, `cluster_max_harvestables`; novas: `axes`, `shovels`, `hoes`, `spears`), `ProgressionGameTest.java`, `NightmareBlocksGameTest.java`, `NightmareGenGameTest.java`, os 4 biomas
- Create: `worldgen/{feature,placed_feature}/{lunarite,umbrite}_ore.json`, `tags/item/repairs_{lunarite,umbrite}.json`, `equipment/{lunarite,umbrite}.json`, `OreGenGameTest.java`

**Interfaces:**
- Consumes: `OreGear.LUNARITE/UMBRITE`, blocos da Tarefa 1.
- Produces: campos públicos `Item sword, pickaxe, axe, shovel, hoe, spear, helmet, chestplate, leggings, boots`; `int OreGear.pieces(LivingEntity)` (0 a 4 peças de armadura vestidas; a trégua da Entrega 8 usa).

- [ ] **Step 1: Testes de item em `OreGearGameTest`**

| Teste | Asserção, igual para os dois |
|---|---|
| `numeros` | Dano: espada 6,5, machado 9. Durabilidade 750. Defesa 3, 7, 5, 2; resistência 1 por peça. Durabilidade da armadura: elmo 264, peitoral 384, calças 360, botas 312 |
| `mineraComoFerro` | `isCorrectToolForDrops`: sim em Minério de Diamante, não em Obsidiana nem Detritos Ancestrais. Velocidade em Pedra: 7 |
| `encantaEConserta` | `getEnchantable()`: 14 nas ferramentas, 12 na armadura. Cada uma aceita ao menos um encantamento da sua categoria (Afiação, Eficiência, Proteção, Investida na lança). Conserta com o próprio lingote; recusa o do outro e Diamante |
| `receitas` | As 10 receitas saem com os desenhos do jogo |

- [ ] **Step 2: Testes de geração em `OreGenGameTest`**, com `NightmareBlocksGameTest.chunks` e `count`

| Teste | Asserção |
|---|---|
| `lunarita` | 200 chunks de `cloudgrove` e 200 de `spectral_lavender_fields`: média de 8 a 14 em cada bioma. 50 de Pesadelo: 0 |
| `umbrita` | 200 chunks de `paralysis_forest` e 200 de `broken_clock_abyss`: média de 8 a 14 em cada. 50 de Sonho: 0 |
| `vigiliaNaoCai` | Nos mesmos 400 chunks de Pesadelo: média de 2 a 5 em cada bioma |
| `tamanho` | Nenhum veio isolado, gerado num cubo de pedra maciço em 500 sementes, passa de 6 |

  Imprimir as médias com o prefixo `MINERIO`. Cada teste gera só os seus chunks.

- [ ] **Step 3: Rodar.** Falham por falta dos itens e dos arquivos.
- [ ] **Step 4: Itens.** `ToolMaterial(INCORRECT_FOR_IRON_TOOL, 750, 7, 2.5F, 14, reparo)`; `ArmorMaterial(24, {2, 5, 7, 3 de botas a elmo}, 12, ARMOR_EQUIP_IRON, 1, 0, reparo, asset)`. Espada (3, −2,4), picareta (1, −2,8), machado (5,5, −3), pá (1,5, −3), enxada (−2,5, −0,5), lança (1 · 1,0125 · 0,55 · 2,75 · 10,5 · 6,625 · 5,1 · 10,625 · 4,6).
- [ ] **Step 5: Geração.** Formato de `wakefulness_ore.json`: `size` 6, alvo `dream_stone` ou `insomnia_stone`, altura 70 a 170, filtro de bioma. Etapa 6 da lista `features`; Umbrita **depois** de `wakefulness_ore`. Começar com `count` 20 e ajustar só ele até bater no alvo. Se os dois biomas de um minério não couberem no mesmo `count`, criar um `placed_feature` por bioma. Se `tamanho` falhar, baixar `size`.
- [ ] **Step 6: Assets.** Ícones e modelos vestidos com desenho próprio, não a Vigília recolorida: Lunarita lisa, com meia-lua na testa; Umbrita angulosa, com veios vermelhos. Lança com as duas texturas e o arquivo de `items/` no formato da tabela de fatos.
- [ ] **Step 7: Nomes.** Espada, Picareta, Machado, Pá, Enxada, Lança, Elmo, Peitoral, Calças, Botas "de Lunarita" / "de Umbrita". Em inglês, `Lunarite Sword` etc.
- [ ] **Step 8: Testes antigos.** `sonhoLimpo` passa a cobrar 0 de Umbrita. `ProgressionGameTest`: depois do Sonho, `need(helper, "primeiro equipamento", ...)` com as 10 peças de Lunarita; depois do Pesadelo, com as 10 de Umbrita.
- [ ] **Step 9: Suíte completa.** Aprovada.
- [ ] **Step 10: Commit** `feat: equipamento e veios de lunarita e umbrita`

---

### Task 3: Força no bioma oposto (7.4)

**Files:**
- Create: `common/.../mixin/PlayerMixin.java` (e em `somnium.mixins.json`)
- Modify: `OreGear.java`, `LivingEntityMixin.java`, `ServerPlayerMixin.java`, `NightmareArena.java`, `lang/*`, `TranslationsTest.java`

**Interfaces:**
- Consumes: `Somnium.DREAM`, `Somnium.NIGHTMARE`, `WakefulnessItems.ONEIRIC`, `NO_FLAT_BONUS`.
- Produces: `boolean OreGear.isStrongAt(Level, BlockPos)`; `static float OreGear.protect(LivingEntity, DamageSource, float)`; `static void OreGear.tick(ServerPlayer)`; `static NightmareArena NightmareArena.openIn(GameTestHelper, int slot, TagKey<Biome>)`.

- [ ] **Step 1: `NightmareArena.openIn`.** Sonho: piso em y 200, em 8 pontos de um círculo de raio 424 em volta do centro, `slot` de 0 a 7. Cada teste usa um só dele: rodam ao mesmo tempo. Pesadelo: a partir de (`slot` × 640, −6000), o ponto mais próximo com `findClosestBiome3d`. Afirma que o bioma do centro está na tag.
- [ ] **Step 2: Testes em `OreGearGameTest`**

| Teste | Asserção |
|---|---|
| `espadaNoBioma` | Lunarita: Phantom 6,5 no Sonho e 8,5 no Pesadelo; zumbi 6,5 nos dois. Umbrita: o inverso. Machado: 9 e 11 |
| `lancaNoBioma` | O mesmo golpe de lança (`stabAttack` com dano fixo 5) tira 2 a mais do Phantom no bioma oposto, e nada a mais do zumbi |
| `contraTecelao` | Espada de Lunarita no Pesadelo: mesmo dano que no Sonho contra o Tecelão pousado |
| `armadura` | 10 de dano mágico de um Phantom Abissal no bioma oposto: 9,6 com 1 peça, 8,4 com 4. De husk: 10. No bioma do próprio minério: 10. Do Tecelão: 8,4 |
| `mistura` | No Pesadelo, 2 de Lunarita, 1 de Umbrita e Peitoral de Vigília: 10 × 0,92 × 0,8 = 7,36 |
| `mineraMais` | `getDestroyProgress` da picareta de Lunarita em Pedra de Insônia: 1,25 vez a do Sonho. Machado, pá e enxada: `BLOCK_BREAK_SPEED` 1,25. Espada e lança: 1 |
| `atravessaFronteira` | Teleportado entre as duas arenas, o bônus liga e desliga em até 20 `doTick` |
| `naoFicaPreso` | No Pesadelo com a picareta: trocar de item, morrer e renascer, sair e voltar. Em todos, `BLOCK_BREAK_SPEED` volta a 1 |
| `foraDoPlano` | Na Superfície: 6,5 em Phantom, 10 de dano recebido, velocidade 1 |

- [ ] **Step 3: Rodar.** Falham os que cobram bônus.
- [ ] **Step 4: Implementar.**
  - Dano: subclasse de `Item` para espada, machado e lança; `getAttackDamageBonus` devolve 2 se o alvo é onírico, não está em `NO_FLAT_BONUS` e `isStrongAt` na posição do atacante (`source.getEntity()`).
  - Lança: em `PlayerMixin`, somar `item.getAttackDamageBonus(alvo, dano, source)` ao argumento de `hurtOrSimulate` dentro de `stabAttack`.
  - Proteção: `dano × (1 − 0,04 × peças)`, somada por minério, no mesmo gancho de `WakefulnessItems.protect`.
  - Mineração: modificador transitório `somnium:ore_gear_mining`, +0,25 `ADD_MULTIPLIED_TOTAL` em `BLOCK_BREAK_SPEED`, posto e tirado em `tick`, no molde de `SET_BONUS`.
- [ ] **Step 5: Descrições**, até 56 caracteres, e entradas em `DESCRIBED`:

| Peça | Lunarita (pt / en) | Umbrita (pt / en) |
|---|---|---|
| Espada, machado, lança | "No Pesadelo, fere mais os seres oníricos" / "In the Nightmare, hurts oneiric beings more" | "No Sonho, fere mais os seres oníricos" / "In the Dream, hurts oneiric beings more" |
| Picareta, pá, enxada | "No Pesadelo, trabalha mais rápido" / "In the Nightmare, works faster" | "No Sonho, trabalha mais rápido" / "In the Dream, works faster" |
| Armadura | "No Pesadelo, protege dos seres oníricos" / "In the Nightmare, protects from oneiric beings" | "No Sonho, protege dos seres oníricos" / "In the Dream, protects from oneiric beings" |

  O machado ganha as duas linhas. A linha de quem a armadura acalma entra na Entrega 8, com a trégua.
- [ ] **Step 6: Suíte completa.** Aprovada.
- [ ] **Step 7: Commit** `feat: forca no bioma oposto`

---

### Task 4: Vigília sobre os minérios e quatro peças novas (7.5, primeira parte)

**Files:**
- Modify: `WakefulnessItems.java`, `WakefulnessGameTest.java`, `AdvancementGameTest.java`, as 6 receitas `wakefulness_*_smithing.json`, `tags/item/wakefulness_weapons.json`, tags de item da Tarefa 2, `texturas.py`, `lang/*`, `TranslationsTest.java`
- Create: `recipe/wakefulness_{axe,shovel,hoe,spear}_smithing.json` e as `advancement/recipes`, assets das 4 peças, `tags/block/wakefulness_shovel_instant.json` (`time_sand`)

**Interfaces:**
- Consumes: `OreGear.LUNARITE/UMBRITE`, `PlayerMixin` da Tarefa 3.
- Produces: `WakefulnessItems.AXE, SHOVEL, HOE, SPEAR`.

- [ ] **Step 1: Mudar os testes**

| Teste | Asserção |
|---|---|
| `ferraria` | As 10 peças, com as duas bases: mantêm Inquebrável III, nome e 100 de desgaste; gastam 1 Essência e 1 Cristal. A peça de Diamante equivalente: resultado vazio |
| `espada` | Acrescentar: machado 9 em porco e 12 em Phantom; lança, 3 a mais em Phantom com o mesmo `stabAttack` |
| `pa` (novo) | Areia do Tempo: progresso ≥ 1. Terra: igual à pá de Diamante |
| `contraSentinela`, `reparo` | Machado e lança contam como arma de Vigília; as 10 consertam com Cristal |
| `forja` (conquistas) | As 10 receitas, com as duas bases, dão `spectral_awakening` |

- [ ] **Step 2: Rodar `wakefulness*` e `advancement*`.** Falham.
- [ ] **Step 3: Implementar.** `base` das receitas: `["somnium:lunarite_<peça>", "somnium:umbrite_<peça>"]`. Números do Diamante: machado (5, −3), pá (1,5, −3), enxada (−3, 0), lança da tabela de fatos. O `+3` sai da classe da espada para uma comum às três armas. Machado e lança em `wakefulness_weapons`.
- [ ] **Step 4: Textos.** Machado e lança: "Fere mais os seres oníricos" / "Hurts oneiric beings more". Pá: "Desfaz Areia do Tempo na hora" / "Breaks Time Sand instantly". `spectral_awakening`: "Na Bancada de Ferraria, una Essência e Cristal de Vigília a uma peça de Lunarita ou Umbrita", e o equivalente em inglês; `recipes` com as 10.
- [ ] **Step 5: Suíte completa**, inclusive `ProgressionGameTest` com as 10 peças em "forjar o equipamento". Aprovada.
- [ ] **Step 6: Commit** `feat: vigilia forjada sobre lunarita e umbrita, com quatro pecas novas`

---

### Task 5: Efeitos contra o Tecelão (7.5, segunda parte)

**Files:**
- Modify: `WakefulnessItems.java`, `NightmareWeaver.java`, `TemporalWeb.java`, `Inversion.java`, `LucidityOutline.java`, `lang/*`, `WeaverGameTest.java`, `WeaverPhaseTwoGameTest.java`, `WeaverPhaseThreeGameTest.java`

**Interfaces:**
- Produces: `static boolean WakefulnessItems.marksReal(Player viewer, Entity entity)`; `static void WakefulnessItems.softenNextFall(ServerPlayer)`; `static boolean WakefulnessItems.wearsLeggings(LivingEntity)`; em `NightmareWeaver`, `WAKEFULNESS_BONUS` e `AWAKENING_BONUS`, os dois 1,25.

- [ ] **Step 1: Testes**

| Teste | Asserção |
|---|---|
| `elmoMarcaOVerdadeiro` | Com clones há 39 ticks: ninguém marcado. Aos 40: só o verdadeiro, só para quem usa o elmo. Clones desfeitos: ninguém |
| `calcasNaTeia` | A Teia tira a mesma vida com e sem calças. Sem: Lentidão. Com: nenhuma. Lentidão de outra fonte continua pela metade |
| `botasNaInversao` | Queda de 13 blocos: 10 sem botas, 7 com botas, 5 com botas depois da Inversão. A queda seguinte: 7. Após 140 ticks: 7 |
| `danoDeVigilia` | Os números de hoje continuam (8,18). Diamante com Despertar: 1,25. Vigília com Despertar: o maior dos dois bônus |

- [ ] **Step 2: Rodar `weaver*`.** Falham os três novos.
- [ ] **Step 3: Implementar.**
  - `marksReal`: `entity` é `NightmareWeaver` e não `WeaverClone`, elmo vestido, e existe um `WeaverClone` a até 64 blocos com `tickCount >= 40`. `LucidityOutline.shows` consulta isto antes do teste de invisível.
  - `softenNextFall`: guarda em memória até quando vale (140 ticks); `Inversion.run` chama para cada jogador que levitar. `protect` multiplica dano de queda por `0,5 / 0,7` com as botas vestidas e apaga a marca.
  - Bônus: `max(arma de Vigília ? WAKEFULNESS_BONUS : 1, tem Despertar ? AWAKENING_BONUS : 1)`.
- [ ] **Step 4: Descrições**, segunda linha: elmo "Revela o Tecelão verdadeiro entre as cópias" / "Reveals the real Weaver among its copies"; calças "A Teia Temporal não as prende" / "The Temporal Web cannot slow them"; botas "Amortece ainda mais a Inversão de Gravidade" / "Softens Gravity Inversion falls even more".
- [ ] **Step 5: Suíte completa.** Aprovada.
- [ ] **Step 6: Commit** `feat: vigilia protege contra os golpes do tecelao`

---

### Task 6: Medição da luta (7.6)

**Files:**
- Modify: `WeaverFightMeasure.java`, `NightmareWeaver.java` (só `WAKEFULNESS_BONUS`), `docs/somnium-1.1-especificacao.md`

- [ ] **Step 1: Dar ao medidor dois grupos de 5.** `diamante`: como o grupo simples de hoje, para saber se a medição continua a mesma. `vigília`: as 4 peças e a espada, sem encantamento. O dano da espada é 7 nos dois; o bônus vem de `getWeaponItem`. A classe entra no `fabric.mod.json` só durante a medição.
- [ ] **Step 2: Medir.** `JAVA_TOOL_OPTIONS="-Dfabric-api.gametest.filter=somnium-test:weaver_fight_measure*" ./gradlew :fabric:runGameTest | grep MEDE`. Referência do grupo `diamante`: mediana de 4,5 min (4,3 a 5,8). Fora disso, entender o motivo antes de seguir.
- [ ] **Step 3: Ajustar.** Se a mediana de `vigília` for menor que 4,0, baixar `WAKEFULNESS_BONUS` de 0,05 em 0,05 e medir de novo, até 4,0 ou mais. Piso 1,0. Vida do chefe e `AWAKENING_BONUS` não mudam. Atualizar `danoDeVigilia` com o valor final.
- [ ] **Step 4: Registrar** a tabela de medidas em `docs/aceite-entrega-7.md` e o valor final na seção 3.3 da especificação.
- [ ] **Step 5: Suíte completa e commit** `balance: bonus de vigilia contra o tecelao medido`

---

### Task 7: Conquistas, versão e aceite (7.7)

**Files:**
- Create: `advancement/first_lunarite.json`, `advancement/against_the_current.json`, `docs/aceite-entrega-7.md`
- Modify: `AdvancementGameTest.java`, `lang/*`, `CHANGELOG.md`, `gradle.properties`

- [ ] **Step 1: Testes.** `ALL` ganha os dois IDs (16). `primeiraLunarita`: pegar `raw_lunarite` conclui. `contraACorrente`: 4 peças de Lunarita no Sonho não; 3 no Pesadelo não; 4 no Pesadelo sim. `lunaritaAbreReceitas`: pegar `raw_lunarite` mostra as 10 receitas de equipamento.
- [ ] **Step 2: Criar as conquistas.**

| ID | Pai | Tipo | Título pt / en | Descrição pt / en |
|---|---|---|---|---|
| `first_lunarite` | `root` | tarefa | Prata dos Sonhos / Silver of Dreams | Minere Lunarita na pedra do Sonho / Mine Lunarite from the stone of the Dream |
| `against_the_current` | `first_lunarite` | objetivo | Contra a Corrente / Against the Current | Entre no Pesadelo com a armadura completa de Lunarita / Enter the Nightmare in full Lunarite armor |

  `against_the_current` usa o gatilho `minecraft:location`, com equipamento e bioma `#somnium:nightmare` no predicado do jogador.
- [ ] **Step 3: Versão `1.1.0-alpha.1` e `CHANGELOG`**, com estes dois avisos: minério só nasce em área nova, então quem já explorou o centro precisa ir além do que visitou; peça de Diamante não serve mais de base, e as de Vigília prontas não mudam.
- [ ] **Step 4: Suíte completa, com `:fabric:runClientGameTest`.** Aprovada.
- [ ] **Step 5: Mundo da `1.0.0-rc.3`.** Com o jar da tag `v1.0.0-rc.3` num servidor dedicado, criar um mundo e guardar num baú as 6 peças de Vigília encantadas, com nome e desgaste. Abrir com o jar novo: componentes idênticos (`/data get`), chunks antigos sem minério, chunk novo com.
- [ ] **Step 6: Dois clientes no servidor dedicado**, no roteiro de `aceite-entrega-6.md`: os dois veem as peças novas vestidas e a lança na mão; o elmo marca o Tecelão só para quem usa; ninguém é desconectado. Tirar uma foto só, com os dois conjuntos vestidos.
- [ ] **Step 7: Preencher `aceite-entrega-7.md`**, com cada critério da seção 3.4, a medida e o que não foi provado.
- [ ] **Step 8: Commit** `release: 1.1.0-alpha.1`. Juntar à `main` e criar a tag só com o seu aval, e depois que o trabalho da Sentinela estiver commitado.
