# Somnium, Entrega 5 (O Tecelão de Pesadelos): plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Um jogador quebra a Ampulheta no altar, enfrenta o Tecelão em três fases, vence, busca o Fuso no altar e faz o Relógio Astral ou as Asas do Crepúsculo.

**Architecture:** O **altar** é o dono da luta: guarda vida, carga, participantes e recompensas. O chefe é descartável, nunca vai para o disco e renasce do altar com a vida salva. A fase é sempre calculada pela vida. Tudo o que o chefe cria (clones, Vexes, teias) guarda quem o criou e some quando ele some. As contas ficam em `FightRules`, sem nada do jogo, para o JUnit.

**Tech Stack:** Java 25, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0+26.4.1, GeckoLib 5.6, JUnit 5, Fabric GameTest, Python 3 com Pillow, ffmpeg para o disco.

**Spec:** `somnium-especificacao.md` 1.7 (seções 4.5, 5, 6, 7, 11 e 14). Ordem e provas: `plano-entregas-2-a-6.md`.

## Global Constraints

- `common/` nunca importa `net.fabricmc` nem `net.neoforged`.
- Todo texto visível vem de chave de tradução, em `pt_br` e `en_us`.
- Danos, tempos, recargas e chances são os da especificação, sem arredondar. Dano de mob vale para a dificuldade Normal; Fácil e Difícil seguem a escala do jogo.
- Todo aviso tem sinal visível **e** som com legenda.
- Visual da seção 4.5. No Pesadelo, brilho sem luz de bloco.
- Sons provisórios apontam para eventos do jogo. Nunca copiar áudio ou textura da Mojang.
- Conferir o visual com poucas fotos, sem folhas de comparação.
- Antes de usar uma classe do jogo, abrir o código dela na 26.4.1.
- Trabalhar na branch `entrega-5`. Nunca tocar em `fabric/runs/client`.
- Durante a tarefa, rodar só a classe nova, com `JAVA_TOOL_OPTIONS="-Dfabric-api.gametest.filter=somnium-test:<classe>*"`. A suíte completa roda antes de cada commit. Um Minecraft por vez.

## Review Focus

1. Servidor cai ou o chunk descarrega no meio da luta: ao voltar há um só chefe, com a vida de antes, e nenhum resto. (Tarefa 3)
2. Mundo da 0.4.0, com altar e casulo já gerados: a luta funciona sem mundo novo. (Tarefa 3)
3. Quem ajudou, morreu ou saiu do servidor antes do fim: a recompensa continua à espera. (Tarefa 7)
4. Um golpe enorme, como o da Maça em queda, não pula fase nem mata o chefe de uma vez. (Tarefa 2)
5. Jogador que se esconde (caixa de blocos, pilar, ilha de baixo, tiro de longe) não vence de graça. (Tarefas 2 e 4)

## Decisões deste plano, para conferir

