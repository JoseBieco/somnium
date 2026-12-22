# Somnium, Entregas 0 e 1: plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Provar os riscos técnicos do mod e entregar a primeira versão jogável: entrar no Plano da Insônia, andar por ele e voltar.

**Architecture:** Um módulo `common` (só código do jogo) e um módulo `fabric` (inicialização e registro). A distância do centro é calculada em uma única função de densidade própria, que alimenta a fonte de biomas `multi_noise` do jogo e o relevo. Toda viagem entre dimensões passa por uma única classe, `DreamTransitions`.

**Tech Stack:** Java 25, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0+26.4.1, Loom 1.20.2, Gradle 9.9.4, JUnit 5, Fabric GameTest.

**Spec:** `somnium-especificacao.md`

## Global Constraints

- Mod ID e namespace: `somnium`. Pacote Java: `dev.somnium`.
- `common/` nunca importa `net.fabricmc` nem `net.neoforged`. Exceções de compilação já previstas no template: Mixin e MixinExtras.
- Nomes oficiais da Mojang. O jogo não é ofuscado na 26.x.
- Todo texto visível vem de chave de tradução, com `pt_br` e `en_us`.
- Toda decisão de jogo roda no servidor.
- IDs, tempos e distâncias são os da especificação, sem arredondar.
- Antes de usar uma classe do jogo, abrir o código dela nas fontes da 26.4.1. Tutoriais anteriores à 26.3 estão desatualizados para geração de mundo, camas e sons.

## Review Focus

Situações que a especificação implica e que mais provavelmente atingiriam alguém jogando. Cada uma tem teste na tarefa indicada.

1. Sair do jogo no meio dos 40 ou 100 ticks: ao voltar, o jogador está onde estava, sem transporte pendente. (Tarefa 8)
2. Última Cama coberta por um bloco ou quebrada: a chegada volta a ser na Clareira, nunca dentro de parede. (Tarefa 10)
3. Clareira já construída sobre ou modificada por jogadores: uma nova entrada não apaga nada. (Tarefa 7)
4. Ritual em cama de palha, que se destrói ao levantar: a volta usa o ponto de renascimento. (Tarefa 8)
5. Cama de palha usada dentro do Plano: não funciona e não é destruída. (Tarefa 5)

---

## Onde o projeto fica

**Não compilar dentro do OneDrive.** A pasta `somnium` atual está em `OneDrive\Área de Trabalho`. O OneDrive sincroniza e trava arquivos durante o build, e o acento no caminho é outra fonte conhecida de falhas. O código fica em `C:\dev\somnium`. A pasta atual continua guardando os documentos.

## Mapa de arquivos

```
C:\dev\somnium\
├─ docs/                                    cópia da especificação e deste plano
├─ common/src/main/java/dev/somnium/
│  ├─ Somnium.java                          constantes, id(String), init()
│  ├─ platform/Registrar.java               ponte de registro
│  ├─ registry/SomniumBlocks.java           blocos e itens de bloco desta entrega
│  ├─ worldgen/RadialProfile.java           matemática radial, sem Minecraft
│  ├─ worldgen/RadialZoneFunction.java      função de densidade
│  ├─ travel/RitualRules.java               condições do ritual, sem Minecraft
│  ├─ travel/SomniumSavedData.java          dados salvos no mundo
│  ├─ travel/SafeSpot.java                  posição segura perto de um bloco
│  ├─ travel/Clearing.java                  constrói a Clareira
│  ├─ travel/DreamTransitions.java          contagens e transportes
│  ├─ block/AwakeningPortalBlock.java
│  ├─ block/NightmareBedBlock.java
│  └─ mixin/ServerPlayerMixin.java
├─ common/src/main/resources/
│  ├─ somnium.mixins.json
│  ├─ assets/somnium/...                    modelos, texturas provisórias, traduções
│  └─ data/somnium/...                      dimensão, biomas, ruídos, receita, loot, tags
├─ common/src/test/java/dev/somnium/        JUnit
├─ fabric/src/main/java/dev/somnium/fabric/SomniumFabric.java
└─ fabric/src/gametest/java/dev/somnium/test/
```

## Diferenças assumidas nesta entrega

- As 4 árvores da Clareira e a vegetação ficam para a Entrega 2, junto com a árvore onírica.
- Usar a Cama do Pesadelo não anima o jogador deitando. A pose e o escurecimento de tela ficam para a Entrega 6. A contagem de 40 ticks já vale.
- Sem aba no modo Criativo. Itens por `/give`. A aba entra na Entrega 2.
- Texturas provisórias de cor sólida.

---

### Task 1: Projeto que compila, abre e testa

