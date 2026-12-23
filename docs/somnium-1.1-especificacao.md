# Somnium 1.1: minérios, trégua e novos lugares

Versão 1 do documento, 23/12/2026. Complementa `somnium-especificacao.md` (1.10). Onde divergirem, vale este, mas só a partir da 1.1. Base lida: `1.0.0-rc.3`, commit `0e94f21`.

**Como ler.** 🔷 marca o que foi decidido ao escrever e ainda não passou por você. A seção 10 reúne as decisões principais. Tempos em ticks (20 = 1 segundo), dano e vida em HP. IDs no namespace `somnium:`, salvo indicação.

---

## 1. O que muda

| Tema | Hoje | Na 1.1 |
|---|---|---|
| Minérios | 1, só no Pesadelo | 3: Lunarita no Sonho, Umbrita e Vigília no Pesadelo |
| Equipamento | Diamante → Vigília | Lunarita ou Umbrita → Vigília |
| Hostis | 5, só no Pesadelo | 9, em todos os biomas |
| Trégua | Não há | A armadura do bioma acalma os mobs novos dele |
| Estruturas | 6 | 14 |

**A ideia central:** a armadura do próprio bioma dá **paz**; a do bioma oposto dá **força**. O jogador escolhe antes de sair, ou mistura peças e aceita menos de cada.

**Objetivos**

- Dar motivo para minerar desde os primeiros minutos no Sonho.
- Fazer do primeiro equipamento a ponte para o Pesadelo.
- Mais encontros e mais lugares, sem tirar a calma do Sonho.

**Fora da 1.1**

- Quarto material. A Vigília ocupa o papel do minério especial.
- Trégua com os 5 hostis atuais, com o Tecelão e com os mobs do jogo.
- Chefe novo, bioma novo, NeoForge.

**O que seria fracasso, mesmo funcionando:** o Sonho deixar de ser calmo; a Lunarita aposentar o Diamante fora do Plano; a trégua tirar o perigo da Cripta ou da Torre.

---

## 2. Minérios

🔷 Os nomes são de trabalho. Trocar é barato até a Entrega 7 começar.

| | **Lunarita** (Lunarite) | **Umbrita** (Umbrite) | **Vigília** (existente) |
|---|---|---|---|
| Biomas | Bosque e Campos | Floresta e Abismo | Floresta e Abismo |
| Dentro de | Pedra Onírica | Pedra de Insônia | Pedra de Insônia |
| Aparência | Prata azulada | Roxo-negro com veios vermelhos | Sem mudança |
| Picareta mínima | Pedra | Ferro | Ferro |
| Forte em | Pesadelo | Sonho | Contra o Tecelão |
| Acalma | Mobs novos do Sonho | Mobs novos do Pesadelo | Ninguém |

### 2.1 Itens e blocos

Cada um dos dois novos tem 15 IDs. Com `lunarite` ou `umbrite` no lugar de `X`:

- **Blocos:** `X_ore`, `raw_X_block`, `X_block`
- **Materiais:** `raw_X`, `X_ingot`
- **Ferramentas:** `X_sword`, `X_pickaxe`, `X_axe`, `X_shovel`, `X_hoe`, `X_spear`
- **Armadura:** `X_helmet`, `X_chestplate`, `X_leggings`, `X_boots`

Funciona como o Ferro: o minério dropa o material bruto (afetado por Fortuna, a si mesmo com Toque Suave), que vira lingote na fornalha ou no alto-forno. Receitas com os mesmos desenhos do jogo: 24 lingotes na armadura e 12 nas seis ferramentas.

### 2.2 Geração

| | Alvo por chunk, em média | Veio |
|---|---|---|
| Lunarita | 8 a 14 | até 6 |
| Umbrita | 8 a 14 | até 6 |
| Vigília | 2 a 5, sem mudança | até 3 |

🔷 O número de tentativas não está fixado aqui: ajusta-se até o teste bater no alvo, como já foi feito com a Vigília. Medir em 200 chunks de cada bioma. A Vigília não pode cair abaixo do alvo por disputar lugar com a Umbrita.

