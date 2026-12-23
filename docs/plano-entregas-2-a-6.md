# Somnium, Entregas 2 a 6: roteiro de implementação

Continua `plano-entregas-0-e-1.md`. A referência de valores é `somnium-especificacao.md`: aqui os números só se repetem quando fazem parte de um teste.

## Como usar

Revisado em 22/12/2026 contra a versão 0.1.0 do mod e o código do jogo 26.4.1. As correções estão listadas no fim. Os planos detalhados estão em `plano-entrega-2.md`, `plano-entrega-3.md`, `plano-entrega-4.md`, `plano-entrega-5.md` e `plano-entrega-6.md`. Onde divergirem deste roteiro, valem eles.

Este documento define **o quê, em que ordem e como provar**. Não traz passo a passo de código. Ao começar uma entrega, transformar as tarefas dela em um plano detalhado, no formato do plano das Entregas 0 e 1, já com o que a entrega anterior ensinou.

- **Tamanho:** P, M ou G, relativo entre tarefas. Não é prazo.
- **Prova:** o que precisa passar para a tarefa ser aceita. "GT" é teste automático no servidor, "CT" é teste com jogador real no cliente, "Manual" é conferência em jogo.
- As regras globais do plano anterior continuam valendo: nada de Fabric em `common/`, decisão de jogo só no servidor, textos por tradução.
- Toda entrega termina com a suíte completa das entregas anteriores aprovada, conferência em servidor dedicado com dois clientes e uma tag de versão.
- **Mundos de teste são descartáveis.** Chunks já gerados não recebem biomas, minérios nem estruturas novos. Cada entrega de 2 a 4 exige mundo novo. Avisar isso a quem for testar.

## Visão geral

```
Entrega 1 ─► 2 Sonho ─► 3 Pesadelo ─► 4 Estruturas ─► 5 Chefe ─► 6 Acabamento ─► 1.0
                          ▲
            P2, P3 e P5 ──┘
```

| Entrega | Versão | Tarefas | O jogador passa a poder |
|---|---|---|---|
| 2. Sonho | 0.2.0 | 8 | Fazer a Cama do zero e circular entre as ilhas |
| 3. Pesadelo | 0.3.0 | 12 | Enfrentar os hostis e montar o equipamento |
| 4. Estruturas | 0.4.0 | 8 | Explorar dungeons e achar a arena |
| 5. Chefe | 0.5.0 | 8 | Vencer o Tecelão e usar o Fuso |
| 6. Acabamento | 1.0.0 | 6 | Jogar do início ao fim com conquistas, som e música |

### O que os protótipos ensinaram

P1 a P5 foram aprovados. Nenhum plano alternativo é necessário. Sobra trabalho para a Entrega 3:

| Protótipo | Tarefas | O que falta |
|---|---|---|
| P2, Névoa | 3.2, 4.5 | Nada. Perder o alvo em 60 ticks já é do jogo. Zumbi continua perseguindo aldeão através dela, porque esse alvo não exige visão |
| P3, Areia | 3.2, 4.6 | Renderizador da areia em movimento e envio do bloco ao cliente. Hoje ela sobe invisível |
| P5, tempo | 3.8, 3.10, 5.5 | Sincronizar a cada 5 ticks dentro da zona. Fator acima de 1 (projéteis ×1,3 do Espectro) não foi testado |

---

## Decisões pendentes, fora do código

| Decisão | Precisa estar pronta antes de | Recomendação |
|---|---|---|
| Quem faz modelos e texturas | Tarefa 2.4 | Blockbench, que exporta para o GeckoLib. Começar pelo Carneiro, o mais simples, e só então fixar o estilo |
| Paleta e estilo | Tarefa 2.1 | 16×16, uma paleta para Sonho e outra para Pesadelo, uma página de referência antes de produzir em série |
| Música (3 temas e o disco) | Entrega 6 | Encomendar, compor ou licenciar. Conferir se a licença permite redistribuir dentro do mod e em modpacks |
| Efeitos sonoros | Entrega 3 | Banco CC0 editado. Guardar origem e licença de cada arquivo em `docs/creditos-audio.md` |
| Licença do mod e onde publicar | Entrega 6 | Definir antes de aceitar contribuição de terceiros. Hoje o projeto tem a CC0 do template, que libera tudo |

A produção de assets corre em paralelo ao código. Enquanto o definitivo não chega, a tarefa usa um provisório e pode ser aceita. A **entrega** só é aceita com os assets marcados como obrigatórios nela.

---

# Entrega 2: Sonho

**Pronta quando:** um jogador, em sobrevivência e do zero, faz o ritual, coleta tudo e constrói a Cama do Pesadelo sem comandos.

### 2.1 Blocos de Sonho e aba do Criativo (M)

- **Depende de:** Entrega 1
- **Faz:** conjunto de madeira onírica completo (15 blocos, dos quais `dream_planks` já existe), `dense_cloud`, `spectral_lavender`, `giant_spectral_lavender`. Tags do jogo (`logs`, `planks`, `leaves` e equivalentes de item), receitas padrão, loot, inflamabilidade, descascar tronco com machado. Espalhamento da Grama. Aba do Criativo com tudo até aqui.
- **Prova (GT):**
  - Cair de 30 blocos em Nuvem Densa: dano 0.
  - Encostar na Lavanda Gigante: Queda Lenta por 80 ticks.
  - A Lavanda pode ser plantada em Grama Onírica, Terra Onírica, terra e Pedra de Insônia, e não em pedra comum.
  - Duas `dream_planks` empilhadas produzem 4 gravetos comuns.
- **Assets obrigatórios:** texturas de todos os blocos. Referência de paleta aprovada.

### 2.2 Árvores e vegetação (M)