**Files:**
- Create: `C:\dev\somnium\` a partir de `https://github.com/jaredlll08/MultiLoader-Template`
- Modify: `gradle.properties`, `settings.gradle`, `build.gradle`, `common/build.gradle`, `fabric/build.gradle`, `fabric/src/main/resources/fabric.mod.json`
- Create: `common/src/main/java/dev/somnium/Somnium.java`, `common/src/main/java/dev/somnium/platform/Registrar.java`, `fabric/src/main/java/dev/somnium/fabric/SomniumFabric.java`
- Create: `fabric/src/gametest/resources/fabric.mod.json`
- Test: `fabric/src/gametest/java/dev/somnium/test/BootGameTest.java`

**Interfaces:**
- Produces:
  - `Somnium.MOD_ID: String`, `Somnium.LOG: Logger`, `Somnium.id(String path): Identifier`, `Somnium.init(Registrar registrar): void`
  - `Registrar`: `<R, T extends R> T register(Registry<R> registry, Identifier id, Supplier<T> factory)`

- [ ] **Step 1: Conferir o Java.** Run: `java -version`. Expected: `25`. Se não for, instalar o Temurin 25 e definir `JAVA_HOME`.

- [ ] **Step 2: Criar o projeto.**

```powershell
git clone --depth 1 https://github.com/jaredlll08/MultiLoader-Template C:\dev\somnium
cd C:\dev\somnium
Remove-Item -Recurse -Force .git, neoforge
git init -b main
mkdir docs
```

Copiar `somnium-especificacao.md` e este plano para `docs/`.

- [ ] **Step 3: Configurar.**
  - `settings.gradle`: `rootProject.name = 'somnium'` e remover `include('neoforge')`.
  - `gradle.properties`: `version=0.1.0`, `group=dev.somnium`, `mod_name=Somnium`, `mod_id=somnium`, `mod_author` com o nome escolhido por quem for publicar. Manter as versões do jogo e da Fabric que já vêm no template.
  - Manter `net.neoforged.moddev` em `build.gradle`: o `common` o usa só para obter o código do jogo.
  - Renomear os pacotes `com.example.examplemod` para `dev.somnium` e `examplemod.mixins.json` para `somnium.mixins.json`. Apagar os mixins de exemplo, `examplemod.fabric.mixins.json`, `CommonClass`, `Constants`, `Services` e `IPlatformHelper`.
  - `fabric.mod.json`: entrada `main` em `dev.somnium.fabric.SomniumFabric`, só o mixin `somnium.mixins.json`, `"minecraft": "~26.4"`, sem `suggests`.

- [ ] **Step 4: Ligar os testes.** Em `fabric/build.gradle`:

```groovy
fabricApi {
    configureTests {
        createSourceSet = true
        modId = "somnium-test"
        enableGameTests = true
        enableClientGameTests = true
        eula = true
    }
}
```

`eula = true` declara aceite do EULA do Minecraft. **A pessoa dona do projeto precisa confirmar isso antes.**

Em `common/build.gradle`: `testImplementation 'org.junit.jupiter:junit-jupiter:5.11.4'`, `testRuntimeOnly 'org.junit.platform:junit-platform-launcher'` e `test { useJUnitPlatform() }`.

- [ ] **Step 5: Escrever o teste.** Registrar a classe na entrada `fabric-gametest` do `fabric.mod.json` de teste.

```java
public class BootGameTest {
    @GameTest
    public void modCarrega(GameTestHelper helper) {
        helper.assertTrue(FabricLoader.getInstance().isModLoaded("somnium"), "somnium não carregou");
        helper.succeed();
    }
}
```

- [ ] **Step 6: Implementar** `Somnium`, `Registrar` e `SomniumFabric implements ModInitializer`. No Fabric, `Registrar` chama `Registry.register(registry, id, factory.get())` e `onInitialize()` chama `Somnium.init(...)`.

- [ ] **Step 7: Verificar.**
  - Run: `./gradlew build :fabric:runGameTest`. Expected: `BUILD SUCCESSFUL`, 1 teste aprovado.
  - Run: `./gradlew :fabric:runClient`. Expected: o jogo abre e "Somnium" aparece no log de mods carregados.

- [ ] **Step 8: Provar a fronteira.** Adicionar temporariamente `import net.fabricmc.api.ModInitializer;` em `Somnium.java`. Run: `./gradlew :common:compileJava`. Expected: FAIL, pacote inexistente. Desfazer.

- [ ] **Step 9: Commit** `chore: projeto base multi-loader com Fabric`

---

### Task 2: Protótipo P2, Névoa que bloqueia só a visão dos mobs

Descartável, em `spike/p2-nevoa`. O código **não** vai para `main`. Só o resultado vai.

**Files:**
- Test: `fabric/src/gametest/java/dev/somnium/test/MistSpike.java`
- Create: `docs/prototipos.md` (em `main`)

- [ ] **Step 1: Criar a branch e um bloco** `somnium:solid_mist` com `noCollision()`.

- [ ] **Step 2: Escrever o teste.** Zumbi e aldeão a 6 blocos, parede de Névoa 3×3 entre eles.

```java
helper.assertTrue(!zombie.hasLineOfSight(villager), "a Névoa deveria bloquear a visão");
// segunda variante, sem a parede:
helper.assertTrue(zombie.hasLineOfSight(villager), "sem Névoa a visão é livre");
```

