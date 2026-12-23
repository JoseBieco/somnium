# Somnium, Entrega 6 (Acabamento e 1.0): plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Alguém que não participou do projeto joga do zero ao Fuso, sem comandos, guiado só pelo que o jogo mostra, com som e música próprios.

**Architecture:** Conquistas, ambiente e música de bioma são dados. Em código entram só sete gatilhos, todos da classe `PlayerTrigger` do próprio jogo, e um ajuste no cliente para a música do chefe. Todo o áudio sai de dois geradores em Python, então é original e pode ser refeito.

**Tech Stack:** Java 25, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0+26.4.1, GeckoLib 5.6, JUnit 5, Fabric GameTest, Python 3 com numpy, scipy e Pillow, ffmpeg.

**Spec:** `somnium-especificacao.md` 1.9 (seções 2, 3, 12, 14 e 15). Ordem e provas: `plano-entregas-2-a-6.md`.

## Global Constraints

- `common/` nunca importa `net.fabricmc` nem `net.neoforged`.
- Todo texto visível vem de chave de tradução, em `pt_br` e `en_us`.
- Nunca copiar áudio, textura ou melodia de terceiros. Som do próprio jogo só por referência ao evento.
- Som com posição no mundo é mono. Só música e ambiente podem ser estéreo.
- Efeito visual ou sonoro novo nunca é a única pista de algo.
- Vida, dano, loot e receitas não mudam antes das partidas de pessoas (Tarefa 10).
- Antes de usar uma classe do jogo, abrir o código dela na 26.4.1.
- Trabalhar na branch `entrega-6`. Nunca tocar em `fabric/runs/client`.
- Durante a tarefa, rodar só a classe nova, com `JAVA_TOOL_OPTIONS="-Dfabric-api.gametest.filter=somnium-test:<classe>*"`. A suíte completa roda antes de cada commit. Um Minecraft por vez.
- Publicar é ato do dono do projeto. Nada é enviado a site algum.

## Review Focus

1. Mundo da 0.5.0, com jogador que já entrou no Plano: a aba de conquistas aparece sem ele precisar sair e voltar. (Tarefa 1)
2. Quem lutou e estava fora do servidor na vitória: ganha "Fim da Insônia" ao buscar a recompensa. (Tarefa 1)
3. O chefe morre, dorme ou o jogador foge: a música da luta para, não segue até o fim da faixa. (Tarefa 5)
4. Cama do Pesadelo cancelada por dano ou por andar: a tela volta ao normal na hora, e uma Cegueira que o jogador já tinha não é apagada. (Tarefa 6)
5. Música do jogo em volume zero, ou legendas ligadas: todo aviso do chefe continua perceptível. (Tarefas 4 e 5)

## Decisões deste plano, para conferir

| Decisão | Motivo |
|---|---|
| **`root` é dada em qualquer entrada**, não só pelo ritual | O jogo esconde a aba inteira até a primeira conquista. Quem entrasse pela Cama de um amigo nunca a veria |
| **O jogo avisa do ritual.** Após 3 noites sem dormir, uma vez por dia de jogo, até a primeira visita: "Você não dorme há três noites. Com um Relógio na mão, a cama leva a outro lugar." | O roteiro punha a pista na descrição de `root`, que só aparece depois de entrar. Não ensinaria ninguém |
| **Todo o áudio é sintetizado por código** | É original, sem dúvida de licença, e não custa nada. **Eu não consigo ouvir**: meço volume, duração e emenda, mas só você diz se ficou bom |
| **Uma amostra primeiro** (Tarefa 3): você ouve e aprova antes de eu fazer o resto | Foi o que funcionou na arte |
| Silêncio também é projeto: o Rastejante não faz som parado | Entregaria a camuflagem. Ele tem o som do bote |
| A Cama do Pesadelo escurece a tela, mas o jogador não deita | O sono de verdade zeraria a insônia e contaria para pular a noite, contra a 3.4. O ritual usa cama comum e já tem as duas coisas |
| Descrição curta em 13 itens | O roteiro pedia 5. Os efeitos da Vigília, do Relógio Astral e do Apanhador também não se descobrem sozinhos |
| **Textos usam as palavras do Minecraft em português**: "Superfície", não "Overworld", e "Espectros" para os Phantoms comuns. As criaturas do mod mantêm os nomes que você deu | O jogo em português não mostra a palavra "Overworld" em lugar nenhum. Atenção: lá "Espectro" é o Phantom e "Sentinela" é o Warden, então `Espectro do Pêndulo` e `Sentinela da Paralisia` lembram outros mobs. Mudar esses nomes é decisão sua |
| Sair como `1.0.0-rc.1`. O `1.0.0` só depois das partidas de pessoas | A entrega fica pronta quando alguém joga do zero ao Fuso, e isso eu não posso provar |

