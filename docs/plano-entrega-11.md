# Somnium, Entrega 11 (Fatia pronta): plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** O Quarto Gigante com o Bicho-Papão dentro, jogável e com acabamento final, para fixar o padrão da 2.0.

**Architecture:** O quarto é um modelo `.nbt` posto por comando. A **caixa de música** é a dona da luta, como o altar é a do Tecelão: cria o chefe e os esconderijos, que nunca vão para o disco. As regras ficam em `BogeymanRules` e `RoomLayout`, sem nada do jogo, para o JUnit.

**Tech Stack:** Java 25, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0+26.4.1, GeckoLib 5.6, JUnit 5, Fabric GameTest, Python 3 com Pillow, Blockbench 5.2.4 pelo MCP.

**Spec:** `desenho-entrega-11.md` e `somnium-2.0-especificacao.md` (seções 2, 3 e 12). Onde divergirem, vale o desenho.

## Global Constraints

- `common/` nunca importa `net.fabricmc` nem `net.neoforged`.
- Todo texto visível vem de chave de tradução, em `pt_br` e `en_us`. Todo aviso tem sinal visível **e** som com legenda.
- Nenhum ID existente é removido ou renomeado. A luta do Tecelão não muda.
- Dano de mob vale para a dificuldade Normal. O chefe nunca aplica Cegueira nem Escuridão.
- Modelos e animações nascem no Blockbench (`docs/modelos/*.bbmodel`): até 200 cubos e textura até 512×512 no chefe, 16 pixels por bloco, nenhum tom sorteado por pixel.
- Conferir no jogo com poucas fotos. Nunca copiar arte ou som da Mojang nem de outros mods.
- Trabalhar em `C:\dev\somnium`, ramo `entrega-11`, **sem criar outra pasta**. Não tocar em `fabric\runs\client`. Nada vai para a `main` sem o aval do dono. Publicar é ato dele.
- Antes de compilar ou abrir o jogo, ver se há outro Minecraft aberto. Um por vez.
- Durante a tarefa, rodar só a classe nova: `JAVA_TOOL_OPTIONS="-Dfabric-api.gametest.filter=somnium-test:<classe>*" ./gradlew :fabric:runGameTest`. A suíte completa (`./gradlew build :fabric:runGameTest`) roda antes de cada commit.
- Classe de GameTest nova entra em `fabric/src/gametest/resources/fabric.mod.json`.

## Review Focus

1. Quarto posto nos quatro giros: armários, abajures, cama e porta continuam no lugar certo para a luta. (Tarefa 3)
2. Servidor cai com o chefe dentro de um armário trancado: volta com um só chefe, abajures e armários no estado inicial. (Tarefa 4)
3. Jogador parado dentro do armário ou na boca dele quando o chefe entra, sai ou a porta fecha: ninguém sufoca nem fica preso. (Tarefa 5)
4. Chefe cercado por blocos do jogador, ou jogador numa torre de blocos: o chefe não trava nem vira alvo grátis. (Tarefa 6)
5. Dois jogadores seguram armários diferentes, ou o mesmo, ao mesmo tempo: cada um conta o próprio tempo. (Tarefa 5)

## Decisões deste plano, para conferir

| Decisão | Motivo |
|---|---|
| Cinco blocos do Casarão são antecipados da Entrega 12: papel de parede listrado e desbotado, janela, retalhos e blocos de brinquedo | Um quarto não chega à foto final com blocos provisórios |
| Paredes, piso e janelas do Quarto são versões `sealed_*`, sem item e inquebráveis, com o mesmo desenho | A especificação pede quarto inquebrável, e o bloco do jogador tem de quebrar |
| Ao dar corda, 4 dos 6 abajures se apagam; 2 ficam acesos | O jogador vê logo a diferença entre claro e escuro |
| Os armários são ligados por dentro: escondido, ele pode sair por qualquer um aberto. Os botões brilham na fresta certa | Dá sentido a "armário certo ou errado" |
| Com a cama fechada, não há Mãos. Sem abajur aceso nem luz de jogador, não há Sopro | O ataque não teria de onde vir, ou o que apagar |
| Alvo fora de alcance (torre de blocos): ele usa Mãos e volta ao armário, e **projétil não o fere no escuro**. Sem caminho por 60 ticks, desmancha em pano e reaparece no esconderijo aberto mais próximo, ou no centro | Fecha as duas saídas grátis |
| Esconderijos são entidades criadas pela caixa, não blocos | O projeto só tem ponte de desenho para entidades, e nada precisa ser salvo |