- [ ] **Step 3: Rodar e ver falhar.** Run: `./gradlew :fabric:runGameTest`. Expected: a primeira asserção falha.

- [ ] **Step 4: Implementar** um mixin em `LivingEntity#hasLineOfSight(Entity)`: quando o resultado é `true` e `this instanceof Enemy`, percorrer os blocos entre os olhos dos dois com `BlockGetter.traverseBlocks` e devolver `false` se algum for Névoa.

- [ ] **Step 5: Medir.** 100 zumbis e 1 jogador por 60 segundos em servidor dedicado, com e sem o mixin. Aceitar se o tempo médio por tick (`/tick query`) subir menos de 1 ms.

- [ ] **Step 6: Registrar** em `docs/prototipos.md`: aprovado ou não, medição, abordagem final e alternativa da especificação 13.6 se reprovado. Commit em `main`: `docs: resultado do protótipo P2`

---

### Task 3: Protótipo P3, Areia que sobe

Descartável, em `spike/p3-areia`.

**Files:**
- Test: `fabric/src/gametest/java/dev/somnium/test/RisingSandSpike.java`
- Modify: `docs/prototipos.md`

- [ ] **Step 1: Escrever os testes** (`maxTicks = 200`).

```java
// 1. teto: areia em y=1 e pedra em y=6 -> a areia termina em y=5
helper.succeedWhen(() -> helper.assertBlockPresent(RISING_SAND, 1, 5, 1));
// 2. coluna: 5 areias em y=1..5, teto em y=12 -> terminam em y=7..11 e y=1..6 fica vazio
// 3. sem teto: após subir 64 blocos vira item, nenhuma entidade de areia resta e há 1 ItemEntity
```

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL nos três.

- [ ] **Step 3: Implementar** `RisingBlock extends Block` (agenda tick como `FallingBlock`, testando o bloco de cima) e `RisingBlockEntity extends Entity`: velocidade vertical `+0,04` por tick, vira bloco ao encontrar teto, vira item após 64 blocos ou no limite do mundo. Não herdar de `FallingBlockEntity`: a lógica dela supõe queda em vários pontos.

- [ ] **Step 4: Medir.** 20 colunas de 40 blocos liberadas ao mesmo tempo. Aceitar se nenhum bloco sumir (800 no início, 800 entre blocos e itens no fim) e o servidor ficar acima de 18 TPS.

- [ ] **Step 5: Registrar** em `docs/prototipos.md`. Commit em `main`: `docs: resultado do protótipo P3`

---

### Task 4: Protótipo P5, projéteis lentos e congelados

Descartável, em `spike/p5-tempo`.

**Files:**
- Test: `fabric/src/gametest/java/dev/somnium/test/TimeBubbleSpike.java`
- Modify: `docs/prototipos.md`

- [ ] **Step 1: Escrever os testes.** Bolha fixa de raio 4 com fator configurável.

```java
// fator 0: a flecha entra, percorre menos de 0,1 bloco em 40 ticks;
//          removida a bolha, retoma a direção (produto escalar das direções > 0,99)
// fator 0,15: em 10 ticks percorre entre 10% e 20% do que percorre sem bolha
```

- [ ] **Step 2: Rodar e ver falhar.**

- [ ] **Step 3: Implementar** guardando a velocidade original ao entrar, aplicando `deltaMovement × fator` a cada tick, sem gravidade dentro da bolha, e restaurando ao sair. Marcar `hurtMarked = true` nas trocas para o cliente receber a velocidade.

- [ ] **Step 4: Conferir no cliente** (`runClient`): a flecha parada não treme nem salta ao ser liberada. Gravar um vídeo curto para o registro.

- [ ] **Step 5: Registrar** em `docs/prototipos.md`. Commit em `main`: `docs: resultado do protótipo P5`

**Parada obrigatória:** se P2, P3 ou P5 falhou, mostrar o resultado e a alternativa a quem é dono do projeto antes de seguir. A Entrega 1 não depende deles, mas a especificação da Entrega 3 muda.

---

### Task 5: Dimensão com biomas radiais (inclui P1)

**Files:**
- Create: `common/src/main/java/dev/somnium/worldgen/RadialProfile.java`, `RadialZoneFunction.java`, `common/src/main/java/dev/somnium/registry/SomniumBlocks.java`
- Create: em `common/src/main/resources/data/somnium/`: `dimension/insomnia_plane.json`, `dimension_type/insomnia_plane.json`, `worldgen/noise_settings/insomnia_plane.json`, `worldgen/density_function/radial_zone.json`, `worldgen/material_rule/insomnia_plane.json`, `worldgen/noise/{nightmare,abyss,dream}_zone.json`, `worldgen/biome/{cloudgrove,spectral_lavender_fields,paralysis_forest,broken_clock_abyss}.json`
- Create: modelos, texturas provisórias, loot e traduções dos 4 blocos
- Test: `common/src/test/java/dev/somnium/worldgen/RadialProfileTest.java`, `fabric/src/gametest/java/dev/somnium/test/DimensionGameTest.java`