**Dependem de você, só na Tarefa 9:**

| Pergunta | Recomendação |
|---|---|
| Licença | **MIT**: todos podem usar em modpacks e aproveitar o código, desde que citem você. A atual, CC0, dispensa até a citação |
| Nome na página | "Somnium: Plano da Insônia". Já existe um mod "Somnium" no Modrinth (Forge, 1.20), no endereço `somnium`. O ID interno pode ficar: aquele mod não roda na 26.4 |

## Fatos conferidos na 26.4.1

| Assunto | Fato |
|---|---|
| Aba de conquistas | Um nó só aparece se ele ou um filho estiver feito, ou se um pai a até 2 níveis estiver feito |
| Gatilho sem dados | `PlayerTrigger` é pública. Basta registrar novas instâncias em `BuiltInRegistries.TRIGGER_TYPES`, pelo `Registrar` que já existe |
| `minecraft:location` | Roda para quem já está no lugar. `changed_dimension` só ao atravessar, e não serve ao mundo da 0.5.0 |
| Ferraria | `SmithingMenu.onTake` dispara `recipe_crafted`, e `recipes` aceita uma lista |
| Mapa | O nome dado no loot é o componente `item_name`. A bigorna muda `custom_name`, então renomear não atrapalha |
| Estatística de insônia | Deitar zera na hora. O aviso precisa vir antes |
| Música de bioma | Atributo `minecraft:audio/background_music`, com `default`, `min_delay` e `max_delay` |
| Música de chefe | O jogo só toca a do Dragão, e só no End. Precisa de mixin em `Minecraft.getSituationalMusic` |
| Troca de faixa | Só corta a atual se a nova tiver `replace_current_music`. Por isso a do chefe continuaria após a luta |
| Aviso "tocando agora" | Mostra a chave `somnium.music.<arquivo>`. Sem tradução, aparece a chave crua |
| Ambiente | `loop` emenda sozinho com 40 ticks de transição. O arquivo precisa fechar em si mesmo |
| Descrição | `DataComponents.LORE` como padrão do item vale também para os que já existem no mundo |
| Outros mods | Sodium 0.9.4, Iris 1.12.5, JEI 32.5 (beta), Xaero 26.6.4 e Mod Menu (beta) têm versão para a 26.4.1. Eu havia dito antes que Sodium e Iris não tinham |
| Tronco e machado | Agachado, o jogo nem consulta o bloco, só o item. Repetir a regra do escudo deixaria quem usa escudo sem nenhum jeito de descascar. Fica como está |
| Receitas | Todas já têm desbloqueio no livro, inclusive a Cama |

## Arquivos

| Arquivo | Responsabilidade |
|---|---|
| `common/src/main/java/dev/somnium/registry/SomniumTriggers.java` | Os sete gatilhos |
| `.../registry/SomniumSounds.java` | Todos os eventos de som, menos os avisos, que ficam em `WeaverSounds` |
| `.../travel/InsomniaHint.java` | Quando avisar do ritual |
| `.../client/BossMusic.java` | Que faixa tocar durante e depois da luta. Puro na decisão |
| `data/somnium/advancement/*.json` | As 13 conquistas |
| `docs/ferramentas/sons.py` | Efeitos e ambientes. Também mede |
| `docs/ferramentas/musica.py` (existe) | As três faixas e o disco |
| `docs/creditos-audio.md` | Origem e licença de cada arquivo |
| `common/src/test/java/dev/somnium/` | Testes sem o jogo aberto: `TranslationsTest`, `SoundFilesTest`, `InsomniaHintTest`, `BossMusicTest` |

---

### Task 1: Conquistas

**Files:**
- Create: `registry/SomniumTriggers.java`, `data/somnium/advancement/{root,shortcut,no_fall,overworld_peace,cloud_maestro,dont_blink,spectral_awakening,back_in_time,to_the_dial,wake_nightmare,broken_illusion,insomnia_end,lord_of_time}.json`
- Modify: `Somnium.java`, `DreamTransitions.java`, `DenseCloudBlock.java`, `BellEffects.java`, `SpectralHandBellItem.java`, `CloudAllay.java`, `NightmareWeaver.java`, `WeaverClone.java`, `Rewind.java`, `WeaverAltarBlockEntity.java`, os dois idiomas
- Test: `AdvancementGameTest.java`