- **Depende de:** 2.1
- **Faz:** árvore onírica de 12 a 20 blocos, muda que cresce, lagos rasos, bordas de Nuvem Densa, campos de lavanda. As 4 árvores entram em `Clearing`, nos pontos (±14, ±14).
- **Prova:**
  - GT: a muda com farinha de osso gera árvore com 12 a 20 troncos de altura.
  - GT: uma Clareira nova tem as 4 árvores. Uma Clareira já marcada como construída não é alterada.
  - Manual: voo de 600 blocos em cada bioma, sem árvores cortadas em bordas de chunk nem lagos derramando no vazio.
- **Risco:** água na borda de ilha escorre e gera atualização constante. Lagos só onde houver 2 blocos sólidos em toda a volta e embaixo.

### 2.3 Base das criaturas (P), feita junto com a 2.4

- **Depende de:** Entrega 1
- **Faz:** GeckoLib como dependência. Ponte para registrar atributos de entidade e renderizadores, prevista na especificação 13.2. Padrão de ovo de criatura, loot e tradução por mob. Tag `#somnium:oneiric` com os mobs do jogo.
- **Prova:** o Carneiro, primeira criatura real, aparece no cliente com animação de repouso, inclusive em servidor dedicado. Uma entidade vazia só para teste seria descartada em seguida. `:common:compileJava` continua sem Fabric.
- **Confirmado:** o GeckoLib 5.6 tem artefato comum para a 26.4.1, no grupo `com.geckolib`.

### 2.4 Carneiro de Névoa (M)

- **Depende de:** 2.1, 2.3
- **Faz:** `mist_ram`, tosquia, recuperação da lã, reprodução com Lavanda, dissolução ao ser atacado. `dream_wool` deixa de vir só por comando.
- **Prova (GT):**
  - Tesoura: 1 a 3 lãs. Tosquiar de novo sem comer: 0.
  - Atacado: reaparece de 4 a 8 blocos, sobre bloco sólido. Em uma ilha de 3×3 sem destino válido, fica onde está.
  - Dois ataques em 100 ticks: só um teleporte.
- **Assets obrigatórios:** modelo com e sem lã. Animações: parado, andar, comer, dissolver.

### 2.5 Allay de Nuvem e correntes de ar (G)

- **Depende de:** 2.3
- **Faz:** `cloud_allay` e a **corrente de ar** como peça própria, `Updraft`, reutilizada nas ilhas da arena (5.2). Reação a Sino e Bloco Musical.
- **Prova:**
  - GT: Sino a 16 blocos ativa, a 17 não. Recarga de 600 ticks respeitada.
  - GT: a coluna tem 24 blocos e dura 160 ticks.
  - CT: o jogador sobe pela coluna, sai no topo e não sofre dano ao cair de volta nela.
  - A fuga do Vex Distorcido só é testada na tarefa 3.6, quando ele existir.
- **Como fazer:** a coluna é uma entidade própria. Assim ela existe nos dois lados sem pacote de rede, que o projeto não precisou criar.
- **Risco:** o movimento do jogador é calculado no cliente. A coluna precisa agir nos dois lados, ou a subida treme.
- **Risco:** a coluna some com alguém a 24 blocos do chão. Quem estiver nela ao acabar recebe Queda Lenta por 120 ticks.
- **Assets obrigatórios:** modelo, partículas da coluna.

### 2.6 Vagalume de Memória (M)

- **Depende de:** 2.3
- **Faz:** `memory_firefly`, bando em uma entidade só, guia até o portal ou até a estrutura mais próxima. Nesta entrega ainda não há estruturas, então a segunda parte só guia quando a tag `#somnium:firefly_targets` tiver conteúdo.
- **Prova (GT):** jogador a 300 blocos do centro com Relógio na mão secundária: a distância do bando ao portal diminui. Relógio na mão principal: não guia. Não recebe dano nem pode ser empurrado.
- **Desempenho:** 40 bandos carregados custam menos de 1 ms por tick.

### 2.7 Apanhador de Sonhos e Sino de Mão (M)

- **Depende de:** 2.1, 2.5
- **Faz:** `dream_catcher` como bloco de parede que bloqueia o surgimento natural de Phantoms, e sua entrada na tag `ritual_focus`. `spectral_hand_bell`, com o efeito nos Allays. Os efeitos em Vex, Rastejante e clones entram em 3.5, 3.6 e 5.5.
- **Prova:**
  - GT: Phantom não nasce naturalmente a 64 blocos do Apanhador, nasce a 65. A distância é medida do ponto de nascimento, não do jogador. Por ovo ou comando, nasce sempre.
  - GT: o Apanhador fora do Overworld não tem efeito.
  - CT: o ritual funciona segurando o Apanhador.
  - GT: recarga de 120 ticks do Sino de Mão.
- **Como fazer:** guardar as posições em um ponto de interesse do jogo. Varrer blocos em raio 64 a cada tentativa é caro demais.
- **Assets obrigatórios:** modelos do Apanhador e do Sino, som do sino.

### 2.8 Nascimento de mobs e aceite (P)

- **Depende de:** 2.2 a 2.7
- **Faz:** pesos de surgimento em Sonho pelo atributo `gameplay/natural_mob_spawns` dos biomas. Receita e materiais da Cama revisados em jogo.
- **Prova:** partida real, sem comandos, do ritual até usar a Cama construída. Anotar o tempo gasto e o que travou. Meta inicial: menos de 40 minutos depois de chegar à dimensão. A Membrana de Phantom da receita vem do Overworld: o tempo de consegui-la conta à parte.

---

# Entrega 3: Pesadelo

**Pronta quando:** um jogador monta em sobrevivência o conjunto de Vigília, a espada, a picareta, a Ampulheta, o Pêndulo e o Manto.

**Antes de começar:** ler `prototipos.md`. P2, P3 e P5 estão aprovados.