Com 10 minérios por chunk, um conjunto completo pede cerca de 4 chunks bem minerados, ou uns 8 no ritmo normal.

---

## 3. Equipamento

### 3.1 Números base

🔷 Entre Ferro e Diamante, e iguais para os dois.

| | Ferro | **Lunarita e Umbrita** | Diamante e Vigília |
|---|---|---|---|
| Dano da espada | 6 | **6,5** | 7 |
| Nível de mineração | Ferro | **Ferro** | Diamante |
| Velocidade de mineração | 6 | **7** | 8 |
| Durabilidade da ferramenta | 250 | **750** | 1.561 |
| Defesa (elmo, peito, calças, botas) | 2, 6, 5, 2 = 15 | **3, 7, 5, 2 = 17** | 3, 8, 6, 3 = 20 |
| Resistência por peça | 0 | **1** | 2 |
| Multiplicador de durabilidade da armadura | 15 | **24** | 33 |
| Encantabilidade | 14 (ferramenta), 9 (armadura) | **14 e 12** | 10 |

Não mineram obsidiana nem Detritos Ancestrais. É isso que mantém o Diamante necessário fora do Plano. Reparo com o próprio lingote.

### 3.2 Força no bioma oposto

Vale **onde o jogador está**: Lunarita no Pesadelo, Umbrita no Sonho. O Pesadelo já é identificado pela tag `#somnium:nightmare`; o Sonho ganha a tag `#somnium:dream`.

| Peça | No bioma oposto |
|---|---|
| Espada, machado, lança | +2 de dano contra `#somnium:oneiric` |
| Picareta, machado, pá, enxada | 🔷 +25% de velocidade de mineração |
| Cada peça de armadura | 🔷 −4% de dano de `#somnium:oneiric`; as quatro, −16% |

- A espada chega a 8,5 contra oníricos: acima do Diamante (7), abaixo da Vigília (10).
- O Tecelão está em `#somnium:no_flat_bonus`: o +2 não vale contra ele. O −16% vale.
- As peças somam entre si e com Despertar. Não há bônus de conjunto, para que misturar seja uma opção real.
- Fora do Plano não há efeito nenhum.

### 3.3 Vigília: receita nova e contra o Tecelão

**Ferraria.** Molde Essência de Vigília e material Cristal de Vigília, como hoje. A base deixa de ser Diamante e passa a ser a peça equivalente de **Lunarita ou Umbrita**. Encantamentos, nome e desgaste continuam.

Quatro peças novas: `wakefulness_axe`, `wakefulness_shovel`, `wakefulness_hoe`, `wakefulness_spear`. 🔷 Machado e lança têm o +3 contra oníricos e entram em `#somnium:wakefulness_weapons`. A pá quebra Areia do Tempo na hora. A enxada não tem efeito próprio.

Peças de Vigília já forjadas continuam iguais. Peças de Diamante não servem mais de base.

**Efeitos novos, só contra o Tecelão** 🔷

| Peça | Efeito |
|---|---|
| Elmo | O verdadeiro ganha contorno entre os clones, visível só para quem usa, 40 ticks depois de eles surgirem |
| Peitoral | −20% de dano, como hoje |
| Calças | A Teia Temporal causa dano, mas não aplica Lentidão |
| Botas | A queda após a Inversão de Gravidade causa metade do dano |

O Sino de Mão continua valendo a pena: ele destrói os clones e atordoa. O elmo só ajuda a mirar.

**Duração da luta.** O bônus atual de +25% das armas é mantido, mas precisa ser medido: a medição que existe usa Diamante. Pela conta, Vigília sem encantamento venceria em uns 3,6 minutos, abaixo da meta de 4 a 8. 🔷 Se a medição confirmar menos de 4, reduzir o bônus até entrar na meta, sem mexer na vida do chefe. **Medido na Entrega 7: mediana de 4,4 minutos em 15 lutas; o bônus ficou em +25%** (`aceite-entrega-7.md`).

### 3.4 Critérios de aceite