**Interfaces:**
- Produces: `SomniumTriggers.{NIGHTMARE_BED, CLOUD_LANDING, BELL_UPDRAFT, BELL_CLONES, VOID_RESCUE, ALTAR_WOKEN, WEAVER_DEFEATED}`, todos `PlayerTrigger`; `BellEffects.ring(ServerLevel, Vec3, Source, @Nullable ServerPlayer ringer)`, com a versão de três argumentos mantida; `CloudAllay.hearBell` e `NightmareWeaver.hearHandBell` passam a devolver `boolean`: se fizeram algo.

| ID | Critério | Moldura | Ícone |
|---|---|---|---|
| `root` | `minecraft:location`, dimensão `somnium:insomnia_plane` | tarefa | Relógio |
| `shortcut` | `somnium:nightmare_bed`, ao entrar por ela. Sair não conta | tarefa | Cama do Pesadelo |
| `no_fall` | `somnium:cloud_landing`, com `fallDistance > 15` | tarefa | Nuvem Densa |
| `overworld_peace` | `placed_block`: bloco `dream_catcher` e dimensão Overworld | objetivo | Apanhador |
| `cloud_maestro` | `somnium:bell_updraft`: o Sino de Mão dele criou uma corrente | tarefa | Sino de Mão |
| `dont_blink` | `player_killed_entity`, Sentinela | tarefa | Essência de Vigília |
| `spectral_awakening` | `recipe_crafted`, lista das 6 receitas `wakefulness_*_smithing` | objetivo | Peitoral de Vigília |
| `back_in_time` | `somnium:void_rescue`, só com vida `< 6` antes do resgate | desafio | Pêndulo |
| `to_the_dial` | `inventory_changed`: `filled_map` com `item_name` `filled_map.somnium.broken_dial` | tarefa | Mapa |
| `wake_nightmare` | `somnium:altar_woken`, para quem gastou a Ampulheta | tarefa | Ampulheta |
| `broken_illusion` | `somnium:bell_clones` | objetivo | Pedra do Mostrador |
| `insomnia_end` | `somnium:weaver_defeated`, a cada participante conectado e, ao buscar a recompensa, a quem faltou | desafio | Fuso |
| `lord_of_time` | dois `recipe_crafted`, os dois exigidos: `astral_clock` e `twilight_wings` | desafio | Asas |

Pais conforme a seção 12. Fundo de `root`: `somnium:block/insomnia_stone`. Desafios dão 100 de experiência, como no jogo.

Títulos em português: os da seção 12, menos `overworld_peace`, que vira "Paz na Superfície". Chaves: `advancements.somnium.<id>.title` e `.description`.

| ID | Descrição `pt_br` | Título e descrição `en_us` |
|---|---|---|
| `root` | Fique três noites sem dormir e deite com um Relógio na mão | Three Nights Awake: Go three nights without sleep, then lie down holding a Clock |
| `shortcut` | Volte ao Plano usando uma Cama do Pesadelo | Shortcut to Dreams: Return to the Plane using a Nightmare Bed |
| `no_fall` | Caia mais de 15 blocos sobre Nuvem Densa | No Fall, No Fear: Fall more than 15 blocks onto a Dense Cloud |
| `overworld_peace` | Pendure um Apanhador de Sonhos na Superfície para afastar os Espectros | Peace in the Overworld: Hang a Dream Catcher in the Overworld to keep Phantoms away |
| `cloud_maestro` | Toque o Sino de Mão perto de um Allay de Nuvem e suba com o vento | Cloud Maestro: Ring the Hand Bell near a Cloud Allay and ride the wind |
| `dont_blink` | Derrote uma Sentinela da Paralisia. Ela só anda quando ninguém olha | Don't Blink: Defeat a Paralysis Sentinel. It only moves while no one is looking |
| `spectral_awakening` | Forje uma peça de Vigília na Bancada de Ferraria | Spectral Awakening: Forge a piece of Wakefulness gear at a Smithing Table |
| `back_in_time` | Seja salvo do vazio pelo Pêndulo com menos de 3 corações | Back in Time: Be saved from the void by the Pendulum with less than 3 hearts |
| `to_the_dial` | Ache o mapa guardado num Observatório Esquecido, na fronteira do Sonho | To the Dial: Find the map kept in a Forgotten Observatory, at the edge of the Dream |
| `wake_nightmare` | Quebre uma Ampulheta Onírica no altar do Mostrador Partido | Waking the Nightmare: Break a Dream Hourglass on the altar of the Broken Dial |
| `broken_illusion` | Desfaça as cópias do Tecelão com o Sino de Mão | Broken Illusion: Dispel the Weaver's copies with the Hand Bell |
| `insomnia_end` | Derrote o Tecelão de Pesadelos | The End of Insomnia: Defeat the Nightmare Weaver |
| `lord_of_time` | Crie o Relógio Astral e as Asas do Crepúsculo | Lord of Time and Skies: Craft the Astral Clock and the Twilight Wings |