### 3.1 Blocos de Pesadelo e minério (M)

- **Depende de:** Entrega 2
- **Faz:** madeira paralisada (6 blocos), Pedra de Insônia trabalhada (5), `spectral_cobweb`, `stone_gear`, `wakefulness_ore`, `wakefulness_crystal`. Efeito da `insomnia_stone`. Geração do minério.
- **Prova (GT):**
  - Parado 60 ticks em Pedra de Insônia: Lentidão I. Em `insomnia_bricks`: nada. Andando: nada.
  - Picareta de pedra no minério: não dropa. De ferro: 1 Cristal.
  - Em 200 chunks de Pesadelo, média de 2 a 5 minérios por chunk. Em Sonho, 0. Só cerca de 28% do volume entre Y 70 e 170 é pedra (medido em 47 chunks), e um veio de tamanho 3 rende em média 0,46 bloco. Partir de 26 tentativas e ajustar pelo teste.
- **Assets obrigatórios:** texturas de todos os blocos.

### 3.2 Névoa e Areia do Tempo (M)

- **Depende de:** 3.1, **P2 e P3**
- **Faz:** `solid_mist` e `time_sand` definitivos, reescritos a partir do que os protótipos ensinaram, não copiados deles. Faixas de Névoa na fronteira e colunas de Areia no Abismo.
- **Prova:** os testes dos protótipos, mais: mob que já persegue perde o alvo após 60 ticks sem visão; quebrar a **ponta de cima** de uma coluna de 40 blocos dá 1 item e faz os outros 39 subirem 1 bloco, sem perda (a Areia se apoia no teto, não na base). A areia aparece em movimento no cliente.
- **Geração:** colunas só penduradas sob uma ilha. Sem teto elas sobem e viram item assim que o chunk carrega.

### 3.3 Vegetação e surgimento em Pesadelo (P)

- **Depende de:** 3.1
- **Faz:** árvores negras, teias, engrenagens gigantes. Lista de surgimento preparada, preenchida conforme os mobs ficam prontos.
- **Prova (GT):** nenhum hostil do mod nasce em bioma de Sonho. Isso cumpre a regra dos 128 blocos do centro (especificação 3.2), já que até 600 blocos só existe Sonho. Com luz de bloco 1, nenhum hostil nasce.

### 3.4 Phantom Abissal (M)

- **Depende de:** 3.3
- **Faz:** `abyssal_phantom`, projétil de areia, `stellar_membrane`. Repulsão da Lavanda como peça comum aos dois Phantoms.
- **Prova (GT):** projétil causa 5 e Lentidão I por 60 ticks. Escudo bloqueia. Com Lavanda a 12 blocos do alvo, ele não entra no raio em 600 ticks. Saque III: no máximo 5 Membranas. Exposto ao sol por 200 ticks: não queima.
- **Assets obrigatórios:** modelo e animações de voo, disparo e morte.

### 3.5 Phantom Rastejante (M)

- **Depende de:** 3.4
- **Faz:** `crawling_phantom`, camuflagem, bote, contorno pelo Sino de Mão.
- **Prova (GT):** jogador em pé a 4,1 blocos: não ataca; a 3,9: ataca. Agachado a 1,6: não ataca; a 1,4: ataca. Depois do bote, 60 ticks visível.
- **Risco:** com shaders ou certas opções gráficas, opacidade de 15% pode sumir por completo. Conferir com Sodium e Iris, se houver versão para a 26.4.

### 3.6 Vex Distorcido (M)

- **Depende de:** 3.3
- **Faz:** `distorted_vex`, bando, atordoamento por Sino, Sino de Mão e Fragmento de Ametista. Fuga do Allay de Nuvem.
- **Prova (GT):** atordoado, cai, não ataca e não atravessa blocos por 60 ticks. Atordoado dentro de uma parede, é empurrado para o espaço livre mais próximo, sem sufocar. Allay a 16 blocos foge.

### 3.7 Sentinela da Paralisia (G)

- **Depende de:** 3.3, 3.2 para o teste com Névoa
- **Faz:** `paralysis_sentinel`, `wakefulness_essence`. Regra de observação em uma função pura, `GazeRules.isSeen(...)`, testada sem abrir o jogo.
- **Prova:**
  - JUnit: alvo a 34° do centro do olhar é visto, a 36° não. A 32 blocos sim, a 33 não.
  - GT: com um jogador olhando e outro de costas, congela. Atrás de parede, não congela. Atrás de Névoa, congela, porque o jogador vê através dela. Jogador em Espectador não conta.
  - GT: congelada, 10 de dano viram 2,5. Nos 30 ticks após atacar, 10 continuam 10.
  - Manual: a primeira Sentinela pode ser morta com espada de ferro e escudo.
- **Risco:** a direção do olhar chega ao servidor com atraso. Manter o congelamento por 3 ticks depois do último olhar evita tremor. É a única folga permitida.
- **Assets obrigatórios:** modelo, animações de avanço, ataque e recuperação, som de aproximação. O jogador precisa ouvi-la quando está de costas.

### 3.8 Espectro do Pêndulo (G)

- **Depende de:** 3.3, **P5**
- **Faz:** `pendulum_specter`, `spectral_gear` e a **zona de tempo** como peça própria, `TimeZone(raio, fator de entidades, fator de projéteis)`, reutilizada pela Ampulheta (3.10) e pelo chefe (5.5).
- **Prova (GT):** alterna a cada 80 ticks. Aviso 20 ticks antes. Pulso de 6 a cada troca. Sair da aura remove os modificadores no tick seguinte. Morrer ou descarregar o mob com o jogador dentro da aura não deixa modificador preso.
- **Risco:** modificador preso no jogador é o erro mais provável daqui. Usar modificadores temporários, que o jogo não salva.