- [ ] Espada de Lunarita: 6,5 em zumbi em qualquer lugar; 6,5 em Phantom no Sonho; 8,5 em Phantom no Pesadelo. Umbrita: o inverso.
- [ ] Atravessar a fronteira dos biomas liga e desliga o efeito em até 20 ticks. Nenhum modificador fica preso ao tirar a peça, morrer ou sair do servidor.
- [ ] A ferraria aceita as duas bases, mantém encantamento, nome e desgaste, e recusa Diamante.
- [ ] Um mundo da `1.0.0-rc.3` com equipamento de Vigília abre com tudo igual.
- [ ] Luta medida com Vigília completa, sem encantamento: 4 minutos ou mais.

---

## 4. Trégua

### 4.1 Regra

Um mob que respeita a trégua **não escolhe como alvo** quem veste ao menos **uma** peça de armadura do minério do bioma dele.

| Peça vestida | Acalma |
|---|---|
| Qualquer de Lunarita | Sonâmbulo, Carneiro Insone |
| Qualquer de Umbrita | Olho da Casca, Cuco |

- Vale pelo **mob**, não pelo lugar: um Sonâmbulo que atravessou a fronteira continua respeitando Lunarita.
- Vestir a peça durante a perseguição faz o mob desistir em até 20 ticks. Tirar devolve o perigo.
- **Quebra:** causar dano a um deles acaba com a trégua daquele jogador com o **grupo inteiro** (os dois da mesma linha) por 600 ticks. Dano de fogo, queda ou de outro mob não conta. O golpeado e os do mesmo grupo a até 16 blocos atacam.
- A quebra é por jogador e fica só em memória: sair do servidor a apaga.
- Uma peça basta, e isso é proposital. Quem usa 1 de Umbrita e 3 de Lunarita no Pesadelo tem paz com o Cuco e 12% de proteção em vez de 16%.
- Vigília não acalma ninguém. Quem usa 3 de Vigília e 1 de Umbrita perde o bônus de conjunto e o efeito da peça trocada.

**Quem nunca respeita:** Phantom Abissal, Phantom Rastejante, Vex Distorcido, Sentinela, Espectro e Tecelão.

### 4.2 Como o jogador descobre

- A descrição de cada peça de armadura diz as duas coisas: onde é forte e quem acalma.
- O mob em trégua olha para o jogador e faz um som próprio, no máximo a cada 200 ticks.
- Uma conquista (seção 7).

### 4.3 Critérios de aceite

- [ ] Uma peça acalma; nenhuma, não. A do minério errado, não.
- [ ] Dois jogadores: só quem bateu perde a trégua. 600 ticks depois, ela volta.
- [ ] Peça que quebra por desgaste no meio do grupo: voltam a atacar.
- [ ] Sentinela e Phantoms atacam com qualquer armadura.

---

## 5. Criaturas novas

| ID | Nome | Bioma | Vida | Dano | Drops | XP |
|---|---|---|---|---|---|---|
| `sleepwalker` | Sonâmbulo | Bosque | 26 | 5 | 0 a 1 Lunarita Bruta; 5% de livro Passo de Nuvem I | 5 |
| `sleepless_ram` | Carneiro Insone | Campos | 16 | 6 | 1 a 3 Lã Onírica | 5 |
| `bark_eye` | Olho da Casca | Floresta | 18 | 4 | 0 a 2 Umbrita Bruta | 5 |
| `cuckoo` | Cuco | Abismo | 20 | 6 | 0 a 1 Engrenagem Espectral | 5 |

Todos entram em `#somnium:oneiric` e somem no Pacífico. Saque soma até +1 por nível.

### 5.1 Sonâmbulo

Figura de pijama, olhos fechados, braços à frente. Vagueia devagar e não vê ninguém: **ouve**.

| O que o jogador faz | Acorda a até |
|---|---|
| Correr, pular, quebrar ou colocar bloco | 12 blocos |
| Andar | 6 blocos |
| Agachado ou parado | Nunca |