**Interfaces:**
- Consumes: `Registrar`, `Somnium.id`
- Produces:
  - `Somnium.INSOMNIA_PLANE: ResourceKey<Level>` = `somnium:insomnia_plane`
  - `SomniumBlocks.DREAM_GRASS_BLOCK`, `DREAM_DIRT`, `DREAM_STONE`, `INSOMNIA_STONE: Block`, e `SomniumBlocks.register(Registrar): void`
  - `RadialProfile.Zone` com `value: float`

- [ ] **Step 1: Escrever os testes de `RadialProfile`.**

```java
@Test void bordas() {
    assertEquals(0.0, nightmareChance(0));     assertEquals(0.0, nightmareChance(600));
    assertEquals(0.425, nightmareChance(900), 1e-9);
    assertEquals(0.85, nightmareChance(1200), 1e-9); assertEquals(0.85, nightmareChance(9000), 1e-9);
    assertEquals(0.0, abyssShare(1000));       assertEquals(0.70 / 3, abyssShare(1200), 1e-9);
    assertEquals(0.70, abyssShare(1600), 1e-9);
}
@Test void nuncaPesadeloPerto() {
    for (double r = 0; r <= 600; r += 1)
        assertTrue(pick(r, 0.0, 0.0, 0.3).value < 0, "Pesadelo em r=" + r);
}
@Test void uniformiza() { // 400.000 gaussianas de desvio 0,4
    // fração abaixo de 0,15 / 0,425 / 0,85 difere no máximo 0,005 do alvo
}
```

- [ ] **Step 2: Rodar e ver falhar.** Run: `./gradlew :common:test`. Expected: FAIL, classe inexistente.

- [ ] **Step 3: Implementar `RadialProfile`.** Este código já foi compilado e conferido contra a tabela 4.2 da especificação.

```java
public final class RadialProfile {
    public enum Zone {
        CLOUDGROVE(-0.75f), LAVENDER(-0.25f), PARALYSIS(0.25f), ABYSS(0.75f);
        public final float value;
        Zone(float value) { this.value = value; }
    }
    private RadialProfile() {}

    public static double nightmareChance(double r) { return 0.85 * clamp01((r - 600) / 600); }
    public static double abyssShare(double r) { return 0.70 * clamp01((r - 1000) / 600); }

    /** Os três u são uniformes em [0,1). */
    public static Zone pick(double r, double uNightmare, double uAbyss, double uDream) {
        if (uNightmare < nightmareChance(r)) return uAbyss < abyssShare(r) ? Zone.ABYSS : Zone.PARALYSIS;
        return uDream < 0.5 ? Zone.CLOUDGROVE : Zone.LAVENDER;
    }

    /** Ruído ~normal de desvio sigma -> uniforme [0,1). Aproximação logística da normal acumulada. */
    public static double toUniform(double noise, double sigma) {
        double x = noise / sigma;
        return 1.0 / (1.0 + Math.exp(-(0.07056 * x * x * x + 1.5976 * x)));
    }
    private static double clamp01(double v) { return v < 0 ? 0 : Math.min(v, 1); }
}
```

- [ ] **Step 4: Rodar.** Run: `./gradlew :common:test`. Expected: PASS.

- [ ] **Step 5: Registrar os 4 blocos** com dureza e ferramenta da especificação 5.1. Loot: cada um dropa a si mesmo; a Grama dropa Terra Onírica sem Toque Suave. A Lentidão da Pedra de Insônia fica para a Entrega 3.

- [ ] **Step 6: Implementar `RadialZoneFunction`.**

```java
public record RadialZoneFunction(DensityFunction nightmare, DensityFunction abyss,
                                 DensityFunction dream, float sigma) implements DensityFunction
```

  - `CODEC: MapCodec` com os campos `nightmare`, `abyss`, `dream`, `sigma`. Registrar em `BuiltInRegistries.DENSITY_FUNCTION_TYPE` como `somnium:radial_zone`.
  - `range()` = `Interval.of(-0.75f, 0.75f)`. `domainAxes()` = `5` (X e Z).
  - `rewriteChildren` reescreve os três filhos. `compileSampler` compila os três.
  - `sampleValue`: `r = sqrt(x² + z²)`, cada filho passa por `toUniform(v, sigma)`, devolve `pick(...).value`.
  - `sampleVolume`: mesmo resultado para cada posição. Copiar o laço de coordenadas do sampler da função `minecraft:gradient`.

- [ ] **Step 7: Criar os ruídos e a função.** Três ruídos iguais, com nomes diferentes para terem sementes diferentes:

```json
{ "amplitude_modifiers": [1.0, 1.0], "base_amplitude": 1.0, "base_octave": -9, "octave_count": 2 }
```

`radial_zone.json`, com os três filhos no mesmo formato:

```json
{
  "type": "somnium:radial_zone",
  "nightmare": { "type": "minecraft:noise", "noise": "somnium:nightmare_zone", "xz_scale": 1.0, "y_scale": 0.0 },
  "abyss":     { "type": "minecraft:noise", "noise": "somnium:abyss_zone",     "xz_scale": 1.0, "y_scale": 0.0 },
  "dream":     { "type": "minecraft:noise", "noise": "somnium:dream_zone",     "xz_scale": 1.0, "y_scale": 0.0 },
  "sigma": 0.33
}
```

- [ ] **Step 8: Criar o relevo.** Copiar `data/minecraft/worldgen/noise_settings/floating_islands.json` do jar e mudar só:
  - `final_density`, gradiente de baixo: `from_coordinate` 4 → **66**, `to_coordinate` 32 → **94**.
  - `final_density`, gradiente de cima: `from_coordinate` 184 → **156**, `to_coordinate` 440 → **412**.
  - Trocar `"minecraft:end/base_3d_noise"` por:

```json
{ "type": "minecraft:add", "left": "minecraft:end/base_3d_noise",
  "right": { "type": "minecraft:range_choice", "input": "somnium:radial_zone",
             "min_inclusive": 0.5, "max_exclusive": 1.0, "when_in_range": -0.15, "when_out_of_range": 0.0 } }
```

  - `noise_router.temperature`: `"somnium:radial_zone"`.
  - `material_rule`: `"somnium:insomnia_plane"`. `debug_functions`: `[]`. `legacy_random_source`: `false`.

- [ ] **Step 9: Criar a regra de material.** Sequência, no formato de `material_rule/nether.json`:
  1. Bioma de Sonho e `minecraft:on_floor` → `dream_grass_block`.
  2. Bioma de Sonho e `minecraft:under_floor` → `dream_dirt`.
  3. Bioma de Sonho → `dream_stone`.
  4. Qualquer outro caso → `insomnia_stone`.

- [ ] **Step 10: Criar a dimensão.** `dimension/insomnia_plane.json` com gerador `minecraft:noise`, `settings` `somnium:insomnia_plane` e fonte `minecraft:multi_noise` com `biomes` embutidos. Cada um tem `humidity`, `continentalness`, `erosion`, `depth`, `weirdness` e `offset` em `0` e:

| Bioma | `temperature` |
|---|---|
| `somnium:cloudgrove` | `[-1.0, -0.5]` |
| `somnium:spectral_lavender_fields` | `[-0.5, 0.0]` |
| `somnium:paralysis_forest` | `[0.0, 0.5]` |
| `somnium:broken_clock_abyss` | `[0.5, 1.0]` |

`dimension_type`: copiar `the_end.json` do jar e mudar:
  - `has_ender_dragon_fight`: `false`. `skybox`: `"none"`. Remover `timelines` e a música. Manter `min_y` 0 e `height` 256.
  - `bed_rule` **e** `straw_bed_rule`, com o mesmo conteúdo:

```json
{ "can_sleep": "never", "can_set_spawn": "never", "destroy_on_use": false,
  "error_message": { "translate": "somnium.bed.already_dreaming" } }
```

Biomas: sem mobs, sem `features`, sem precipitação. Cor do céu e da névoa por atributo: Sonho `#c9b6e4`, Pesadelo `#1a1420`. Tradução da mensagem: "Você já está dormindo." / "You are already dreaming."

- [ ] **Step 11: Escrever os testes da dimensão** (`dimension = "somnium:insomnia_plane"` quando o teste rodar dentro dela).

```java
// calibração: 1.000.000 de amostras do filho "nightmare" em x,z aleatórios de ±100.000
//   imprime o desvio medido; |medido - sigma do JSON| / medido < 0,03
//   fração de toUniform(v) < 0,425 fica em 0,425 ± 0,05
// centro: nenhum bioma de Pesadelo em amostras a cada 16 blocos com r <= 590
// altura: em 64 chunks espalhados até r=2.000, nenhum bloco sólido abaixo de y=64 nem acima de y=176
// existência: nesses chunks há pelo menos 1 bloco sólido em 50% deles
// camas: usar uma cama vermelha e uma de palha -> jogador não dorme, os blocos continuam lá
```

A tolerância de 0,05 cobre a variação entre seeds: em simulação com 300 seeds, o pior caso com 1 ou 2 oitavas foi 0,032.

- [ ] **Step 12: Rodar e calibrar.** Run: `./gradlew :fabric:runGameTest`. A calibração falha na primeira vez e imprime o desvio. Colocar esse valor em `sigma`. Rodar de novo. Expected: PASS.

- [ ] **Step 13: Ver com os olhos.** `./gradlew :fabric:runClient`, mundo novo, `/execute in somnium:insomnia_plane run tp @s 0 120 0`. Conferir ilhas, céu e transição ao voar até r=2.000. Tirar capturas em r = 0, 900 e 2.000 para `docs/prototipos.md`.

- [ ] **Step 14: Registrar P1** em `docs/prototipos.md` e **commit** `feat: Plano da Insônia com biomas radiais`