### 3.9 Equipamento de Vigília (G)

- **Depende de:** 3.1, 3.7
- **Faz:** as 6 peças, receitas de ferraria, efeitos por peça e de conjunto, tradução das descrições.
- **Prova (GT):**
  - Ferraria mantém encantamentos, nome e desgaste.
  - Espada: 7 em porco, 10 em Phantom. (Zumbi não serve de alvo: tem 2 de armadura e receberia 6,9.) Vex atingido não atravessa blocos por 40 ticks.
  - Elmo bloqueia Cegueira e Escuridão. Peitoral: 10 de um mob onírico viram 8 antes da armadura. Calças: Lentidão de 100 ticks dura 50. Botas: imunes à Pedra de Insônia, queda −30%.
  - Picareta: minerar na penumbra dá Pressa I por 60 ticks; em bioma de Sonho com luz 8, não dá.
  - Conjunto, em bioma de Sonho: +10% com luz 7, nada com luz 8. Em Pesadelo a céu aberto: +10%. Tirar uma peça remove o bônus no mesmo tick.
  - Sentinela congelada recebe dano cheio de arma de Vigília.
- **Assets obrigatórios:** 6 ícones e o modelo vestido.

### 3.10 Ampulheta e Pêndulo de Retorno (G)

- **Depende de:** 3.2, 3.4, 3.8
- **Faz:** `dream_hourglass`, só o uso em combate, e `return_pendulum`.
- **Prova (GT):**
  - Ampulheta: 8 usos e quebra. Não afeta jogadores nem mobs da tag `#c:bosses`.
  - Pêndulo manual: volta ao ponto e gasta 1. Fora dos 100 ticks: não volta.
  - Golpe fatal com ponto ativo: sobrevive com no mínimo 4 HP e gasta 4. Sem ponto ativo: morre.
  - Queda no vazio com ponto ativo, a partir de Y 170 e com vida cheia: volta. `/kill`: morre. Mudou de dimensão: não volta.
  - Com 3 de durabilidade ou menos, o disparo automático salva e o item quebra.
  - Totem da Imortalidade na mão e Pêndulo ativo: só o Pêndulo é gasto.
  - Ponto salvo que ficou obstruído: usa posição segura próxima. Se não houver, não dispara.
- **Atenção:** o vazio ignora a proteção comum contra morte. Verificar pela altura: disparar ao passar abaixo do Y mínimo (0). Caindo de Y 100, isso acontece no tick 61 e a morte só no 123, quando os 100 ticks do ponto já acabaram. De Y 170, são 85 e 144.

### 3.11 Manto de Nuvem (M)

- **Depende de:** 3.1, 3.4
- **Faz:** `cloud_mantle`, pulo extra e planar. Sem pacote de rede: o servidor já recebe a tecla de pulo e zera a queda de quem sobe.
- **Prova:**
  - CT: pulo duplo sobe cerca de 1,5 bloco. O terceiro pulo no ar não faz nada.
  - GT: segurar pulo só evita o acúmulo de queda com o Manto vestido, e por 60 ticks.
  - Servidor dedicado: o jogador não é puxado de volta. Atraso não muda isso, porque o jogo aceita a posição que o cliente calcula.
- **Assets obrigatórios:** ícone e modelo vestido.

### 3.12 Encantamentos e aceite (M)

- **Depende de:** 3.9
- **Faz:** `lucidity`, `cloud_step`, `awakening`, `temporal_anchor`, todos na tag de tesouro e fora das tags da mesa e dos aldeões. `awakening` só com dados, com duas entradas em `minecraft:damage`: +2,5 por nível quando o atacante direto não é flecha, +1,5 quando é (`#minecraft:arrows`, como em `power.json`). As duas excluem `#somnium:no_flat_bonus`. Conjunto de exclusão próprio, porque Força não está em `exclusive_set/damage`. A resistência a empurrão da Âncora também é só dado. O resto precisa de código.
- **Prova:**
  - GT: Despertar V soma 12,5 na espada e 7,5 na flecha contra Phantom, e 0 contra porco. Lucidez II: Lentidão de 100 ticks dura 50. Não combina com Afiação nem Força.
  - GT: Âncora III anula a zona de tempo do Espectro.
  - CT: Passo de Nuvem II dá 12 ticks. Pular da borda não ativa.
  - CT: com dois jogadores, só quem usa Lucidez vê o contorno.
  - Partida real até o conjunto completo. Registrar quantas Sentinelas e quanto minério foram necessários, e ajustar antes da Entrega 4.

---

# Entrega 4: Estruturas

**Pronta quando:** em 10 seeds, o mapa do Observatório leva a uma arena alcançável, e cada estrutura foi percorrida ao menos uma vez em sobrevivência.

### 4.1 Base das estruturas (M)

- **Depende de:** Entrega 3
- **Faz:** tags de bioma por estrutura, conjuntos com espaçamento, a distribuição própria com limite de raio usada pelo Observatório, e o fluxo de trabalho: construir no jogo, salvar com bloco de estrutura, versionar o `.nbt`.
- **Faz também:** a checagem de chão da especificação 10, comum a todas menos à arena. O tipo `jigsaw` do jogo não a tem: no vazio, geraria em Y 0.
- **Prova (GT):** a distribuição nunca devolve chunk fora de r = 600 a 1.200. `/locate` encontra cada estrutura de teste. Em 200 candidatos, nenhuma peça abaixo de Y 40.
- **Nota:** `StructurePlacement` é interface na 26.4. A distribuição do Observatório precisa **estender `RandomSpreadStructurePlacement`**: a busca do jogo só reconhece essa classe e a dos anéis, e `/locate` não acharia outra.
- **Medir antes de construir:** quantos lugares servem para 40×40 com 90% de chão na Floresta. Na amostra, 61% dos pontos servem para 17×17, mas não havia área gerada para medir a Cripta. Se forem raros, reduzir a planta.