Acordado, persegue com velocidade 0,32. Volta a dormir após 200 ticks sem ouvir nada. Parar e agachar é uma saída legítima. A regra fica em código puro, `NoiseRules`, testada fora do jogo.

### 5.2 Carneiro Insone

Idêntico ao Carneiro de Névoa, salvo por um sinal: **nunca pisca e nunca come**. O comum faz as duas coisas. 🔷 Fica no meio dos rebanhos, na proporção de cerca de 1 para 6.

Revela-se quando um jogador chega a 3 blocos ou usa tesoura nele: 20 ticks de aviso, abre a boca, e investe em linha reta. Depois de cada investida, para por 40 ticks. Não volta a se disfarçar.

Em trégua, continua disfarçado e não pode ser tosado.

### 5.3 Olho da Casca

Preso ao tronco de uma árvore paralisada, de 2 a 5 blocos do chão. Não anda. Fechado, parece um dos olhos decorativos da casca.

Abre quando um jogador entra em sua visão a até 16 blocos. 20 ticks depois, atira uma lágrima a cada 50 ticks e **avisa** os Rastejantes e Vexes a até 16 blocos, que passam a ter aquele jogador como alvo. Não avisa Sentinelas. Névoa Solidificada e blocos tapam a visão. Quebrar o tronco em que está o mata, sem drops.

🔷 **Nasce com a árvore**, em 10% delas, e não volta depois de morto. O sorteio natural do jogo quase nunca acertaria a lateral de um tronco.

### 5.4 Cuco

Uma casinha de relógio quebrada, no chão do Abismo. A cada 100 ticks a porta abre e o pássaro salta na direção do alvo, a até 12 blocos. Fica 40 ticks fora e volta.

- Dentro da casa, recebe 75% menos dano. Fora, dano normal.
- O tique-taque acelera nos 20 ticks antes do salto. Há sinal visual junto: os ponteiros giram.
- Dentro de uma aura do Espectro, o ritmo segue o fator dela.

### 5.5 Nascimento no Sonho

O Sonho continua calmo por três regras:

1. **Distância.** Hostil não nasce a menos de 🔷 **200 blocos** do centro. O README promete 128.
2. **Orçamento.** Os biomas de Sonho usam `spawn_costs`, o mesmo controle que o jogo usa para espaçar Endermen na Floresta Distorcida. Ponto de partida: `charge` 1,0 e `energy_budget` 0,12. Sem isso, os novos ocupariam sozinhos o limite de monstros do jogo, porque a lista do Sonho hoje está vazia.
3. **Luz.** Só com luz de bloco 0, como os demais. Lavanda e Fio de Luz afastam.

🔷 Meta: média de até 4 hostis a menos de 64 blocos de um jogador parado, após 10 minutos no Sonho.

### 5.6 Critérios de aceite

- [ ] Sonâmbulo: andar a 6 blocos acorda, a 7 não. Agachado a 1 bloco, não. Correr a 12, sim; a 13, não.
- [ ] Carneiro Insone: 600 ticks observado, nunca pisca nem come. O comum pisca ao menos uma vez.
- [ ] Olho da Casca atrás de Névoa não abre. Seu aviso não chega a Sentinelas.
- [ ] Cuco: dano 10 vira 2,5 dentro e 10 fora.
- [ ] Nenhum hostil a menos de 200 blocos do centro em 30 minutos simulados. Meta da 5.5 cumprida em 3 mundos.
- [ ] 40 hostis novos carregados custam menos de 2 ms por tick.

---

## 6. Estruturas novas

Duas por bioma: uma pequena e frequente, uma média. As pequenas usam só modelo e dados, com o tipo de estrutura que já existe no projeto.