## Fatos conferidos na 26.4.1

| Assunto | Fato |
|---|---|
| Segurar o uso | O cliente repete o uso a cada 4 ticks. Vinte ticks são usos seguidos, sem intervalo maior que 10, com 20 ou mais entre o primeiro e o último |
| Luz do bloco | `level.getBrightness(LightLayer.BLOCK, pos)`. A conta é feita fora do tick: testar pelo menos 2 ticks depois de acender |
| Modelo de estrutura | Até 48 blocos por eixo. O quarto tem 29×16×29 por fora |
| Estatísticas | `Stats.CUSTOM` é um registro comum de `Identifier`; `ServerStatsCounter.sendStats` manda tudo ao cliente que pedir |
| Música de chefe | `BossMusic.pick` só sabe que há **uma** luta. Precisa saber qual |
| Névoa da Floresta | De 4 a 72 blocos |

## Arquivos

| Arquivo | Papel |
|---|---|
| `common/.../boss/bogeyman/BogeymanRules.java` | Números e ordem dos ataques |
| `common/.../boss/bogeyman/RoomLayout.java` | Posições do quarto, relativas à caixa e ao giro |
| `common/.../boss/bogeyman/MusicBoxBlockEntity.java`, `block/MusicBoxBlock.java` | Dona da luta |
| `common/.../boss/bogeyman/Bogeyman.java`, `BogeymanAttack.java`, `attack/{Lunge,Sweep,Hands,Breath}.java` | Chefe |
| `common/.../boss/bogeyman/Hideout.java` | Armário e cama que abrem e fecham |
| `common/.../boss/bogeyman/ShadowHand.java` | Mão que corre pelo chão |
| `common/.../boss/bogeyman/client/*.java` | Desenho dos três |
| `common/.../block/GiantLampBlock.java` | Abajur de 3 blocos, aceso ou não |
| `docs/ferramentas/{estruturas,texturas,sons,musica}.py` | Quarto, blocos, sons, duas músicas |
| `docs/modelos/{bogeyman,giant_wardrobe,giant_bed_skirt}.bbmodel` | Fontes dos modelos |
| Testes | `BogeymanRulesTest`, `RoomLayoutTest` (JUnit); `GiantRoomGameTest`, `BogeymanGameTest`, `HideoutGameTest`, `BogeymanAttackGameTest`; `BogeymanFightMeasure`; `BogeymanClientTest` |

---

### Task 1: protótipos P6 a P9

Cada um num ramo `spike/pN-...`, a partir da `main`. O código não entra no mod; o resultado entra em `docs/prototipos.md`.

- [ ] Abrir o ramo `entrega-11` a partir da `main` com a 1.1.0 já dentro. Rodar a suíte completa e anotar quantos testes passam: é a linha de base.
- [ ] **P6.** Registrar duas estatísticas próprias (`place/crypt`, `seen/mist_ram`) e somar no servidor. Teste de tela: o cliente pede as estatísticas e lê os dois valores. Reabrir o mundo e ler de novo. Passa se nenhum pacote próprio foi preciso.
- [ ] **P7.** Carneiro montado com pulo carregado e planar (seção 7.2), em servidor dedicado, com um repetidor TCP em Python que atrasa 75 ms em cada sentido. Vinte travessias de 12 blocos. Passa com 20 de 20 e nenhuma correção de posição do servidor maior que 0,5 bloco.
- [ ] **P8.** Fachada em blocos lisos, 41 de largura e 36 de altura, janelas altas acesas, na Floresta. Fotos a 48 e a 64 blocos, com a névoa terminando em 72, 96 e 128: seis fotos numa folha. **O dono escolhe.**
- [ ] **P9.** Mostrador e quadro em 3×3. Uma foto de cada, de frente e em ângulo. Passa sem emenda visível.
- [ ] Commit em `entrega-11`: `docs: resultado dos prototipos P6 a P9`.

### Task 2: as regras, sem o jogo