| Decisão | Motivo |
|---|---|
| **Em voo, o chefe recebe metade do dano.** Pairando, atordoado ou exausto, recebe tudo | Com 350 de vida e dano inteiro, a conta dá de 0,7 a 2,3 minutos. A meta é 4 a 8. Aumentar a vida não resolve em grupo: o jogo trava em 1.024. Metade ainda pode ser pouco (1,1 a 2,9), então a Tarefa 6 mede e ajusta antes da arte |
| **Recompensa pessoal fica guardada no altar.** Cada participante toca e recebe a sua, sem prazo | Com 60 segundos de reserva, quem morresse longe perderia o Fuso para outro ou para o tempo. Também dispensa mexer em funil e em item no chão |
| Um golpe não atravessa a fase: a vida para em 65% e em 30% | Sem isso, uma Maça em queda pularia a luta |
| Fase 3 começa em 30% exatos: 105 de 350 já é fase 3 | O roteiro dizia fase 2, contra o "30% a 0%" da especificação |
| O chefe atravessa blocos, em rota calculada. Órbita de raio 10, dentro dos pilares | Não há como ficar preso. O corpo tem 2,5 de largura e os pilares começam a 14 |
| Pilar e piso barram o Mergulho, que conta como erro e abre a janela de 70 ticks | "Servem de cobertura", diz a 11.1. Bloco de jogador quebra, conforme `mob_griefing`; se a regra proíbe, o chefe atravessa |
| Bloquear o Mergulho com escudo também conta como erro dele | Quem defendeu bem ganha a abertura |
| Dano vindo de mais de 28 blocos do centro não conta | É o raio da arena com as ilhas. Impede vencer com arco de um abrigo distante |
| Cada Teia fere uma vez por jogador | Com 60 ticks de contato seriam 30 de dano, contra os 5 escritos |
| Durante os Clones, o Mergulho vira Agulhas | Só o verdadeiro mergulha: ele se entregaria |
| O Sino de Mão que alcança um dos três atinge todos | A arena tem 36 blocos e o Sino, 16 de raio. Da beira, o mais próximo fica a 15,7 |
| Criativo mantém a luta viva, mas não é alvo. Espectador não conta | Para dar para testar sem a luta acabar sozinha |
| No Pacífico o altar não desperta e avisa | Mobs não ferem no Pacífico, e o Fuso sairia de graça |
| Retomar mantém a vida máxima da invocação. Curado por inteiro, é luta nova | Impede entrar em grupo e terminar sozinho com vida menor, ou o contrário |
| Impulso das Asas exige mais de 4 de durabilidade | A Elytra do jogo também nunca se quebra em uso |

## Fatos conferidos na 26.4.1

| Assunto | Fato |
|---|---|
| Altar já gerado | `Level.getBlockEntity` cria o que falta no primeiro acesso. Não precisa de mundo novo |
| Vida máxima | O atributo vai de 1 a 1.024 |
| Levitação VI por 40 ticks | Sobe 9,94 blocos e a queda dá 7 de dano. Com as Calças de Vigília (20 ticks): 4,5 blocos, 2 de dano. A Levitação zera a queda acumulada, então só conta o que se cai depois |
| Espada de Diamante | 6,30 por golpe com armadura 6. De Vigília, com os 25%: 8,18, com ou sem Despertar |
| Desviar do Mergulho | Sair da linha pede 1,55 bloco: 8 ticks andando. O aviso dá 24 |
| Arma da flecha | `DamageSource.getWeaponItem()` devolve o arco que atirou |
| Barra do chefe | `ServerBossEvent` pede um UUID. `setDarkenScreen` escurece céu e névoa |
| Zona de tempo | `TimeZones.apply` é renovada pelo dono a cada tick e acaba com ele. `place` não pode ser cancelada |
| Escudo | Bloqueia `mob_attack` e `mob_projectile`. `indirect_magic` ignora armadura e escudo |
| Horário | `server.clockManager().moveToTimeMarker(relógio, ClockTimeMarkers.DAY / NIGHT)`, com o relógio em `dimensionType().defaultClock()` |
| Chuva | `server.setWeatherParameters(limpo, 0, false, false)` |
| Regra de jogo | `GameRule` tem construtor público e `BuiltInRegistries.GAME_RULE` é aberto: não precisa de ponte |
| Bloco com estado | `BlockEntityType` também tem construtor público |
| Ferraria | `smithing_transform` parte dos componentes da base: encantamentos, nome e desgaste passam |
| Planar | Multiplicar a velocidade guardada não dá 40%, porque ela volta na conta do tick seguinte. O corte vale só para o deslocamento |
| Impulso | 1,19 bloco por tick sobe 8 |
| Asas nas costas | Camada `wings` do equipamento, sem código. Sem `use_player_texture`, senão a capa do jogador cobre a textura |

## Arquivos

Em `common/src/main/java/dev/somnium/`:

| Arquivo | Responsabilidade |
|---|---|
| `boss/FightRules.java` | Fases, vida, sequência, recargas. Puro |
| `boss/WeaverAltarBlockEntity.java` | Dono da luta: estado, vida, participantes, recompensas, casulo |
| `block/WeaverAltarBlock.java` (existe) | Toque e Ampulheta, repassados ao altar |
| `boss/NightmareWeaver.java` | Voo, dano, barra, qual ataque agora |
| `boss/WeaverAttack.java` | Um ataque: aviso, execução, fim. Uma classe por ataque em `boss/attack/` |
| `boss/WeaverClone.java` | Subclasse com 1 de vida, sem barra nem loot |
| `boss/InsomniaNeedle.java`, `boss/TemporalWeb.java` | Projétil e teia |
| `boss/client/` | Renderizadores |
| `item/AstralClock.java`, `item/TwilightWings.java` | Os dois prêmios |
| `mixin/client/LivingEntityFlightMixin.java` | Descida 40% mais lenta |

Mudam: `DialPiece` (expor o casulo), `DialStoneBlock` (`LIT`), `BellEffects`, `DistortedVex`, `TimeZones` (expor o contorno), `SomniumSavedData`, registros, traduções, `sounds.json`.

---

### Task 1: Regras da luta

**Files:**
- Create: `boss/FightRules.java`
- Test: `common/src/test/java/dev/somnium/boss/FightRulesTest.java`

**Interfaces:**
- Produces:
  - `enum Attack { NEEDLES, WEB, DIVE, CLONES, CALL, INVERSION, POCKETS, SPIRAL }`
  - `static int phase(float health, float max)`, `static float maxHealth(int players)`, `static float floorOf(int phase, float max)`
  - `static int interval(int phase)`, `static int warning(Attack attack)`
  - `final class Sequence { Attack next(int phase, boolean clonesOut); void tick(); }`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `fases` | De 350: 228 é 1; 227,5 e 106 são 2; 105 é 3 |
| `vida` | 1 a 5 jogadores: 350, 525, 700, 875, 1.024. Com 10: 1.024. Com 0: 350 |
| `piso` | `floorOf(1, 350)` = 227,5. `floorOf(2, 350)` = 105. `floorOf(3, 350)` = 0 |
| `intervalos` | 90, 70, 56 |
| `avisos` | Agulhas 16, Teia 30, Mergulho 24, Clones 20, Chamado 20, Inversão 24, Bolsões 20, Espiral 24 |
| `fase1` | Agulhas, Teia, Agulhas, Teia, Mergulho, e de novo |
| `fase2` | Começa por Clones. Clones nunca a menos de 440 ticks do anterior, Chamado nunca a menos de 600. Com clones em campo, nunca Mergulho |
| `fase3` | Espiral depois de cada 3 ataques. Inversão a 360 e Bolsões a 300. Clones e Chamado nunca. 500 ataques seguidos |