| ID | Nome | Bioma | Base | Papel |
|---|---|---|---|---|
| `forgotten_bed` | Cama Esquecida | Bosque | 5×5 | Descanso e um bilhete |
| `cloud_nursery` | Berçário de Nuvens | Bosque | 15×15 | Allays e subida |
| `empty_pen` | Cercado Vazio | Campos | 9×9 | Rebanho com um intruso |
| `lavender_maze` | Labirinto de Lavanda | Campos | 25×25 | Passeio com prêmio no centro |
| `statue_circle` | Círculo de Estátuas | Floresta | 11×11 | Susto |
| `locked_room` | Quarto Trancado | Floresta | 13×13 | Combate curto e bom loot |
| `fallen_hand` | Ponteiro Caído | Abismo | 7×7 | Ponto de referência |
| `watchmaker_workshop` | Oficina do Relojoeiro | Abismo | 17×17 | Cucos e engrenagens |

### 6.1 Descrição e loot

**Cama Esquecida.** Cama de casal desfeita ao ar livre, criado-mudo e abajur. Barril: 1 a 3 Lunarita Bruta, 1 a 2 Teias, 20% de Relógio.

**Berçário de Nuvens.** Berços de Nuvem Densa suspensos por Fios de Luz, com Sino. 3 Allays de Nuvem. Baú: 2 a 4 Lã Onírica, 1 a 3 Lingotes de Lunarita, 30% de Passo de Nuvem I.

**Cercado Vazio.** Cerca onírica com a porteira aberta. 3 Carneiros de Névoa e 1 Insone. Barril: 2 a 5 Lã Onírica, tesoura usada, 1 a 2 Lunarita Bruta.

**Labirinto de Lavanda.** Paredes de folhas oníricas com 3 blocos de altura e Lavanda no chão. Um caminho sempre leva ao centro. Baú: 2 a 4 Lingotes de Lunarita, 1 Poção de Queda Lenta, 40% de Lucidez I.

**Círculo de Estátuas.** Seis figuras de Sentinela viradas para o centro. Cinco são estátuas inertes e intocáveis; uma é real. Baú no centro: 1 a 3 Umbrita Bruta, 1 Essência de Vigília, 25% de Despertar I a II.

**Quarto Trancado.** Um quarto de criança no meio da floresta, sem porta: entra-se quebrando a parede ou pelo telhado. 2 Olhos da Casca do lado de fora e 1 Rastejante embaixo da cama. Baú: 2 a 4 Lingotes de Umbrita, 1 a 2 Cristais de Vigília, 30% de Lucidez I a II.

**Ponteiro Caído.** Ponteiro gigante cravado em ângulo, visível de longe. Barril na base: 1 a 3 Umbrita Bruta, 1 a 3 Areia do Tempo.

**Oficina do Relojoeiro.** Bancadas, engrenagens e prateleiras de relógios. 3 Cucos. Baú: 1 a 3 Engrenagens Espectrais, 1 a 3 Lingotes de Umbrita, 1 a 2 Membranas Estelares, 30% de Âncora Temporal I.

### 6.2 Frequência

🔷 Quatro conjuntos, e não oito. Estruturas do mesmo conjunto disputam o mesmo ponto e nunca se sobrepõem.

| Conjunto | Estruturas | Meta de distância até a mais próxima |
|---|---|---|
| `dream_small` | Cama Esquecida, Cercado Vazio | até 200 blocos |
| `dream_medium` | Berçário, Labirinto | até 400 blocos |
| `nightmare_small` | Círculo, Ponteiro Caído | até 200 blocos |
| `nightmare_medium` | Quarto, Oficina | até 400 blocos |

As metas são medianas, medidas em 6 mundos, a partir de 100 pontos sorteados no bioma certo. O espaçamento sai da medição.

**As atuais também.** Pela conta, há no máximo uma Cripta a cada 700 blocos e uma Torre a cada 970, contando os lugares reprovados. Medir da mesma forma e aproximar 🔷 para medianas de até 500 e 700.

Valem as regras da seção 10 da especificação: 90% de chão, 9 tentativas de lugar, nada a menos de 64 blocos do centro, sem hostis naturais dentro das médias. Entram na tag dos Vagalumes: `cloud_nursery` e `lavender_maze`.

### 6.3 Critérios de aceite