**Files:** Create `BogeymanRules.java`, `RoomLayout.java`; Test `BogeymanRulesTest`, `RoomLayoutTest`.

**Interfaces:** Produces:
- `enum Attack { LUNGE, SWEEP, HANDS, BREATH }`
- `float maxHealth(int players)`, `float damageFactor(int blockLight, boolean hidden, boolean stunned, boolean projectile)`
- `int interval(float health, float max, boolean allShut)`, `int warning(Attack)`, `float damage(Attack)`
- `boolean mustHide(int ticksOut, float lostSinceOut, float max)`
- `Sequence.next(boolean hidden, double distance, boolean bedOpen, int lights) -> Attack`, nulo se nenhum serve
- `RoomLayout`: `HALF = 13`, `HEIGHT = 14`, `LAMPS` (6), `WARDROBES` (4), `BED`, `DOOR` como deslocamentos a partir do **centro do piso**; `MUSIC_BOX = (0, 1, 7)`; `BlockPos center(BlockPos box, Direction facing)`; `BlockPos at(BlockPos center, Direction facing, Vec3i offset)`; `boolean isInside(BlockPos center, Vec3 pos)`

- [ ] Testes de regras: vida 180, 270 e 1.024 para 1, 2 e 40 jogadores. Fator 1 na luz 8, 0,2 na 7, 0 escondido, 1 atordoado na luz 0, 0 para projétil na luz 7. Intervalo 70 com metade da vida ou mais, 50 abaixo, 40 com tudo fechado, em qualquer vida. Avisos 30, 20, 30, 30; danos 8, 6, 5, 0. Esconde-se aos 160 ticks ou ao perder 27 de 180. Escondido, sempre `LUNGE`; fora, nunca. Cama fechada: nunca `HANDS`. Zero luzes: nunca `BREATH`. A mais de 5 blocos: nunca `SWEEP`.
- [ ] Testes do quarto: para os quatro giros, `center` e `at` são inversos; nenhum abajur coincide com armário, cama, caixa ou porta; com os 6 acesos, pela distância em blocos e sem obstáculos, 70% ou mais do piso tem luz 8.
- [ ] Rodar `./gradlew :common:test`: falha de compilação. Implementar. Rodar: passa.
- [ ] Commit `feat: regras da luta com o Bicho-Papao`.

Abajures: x ±7 e z −8, 0 e 8. Armários: meio de cada parede. Cama: 5×7, encostada ao norte do centro.

### Task 3: o quarto em volume

**Files:** Create `GiantLampBlock.java`, `MusicBoxBlock.java` (só o bloco); Modify `SomniumBlocks.java`, `estruturas.py`, traduções; Test `GiantRoomGameTest`.

**Interfaces:** Consumes: `RoomLayout`. Produces: modelo `somnium:giant_room`; `GiantLampBlock.LIT` e `PART` (0 a 2), luz 15 só na parte 0; `static void set(ServerLevel, BlockPos base, boolean lit)`; `MusicBoxBlock.FACING`.

- [ ] Testes: posto nos quatro giros, cada posição de `RoomLayout` tem o bloco esperado; tocar qualquer parte do abajur alterna as três; piso, parede, janela, abajur e armário resistem a TNT e a picareta; a porta não tem bloco; nenhum hostil comum nasce dentro.
- [ ] Rodar `giant_room_game_test`: falha. Implementar com blocos lisos, paredes `sealed_*` com `arena()`. Rodar: passa.
- [ ] Medir em jogo a parte do piso em luz 8 ou mais, com 6, 4 e 2 abajures. Alvo: 55% ou mais com 6. Se faltar, mover abajures em `RoomLayout`, nunca aumentar a luz do limite.
- [ ] Suíte completa. Commit `feat: Quarto Gigante em volume`.

### Task 4: a caixa de música

**Files:** Create `MusicBoxBlockEntity.java`, `Bogeyman.java` (corpo, sem ataques), renderizador simples; Modify `SomniumEntities.java`, tags `oneiric`, `no_flat_bonus` e `c:bosses`; Test `BogeymanGameTest`.