### 4.2 Gazebo dos Allays (P)

- **Depende de:** 4.1
- **Faz:** `allay_gazebo`, 9×9, 2 Allays garantidos, 1 baú.
- **Prova:** 20 geradas: todas com Sino, baú e 2 Allays, nenhuma flutuando ou enterrada.

### 4.3 Moinho de Vento Suspenso (M)

- **Depende de:** 4.1
- **Faz:** `hanging_windmill`, 13×13×24, pás que giram só na aparência, livro Passo de Nuvem I.
- **Prova:** as pás não têm colisão nem custo no servidor. Do topo se avista pelo menos 128 blocos com a distância de visão padrão.

### 4.4 Observatório e mapa (M), feito depois da 4.7

- **Depende de:** 4.1, 4.7
- **Faz:** `forgotten_observatory`, 17×17, e o Mapa do Mostrador Partido, com a função de loot `exploration_map` do jogo apontando para a tag `#somnium:on_dial_maps`, com `skip_existing_chunks: false`. O padrão do jogo é `true` e faria cada mapa novo pular as arenas já marcadas, mandando o quarto jogador para o segundo anel.
- **Prova:** em 10 seeds, abrir o baú leva menos de 2 segundos em servidor dedicado, e o marcador fica a até 16 blocos do centro de uma arena real. Dois mapas do mesmo baú marcam a mesma arena.
- **Risco:** a busca pode travar o servidor na primeira abertura. Se passar de 2 segundos, reduzir o `count` das arenas ou gerar o mapa com antecedência.

### 4.5 Cripta da Paralisia (G)

- **Depende de:** 4.1, 3.2, 3.5, 3.7
- **Faz:** `paralysis_crypt`, labirinto por peças encaixáveis (jigsaw), 40×40, 4 baús, mobs gerados uma vez.
- **Prova:**
  - Em 20 geradas, todos os 4 baús são alcançáveis sem quebrar blocos.
  - 4 a 6 Sentinelas e 3 a 5 Rastejantes. Mortos, não voltam.
  - Manual: solo, com Diamante, dá para completar. Plantar Lavanda afasta os Rastejantes de fato.
- **Peças:** entrada, corredor reto, curva, bifurcação, sala de baú, sala de Sentinela, beco. Pelo menos 2 variações de cada.

### 4.6 Torre do Pêndulo Invertida (G)

- **Depende de:** 4.1, 3.2, 3.6, 3.8
- **Faz:** `inverted_pendulum_tower`, 5 andares sob uma ilha, colunas de Areia, 5 baús e o baú final.
- **Prova:**
  - Só gera com 48 blocos livres abaixo. Em 20 geradas, nenhuma atravessa outra ilha.
  - Descer e **voltar a subir** é possível só com o que a Torre oferece.
  - Pelo menos 1 Torre a cada 1.500×1.500 blocos de Abismo, em média de 5 seeds. Se for mais rara, afrouxar a regra dos 48 blocos. Na amostra, 16 de 27 chunks de Abismo já cumprem os 48 blocos.
- **Peças:** 5 andares com 2 variações cada, mais o topo e a sala final.

### 4.7 Mostrador Partido, sem chefe (G)

- **Depende de:** 4.1, 2.5
- **Faz:** `broken_dial`, em anéis concêntricos, com `dial_stone`, `weaver_altar` ainda inerte, casulo decorativo, 12 pilares, 6 ilhas de Nuvem Densa com `Updraft` permanente.
- **Prova:**
  - 3 arenas entre 1.250 e 2.850 blocos em cada uma de 10 seeds. Nenhuma a menos de 1.230 blocos do centro.
  - 24 blocos livres acima do piso, também quando a arena cai no meio de uma ilha: a estrutura limpa o cilindro da especificação 11.1. Explosão, pistão e Wither não removem blocos dela.
  - CT: cair da borda sobre qualquer das 6 ilhas e voltar pela corrente de ar.

### 4.8 Loot e aceite (M)

- **Depende de:** 4.2 a 4.7
- **Faz:** as tabelas de loot conforme a especificação 10.1, com todos os livros de encantamento. Alvos dos Vagalumes ligados.
- **Prova:** simular 10.000 aberturas de cada baú e comparar as chances com a especificação, com até 1 ponto de diferença. Partida real da Cripta à Torre.
- **Assets obrigatórios:** as 6 estruturas construídas e revisadas por uma segunda pessoa.

---

# Entrega 5: O Tecelão de Pesadelos

**Pronta quando:** os critérios 11.6 da especificação passam.

**Ordem importa:** a máquina de estados é validada com um modelo provisório antes de a arte final começar. Refazer animação por causa de mudança de luta é o desperdício mais caro desta entrega.

### 5.1 Regras da luta, sem entidade (M)

- **Depende de:** Entrega 4
- **Faz:** `FightRules`, código puro: fase por porcentagem de vida, vida por número de jogadores, próximo ataque da sequência, recargas, contagem de abandono.
- **Prova (JUnit):**
  - 350 de vida: 228 é fase 1, 227 é fase 2, 106 é fase 2, 105 é fase 3.
  - 1, 2, 3, 4 e 5 jogadores: 350, 525, 700, 875 e 1.024. Com 10, continua 1.024.
  - Fase 1: Agulhas, Teia, Agulhas, Teia, Mergulho, e recomeça.
  - Fase 3: Espiral após cada 3 ataques comuns. Clones nunca.
  - Um golpe que levaria de 70% a 20% para em 65%, na transição da fase 2.

### 5.2 Altar, invocação e abandono (M)