- [ ] **Step 2: Rodar e ver falhar.** Run: `./gradlew :common:test --tests '*FightRulesTest'`. Expected: FAIL, classe não existe.
- [ ] **Step 3: Implementar.** Um ataque com recarga entra no lugar do próximo comum assim que fica pronto. A sequência comum continua de onde parou. Com dois prontos, vai o que espera há mais tempo.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: regras da luta do tecelao`

### Task 2: O chefe voa e apanha

**Files:**
- Create: `boss/NightmareWeaver.java`, `boss/WeaverAttack.java`, `boss/client/WeaverRenderer.java`, modelo provisório, `data/c/tags/entity_type/bosses.json`
- Modify: `SomniumEntities`, tags `oneiric` e `no_flat_bonus`, traduções
- Test: `WeaverGameTest.java`

**Interfaces:**
- Consumes: `FightRules`
- Produces:
  - `static NightmareWeaver NightmareWeaver.wake(ServerLevel level, BlockPos center, float health, float maxHealth)`
  - `BlockPos center()`, `int phase()`, `boolean isOpen()` (pairando, atordoado ou exausto), `void open(int ticks, Vec3 where)`, `List<ServerPlayer> targets()`, `Set<UUID> attackers()`
  - `interface WeaverAttack { void warn(NightmareWeaver boss, int tick); boolean run(NightmareWeaver boss, int tick); }`: `run` devolve falso quando acabou

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `orbita` | 6.000 ticks: distância horizontal ao centro de até 11, altura de 6 a 8 acima do piso, nunca parado por 20 ticks |
| `imune` | Queda, parede, Lentidão, Levitação e empurrão não fazem nada. Não entra em barco nem em portal |
| `danoVigilia` | Aberto: espada de Diamante tira 6,30. De Vigília, 8,18. De Vigília com Despertar V, 8,18. Flecha de arco com Despertar: ×1,25 |
| `danoEmVoo` | O mesmo golpe em voo tira metade |
| `golpeEnorme` | 1.000 de dano com vida cheia deixa 227,5 e abre 40 ticks sem dano. Outros 1.000 deixam 105. O terceiro mata |
| `deLonge` | Flecha de quem está a 29 blocos do centro: 0. A 27: conta |
| `ampulheta` | A bolha não muda a velocidade dele |
| `naoSalva` | Salvar e recarregar o chunk: nenhum chefe no disco |
| `barra` | Quem está a 48 blocos vê a barra; a 49, não. Ao sumir o chefe, some a barra |

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL, entidade não existe.
- [ ] **Step 3: Implementar.**
  - Corpo de 2,5 × 2,2, asas sem colisão, `noPhysics`, sem gravidade. A caixa de desenho cobre as asas, senão ele some na borda da tela.
  - Ordem do dano: distância, invulnerabilidade, voo (×0,5), Vigília (×1,25), armadura, piso da fase.
  - A fase só sobe durante a luta. A 2 abre 40 ticks sem dano e `setDarkenScreen(true)`. A 3 não tem pausa.
  - Alvo: sorteado entre os jogadores a até 28 blocos do centro; se não houver, o mais próximo até 48.
  - Modelo provisório: caixas no tamanho final, com os anéis já separados.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: tecelao em voo, com barra e regras de dano`

### Task 3: Altar, casulo e abandono

**Files:**
- Create: `boss/WeaverAltarBlockEntity.java`
- Modify: `WeaverAltarBlock.java`, `DialPiece.java`, `SomniumBlocks.java`
- Test: `WeaverAltarGameTest.java`

**Interfaces:**
- Consumes: `NightmareWeaver.wake`, `FightRules.maxHealth`
- Produces:
  - `enum State { SLEEPING, FIGHTING, REFORMING }`; campos salvos `charged`, `health`, `maxHealth`, `reformTicks`, `participants`
  - `void onDefeated(NightmareWeaver boss)`, `void joined(UUID player)`
  - `static Iterable<BlockPos> DialPiece.cocoon(BlockPos center)`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `semAmpulheta` | Mão vazia, Sino de Mão e Membrana Estelar não despertam nem se gastam |