- [ ] Metas da 6.2 cumpridas.
- [ ] Em 6 mundos, nenhuma estrutura nova sobrepõe outra, nova ou antiga.
- [ ] Labirinto: o centro é alcançável sem quebrar blocos em 1.000 variações.
- [ ] Círculo: exatamente 1 das 6 é real, e as outras não recebem dano nem dropam.
- [ ] Chances de loot em 40.000 aberturas, com até 1 ponto de diferença.

---

## 7. Conquistas e textos

| ID | Título | Pai | Tipo | Critério |
|---|---|---|---|---|
| `first_lunarite` | Prata dos Sonhos | `root` | Tarefa | Obter Lunarita Bruta |
| `against_the_current` | Contra a Corrente | `first_lunarite` | Objetivo | Estar no Pesadelo com as 4 peças de Lunarita |
| `truce` | Um dos Nossos | `root` | Objetivo | Ficar 100 ticks a até 4 blocos de um mob em trégua |
| `black_sheep` | Ovelha Negra | `root` | Tarefa | Derrotar um Carneiro Insone |

`spectral_awakening` troca "peça de Diamante" por "peça de Lunarita ou Umbrita". Total: 18.

**Também mudam:** receitas desbloqueadas pelo Cristal, README, página do mod e guia de partida. O README precisa deixar de dizer que o Sonho só tem criaturas pacíficas.

---

## 8. Compatibilidade com mundos existentes

- Áreas já geradas não recebem minérios, árvores com Olho nem estruturas. Quem já explorou o centro precisa ir além do que visitou para achar Lunarita. Dizer isso na lista de mudanças.
- Nenhum ID existente é removido ou renomeado.
- As receitas de Vigília a partir de Diamante deixam de existir. Itens prontos não mudam.
- Aumentar a frequência de Cripta e Torre muda onde as **próximas** aparecem. As já geradas ficam.
- 🔷 Mapas já marcados continuam certos: as arenas não mudam de lugar.

---

## 9. Roteiro

Continua a numeração das entregas. Cada uma ganha plano detalhado próprio ao começar e termina com a suíte inteira aprovada e conferência em servidor dedicado com dois clientes.

**Antes de tudo:** as partidas de pessoas que faltam para a `1.0.0`. Elas dizem se faltam mobs e lugares ou se eles só estão raros. Se o resultado contrariar este documento, ele muda primeiro.

### Entrega 7: minérios e equipamento (1.1.0-alpha.1)

| # | Tarefa | Tam. | Depende de | Prova |
|---|---|---|---|---|
| 7.1 | Tag `#somnium:dream`, blocos, brutos, lingotes, fundição | P | n/a | Mineração, Fortuna, Toque Suave, fornalha |
| 7.2 | Geração, calibrada | M | 7.1 | Alvos da 2.2 nos 4 biomas; a Vigília continua em 2 a 5 |
| 7.3 | Ferramentas e armaduras, tags do jogo, receitas | M | 7.1 | Tabela 3.1; todas encantáveis e reparáveis |
| 7.4 | Força no bioma oposto | M | 7.3 | Critérios 3.4 |
| 7.5 | Vigília: bases novas, 4 peças, efeitos contra o Tecelão | G | 7.3 | Critérios 3.4 |
| 7.6 | Medição da luta com Vigília e ajuste do bônus | M | 7.5 | 4 minutos ou mais, mediana de 5 lutas |
| 7.7 | Conquistas, textos e receitas desbloqueadas | P | 7.5 | `ProgressionGameTest` cobre o caminho novo até a Vigília |

**Assets:** 30 texturas dos dois minérios, 2 modelos vestidos, 4 ícones de Vigília.

### Entrega 8: criaturas e trégua (1.1.0-alpha.2)