- **Depende de:** 5.1
- **Faz:** `weaver_altar` funcional, uso da Ampulheta, altar carregado, casulo, volta ao sono, regeneração, retomada, refazer em 1.200 ticks.
- **Prova (GT):**
  - Sem Ampulheta não desperta. Sino com Membrana Estelar também não.
  - Todos morrem: tocar o altar recomeça sem outra Ampulheta. Chefe derrotado: exige outra.
  - 200 ticks sem ninguém a 48 blocos: dorme e recupera 5% por segundo.
  - Reiniciar o servidor em cada estado preserva fase, vida e carga.
  - Dois jogadores usando Ampulhetas no mesmo tick: uma só é consumida e nasce um só chefe.

### 5.3 Entidade, voo e barra de vida (G)

- **Depende de:** 5.2
- **Faz:** `nightmare_weaver` com modelo provisório de tamanho final, órbita, barra de chefe, imunidades, bônus de 25%, entrada na tag `#c:bosses` e em `#somnium:oneiric`.
- **Prova (GT):** não sai do raio da arena. Não fica preso em pilar durante 5 minutos de órbita. Dano de Vigília com Despertar V: ×1,25, sem somar os bônus fixos. A Ampulheta não o afeta.
- **Tags:** entra também em `#somnium:no_flat_bonus`. Sem isso, Despertar V somaria 12,5 por golpe além dos 25%.
- **Risco:** a caixa de colisão de um mob tem base quadrada, e o Tecelão é mais largo que comprido. Definir cedo se haverá partes separadas, como no Ender Dragon. Recomendação: uma caixa única só do corpo, com asas sem colisão, porque é mais previsível para quem mira.

### 5.4 Fase 1 (G)

- **Depende de:** 5.3
- **Faz:** Agulhas, Teia Temporal, Mergulho.
- **Prova:**
  - GT: danos e tempos da especificação 11.4. Pilar bloqueia Agulhas. O mergulho mira onde o jogador estava no início do aviso.
  - GT: após errar o mergulho, 70 ticks a 1,5 bloco do chão.
  - Manual: 5 pessoas que nunca viram a luta conseguem desviar de cada ataque até a terceira tentativa.

### 5.5 Fases 2 e 3 (G)

- **Depende de:** 5.4, 3.6, 3.8, 3.11
- **Faz:** transição, Clones, Chamado da Paralisia, Inversão, Bolsões (com `TimeZone`), Espiral Final. Efeito do Sino de Mão nos clones.
- **Prova (GT):**
  - 3 Tecelões, só um recebe dano. Acertar clone: some e aplica Cegueira por 60 ticks. Com Elmo de Vigília: sem Cegueira.
  - Sino de Mão: some com os clones e atordoa 50 ticks. Segundo toque no mesmo uso de Clones: sem atordoar.
  - Nunca mais de 2 Vexes invocados.
  - Inversão: o jogador sobe de 9 a 12 blocos. Com 20 HP e sem recurso nenhum, a queda não mata sozinha.
  - Depois da Espiral, 90 ticks exausto no centro.
- **Acessibilidade:** cada aviso tem sinal visual e sonoro com legenda. O verdadeiro se distingue por sentido das engrenagens **e** por som.

### 5.6 Fim da luta e recompensas (M)

- **Depende de:** 5.5
- **Faz:** participantes, loot por jogador, primeira vitória salva em `SomniumSavedData`, recompensa guardada no altar, `weaver_spindle`, `weaver_head`, `music_disc_insomnia` com áudio provisório, limpeza da arena.
- **Prova (GT):**
  - 3 participantes: 3 Fusos. Quem só assistiu a 60 blocos: nenhum.
  - Quem lutou, morreu e renasceu longe **recebe**, porque causou dano. 🔷 O altar guarda a parte de cada um, sem prazo.
  - Experiência: 500 se alguém venceu pela primeira vez, 150 se não.
  - Segunda vitória do mesmo jogador: disco a 15% e cabeça a 25%, em 10.000 simulações.
  - Depois da morte: zero clones, Vexes invocados, teias e bolsões.

### 5.7 Relógio Astral e Asas do Crepúsculo (M)

- **Depende de:** 5.6
- **Faz:** `astral_clock`, com a regra de jogo `somnium:astral_clock`, e `twilight_wings`. O impulso não precisa de pacote: o servidor lê agachar e pular.
- **Prova:**
  - GT: sem 5 níveis, não funciona e não gasta. Fora do Overworld, não funciona. Regra desligada: não funciona e avisa.
  - GT: agachado, encerra a chuva e gasta 3 níveis. Sem chuva: não gasta.
  - GT: a ferraria mantém os encantamentos da Elytra.
  - CT: segurar agachar em voo desce 40% mais devagar.
  - CT: impulso de cerca de 8 blocos. O servidor recusa se estiver no ar ou em recarga.
  - Manual: abrir a Elytra logo após o impulso funciona sem foguete.
- **Atenção:** na 26.x o horário é controlado por relógios de mundo. Conferir como o comando `/time` faz antes de alterar.

### 5.8 Arte final e balanceamento (G)

- **Depende de:** 5.5 aprovado em jogo
- **Faz:** modelo, animações e sons definitivos. Ajuste de números.
- **Prova:** 10 lutas solo de pelo menos 3 pessoas diferentes, com o equipamento do critério 11.6: vitórias entre 4 e 8 minutos. Depois, 3 lutas em trio. Registrar tempo, mortes e ataque que matou.
- **Assets obrigatórios:** modelo do Tecelão e do casulo, 8 animações da especificação 14, sons de cada aviso.

---

# Entrega 6: Acabamento e 1.0

**Pronta quando:** alguém que não participou do projeto joga do zero ao Fuso, sem comandos e sem ajuda além do que o jogo mostra.

### 6.1 Conquistas (P)