**Interfaces:** Produces: `MusicBoxBlockEntity.State { READY, FIGHTING, RESTING }`; `wind(ServerLevel, ServerPlayer)`; `onDefeated(ServerLevel)`; `boss()`, `hideouts()`; `int litLamps()`; `List<ServerPlayer> players()`. `Bogeyman.start(ServerLevel, MusicBoxBlockEntity, float maxHealth)`, `isHidden()`, `isStunned()`, `stun(int ticks)`. `noSave()` em tudo que a caixa cria.

- [ ] Testes de começo: dar corda cria um chefe com 180 de vida; 4 abajures apagam. Dezesseis tochas e 4 lanternas de jogador no quarto viram 20 itens; lava some; o que está fora do quarto fica. No Pacífico, só avisa.
- [ ] Testes de dano: golpe de 10 (armadura zerada no teste) tira 10 na luz 8, 2 na luz 7 e 0 escondido.
- [ ] Testes de fim: ninguém vivo no quarto por 200 ticks devolve tudo ao estado inicial, com vida cheia. Vencido, a caixa recusa por 24.000 ticks e depois aceita, também com o chunk descarregado no meio.
- [ ] Teste de reinício: salvar e recarregar em `FIGHTING` dá zero chefes, zero esconderijos fechados, 6 abajures acesos e caixa `READY`.
- [ ] Rodar: falha. Implementar. Rodar: passa. Suíte completa. Commit `feat: caixa de musica comanda a luta`.

### Task 5: esconderijos

**Files:** Create `Hideout.java`; Modify `MusicBoxBlockEntity.java`, `Bogeyman.java`; Test `HideoutGameTest`.

**Interfaces:** Produces: `Hideout.isShut()`, `isBed()`, `Vec3 mouth()`, `hold(ServerPlayer)`; `Bogeyman.enter(Hideout)`, `leave(Hideout)`. Constantes `HOLD_TICKS = 20`, `SHUT_TICKS = 300`, `STUN_TICKS = 80`.

- [ ] Testes: 19 ticks de uso não fecham, 20 fecham por 300. Parar por mais de 10 zera. Dois jogadores com 10 ticks cada, no mesmo, não fecham. Fechar com o chefe dentro o põe na boca, atordoado por 80 ticks e com dano total no escuro; fechar outro não o afeta.
- [ ] Teste: jogador dentro do vão quando a porta fecha é posto na boca, sem dano. Teste: com os 5 fechados, em 400 ticks o chefe nunca some, nunca sai do quarto e ataca a cada 40.
- [ ] Rodar: falha. Implementar. Rodar: passa. Suíte completa. Commit `feat: armarios e cama que se trancam`.

### Task 6: os quatro ataques

**Files:** Create `BogeymanAttack.java` (mesma forma de `WeaverAttack`), `attack/*.java`, `ShadowHand.java`; Modify `Bogeyman.java`; Test `BogeymanAttackGameTest`.

- [ ] Bote: 8 de dano na linha, até 8 blocos, 30 ticks depois do aviso; quem saiu da linha não sofre; nunca atravessa parede.
- [ ] Varrida: 6 de dano a 4,5 blocos à frente, 0 às costas, 0 com escudo.
- [ ] Mãos: 3 mãos, 60 ticks, 5 de dano uma vez por mão; a mão para no primeiro bloco com luz 8.
- [ ] Sopro: apaga os 2 abajures acesos mais próximos; tocha a 6 blocos vira 1 item, a 7 fica.
- [ ] Ritmo: em 2.000 ticks, os intervalos seguem `BogeymanRules`. Alvo sobre pilar de 6 blocos: em 400 ticks o chefe não fica parado mais de 60. Chefe cercado de blocos: sai em até 80 ticks.
- [ ] Rodar: falha. Implementar. Rodar: passa. Suíte completa. Commit `feat: ataques do Bicho-Papao`.

### Task 7: medir a luta

**Files:** Create `BogeymanFightMeasure.java`, a partir do `Fighter` de `WeaverFightMeasure`, fora da suíte.

- [ ] Dez lutas ao mesmo tempo, Diamante sem encantamento, com reação de 10 ticks e um erro em cinco. O lutador acende o abajur apagado mais próximo e, com o chefe escondido, segura o armário certo metade das vezes.
- [ ] Imprimir duração, mortes, dano por ataque e parte do dano dada na luz. Alvo: mediana de 2.400 a 4.200 ticks.
- [ ] Se faltar, ajustar só vida e armadura, e registrar o que mudou no desenho. Feito: vida 180 → 400 e armadura 4 → 10; mediana de 958 para 2.471 ticks (menor 1.879, maior 3.423). As vidas citadas nas tarefas 2 e 4 são as anteriores. Commit `test: medida da luta com o Bicho-Papao`.
- [ ] **Etapa B cumprida:** avisar o dono, com o comando para jogar em volume.