Os nomes de itens e criaturas já foram conferidos nos dois idiomas do jogo e do mod.

- [ ] **Step 1: Escrever os testes.** Cada um confere a conquista concedida **e** a situação vizinha que não concede:
  - `todasCarregam`: as 13 existem, com pai, título e descrição nos dois idiomas.
  - `raizParaQuemJaEstaLa`: jogador criado dentro do Plano ganha `root` em até 40 ticks. No Overworld, não.
  - `atalho`: entrar pela Cama, sim. Sair por ela, não.
  - `queda`: 16 blocos na Nuvem, sim. 14 na Nuvem, não. 16 em Pedra Onírica, não.
  - `paz`: Apanhador no Overworld, sim. No Plano, não.
  - `maestro`: Sino de Mão com Allay perto, sim. Com o Allay em recarga, não. Sino comum, não.
  - `sentinela`: morta pelo jogador, sim. Por outro dano, não.
  - `forja`: retirar cada uma das 6 peças da ferraria, sim. Receber por `/give`, não.
  - `pendulo`: vazio com 5 de vida, sim. Com 6, não. Golpe fatal com 5, não.
  - `mapa`: o do baú do Observatório, sim. Mapa comum, não. O do baú renomeado na bigorna, sim.
  - `altar`: quem gasta a Ampulheta, sim. Quem retoma a luta já paga, não.
  - `ilusao`: Sino com clones, sim. Sem clones, não.
  - `vitoria`: os dois participantes. Um deles desconectado na morte do chefe só ganha ao tocar o altar. Quem não lutou, não.
  - `senhorDoTempo`: um item só, não. Os dois, sim.
- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL em `todasCarregam`.
- [ ] **Step 3: Implementar.** Em `Rewind.tick`, ler a vida antes de `rescue`. Em `DenseCloudBlock.fallOn`, só para `ServerPlayer`.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS, e os testes de Sino, Pêndulo e chefe continuam passando.
- [ ] **Step 5: Commit.** `feat: 13 conquistas`

### Task 2: Pista do ritual, descrições e textos

**Files:**
- Create: `travel/InsomniaHint.java`
- Modify: `ServerPlayerMixin.java`, `SomniumItems.java`, `WakefulnessItems.java`, `SomniumBlocks.java` (Apanhador), os dois idiomas
- Test: `TranslationsTest.java`, `InsomniaHintTest.java` (JUnit), `RitualHintGameTest.java`

**Interfaces:**
- Produces: `InsomniaHint.due(boolean overworld, int ticksSinceRest, boolean visited) -> boolean`: verdadeiro com `ticksSinceRest >= 72_000`, múltiplo de 24.000, no Overworld e sem visita. "Visitou" é ter `returnPoint` em `SomniumSavedData`.

Descrições, em cinza e sem itálico, uma linha cada, chave `item.somnium.<id>.desc` (`block.` no Apanhador):