| # | Tarefa | Tam. | Depende de | Prova |
|---|---|---|---|---|
| 8.1 | `Truce`: regra, quebra e memória | M | 7.3 | Critérios 4.3, com um mob de teste |
| 8.2 | Sonâmbulo e `NoiseRules` | M | 8.1 | JUnit da tabela 5.1; critérios 5.6 |
| 8.3 | Carneiro Insone | M | 8.1 | Critérios 5.6. O Carneiro comum ganha o piscar |
| 8.4 | Olho da Casca, na árvore paralisada | G | 8.1 | Critérios 5.6; 10% das árvores, com folga de 2 pontos |
| 8.5 | Cuco | M | 8.1 | Critérios 5.6, inclusive dentro da aura |
| 8.6 | Nascimento no Sonho: distância e orçamento | M | 8.2, 8.3 | Meta da 5.5 em 3 mundos |
| 8.7 | Conquistas e sons | P | 8.2 a 8.5 | Legenda em todos; estilo da seção 14 da especificação |

**Testes atuais que mudam de propósito:** `NightmareSpawnGameTest.listas` exige que o Sonho não tenha monstros. Passa a exigir a lista nova.

**Assets:** 4 modelos com animação, 4 ovos, sons.

### Entrega 9: estruturas (1.1.0-alpha.3)

| # | Tarefa | Tam. | Depende de | Prova |
|---|---|---|---|---|
| 9.1 | Medir a distância das 6 atuais | P | n/a | Tabela com medianas em 6 mundos |
| 9.2 | Quatro pequenas | M | 8.3 | Critérios 6.3 |
| 9.3 | Estátuas inertes para o Círculo | P | n/a | Não recebem dano, não dropam, não somem |
| 9.4 | Berçário, Quarto e Oficina | G | 8.4, 8.5 | Critérios 6.3 |
| 9.5 | Labirinto de Lavanda, em código | M | n/a | Centro sempre alcançável |
| 9.6 | Frequência, sobreposição e ajuste de Cripta e Torre | M | 9.1 a 9.5 | Metas da 6.2 |
| 9.7 | Loot | P | 9.2 a 9.5 | Critérios 6.3 |

O Labirinto pode reaproveitar o gerador de caminhos da Cripta (`CryptLayout`). Avaliar antes de escrever outro.

### Entrega 10: aceite (1.1.0)

| # | Tarefa | Tam. | Prova |
|---|---|---|---|
| 10.1 | Abrir um mundo da 1.0 na 1.1 | P | Nada some; Vigília intacta; conteúdo novo em área nova |
| 10.2 | Desempenho com 5 jogadores | M | Acima de 18 TPS |
| 10.3 | Partida do zero ao Fuso | G | Registrar quando sai a primeira peça de Lunarita, o conjunto e a Vigília |
| 10.4 | README, página, imagens e histórico | M | Nenhuma frase desatualizada |

### Cortes possíveis, na ordem

1. Berçário de Nuvens e Quarto Trancado.
2. Olho da Casca, a criatura mais trabalhosa.
3. As quatro peças novas de Vigília.

Não cortar a 8.6: sem ela, o Sonho lota de hostis.

---

## 10. Decisões para você revisar

| # | Decisão | Motivo | Seção |
|---|---|---|---|
| 1 | Nomes Lunarita e Umbrita | Nomes de trabalho, fáceis de trocar agora | 2 |
| 2 | Uma peça basta para a trégua | É o que você descreveu, e permite misturar | 4.1 |
| 3 | Bater em um quebra a trégua com o grupo por 30 segundos | Sem custo, a trégua viraria caça grátis | 4.1 |
| 4 | Força entre Ferro e Diamante, sem minerar obsidiana | Preserva o Diamante | 3.1 |
| 5 | Contra o Tecelão, a armadura de Vigília ganha defesa, não dano | Mais dano encurtaria a luta | 3.3 |
| 6 | O bônus de +25% pode cair, conforme a medição | A luta com Vigília nunca foi medida | 3.3 |
| 7 | Nenhum hostil a menos de 200 blocos do centro | Quem chega pela primeira vez não tem equipamento | 5.5 |
| 8 | Olho da Casca não renasce | O sorteio do jogo não acertaria troncos | 5.3 |
| 9 | Criptas e Torres mais frequentes | Estimativa de raridade, a confirmar na 9.1 | 6.2 |

Todos os números são ponto de partida. Os únicos medidos são os que citam medição.