### Task 8: o Bicho-Papão no Blockbench

**Files:** Create `docs/modelos/bogeyman.bbmodel`, `giant_wardrobe.bbmodel`, `giant_bed_skirt.bbmodel`, `geckolib/{models,animations}/entity/*.json`, texturas; Modify renderizadores.

- [ ] Modelo a partir de `conceitos/bogeyman_conceito.bbmodel`, refeito com ossos: raiz, tronco, cabide, capuz (duas metades, para o zíper), braços em 3 partes, 6 dedos por mão, pernas, 4 trapos com atraso, camiseta. `check_model` sem problema de geometria.
- [ ] Textura com as rampas da folha de conceito, por `detail_cubes` com luz do alto à esquerda, sem sorteio. Camada de brilho: botões sempre; linha da costura só na luz.
- [ ] Dez animações: parado, andar, sair, entrar, bote, varrida, sopro, na luz, preso, morte (60 ticks, desmancha em roupas e sobra um ursinho). Cada uma com antecipação e acomodação; trapos chegam depois.
- [ ] Armário: porta fechada, fresta com botões, aberta, trancada. Colcha: solta e puxada.
- [ ] `faces.py` sem faces no mesmo plano. Teste de tela: uma foto de cada ato. Lista 2.3 inteira conferida e anotada.
- [ ] Suíte completa. Commit `feat: Bicho-Papao com modelo, textura e animacoes`.

### Task 9: o quarto acabado

**Files:** Modify `estruturas.py`, `texturas.py`; Create texturas, modelos e receitas dos cinco blocos.

- [ ] Cinco blocos com item, receita e tradução; suas versões `sealed_*` usam o mesmo desenho.
- [ ] Móveis no dobro do tamanho: cama, 4 armários, abajures, estante, baú de brinquedos, cavalinho, blocos de letras. Rodapé, moldura e vigas: nenhum trecho de parede maior que 5×5 sem relevo.
- [ ] `GiantRoomGameTest` continua passando sem mudança. A luz com 6 abajures continua em 55% ou mais.
- [ ] Andar pelo quarto no jogo e conferir a lista 2.4, no que vale para um cômodo. Commit `feat: Quarto Gigante acabado`.

### Task 10: sons e música

**Files:** Modify `sons.py`, `musica.py`, `SomniumSounds.java`, `sounds.json`, `BossMusic.java`, traduções.

**Interfaces:** `BossMusic.track(Identifier sound)`; a escolha olha qual chefe está à vista do cliente.

- [ ] Sons: porta que range, dois botões acendendo, passo de pano, bote, varrida, mãos, sopro, dor na luz, preso, morte, abajur, tranca, corda da caixa. Todos com legenda; o aviso de cada ataque é diferente dos outros.
- [ ] Músicas: melodia da caixinha, que falha no fim, e o tema da luta, feito da mesma melodia. Níveis de `musica.py`.
- [ ] Teste: com o Tecelão toca `music.boss`, com o Bicho-Papão toca a dele, e as duas param no fim. `SoundGameTest` passa. Commit `feat: sons e musica do Bicho-Papao`.

### Task 11: prova

- [ ] Medir de novo a luta (Tarefa 7) e o custo por tick do quarto cheio: menos de 3 ms. Registrar o tamanho do arquivo antes e depois.
- [ ] Servidor dedicado com dois clientes: começar, trancar, vencer, reiniciar no meio.
- [ ] Fotos fixas: longe, perto, de dentro, no escuro. Com e sem shader, **se** Iris e Sodium já existirem para a 26.4.1; senão, registrar que falta.
- [ ] Versão `2.0.0-alpha.1`, histórico, `aceite-entrega-11.md` com o que cada peça custou e o que não foi provado.
- [ ] Revisão do ramo inteiro. Suíte completa. Entregar as fotos e o comando ao dono: **ele aprova a foto e a luta**.