| Item | `pt_br` | `en_us` |
|---|---|---|
| `return_pendulum` | Use para marcar o lugar. Em 5 segundos, use de novo para voltar, ou ele salva você da morte | Use to mark your place. Within 5 seconds, use again to return, or it saves you from death |
| `dream_hourglass` | Congela projéteis e atrasa monstros à sua volta. O altar do Tecelão aceita uma | Freezes projectiles and slows monsters around you. The Weaver's altar takes one |
| `spectral_hand_bell` | Atordoa Vexes Distorcidos, revela Phantoms Rastejantes, chama o vento dos Allays e desfaz ilusões | Stuns Distorted Vexes, reveals Crawling Phantoms, calls the Allays' wind and breaks illusions |
| `cloud_mantle` | Pule no ar uma vez. Segure o pulo para planar | Jump once in mid-air. Hold jump to glide |
| `twilight_wings` | Agache e pule para decolar. Agache em voo para descer devagar | Sneak and jump to take off. Sneak in flight to sink slowly |
| `astral_clock` | Troca dia e noite por 5 níveis. Agachado, limpa o céu por 3 | Swaps day and night for 5 levels. While sneaking, clears the sky for 3 |
| `wakefulness_sword` | Fere mais os seres oníricos e os impede de atravessar paredes | Hurts oneiric beings more and stops them from passing through walls |
| `wakefulness_pickaxe` | Desfaz Pedra de Insônia e Areia do Tempo na hora | Breaks Insomnia Stone and Time Sand instantly |
| `wakefulness_helmet` | Protege de Cegueira e Escuridão | Protects from Blindness and Darkness |
| `wakefulness_chestplate` | Reduz o dano de seres oníricos | Reduces damage from oneiric beings |
| `wakefulness_leggings` | Lentidão e Levitação duram metade | Slowness and Levitation last half as long |
| `wakefulness_boots` | Ignora a Pedra de Insônia e amortece quedas | Ignores Insomnia Stone and softens falls |
| `dream_catcher` | Na parede, na Superfície, afasta Espectros em 64 blocos | On a wall in the Overworld, keeps Phantoms away within 64 blocks |

- [ ] **Step 1: Escrever os testes.**
  - `TranslationsTest`: os dois arquivos têm as mesmas chaves, nenhuma vazia, e os mesmos `%s`. Toda chave citada em `Component.translatable("...")` e em `"translate"` nos JSON existe.
  - `InsomniaHintTest`: 71.999 não; 72.000 sim; 72.001 não; 96.000 sim; 72.000 no Nether não; 72.000 já tendo visitado não.
  - `RitualHintGameTest.avisa`: jogador com 71.990 ticks recebe uma mensagem em 40 ticks, e só uma.
- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL.
- [ ] **Step 3: Implementar.**
  - Aviso no chat, chave `somnium.ritual.hint`.
  - Trocar "Ampulheta dos Sonhos" por "Ampulheta Onírica" na mensagem do altar: hoje o texto cita um item que não existe com esse nome. O inglês está certo.
  - Trocar "Overworld" por "Superfície" na mensagem do Relógio Astral, e "no Pacífico" por "na dificuldade Pacífica" na do altar.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Ler os dois idiomas inteiros**, em voz de jogador, e corrigir termos que não batem entre si.
- [ ] **Step 6: Commit.** `feat: pista do ritual e descricoes dos itens`

### Task 3: Amostra de áudio, com aprovação

**Files:**
- Create: `docs/ferramentas/sons.py`, `docs/creditos-audio.md`
- Modify: `docs/ferramentas/musica.py`

**Interfaces:**
- Produces: em `sons.py`, `save(name: str, wave, loop: bool = False)` grava OGG mono de 44,1 kHz sem metadados. `python docs/ferramentas/sons.py --medir` imprime por arquivo: duração, pico, RMS e, nos ciclos, o salto entre o fim e o começo. Em `musica.py`, `track(name)` gera uma faixa por vez.

- [ ] **Step 1: Gerar só a amostra:** 60 segundos da faixa do Sonho, o ambiente da Floresta da Paralisia, os sons da Sentinela, e os avisos de Mergulho e de Agulhas.
- [ ] **Step 2: Medir.** Expected: pico de no máximo −3 dBFS em todos; efeitos com RMS perto de −16 dBFS; música e ambiente de no máximo −22; salto na emenda menor que 0,01.
- [ ] **Step 3: Enviar os arquivos ao usuário e parar até ele responder.** Este é o único ponto de parada até a Tarefa 9. As Tarefas 6 e 7 não dependem da resposta e podem ser feitas enquanto isso.
- [ ] **Step 4: Ajustar** o que ele apontar e registrar o estilo aprovado na seção 14 da especificação.
- [ ] **Step 5: Commit.** `feat: gerador de sons e amostra aprovada`

### Task 4: Sons

**Files:**
- Create: `registry/SomniumSounds.java`, `assets/somnium/sounds/**`
- Modify: `sounds.json`, os 8 mobs, `NightmareWeaver.java`, `WeaverClone.java`, `WeaverAltarBlockEntity.java`, `Rewind.java`, `DreamHourglass.java`, `AstralClock.java`, `TwilightWings.java`, `AwakeningPortalBlock.java`, os 4 biomas, os dois idiomas
- Test: `SoundFilesTest.java` (JUnit), `WeaverClientTest.java`