---

### Task 6: Dados salvos e destino da volta

**Files:**
- Create: `common/src/main/java/dev/somnium/travel/SomniumSavedData.java`, `SafeSpot.java`
- Test: `fabric/src/gametest/java/dev/somnium/test/TravelDataGameTest.java`

**Interfaces:**
- Produces:
  - `record ReturnPoint(ResourceKey<Level> dimension, BlockPos bed)`
  - `SomniumSavedData.get(MinecraftServer): SomniumSavedData`
  - `returnPoint(UUID): Optional<ReturnPoint>`, `setReturnPoint(UUID, ReturnPoint): void`
  - `lastBed(UUID): Optional<BlockPos>`, `setLastBed(UUID, BlockPos): void`
  - `isClearingPlaced(): boolean`, `markClearingPlaced(): void`
  - `SafeSpot.near(ServerLevel, BlockPos): Optional<Vec3>`

Não é preciso ponte por loader: o `SavedData` do jogo já resolve nos dois.

- [ ] **Step 1: Escrever os testes.**

```java
// ida e volta pelo CODEC: codificar para NBT e decodificar preserva returnPoint, lastBed e clearingPlaced
// jogador sem dados: returnPoint e lastBed vazios
// SafeSpot: piso livre -> presente e sem colisão; cercado de pedra em 3x3x3 -> vazio; só vazio em volta -> vazio
```

- [ ] **Step 2: Rodar e ver falhar.**

- [ ] **Step 3: Implementar.** `SavedDataType` com id `somnium:travel`. Todo `set` e `mark` chama `setDirty()`. `SafeSpot` testa as posições a até 1 bloco na horizontal e na vertical com `DismountHelper.findSafeDismountLocation`, da mais próxima para a mais distante.

- [ ] **Step 4: Rodar.** Expected: PASS. **Step 5: Commit** `feat: dados de viagem persistentes`

---

### Task 7: Clareira do Despertar e portal de saída

**Files:**
- Create: `common/src/main/java/dev/somnium/travel/Clearing.java`, `DreamTransitions.java`, `common/src/main/java/dev/somnium/block/AwakeningPortalBlock.java`, `common/src/main/java/dev/somnium/mixin/ServerPlayerMixin.java`
- Modify: `SomniumBlocks.java`, `somnium.mixins.json`
- Test: `fabric/src/gametest/java/dev/somnium/test/ClearingGameTest.java`

**Interfaces:**
- Consumes: `SomniumSavedData`, `SafeSpot`, `Somnium.INSOMNIA_PLANE`
- Produces:
  - `SomniumBlocks.AWAKENING_FRAME`, `AWAKENING_PORTAL: Block`, sem item de bloco
  - `Clearing.ARRIVAL: Vec3` = `(0.5, 101, 8.5)`, `Clearing.ensurePlaced(ServerLevel): void`
  - `DreamTransitions.tick(ServerPlayer): void`, `enter(ServerPlayer, ReturnPoint): void`, `leave(ServerPlayer): void`

- [ ] **Step 1: Escrever os testes.**

```java
// forma: após ensurePlaced, (0,100,0) e (±23,100,0) sólidos, (±25,100,0) sem piso da Clareira;
//        y=101..124 livre em raio 24, exceto o arco
// arco: AWAKENING_FRAME em x=±2, y=101..104 e em x=-2..2, y=104, z=0; AWAKENING_PORTAL em x=-1..1, y=101..103
// só uma vez: colocar um baú em (5,101,5), chamar ensurePlaced de novo -> o baú continua lá
// indestrutível: explosão de força 10 no arco não remove nenhum bloco dele
```

- [ ] **Step 2: Rodar e ver falhar.**

- [ ] **Step 3: Implementar `Clearing`.** Disco de raio 24 em y=100: superfície `dream_grass_block`, 2 blocos de `dream_dirt`, resto `dream_stone`. Espessura em cada coluna: `1 + round(10 × sqrt(1 − (d/24)²))`. Antes, limpar um cilindro de raio 28 de y=101 a y=124. Marcar `markClearingPlaced()` só depois de terminar.

- [ ] **Step 4: Implementar os blocos.** Os dois com dureza `-1` e resistência `3600000`. Portal sem colisão, luz 11.

- [ ] **Step 5: Implementar `DreamTransitions` e o mixin.** O mixin chama `DreamTransitions.tick(this)` no fim de `ServerPlayer#tick`.
  - **Contagem do portal:** ticks seguidos com o bloco na posição do jogador igual a `AWAKENING_PORTAL`. Em 40, chama `leave`. Sair zera.
  - Contagens ficam em memória, em um `WeakHashMap<ServerPlayer, ...>`. Nunca são salvas.
  - **`enter`:** grava o `ReturnPoint`, garante a Clareira, transporta para `Clearing.ARRIVAL`.
  - **`leave`:** se o bloco em `ReturnPoint.bed` ainda é cama (`AbstractBedBlock`, e a Cama do Pesadelo a partir da Tarefa 9) e `SafeSpot.near` encontra lugar, vai para lá. Senão, usa `player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING)`, que já cai no spawn do mundo.
  - Os dois usam `player.teleport(new TeleportTransition(level, pos, Vec3.ZERO, yRot, xRot, TeleportTransition.DO_NOTHING))` e zeram a queda. Desmontar antes.