| `desperta` | Ampulheta com 1 uso serve e some inteira. Casulo some, 1 chefe com 350. No Criativo ela não some |
| `duasAmpulhetas` | Dois jogadores no mesmo tick: uma gasta, um chefe |
| `escala` | 3 jogadores a até 48 blocos: 700. Espectador não conta |
| `abandono` | Ninguém a 48 por 199 ticks: luta. Aos 200: dorme e o casulo volta. Com vida 100 de 350, em 20 ticks tem 117,5 |
| `retoma` | Tocar antes do fim da cura: volta com a vida atual e sem Ampulheta. Curado por inteiro: vida refeita pelo número de jogadores |
| `recarrega` | Salvar e reabrir em cada estado: vida, carga e tempo iguais. Em luta: um chefe só, na mesma fase |
| `mundoAntigo` | Altar posto sem dado salvo, como na 0.4.0: a Ampulheta funciona |
| `derrota` | Carga some. Aos 1.199 ticks não há casulo; aos 1.200, há. Exige outra Ampulheta |
| `casuloOcupado` | Com um jogador no lugar, o casulo espera ele sair |
| `pacifico` | Não desperta, não gasta, e avisa |

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL.
- [ ] **Step 3: Implementar.**
  - Em `FIGHTING`, a cada tick: sem chefe vivo, cria um com a vida salva; com chefe, copia a vida dele. É isso que resolve queda do servidor.
  - Participa quem fere o chefe ou pisa a até 28 blocos do centro durante a luta.
  - Curar é `maxHealth × 0,0025` por tick, direto no altar, sem entidade.
  - Dormindo, o casulo solta partículas e pulsa baixo, com legenda. Carregado, o altar brilha.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: altar que desperta, guarda e retoma a luta`

### Task 4: Fase 1

**Files:**
- Create: `boss/attack/{Needles,Web,Dive}.java`, `boss/InsomniaNeedle.java`, `boss/TemporalWeb.java`, renderizadores
- Modify: `SomniumEntities`, `sounds.json`, traduções
- Test: `WeaverPhaseOneGameTest.java`

**Interfaces:**
- Consumes: `WeaverAttack`, `NightmareWeaver.open`
- Produces: `static Vec3 Dive.end(ServerLevel level, Vec3 from, Vec3 aim, BlockPos center)`; `InsomniaNeedle.shoot(NightmareWeaver boss, Vec3 aim, boolean harmless)`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `agulhas` | Aviso de 16 ticks, depois 5 projéteis a 10° um do outro. Cada um tira 7. Escudo: 0. Atrás de um pilar: 0 |
| `teia` | Antes de 30 ticks: 0. Parado no cruzamento: 5 e Lentidão II por 60 ticks, uma vez só. A 1 bloco da linha: 0. Some aos 90 |
| `mergulho` | Mira onde o alvo estava no início do aviso. Parado: 12. Quem anda 2 blocos de lado: 0 |
| `erro` | Depois de errar: 70 ticks a 1,5 bloco do piso, com `isOpen()` |
| `escudoNoMergulho` | 0 de dano e 70 ticks aberto |
| `pilar` | Alvo atrás de um pilar: o chefe para antes dele e fica aberto. O pilar continua inteiro |
| `caixa` | Alvo fechado em pedregulho: os blocos da linha quebram. Com `mob_griefing` falso: não quebram, e o golpe chega |
| `beira` | Alvo na ilha de baixo ou no ar: o chefe termina a até 16 do centro e nunca abaixo de 1,5 acima do piso |

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL.
- [ ] **Step 3: Implementar.**
  - Agulha: reta, 1,2 bloco por tick, sem gravidade, 60 ticks de vida. A mira é a do fim do aviso.
  - Teia: duas linhas de 7 × 0,6 × 1, em cruz ou em X, sorteado. Nasce no chão sob o jogador; se não houver chão a 4 blocos, no piso do mostrador.
  - Mergulho: 1,2 bloco por tick. Fere cada jogador uma vez. `Dive.end` para no primeiro bloco indestrutível.
  - Quebra o bloco cujo `getDestroySpeed` seja 0 ou mais, com drop.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: agulhas, teia temporal e mergulho`

### Task 5: Fase 2

**Files:**
- Create: `boss/attack/{Clones,Call}.java`, `boss/WeaverClone.java`
- Modify: `BellEffects.java`, `DistortedVex.java`
- Test: `WeaverPhaseTwoGameTest.java`