**Interfaces:**
- Produces: `SomniumSounds.of(String path) -> SoundEvent` para os eventos abaixo, registrados por `SomniumSounds.register(Registrar)`.

| Grupo | Eventos |
|---|---|
| `entity.mist_ram`, `entity.cloud_allay` | `ambient`, `hurt`, `death` |
| `entity.memory_firefly` | `ambient`. É intocável: não tem dano nem morte |
| `entity.abyssal_phantom` | `ambient`, `hurt`, `death`, `shoot` |
| `entity.crawling_phantom` | `hurt`, `death`, `pounce` |
| `entity.distorted_vex` | `ambient`, `hurt`, `death` |
| `entity.paralysis_sentinel` | `ambient` (estalo de pedra, raro), `hurt`, `death`, `step` (existe) |
| `entity.pendulum_specter` | `ambient`, `hurt`, `death`, `pulse` |
| `entity.nightmare_weaver` | `ambient`, `hurt`, `death`, `wake`, `vanish`, e os 11 avisos que existem |
| `entity.updraft` | `start` |
| `item` | `spectral_hand_bell.ring` (existe), `return_pendulum.mark`, `return_pendulum.rewind`, `dream_hourglass.use`, `astral_clock.use`, `twilight_wings.launch` |
| `block` | `awakening_portal.ambient` |
| `ambient` | `<bioma>.loop` e `<bioma>.additions` para os 4 biomas |

Vozes: Sonho em sinos, sopro e notas maiores longas; Pesadelo em corda, madeira, pedra e relógio, com notas que escorregam. Dano e morte de `mist_ram` e `cloud_allay` são suaves. Vidro quebrando, tosquia e passos do Carneiro continuam sendo os do jogo.

- [ ] **Step 1: Escrever os testes.**
  - `SoundFilesTest.tudoLigado`: todo evento de `sounds.json` está registrado e vice-versa; todo arquivo citado existe; nenhum arquivo sobra.
  - `SoundFilesTest.legendas`: todo evento fora de `ambient.*`, `music.*` e `music_disc.*` tem `subtitle`, com texto nos dois idiomas.
  - `SoundFilesTest.creditos`: todo arquivo aparece em `docs/creditos-audio.md`.
  - `SoundFilesTest.mono`: ler o cabeçalho OGG; todo som de `entity`, `item`, `block` e `records` tem 1 canal.
  - `WeaverClientTest`: os 8 avisos têm arquivos diferentes entre si.
- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL.
- [ ] **Step 3: Gerar e ligar.** Três variações para `hurt` e `ambient`, uma ou duas para o resto. Ciclos de 24 segundos. `tick_chance` das adições: 0,0012, o valor atual.
- [ ] **Step 4: Medir e rodar.** Expected: os limites da Tarefa 3 e PASS.
- [ ] **Step 5: Commit.** `feat: sons proprios`

### Task 5: Música

**Files:**
- Create: `client/BossMusic.java`, `assets/somnium/sounds/music/{dream,nightmare,boss}.ogg`
- Modify: `mixin/client/MinecraftMixin.java`, `NightmareWeaver.java` (`bar.setPlayBossMusic(true)`), os 4 biomas, `sounds.json`, `musica.py`, os dois idiomas
- Test: `BossMusicTest.java` (JUnit), `WeaverClientTest.java`

**Interfaces:**
- Produces: `BossMusic.choose(@Nullable Music normal, boolean fighting, boolean bossTrackPlaying) -> @Nullable Music`.
  - Lutando: a faixa do chefe, com atrasos 0 e 0 e `replace_current_music` verdadeiro.
  - Fora da luta, com a do chefe ainda tocando: `normal` com `replace_current_music` verdadeiro, para cortá-la.
  - Senão: `normal`, a mesma instância.
- "Lutando" é estar no Plano com `BossHealthOverlay.shouldPlayMusic()`. No End, o jogo decide antes e o Dragão não muda.

| Faixa | Caráter | Duração |
|---|---|---|
| `dream` | Caixinha e sopro, lenta, em maior. Usa o tema do disco, mais aberto | cerca de 2,5 min |
| `nightmare` | Graves longos, relógio fora do tempo, o mesmo tema em pedaços | cerca de 2,5 min |
| `boss` | 132 batidas por minuto, cordas e relógio. Emenda no próprio começo | cerca de 2 min |
| disco `insomnia` | A atual vira a definitiva se for aprovada na Tarefa 3 | 90 s |