- [ ] **Step 6: Rodar.** Expected: PASS. **Step 7: Commit** `feat: Clareira do Despertar e portal de saída`

---

### Task 8: Ritual de entrada (inclui P4)

**Files:**
- Create: `common/src/main/java/dev/somnium/travel/RitualRules.java`, `common/src/main/resources/data/somnium/tags/item/ritual_focus.json`
- Modify: `DreamTransitions.java`, `ServerPlayerMixin.java`
- Test: `common/src/test/java/dev/somnium/travel/RitualRulesTest.java`, `fabric/src/gametest/java/dev/somnium/test/TravelClientTest.java`

**Interfaces:**
- Consumes: `DreamTransitions.enter`, `ReturnPoint`
- Produces: `RitualRules.canBegin(boolean overworld, int ticksSinceRest, boolean holdingFocus): boolean`, `DreamTransitions.beginRitual(ServerPlayer, BlockPos bed): void`

- [ ] **Step 1: Escrever o teste das regras.**

```java
assertFalse(canBegin(true, 71_999, true));
assertTrue (canBegin(true, 72_000, true));
assertFalse(canBegin(true, 72_000, false));
assertFalse(canBegin(false, 72_000, true));
```

- [ ] **Step 2: Rodar, ver falhar, implementar, ver passar.** Run: `./gradlew :common:test`.

- [ ] **Step 3: Criar a tag** `ritual_focus` com `minecraft:clock`. O Apanhador de Sonhos entra na Entrega 2.

- [ ] **Step 4: Escrever o teste de cliente.** O `FakePlayer` da Fabric não dorme nem acumula estatística, por isso o ritual precisa de um jogador real. `TravelClientTest implements FabricClientGameTest`, registrado em `fabric-client-gametest`. Preparo de cada caso por `getServer().runOnServer`: noite, cama vermelha, `time_since_rest` definido pelo `ServerStatsCounter`, item na mão, deitar.

```java
// a) 72.000 + relógio: em até 140 ticks o jogador está em somnium:insomnia_plane, a menos de 1 bloco de ARRIVAL,
//    e no Overworld continua noite
// b) 71.999 + relógio: após 140 ticks continua no Overworld
// c) 72.000 sem relógio: após 140 ticks continua no Overworld
// d) levantar no tick 50: não é transportado nos 140 ticks seguintes
// e) cama de palha: entra; ao chamar leave(), aparece no spawn do mundo
// f) quebrar a cama de origem e chamar leave(): aparece no ponto de renascimento
// g) fechar o mundo no tick 50 e reabrir: continua no Overworld e nada acontece em 140 ticks
```

- [ ] **Step 5: Rodar e ver falhar.** Run: `./gradlew :fabric:runClientGameTest`. Expected: FAIL em (a) e (e).

- [ ] **Step 6: Implementar.** Em `ServerPlayer#startSleepInBed(AbstractBedBlock, BlockState, BedRule, BlockPos)`:
  - no início, ler e guardar `Stats.CUSTOM.get(Stats.TIME_SINCE_REST)`. **Tem de ser aqui**, antes de o jogo zerar;
  - no retorno, se o resultado é sucesso e `canBegin(...)` com o valor guardado, chamar `beginRitual`.

  Em `DreamTransitions.tick`: com ritual pendente, se `!player.isSleeping()` cancela; se `getSleepTimer() >= 100`, levanta o jogador e chama `enter`. O transporte precisa ocorrer nesse mesmo tick, antes de o servidor checar se todos dormiram, ou a noite passa.

- [ ] **Step 7: Rodar.** Expected: PASS nos sete casos.

- [ ] **Step 8: Registrar P4** em `docs/prototipos.md` e **commit** `feat: ritual das três noites`

---

### Task 9: Cama do Pesadelo, ida e volta

**Files:**
- Create: `common/src/main/java/dev/somnium/block/NightmareBedBlock.java`, `common/src/main/resources/data/somnium/recipe/nightmare_bed.json`
- Modify: `SomniumBlocks.java` (`NIGHTMARE_BED`, `DREAM_WOOL`, `DREAM_PLANKS`), `DreamTransitions.java`
- Test: `TravelClientTest.java`, `fabric/src/gametest/java/dev/somnium/test/NightmareBedGameTest.java`

**Interfaces:**
- Consumes: `DreamTransitions.enter`, `leave`
- Produces: `DreamTransitions.beginBed(ServerPlayer, BlockPos): void`

`DREAM_WOOL` e `DREAM_PLANKS` entram agora só porque a receita precisa deles. Nesta entrega vêm de `/give`.