- **Faz:** as 13 da especificação 12. Gatilhos próprios só onde o jogo não oferece: ritual, corrente de ar, Pêndulo no vazio, clones dissipados, altar.
- **Prova (GT):** cada uma é concedida pelo critério e não por situações próximas. `back_in_time` com 6 HP: não. Com 5: sim.
- **Ponto a decidir:** quem entra por uma Cama dada por um amigo nunca ganha `root` e não vê a aba. Recomendação: conceder `root` em qualquer primeira entrada e deixar o texto falar do ritual.

### 6.2 Sons, música e ambiente (M)

- **Depende de:** decisões de áudio
- **Faz:** ambiente e música por bioma, tema do chefe, disco definitivo, legendas de todos os sons.
- **Prova:** todo som do mod tem legenda em `pt_br` e `en_us`. Nenhum arquivo sem licença registrada. O disco toca até o fim e o comparador lê 13.

### 6.3 Efeitos visuais e telas (P)

- **Faz:** pose deitada e escurecimento de tela na Cama e no ritual, partículas de folhas e pólen, céu definitivo por bioma.
- **Prova:** com partículas no mínimo e efeitos de distorção desligados nas opções, tudo continua jogável e nada importante some.

### 6.4 Traduções e orientação ao jogador (P)

- **Faz:** revisão de `pt_br` e `en_us`. Descrição nos itens cujo uso não é óbvio: Pêndulo, Ampulheta, Sino de Mão, Manto, Asas.
- **Prova:** teste automático compara as chaves dos dois idiomas e falha se faltar alguma. Nenhuma chave crua aparece no jogo.
- **Atenção:** nada no jogo ensina o ritual antes da primeira entrada. Definir uma pista. Recomendação: uma linha na descrição da conquista-raiz e a mesma informação na página do mod.

### 6.5 Balanceamento, desempenho e compatibilidade (G)

- **Faz:** três partidas completas por pessoas diferentes. Medição em servidor com 5 jogadores. Teste com mods comuns que tiverem versão para a 26.4: Sodium, Iris, JEI ou similar, um minimapa.
- **Prova:**
  - Do ritual ao Fuso, mediana entre 6 e 12 horas de jogo. Fora disso, ajustar loot e minério antes de mexer no chefe.
  - 5 jogadores espalhados pela dimensão: acima de 18 TPS.
  - A Netherite continua sendo a melhor escolha contra o Wither e no Nether. Se alguém preferir Vigília lá, os números estão altos.
  - Remover o mod de uma cópia do mundo: o Overworld continua abrindo.

### 6.6 Publicação da 1.0 (P)

- **Faz:** ícone, página, capturas, lista de mudanças, licença, créditos, versão `1.0.0`.
- **Prova:** instalar o arquivo final, baixado da página, em um cliente e um servidor limpos.
- A publicação é ato de quem é dono do projeto, não de quem implementa.

---

## Depois da 1.0: NeoForge

1. Conferir se o NeoForge para a versão do jogo já é estável.
2. Criar `neoforge/` a partir do template e implementar as pontes da especificação 13.2. Conferir se precisa de `pack.mcmeta`, removido na Entrega 1.
3. Rodar a mesma suíte. Todo teste que só passa em um loader é erro de fronteira e se corrige em `common/`.
4. Conferir à mão os dois pontos em que os loaders mais diferem: atributos de entidade e surgimento de mobs.

---

## Ajustes na especificação feitos ao escrever este roteiro

| Seção | Antes | Agora | Motivo |
|---|---|---|---|
| 11.3 | Escala do chefe até ×3 (1.050 HP) | Até 1.024 HP | O jogo limita a vida máxima a 1.024 |
| 6.3 | Clones "seção 9" | "seção 11" | Referência errada |

## Correções da revisão de 22/12/2026

"Código" quer dizer lido no Minecraft 26.4.1. "Medido" vem do terreno já gerado pelos testes, uma amostra pequena. "Conta" é simulação da física do jogo.

| Onde | Problema | Correção | Como sei |
|---|---|---|---|
| 3.10 | O Pêndulo nunca salvaria do vazio: o ponto expira em 100 ticks e a morte chega depois | Dispara ao cruzar o Y mínimo | Conta |
| 3.9 | O bônus do conjunto não funcionaria a céu aberto no Pesadelo | "Penumbra" inclui o bioma | Código |
| 5.3 | Tecelão na tag onírica somaria os bônus fixos que a 11.3 proíbe | Tag `#somnium:no_flat_bonus` | Código |
| 3.7 | A Névoa escondia a Sentinela do jogador, contra a 5.1 | Olhar através da Névoa congela | Especificação |
| 3.1 | 2 tentativas dariam 0,6 a 1,7 minério por chunk, não 2 a 5 | 6 tentativas, ajustadas pelo teste | Medido |
| 4.1 | `/locate`, mapas e Vagalumes não achariam o Observatório | Estender `RandomSpreadStructurePlacement` | Código |
| 4.1 | Estruturas gerariam no vazio | Checagem de chão | Código |
| 4.4 | Cada mapa apontaria para uma arena diferente | `skip_existing_chunks: false` | Código |
| 4.7 | Arena pode ficar a 1.250 blocos, e a prova exigia 1.300 | Faixa corrigida | Código |
| 4.7 | O terreno das ilhas passa pela altura da arena | Limpar o cilindro | Especificação |
| 2.6 | "Raio de 32 chunks" vira 32 células de busca | Raio 1 e filtro de 512 blocos | Código |
| 2.1, 2.3 | Vários registros são privados em `common/` | Entram na ponte | Código |
| 3.9 | Zumbi tem armadura e não recebe 7 | Porco no teste | Conta |
| 3.12 | O formato de `smite.json` não separa espada de arco | Duas entradas | Código |
| 3.2 | "Quebrar a base" não solta areia que se apoia no teto | Quebrar a ponta de cima | Protótipo P3 |
| Ordem | A 4.4 depende da 4.7 | Dito no título | Leitura |
| Provas | Faltavam: picareta, Lucidez, flecha com Despertar, chuva, planar das Asas, experiência | Acrescentadas | Leitura |