Biomas de Sonho usam `dream`; os de Pesadelo, `nightmare`; atraso de 6.000 a 12.000 ticks, e sem `replace_current_music`, para que cruzar a fronteira não corte a faixa.

- [ ] **Step 1: Escrever os testes.**
  - `BossMusicTest`: os três casos acima, e `normal` nulo fora da luta continua nulo.
  - `WeaverClientTest.musica`: com o chefe desperto, a faixa do chefe toca em até 40 ticks. Com ele removido, para em até 40 ticks.
  - `TranslationsTest`: existem `somnium.music.dream`, `.nightmare` e `.boss`, que o jogo mostra em "tocando agora".
- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL.
- [ ] **Step 3: Implementar e gerar.** Música com `"stream": true`. Os três arquivos somam no máximo 8 MB.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS. `BossMusicTest` e o teste de tela provam que ela toca e para, não que é boa.
- [ ] **Step 5: Enviar as faixas ao usuário** com o mod, sem parar o trabalho.
- [ ] **Step 6: Commit.** `feat: musica do sonho, do pesadelo e do tecelao`

### Task 6: Travessia pela Cama e opções de acessibilidade

**Files:**
- Modify: `DreamTransitions.java`
- Test: `NightmareBedGameTest.java`, `TravelClientTest.java`

- [ ] **Step 1: Escrever os testes.**
  - `escurece`: usar a Cama dá Cegueira sem ícone nem partículas; ao chegar, ela sai.
  - `cancelada`: com dano ou andando 3 blocos, a Cegueira sai no mesmo tick.
  - `cegueiraAlheia`: quem já tinha Cegueira de 400 ticks continua com ela depois de cancelar.
  - `elmoDeVigilia`: com o Elmo de Vigília a travessia funciona, só não escurece.
  - Tela: com partículas no mínimo e efeito de distorção em 0, os avisos do chefe, a borda da aura do Espectro e a película do portal continuam visíveis. Uma foto de cada.
- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL.
- [ ] **Step 3: Implementar.** Guardar em `BedUse` se a Cegueira foi dada por nós, e só remover nesse caso.
- [ ] **Step 4: Rodar e ver passar.** Se algo sumir com partículas no mínimo, trocar por algo que não seja partícula e registrar.
- [ ] **Step 5: Commit.** `feat: travessia pela cama escurece a tela`

### Task 7: Desempenho e convivência com outros mods

**Files:**
- Create: `docs/compatibilidade.md`
- Modify: só o que falhar

- [ ] **Step 1: Pedir ao usuário permissão para baixar** Sodium, Iris, JEI, Xaero's Minimap e Mod Menu do Modrinth, com nome, versão e tamanho de cada um. Usar só na pasta de teste, nunca em `fabric/runs/client`.
- [ ] **Step 2: Cada mod sozinho, depois todos juntos**, com o jar de produção. Expected, em cada rodada: o jogo abre sem erro no registro; Névoa por dentro, brilho dos olhos, contorno da Lucidez e céu escuro da fase 3 aparecem; JEI lista as receitas do mod; o minimapa abre no Plano. Com Iris, sem shader e com um.
- [ ] **Step 3: Cinco jogadores.** No servidor dedicado, 2 clientes reais e 3 jogadores simulados pelo mod auxiliar, cada um num bioma e um na arena com o chefe na fase 3, por 5 minutos. Expected: acima de 18 TPS. Simulado carrega área e mobs, mas não gasta rede: anotar isso.
- [ ] **Step 4: Remover o mod.** Copiar um mundo de teste, abrir a **cópia** num servidor sem o Somnium. Expected: o Overworld abre e o jogador entra. Anotar o que se perde.
- [ ] **Step 5: Quem saiu do jogo dentro do Plano** e volta sem o mod: anotar onde aparece.
- [ ] **Step 6: Commit.** `docs: compatibilidade e desempenho`

### Task 8: Uma partida inteira, conferida por roteiro

**Files:**
- Create: `docs/guia-de-partida.md`, `ProgressionGameTest.java`