- [ ] **Step 1: Escrever os testes.**

```java
// servidor: colocar cria 2 metades; quebrar uma remove a outra e dropa 1 item; a receita 7.1 produz 1 Cama
// cliente:
// a) usar no Overworld, de dia: em até 60 ticks está no Plano
// b) usar no Plano: volta ao lado da cama de origem
// c) sofrer dano no tick 20: não é transportado
// d) afastar-se mais de 2 blocos no tick 20: não é transportado
// e) usar no Nether: não transporta, a Cama continua lá, sem explosão
// f) time_since_rest e o ponto de renascimento são iguais antes e depois do uso
```

- [ ] **Step 2: Rodar e ver falhar.**

- [ ] **Step 3: Implementar.** `NightmareBedBlock extends HorizontalDirectionalBlock` com a propriedade `PART` e a lógica de duas metades de `BedBlock`. **Não** herdar de `AbstractBedBlock`: isso traria sono, ponto de renascimento e uso por aldeões.
  - Usar o bloco chama `beginBed` com a posição da cabeceira. Fora do Overworld e do Plano, mostra `somnium.nightmare_bed.wrong_dimension`: "Aqui os sonhos não alcançam." / "Dreams cannot reach this place."
  - `tick`: conta 40. Cancela se `player.hurtTime > 0`, se a distância passar de 2 blocos ou se a Cama sumir.

- [ ] **Step 4: Rodar.** Expected: PASS. **Step 5: Commit** `feat: Cama do Pesadelo`

---

### Task 10: Última Cama como ponto de chegada

**Files:**
- Modify: `DreamTransitions.java`
- Test: `TravelClientTest.java`

**Interfaces:**
- Consumes: `SomniumSavedData.lastBed`, `setLastBed`, `SafeSpot.near`

- [ ] **Step 1: Escrever os testes.** Cama colocada no Plano em `(300, y, 0)`, sobre plataforma criada pelo teste.

```java
// a) sair por ela e entrar de novo pela Cama do Overworld: chega a menos de 3 blocos de (300, y, 0)
// b) o mesmo, entrando pelo ritual: também chega lá
// c) quebrar a Cama do Plano e entrar: chega em Clearing.ARRIVAL
// d) cobrir a Cama e os arredores com pedra e entrar: chega em Clearing.ARRIVAL
// e) sair pelo portal não altera o ponto salvo
```

- [ ] **Step 2: Rodar e ver falhar.** Expected: FAIL em (a) e (b).

- [ ] **Step 3: Implementar.** Ao completar os 40 ticks de uma Cama **no Plano**, `setLastBed` antes de `leave`. Em `enter`, se há `lastBed`, o bloco ainda é `NIGHTMARE_BED` e `SafeSpot.near` encontra lugar, usar essa posição. Senão, `Clearing.ARRIVAL`.

- [ ] **Step 4: Rodar.** Expected: PASS. **Step 5: Commit** `feat: última Cama define a chegada`

---

### Task 11: Aceite da Entrega 1 em servidor dedicado

**Files:**
- Create: `docs/aceite-entrega-1.md`

- [ ] **Step 1: Rodar tudo.** Run: `./gradlew clean build :common:test :fabric:runGameTest :fabric:runClientGameTest`. Expected: tudo aprovado.

- [ ] **Step 2: Subir o servidor** com `./gradlew :fabric:runServer` e conectar **dois** clientes. Conferir e anotar em `docs/aceite-entrega-1.md`:
  - O ritual do jogador A não transporta nem acorda o jogador B, e a noite não passa.
  - A e B entram no mesmo instante, em mundo novo: uma Clareira só, os dois em pé e a salvo.
  - Entrar a partir de X=50.000 leva à Clareira.
  - Reiniciar o servidor com A dentro do Plano: ele sai pelo portal ao lado da cama de origem.
  - Morrer no Plano: renasce no Overworld e os itens ficam onde morreu.
  - Voar em linha reta por 3.000 blocos: acima de 18 TPS (`/tick query`).

- [ ] **Step 3: Gerar o jar.** `fabric/build/libs/`. Instalar em um cliente comum com Fabric API, fora do ambiente de desenvolvimento, e repetir a entrada e a saída uma vez.

- [ ] **Step 4: Commit e tag** `v0.1.0`

---

## Próximos planos

Cada entrega ganha o próprio plano quando a anterior for aceita, porque os protótipos e o que for aprendido mudam os detalhes.

| Plano | Depende de |
|---|---|
| Entrega 2, Sonho | Entrega 1. GeckoLib entra aqui, com o primeiro mob |
| Entrega 3, Pesadelo | Entrega 2 e resultados de P2, P3 e P5 |
| Entrega 4, Estruturas | Entrega 3 |
| Entrega 5, Chefe | Entrega 4 |
| Entrega 6, Acabamento | Entrega 5 |

O critério "nenhum hostil a menos de 128 blocos do centro" (3.2) vai para a Entrega 3, quando os hostis existirem.