### Ao detalhar a Entrega 3

| Onde | Problema | Correção | Como sei |
|---|---|---|---|
| 3.1 | 6 tentativas dariam 0,8 minério por chunk: o veio de tamanho 3 rende só 0,46 | 26 tentativas | Simulação da fórmula do jogo |
| 3.8 | O atributo de velocidade não deixa Vex nem Phantom lentos | A zona age no deslocamento dos mobs | Código |
| 3.10 | Duas Ampulhetas gastas virariam uma nova | Usos em componente próprio | Código |
| 3.10 | Ponto salvo no ar não tem chão, e o disparo falharia | Tentar primeiro o ponto exato | Código |
| 3.1 | A teia não reconheceria espada nem tesoura | Regra no próprio bloco | Código |
| 3.11, Asas | Ponte de rede desnecessária | Removida | Código |

### Ao detalhar a Entrega 4

| Onde | Problema | Correção | Como sei |
|---|---|---|---|
| 4.1 | Só 24% dos pontos servem para a Cripta e 11% para a Torre | Tentar 9 posições: 41% e 28% | Medido em 6 mundos |
| 4.1 | Um Gazebo pode cair a 25 blocos do centro, e a Clareira o cortaria | Nada a menos de 64 blocos | Medido |
| 4.1 | O servidor de GameTest desliga estruturas: `/locate`, mapa e Vagalume não têm o que achar | Essas provas vão para o teste de cliente | Código |
| 4.1 | Limite de raio em `isPlacementChunk` seria ignorado pelas buscas | `applyAdditionalChunkRestrictions` | Código |
| 4.5 | Peças jigsaw não garantem 4 baús alcançáveis, nem conferem o chão | Labirinto em código | Código e 2.000 simulações |
| 4.5, 4.6 | "Não voltam" falharia: o bioma continuaria gerando hostis lá dentro | `spawn_overrides` vazio | Código |
| 4.6 | Ilhas chegam a 80 blocos de espessura | Limite de 40 | Medido |
| 4.7 | Limpar até Y 124 deixaria árvores cortadas no ar | Até Y 148 | Especificação e código |
| 4.8 | 10.000 aberturas falhariam por acaso cerca de 1 vez em 20 numa chance de 50% | 40.000 | Conta |
| 4.8 | Vagalumes não alcançam Observatório, Cripta nem Torre | Só Gazebo e Moinho | Medido |

### Ao detalhar a Entrega 5

| Onde | Problema | Correção | Como sei |
|---|---|---|---|
| 5.3, 5.8 | Com 350 de vida, a luta duraria de 0,7 a 2,3 minutos, não de 4 a 8 | Metade do dano em voo, e medir antes da arte. Medido: virou um quarto, e o chefe paira 50 ticks | Conta |
| 5.1 | Uma Maça em queda pularia fases | Um golpe não atravessa 65% nem 30% | Conta |
| 5.1 | 105 de 350 é 30% exatos, e o roteiro dizia fase 2 | Fase 3 | Especificação |
| 5.2 | Chefe e altar salvos em lugares diferentes poderiam se duplicar numa queda | Só o altar é salvo | Leitura |
| 5.6 | Reserva de 60 segundos perderia o Fuso de quem morreu longe | Guardado no altar | Leitura |
| 5.5 | Bolsão posto com `place` sobraria após a morte do chefe | O chefe renova a zona a cada tick | Código |
| 5.5 | Mergulho durante os Clones entregaria o verdadeiro | Vira Agulhas | Leitura |
| 5.7 | Reduzir a velocidade em voo não dá 40%: ela volta na conta seguinte | Reduzir só o deslocamento | Código |
| Ordem | O altar precisa do chefe para ser testado | Chefe antes do altar | Leitura |

### Ao detalhar a Entrega 6

| Onde | Problema | Correção | Como sei |
|---|---|---|---|
| 6.4 | A pista do ritual ficaria na conquista-raiz, que só aparece depois de entrar | Aviso no chat após 3 noites | Código |
| 6.1 | Quem já está no Plano num mundo da 0.5.0 não ganharia `root` | Critério de lugar, não de travessia | Código |
| 6.2 | O jogo só toca música de chefe no End, e ela seguiria após a luta | Ajuste no cliente | Código |
| 6.3 | Deitar na Cama do Pesadelo zeraria a insônia e pularia a noite | Só escurece | Código |
| 6.4 | "Overworld" e "Ampulheta dos Sonhos" não batem com os nomes do jogo e do mod | Trocados | Arquivos de idioma |
| 6.5 | Sodium e Iris foram dados como sem versão para a 26.4.1 | Têm, desde dezembro | Modrinth |
| 6.6 | Já existe um mod "Somnium" no Modrinth | Nome da página a decidir | Modrinth |

## Riscos do conjunto, do maior para o menor

1. **Arte.** 8 criaturas, o chefe, 6 estruturas, dezenas de blocos. Sem responsável definido, trava as Entregas 2, 4 e 5.
2. **Quantidade.** São 42 tarefas depois da Entrega 1. Se for preciso cortar, estes saem sem quebrar a progressão: Moinho, Relógio Astral, Vagalume e madeira paralisada.
3. **Versão do jogo.** Trocar de versão no meio custa caro. Ficar na 26.4.x até a 1.0, mesmo que saia outra.
4. **Balanceamento.** Os números nunca foram jogados. As partidas reais ao fim de cada entrega existem para achar o problema cedo, não para cumprir tabela.