- [ ] **Step 1: Escrever o teste `caminhoCompleto`.** A partir de um inventário de itens comuns do Overworld, percorre receitas, loot e drops com os dados reais e chega ao Relógio Astral e às Asas. Falha se algum passo exigir um item sem origem. Lista os passos no registro.
- [ ] **Step 2: Rodar.** Expected: PASS. Se falhar, a progressão tem um buraco: corrigir o dado, não o teste.
- [ ] **Step 3: Conferir que o jogo ensina cada passo.** Para cada um dos 7 passos do ciclo (seção 1), escrever no guia qual texto, receita ou conquista o revela. Passo sem pista ganha uma, na descrição de uma conquista que já existe.
- [ ] **Step 4: Escrever o guia para os testadores:** o que instalar, que não devem receber dicas, e a folha a preencher: hora de cada marco, mortes, onde travaram, o que acharam da luta.
- [ ] **Step 5: Commit.** `test: caminho completo do jogador`

### Task 9: Candidata à 1.0

**Files:**
- Create: `common/src/main/resources/assets/somnium/icon.png` (256×256), `CHANGELOG.md`, `README.md`, `docs/pagina-do-mod.md`, `docs/aceite-entrega-6.md`
- Modify: `gradle.properties` (`version=1.0.0-rc.1`, `license`, `description`), `LICENSE`, `fabric.mod.json` (`icon`)

- [ ] **Step 1: Perguntar licença e nome da página**, com as recomendações acima. Sem resposta, manter a CC0 e seguir.
- [ ] **Step 2: Produzir.** Ícone pelo gerador de texturas, no estilo da 4.5. Página em português e inglês: o que é, como entrar, dependências, versões, o que não faz, licença. Seis capturas do jogo real. Créditos: GeckoLib, Fabric e o áudio próprio.
- [ ] **Step 3: Suíte completa.** Run: `./gradlew clean build :common:test :fabric:runGameTest :fabric:runClientGameTest --continue`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 4: Servidor dedicado com dois clientes**, com o jar final. Expected:
  - Um mundo da 0.5.0 abre, e quem já estava no Plano vê a aba de conquistas.
  - Os dois ouvem os mesmos avisos. A música da luta começa e para para os dois.
  - Vitória com um deles desconectado: ele ganha "Fim da Insônia" ao tocar o altar.
  - Nenhuma chave crua nos registros nem nas telas, em `pt_br` e `en_us`.
  - O jar tem no máximo 15 MB e não traz nada de teste.
- [ ] **Step 5: Revisão independente**, correções com teste que falha antes, junção na `main` e tag `v1.0.0-rc.1`.

### Task 10: Partidas de pessoas, balanceamento e 1.0.0

Não depende de quem implementa. Começa quando os relatos chegarem.

- [ ] **Step 1: Três pessoas jogam do zero**, com o guia da Tarefa 8. Somar as lutas pendentes da Entrega 5: 10 sozinho e 3 em trio.
- [ ] **Step 2: Comparar com as metas.**

| Medida | Meta | Se ficar fora, mexer primeiro em |
|---|---|---|
| Do ritual ao Fuso, mediana | 6 a 12 horas | Minério e loot, antes do chefe |
| Primeira Cama do Pesadelo | até 40 minutos no Plano | Chance da Lã |
| Luta com equipamento da 11.6 | 4 a 8 minutos | Dano em voo |
| Vitória na primeira tentativa, sozinho | no máximo metade das pessoas | Dano do Mergulho e das Agulhas |
| Vigília contra o Wither ou no Nether | ninguém a prefere à Netherite | Bônus do conjunto |

- [ ] **Step 3: Ajustar um número por vez**, com o teste dele, e anotar na especificação o antes, o depois e o relato que pediu.
- [ ] **Step 4: Versão `1.0.0`**, suíte completa, tag. Entregar ao dono o jar e a página. Publicar é com ele, e a última prova é instalar o arquivo baixado da página num cliente e num servidor limpos.

---

## O que esta entrega não faz

- NeoForge, itens cortados da seção 1 e guia dentro do jogo em forma de livro: as conquistas e as descrições cumprem esse papel.
- Mudar números antes de alguém jogar. O jogador automático indica que a luta pode estar fácil, mas ele desvia bem demais para servir de medida.
- Pendências antigas que ficam como estão, por serem raras: recarga do Allay que zera ao reiniciar, tronco que não se descasca agachado, lago na borda da Clareira que pode escorrer, árvore sobre a Cripta, chegada dentro do portal com a última Cama cercada, e flecha de ejetor ou veneno ferindo o chefe sem dono. Entram na página como limites conhecidos.