**Interfaces:**
- Consumes: Tarefas 2 a 4
- Produces: `void NightmareWeaver.hearHandBell(ServerLevel level)`, `void DistortedVex.serve(NightmareWeaver boss)`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `clones` | 3 Tecelões a 120° na mesma órbita. Somem aos 240 ticks. Agulha de clone: 0 de dano |
| `acertarClone` | Ele some e quem acertou fica Cego por 60 ticks, com espada ou flecha. Com Elmo de Vigília: sem Cegueira |
| `sino` | Da beira da arena: clones somem e o real fica aberto por 50 ticks. Segundo toque no mesmo uso: nada. No uso seguinte: vale de novo |
| `sinoComum` | Sino de bloco não afeta clones |
| `vexes` | Duas chamadas seguidas: nunca mais de 2. Não saem de 16 blocos do centro |
| `semRestos` | Matar o chefe, abandonar a luta e recarregar o chunk: zero clones e zero Vexes invocados. Vex comum por perto continua |

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL.
- [ ] **Step 3: Implementar.**
  - Clone é outro `EntityType`, com o mesmo nome visível: sem loot, sem barra, 1 de vida.
  - O que o chefe cria não é salvo e some no tick em que o dono não existe mais.
  - Os anéis do real giram no sentido horário e os dos clones no contrário. Só o real faz tique-taque grave, a cada 20 ticks, com legenda.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: clones oniricos e chamado da paralisia`

### Task 6: Fase 3 e medição da luta

**Files:**
- Create: `boss/attack/{Inversion,Pockets,Spiral}.java`
- Modify: `DialStoneBlock.java` (`LIT`), modelos e estados do mostrador, `TimeZones.java`
- Test: `WeaverPhaseThreeGameTest.java`, `WeaverFightClientTest.java`

**Interfaces:**
- Consumes: `TimeZones.apply`, `Dive`
- Produces: `static void WeaverAltarBlockEntity.light(ServerLevel level, BlockPos center, boolean lit)`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `inversao` | Do piso, o jogador sobe de 9 a 12 blocos. Com 20 de vida e nada equipado, sobrevive à queda. Com Calças de Vigília, sobe de 4 a 5. Só afeta quem está a até 28 blocos do centro |
| `bolsoes` | 2 esferas de raio 4. Flecha dentro: 15% da velocidade. Jogador: normal. Aos 160 ticks, ou com o chefe morto, a flecha volta ao normal |
| `espiral` | Após 3 ataques: 3 mergulhos com aviso de 24 e pausa de 20. Depois, 90 ticks aberto no centro, ao alcance da espada de quem está no piso |
| `luz` | Fase 3 acende horas, ponteiros e engrenagem do mostrador. Morte, abandono e recarga do chunk apagam. O brilho não muda a luz do bloco |

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL.
- [ ] **Step 3: Implementar.** Uma esfera no alvo, outra no ponto oposto do mostrador. O chefe as renova a cada tick com `apply` e desenha o contorno. Exausto, ele pousa sobre o altar.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Medir a luta inteira, ainda com o modelo provisório.** `WeaverFightClientTest`: um jogador automático, de armadura de Diamante com Proteção IV, espada, arco e escudo, que desvia e ataca com 50% de acerto no arco. 10 lutas aceleradas, 5 com equipamento simples e 5 com Afiação V e Força V.
  - Alvo: mediana de cada grupo entre 4 e 8 minutos, e nenhum ataque causando mais da metade das mortes.
  - Se ficar curta, ajustar nesta ordem e parar assim que entrar na faixa: dano em voo de 0,5 para 0,25; pairar após erro de 70 para 50 ticks; vida de 350 para 450. Anotar o que mudou na especificação.
- [ ] **Step 6: Commit.** `feat: colapso temporal e duracao da luta medida`

### Task 7: Vitória e recompensas

**Files:**
- Create: `loot_table/entities/nightmare_weaver.json`, `loot_table/gameplay/weaver_first.json`, `loot_table/gameplay/weaver_again.json`, itens `weaver_spindle` e `music_disc_insomnia`, bloco `weaver_head`, `jukebox_song/insomnia.json`, `docs/ferramentas/musica.py`
- Modify: `WeaverAltarBlockEntity.java`, `NightmareWeaver.java`, `SomniumSavedData.java`
- Test: `WeaverRewardGameTest.java`, `TravelDataGameTest.java`

**Interfaces:**
- Consumes: `participants`, `onDefeated`
- Produces: `boolean SomniumSavedData.markVictory(UUID player)`, verdadeiro na primeira; `SomniumItems.WEAVER_SPINDLE`

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `tresParticipantes` | Cada um toca o altar e recebe 1 Fuso, 1 disco e 1 cabeça. Tocar de novo: nada |
| `naoParticipou` | Quem ficou a 60 blocos não recebe |
| `morreuLonge` | Feriu o chefe, morreu e renasceu longe: recebe ao voltar, mesmo 20 minutos depois e com o servidor reiniciado |
| `mochilaCheia` | O que não cabe cai aos pés dele |
| `duasVitorias` | Vencer de novo sem ter buscado: recebe as duas |
| `buscaAntesDeInvocar` | Com recompensa guardada e Ampulheta na mão: o primeiro toque entrega e não gasta a Ampulheta |
| `livres` | No chão do mostrador: 4 a 8 Membranas e 2 a 4 Cristais; livro em 50%, metade Lucidez II e metade Passo de Nuvem II. Com Saque III: até 11 e 7 |
| `chances` | Segunda vitória, 40.000 sorteios: disco 15% e cabeça 25%, com até 1 ponto |
| `experiencia` | 500 se alguém venceu pela primeira vez, 150 se não. Vale mesmo que o último golpe não seja de jogador |
| `semRestos` | 100 ticks após a morte: zero clones, Vexes invocados, teias, bolsões e agulhas |
| `dadosAntigos` | Arquivo de viagem da 0.4.0 abre e mantém camas e pontos de volta |

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL.
- [ ] **Step 3: Implementar.**
  - Morte em 60 ticks, com animação própria. Experiência calculada antes de marcar a vitória.
  - Com algo guardado, o altar solta partículas douradas. Quem venceu recebe um aviso na tela.
  - Cabeça: bloco de 4 direções com partículas, usável na cabeça como a Abóbora Esculpida, sem tapar a visão.
  - Disco: faixa original de 90 segundos, sintetizada por `musica.py` e salva em `.ogg` mono. Comparador 13.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: recompensas do tecelao guardadas no altar`

### Task 8: Relógio Astral

**Files:**
- Create: `item/AstralClock.java`, receita, desbloqueio, textura
- Modify: `SomniumItems.java`, `Somnium.java` (regra), traduções
- Test: `AstralClockGameTest.java`

**Interfaces:**
- Consumes: `SomniumItems.WEAVER_SPINDLE`
- Produces: `static GameRule<Boolean> AstralClock.RULE`, id `somnium:astral_clock`, ligada por padrão

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `alterna` | De dia vira noite; de noite vira dia. Gasta 5 níveis e entra em recarga de 1.200 ticks |
| `chuva` | Agachado, com chuva ou trovoada: limpa e gasta 3. Sem chuva: não gasta nem entra em recarga |
| `semNivel` | Com 4 níveis, ou 2 agachado: nada acontece e nada é gasto. No Criativo funciona de graça |
| `foraDoOverworld` | No Plano e no Nether: nada acontece, e avisa |
| `regra` | Desligada: nada acontece, e avisa |
| `receita` | E R E / C F C / E . E, com 4 Engrenagens Espectrais, 1 Relógio, 2 Cristais e 1 Fuso |

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL.
- [ ] **Step 3: Implementar.** `isBrightOutside()` decide entre `NIGHT` e `DAY`. Os testes devolvem o horário e o tempo ao fim, porque o relógio é do servidor inteiro.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: relogio astral`

### Task 9: Asas do Crepúsculo

**Files:**
- Create: `item/TwilightWings.java`, receita de ferraria, `equipment/twilight_wings.json`, texturas, `mixin/client/LivingEntityFlightMixin.java`
- Modify: `client/CloudMovement.java`, `ServerPlayerMixin.java`, tags `enchantable/durability` e `enchantable/equippable`, `somnium.mixins.json`
- Test: `TwilightWingsGameTest.java`, `MovementClientTest.java`

**Interfaces:**
- Consumes: `SomniumItems.WEAVER_SPINDLE`, `CloudMovement.tick`
- Produces: `static boolean TwilightWings.canLaunch(Player player)`, usado pelo cliente e pelo servidor

- [ ] **Step 1: Escrever os testes.**

| Teste | Afirma |
|---|---|
| `ferraria` | Fuso + Elytra com Inquebrável III e 100 de desgaste + Membrana: Asas com o mesmo encantamento e desgaste |
| `conserto` | Membrana Estelar conserta. Aceita Inquebrável e Remendo na bigorna |
| `impulso` (cliente) | Agachar e pular no chão: sobe de 7,5 a 8,5, gasta 4 e entra em recarga de 200 ticks. No ar, em recarga ou com 4 ou menos de durabilidade: pulo comum e nada gasto |
| `semFoguete` (cliente) | Abrir as asas no alto do impulso: ainda planando 40 ticks depois |
| `descida` (cliente) | Planando em linha reta por 100 ticks: agachado desce 60% do que desce em pé, com 3 pontos de folga. A Elytra comum não muda |
| `comManto` | Trocar Manto por Asas no ar não dá pulo extra |

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL.
- [ ] **Step 3: Implementar.** O cliente move e o servidor cobra, os dois pela mesma `canLaunch`. O mixin envolve a chamada de `move` em `travelFallFlying` e multiplica só o Y negativo por 0,6.
- [ ] **Step 4: Rodar e ver passar.** Expected: PASS.
- [ ] **Step 5: Commit.** `feat: asas do crepusculo`

### Task 10: Arte final

**Files:**
- Modify: `docs/ferramentas/criaturas.py`, `docs/ferramentas/texturas.py`, modelo, animações e texturas do chefe, casulo, cabeça, itens e sons
- Test: `CreatureClientTest.java`

- [ ] **Step 1: Escrever o teste.** `tecelaoCompleto`: as animações `fly`, `spread`, `scream`, `dive`, `hover`, `exhausted`, `transition` e `death` existem no arquivo e tocam sem aviso no registro. Cada um dos 8 avisos tem som com legenda nos dois idiomas.
- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL, faltam animações.
- [ ] **Step 3: Modelar no Blockbench.**
  - Entre Phantom esquelético e mariposa: tórax de costelas, crânio alongado, asas de cerca de 9 blocos rasgadas em fios, dois anéis de engrenagem partida em volta do corpo.
  - Brilho só em olhos, runas dos anéis e fios. Na fase 3, parte do brilho passa de roxo para azul e dourado.
  - Cada aviso muda a silhueta, para ser lido contra o céu escuro: asas abertas nas Agulhas, corpo recolhido no Mergulho.
  - Casulo: fios sobre uma forma dobrada que se adivinha. Ao romper, os fios se soltam.
- [ ] **Step 4: Rodar e ver passar**, e olhar uma foto por fase. Expected: PASS, sem faces coincidentes em `check_model`.
- [ ] **Step 5: Commit.** `feat: arte final do tecelao`

### Task 11: Aceite

**Files:**
- Modify: `gradle.properties` (versão 0.5.0)
- Create: `docs/aceite-entrega-5.md`

- [ ] **Step 1: Suíte completa.** Run: `./gradlew clean build :common:test :fabric:runGameTest :fabric:runClientGameTest --continue`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 2: Servidor dedicado com dois clientes**, com o jar final. Expected:
  - Um mundo criado na 0.4.0 abre, e a arena dele funciona.
  - Os dois veem a mesma barra, os mesmos avisos e o verdadeiro girando ao contrário dos clones.
  - Um sai do servidor na fase 2 e volta: a luta segue. Os dois morrem: o altar retoma sem Ampulheta.
  - Derrubar o servidor na fase 3 e religar: um chefe, mesma vida.
  - Cada um recebe o seu Fuso.
- [ ] **Step 3: Desempenho.** Fase 3 com 2 jogadores: 20 TPS. Comparar os quadros por segundo com a arena vazia e anotar.
- [ ] **Step 4: Revisão independente**, correções com teste que falha antes, junção na `main` e tag `v0.5.0`.
- [ ] **Step 5: Lutas de pessoas.** 10 solo, de pelo menos 3 pessoas, e 3 em trio, com o equipamento da 11.6. Anotar tempo, mortes e o ataque que matou. O jogador automático da Tarefa 6 não substitui isso: ele não diz se a luta é justa nem divertida.

---

## O que esta entrega não faz

- Conquistas, música da luta e sons próprios: Entrega 6. Os avisos usam sons do jogo, com outro tom.
- Ovo do Tecelão no Criativo: a especificação lista só os das 8 criaturas. `/summon` funciona, e sem altar a recompensa cai no chão.
- Chefe com partes separadas, como o Dragão: uma caixa só do corpo é mais previsível para quem mira.
