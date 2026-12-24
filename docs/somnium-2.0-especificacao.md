# Somnium 2.0: Sonhos Recorrentes

Versão 1 do documento, 24/12/2026. Complementa `somnium-especificacao.md` e `somnium-1.1-especificacao.md`. Onde divergirem, vale este, a partir da 2.0. Base lida: commit `476a343` (`1.1.0-rc.1` em preparação).

**Como ler.** 🔷 marca o que foi decidido ao escrever e ainda não passou por você; a seção 14 reúne as principais. Tempos em ticks (20 = 1 segundo), dano e vida em HP. IDs no namespace `somnium:`, salvo indicação.

---

## 1. Visão

Todo mundo já teve os mesmos sonhos: o monstro no armário, o despertador que não para, acordar e descobrir que ainda está sonhando. A 2.0 transforma esses sonhos em lugares.

| Entra | Resumo | Seção |
|---|---|---|
| **Direção de arte** | Processo com etapas de aprovação e critérios que se conferem | 2 |
| **Bicho-Papão** e o Casarão dos Armários | Mini-chefe da Floresta | 3 |
| **Despertador** e a Torre da Alvorada | Mini-chefe dos Campos | 4 |
| **Falso Despertar** | Uma cópia errada da Clareira | 5 |
| **Diário de Sonhos** | Livro com tela própria | 6 |
| **Montar o Carneiro de Névoa** | Mobilidade antes do Manto | 7 |
| **Dois amigáveis** | Ursinho Remendado e Coruja-Travesseiro | 8 |
| **Blocos, pelúcias e troféus** | 25 blocos novos e 8 colecionáveis | 9 |
| **Revisão de três lugares antigos** | Observatório, Moinho e entrada da Cripta | 2.5 |

**Fica para depois da 2.0:** João Pestana, Relojoeiro Cego e o Tecelão Desperto. A estrutura dos dois primeiros chefes já os prevê, mas nada deles é construído agora.

**Prioridade, quando houver conflito:** qualidade visual, depois a luta, depois quantidade. Uma sala perfeita vale mais que três boas.

**O que seria fracasso, mesmo funcionando:** um castelo bonito por fora e vazio por dentro; vencer o chefe sem entender a mecânica; o Diário parecer uma tela de outro jogo; o Carneiro aposentar o Manto e as Asas.

---

## 2. Direção de arte

### 2.1 Diagnóstico

Feito sobre as fotos do README, tiradas na `1.0.0-rc.3`, e sobre os geradores em `docs/ferramentas`. **Não vi os lugares da 1.1 em jogo.**

| O que vi | Consequência | O que muda |
|---|---|---|
| O Tecelão tem silhueta forte, com 135 cubos | É o padrão a igualar | Chefes novos partem dele |
| Textura das criaturas sorteia o tom de cada pixel | Superfície granulada, volumes pouco claros | Luz e sombra desenhadas por plano, sem sorteio |
| Observatório e Moinho têm paredes lisas, sem janelas nem beirais | Parecem volumes, não construções | Regras de relevo da 2.4 |
| A Cripta quase não aparece na névoa | O jogador passa sem ver | Todo lugar de chefe tem um marco visível |
| Lugares são escritos em Python, bloco a bloco | Funciona, mas favorece formas simples | Construir e revisar no jogo, exportar depois |

### 2.2 Quatro etapas, com aprovação

Nenhum chefe, castelo ou tela passa para a etapa seguinte sem cumprir a anterior.

| Etapa | O que se entrega | Quem aprova |
|---|---|---|
| **A. Conceito** | 3 silhuetas em preto, 1 escolhida, paleta e 1 folha com frente, lado e costas | **Você** |
| **B. Volume** | Modelo ou construção em blocos lisos, dentro do jogo, no tamanho final | Teste de jogo: a luta ou o percurso já funciona |
| **C. Acabamento** | Textura, brilho, animação, luz e detalhes | Lista da 2.3 ou 2.4 |
| **D. Prova** | Fotos fixas em jogo: longe, perto, de dentro, no escuro, com e sem shader | **Você** |

Refazer na etapa A custa minutos; na D, dias. Por isso as aprovações são nessas duas pontas.

**O que é "impecável" aqui:** cumprir a lista inteira **e** você aprovar a foto. A lista sozinha evita erro, mas não garante beleza.

**Primeiro, uma fatia pronta.** 🔷 Antes de produzir o resto, um único ambiente, o Quarto Gigante com o Bicho-Papão dentro, vai até a etapa D. Ele fixa o padrão e mostra quanto custa cada peça. Se o resultado não agradar, muda-se o processo antes de gastar com o segundo castelo.

**Referências.** Desenhos próprios, fotos de arquitetura e móveis reais. Não usar modelos, texturas nem construções de outros mods, mapas ou jogos.

### 2.3 Lista para modelos e texturas

- [ ] Reconhece-se a criatura só pela silhueta, a 24 blocos.
- [ ] 16 pixels por bloco em todas as peças. Nenhuma peça com pixel maior ou menor que a vizinha.
- [ ] Paleta de 5 a 7 tons por material, com a sombra puxada para o frio e a luz para o quente.
- [ ] Luz do alto à esquerda, desenhada. Nenhum tom sorteado por pixel.
- [ ] Três níveis de detalhe: forma grande, peças médias, poucos detalhes finos perto do rosto.
- [ ] Brilho só no que conta a história, como na especificação 4.5.
- [ ] Nenhuma face no mesmo plano (`faces.py` já confere).
- [ ] Toda animação tem antecipação e acomodação. Pano, correntes e cabelo chegam depois do corpo.
- [ ] Parado nunca é imóvel: respira, balança ou faz tique-taque.
- [ ] Orçamento: até 200 cubos e textura de até 512×512 para chefe; até 80 cubos e 128×128 para os demais.

### 2.4 Lista para construções

- [ ] Do chão, lê-se o que é a 64 blocos, **com a névoa do bioma**. No Pesadelo isso pede um marco: janelas acesas no alto, mais altura ou as duas coisas.
- [ ] Nenhum trecho de parede com mais de 5×5 blocos sem relevo: pilar, janela, moldura ou recuo.
- [ ] Pelo menos 3 materiais por fachada, com passagem gradual entre eles.
- [ ] Telhado com beiral. Base mais larga que a parede.
- [ ] Toda porta leva a algum lugar. Nenhum cômodo vazio.
- [ ] Cada cômodo tem um foco, uma fonte de luz e um sinal de quem viveu ali.
- [ ] Tetos com pelo menos 4 blocos nos cômodos de passagem.
- [ ] Um caminho de chegada: escada, ponte ou trilha. Não se entra pelo meio do nada.
- [ ] Desgaste com lógica: embaixo e nas quinas, não espalhado ao acaso.
- [ ] Construída ou revisada dentro do jogo, andando por ela, antes de exportar.

### 2.5 Revisão de três lugares antigos

🔷 Observatório, Moinho e a parte visível da Cripta passam pela mesma lista. Planta, loot e criaturas não mudam: só a casca. Os já gerados em mundos existentes ficam como estão.

Se o prazo apertar, este é o primeiro corte.

---

## 3. Bicho-Papão

> **Mudou depois da primeira partida.** Ataques, luzes, móveis, prêmio e fachada valem como em `desenho-entrega-11-revisao.md`. As seções 3.2 a 3.4 abaixo são a versão original.

`bogeyman` (The Bogeyman). O que se escondia no armário, agora do tamanho do medo que se tinha dele.

### 3.1 Aparência

Alto demais para o quarto: 4,5 blocos em pé, sempre curvado. Corpo de trapos, cobertores e roupas de criança costurados, com cabides no lugar das costelas. Braços longos que chegam ao chão, mãos com seis dedos. O rosto é um escuro liso dentro de um capuz, com **dois botões acesos** de tamanhos diferentes. Quando abre a boca, o capuz inteiro se abre num zíper.

- **Paleta:** lã desbotada em vinho, azul-petróleo e mostarda, sobre preto-azulado. Botões em âmbar.
- **Na luz:** encolhe os ombros, cobre o rosto, e a costura aparece. O jogador precisa **ver** que a luz dói.
- **Animações:** parado, andar curvado, sair do armário, entrar, bote, varrida, sopro, na luz, preso na porta, morte. Ao morrer, desmancha em roupas comuns e sobra um ursinho.

### 3.2 O Casarão dos Armários

`wardrobe_manor`. Um casarão vitoriano torto, em ilha própria na Floresta. Base de 41×41, três pisos e sótão, cerca de 36 de altura.

```
Corte (lado sul)                     Piso do Quarto Gigante (27×27, pé-direito 14)
        /\   torre do sótão           ┌───────────A1──────────┐
   ____/  \_____                      │  a                 a  │
  /  sótão      \    janelas          │      ┌─────────┐      │
 |---------------|   acesas          A4      │  cama   │      A2
 | Quarto Gigante|◄─ no alto          │  a   │ (vão ↓) │   a  │
 |  (2 pisos)    |                    │      └─────────┘      │
 |---------------|                    │  a       ♪         a  │
 | hall | jantar |                    └──────A3─────porta─────┘
 ====escada torta====                 A armário  a abajur  ♪ caixa de música
```

| Cômodo | O que conta | O que tem |
|---|---|---|
| **Jardim** | Balanço que range sozinho, brinquedos meio enterrados | Trilha até a porta; 1 Sentinela no meio de topiarias |
| **Hall** | Retratos de família sem rosto; escada que se divide em duas | Lustre caído |
| **Sala de jantar** | Mesa posta para seis; cadeiras viradas para a parede | Baú comum |
| **Biblioteca** | Livros sobre "como dormir"; escada de rodinhas | Página do Diário |
| **Corredor dos armários** | Doze armários iguais. Alguns abrem devagar quando se passa | 3 Rastejantes, 2 deles dentro de armários |
| **Quarto Gigante** | Móveis no dobro do tamanho: o jogador vira criança | A luta |
| **Sótão** | Os brinquedos que ele guardou | Baú do sótão; sobe-se por dentro da chaminé |

No Quarto Gigante, os 6 abajures, 4 armários e a cama são indestrutíveis. O resto do casarão pode ser quebrado, menos o piso, as paredes e a porta do Quarto.

### 3.3 A luta

**Começo.** Dar corda na **caixa de música** no centro. A melodia toca, falha, e as luzes baixam. De graça. Depois de vencido, a caixa só volta a funcionar após 24.000 ticks.

**A regra:** ele só pode ser ferido de verdade **na luz**.

| Onde ele está | Dano que recebe |
|---|---|
| Luz de bloco 8 ou mais nos pés | Todo |
| Mais escuro | 20% |
| Dentro de um esconderijo | Nenhum |

**O que o jogador faz**

- **Acende abajures** com um toque. Cada um ilumina um canto.
- **Fecha esconderijos:** segurar o uso por 20 ticks em um armário aberto o tranca por 300 ticks. A cama se fecha puxando a colcha, do mesmo modo.
- **Prende o chefe:** fechar o armário em que ele está o expulsa e o atordoa por 80 ticks, recebendo dano total mesmo no escuro. É a melhor janela.

| Ataque | Aviso | Efeito |
|---|---|---|
| **Bote do armário** | 30 ticks: a porta range, dois botões acendem na fresta | Sai e agarra em linha reta, até 8 blocos. 8 de dano |
| **Varrida** | 20 ticks: ergue o braço | Arco de 5 blocos à frente. 6 de dano, escudo bloqueia |
| **Mãos sob a cama** | 30 ticks: sombras saem de baixo da cama | 3 mãos percorrem o chão por 60 ticks. 5 de dano. Param em chão iluminado |
| **Sopro** | 30 ticks: enche o peito, o capuz abre | Apaga 2 abajures e as tochas do jogador a até 6 blocos, que caem como item |

**Ritmo.** Um ataque a cada 70 ticks; 50 abaixo de metade da vida. Volta a um esconderijo aberto após 160 ticks fora ou ao perder 15% da vida. Se todos estiverem fechados, fica fora e ataca a cada 40 ticks: trancar tudo é arriscado, não uma vitória grátis. 🔷

| Atributo | Valor |
|---|---|
| Vida | 400, +50% por jogador extra, até 1.024 (medido na Entrega 11: com 180, a luta durava 48 s) |
| Armadura | 10 |
| Tags | `oneiric`, `no_flat_bonus`, `c:bosses` |
| Fim da luta | Ninguém vivo no quarto por 200 ticks: ele volta ao armário e recupera tudo |
| Meta de duração | 2 a 3,5 minutos com Diamante sem encantamento |

**Justiça.** Nunca aplica Cegueira nem Escuridão. Os botões do rosto brilham sempre, então ele é visível no escuro. Visão Noturna ajuda a ver, mas não muda a regra, que usa a luz do bloco. A porta do quarto fica aberta o tempo todo.

### 3.4 Recompensas

| Item | Chance | Observação |
|---|---|---|
| **Abajur de Cabeceira** (`night_light`) | 100% na 1ª vitória do jogador, 25% depois | Seção 9.2 |
| Pelúcia do Bicho-Papão | 100% na 1ª, 25% depois | |
| Troféu: Capuz do Bicho-Papão | 100% na 1ª, 10% depois | Bloco e chapéu |
| Umbrita, 4 a 8 lingotes; Essência de Vigília, 2 a 3 | 100% | No baú do sótão, por jogador |
| Livro Lucidez II | 40% | |

Os itens por jogador ficam guardados, sem prazo, como no altar do Tecelão.

### 3.5 Critérios de aceite

- [ ] Dano 10 vira 10 na luz 8, 2 na luz 7, 0 no esconderijo.
- [ ] Fechar o armário certo atordoa por 80 ticks; o errado só o tranca.
- [ ] Tochas apagadas caem todas como item, sem perda.
- [ ] Com os 5 esconderijos fechados, ele não some nem atravessa parede.
- [ ] Reiniciar o servidor no meio devolve o quarto ao estado inicial, sem chefe duplicado nem abajur travado.
- [ ] 10 lutas automáticas: mediana entre 2 e 3,5 minutos.
- [ ] Três pessoas que nunca viram a luta descobrem a regra da luz sem ajuda.

---

## 4. O Despertador

`waker` (The Waker). Ele não quer machucar ninguém. Ele quer que você **acorde**.

### 4.1 Aparência

Um despertador de corda com 4 blocos de altura, sobre três pernas finas de latão dobradas como as de um inseto. Dois sinos no alto parecem orelhas. O mostrador é o rosto: os ponteiros formam as sobrancelhas, e o olho único é o pino do centro. Nas costas, uma chave de corda que gira sem parar.

- **Paleta:** latão quente, esmalte creme lascado, detalhes em rosa e azul do amanhecer. Contrasta de propósito com o roxo do mod.
- **O rosto muda com a hora:** sonolento, atento, furioso, conforme a vida.
- **Animações:** dormindo com ronco de engrenagem, acordar, andar no compasso, martelada, giro dos ponteiros, salto de mola, tocar, atordoado com a mola para fora, morte. Ao morrer, a corda acaba: ele senta, boceja e **dorme**. Não explode.

### 4.2 A Torre da Alvorada

`dawn_tower`. Uma torre de relógio clara e alta no meio dos Campos, em ilha própria. Base de 33×33, cerca de 60 de altura. É o lugar mais alto do Sonho, e o único com luz de amanhecer.

```
        ◯        sinos gigantes, parados
     ┌──┴──┐
     │  ◷  │     mirante: arena aberta, 25 de diâmetro, com parapeito baixo
     ├─────┤
     │ ⚙ ⚙ │     casa de máquinas: engrenagens que giram
     │  │  │
     │  │  │     poço do pêndulo: escada em volta, o pêndulo passa no meio
     │  ●  │
     ├─────┤
   __│ hall│__   relojoaria, café da manhã posto, porta em arco
  ~~~~~~~~~~~~   jardim de lavanda com relógio de sol
```

- **Percurso, não labirinto.** Subir leva de 2 a 4 minutos. O pêndulo empurra quem fica no caminho, sem dano. Quem cai do poço pousa em Nuvem Densa.
- **Atalho:** com um Sino, 2 Allays no jardim erguem o jogador até a metade.
- **Sem hostis.** No Sonho, o perigo da torre é só o chefe, e ele dorme até ser acordado.
- Relógios de todas as épocas, cada um parado numa hora. Todos passam a andar quando ele acorda.

### 4.3 A luta

**Começo.** Bater em qualquer um dos dois sinos dele, enquanto dorme. O mirante avisa: "Tem certeza? Ele dorme há muito tempo." Um segundo golpe o acorda.

**A regra: o Toque.** A cada 500 ticks ele planta as pernas e começa a tocar, com 100 ticks de aviso crescente.

- **Acertar os dois sinos** nesse tempo, com qualquer arma ou projétil, o cala e o atordoa por 80 ticks.
- **Se tocar**, uma marca se acende na tela de cada jogador da arena: o olho abre um pouco.
- **No terceiro Toque, o jogador acorda.** Volta à Superfície pelo caminho normal de saída, sem dano e sem perder nada. Se não sobrar ninguém, a luta recomeça do zero.

As marcas são de cada jogador e se apagam ao sair da arena ou no fim da luta.

| Ataque | Aviso | Efeito |
|---|---|---|
| **Martelada** | 20 ticks: o martelo sobe | Anel no chão que cresce até 10 blocos. 6 de dano. Pula-se por cima |
| **Ponteiros** | 30 ticks: os ponteiros descem ao chão | Dois braços giram uma volta em 80 ticks. 5 de dano. O curto se pula, o longo se evita andando junto |
| **Mola** | 24 ticks: encolhe | Salta sobre o alvo, 7 de dano em 3 blocos. Marca no chão mostra onde cai |

**Tudo no compasso.** Passos, ataques e música seguem um pulso de 20 ticks; 15 abaixo de metade da vida. Quem pega o ritmo prevê o golpe.

| Atributo | Valor |
|---|---|
| Vida | 160, +50% por jogador extra, até 1.024 |
| Armadura | 6. Recebe metade do dano, tudo quando atordoado. Na **chave das costas**, ×1,5 |
| Tags | `oneiric`, `no_flat_bonus`, `c:bosses` |
| Fim da luta | Ninguém na arena por 200 ticks: volta a dormir, com vida cheia |
| Volta | 24.000 ticks depois de vencido |
| Meta de duração | 2 a 3,5 minutos |

**Justiça.** O Toque é som **e** imagem: os sinos incham, a borda da tela pulsa, e há legenda. O volume fica dentro da categoria "Criaturas hostis", sem passar do som mais alto já usado no mod. 🔷 O Sino de Mão atrasa o Toque em 40 ticks, uma vez por Toque. Empurrões nunca jogam o jogador para fora do parapeito.

### 4.4 Recompensas

| Item | Chance | Observação |
|---|---|---|
| **Corda do Despertador** (`winding_key`) | 100% na 1ª vitória do jogador, 25% depois | Seção 9.2 |
| Pelúcia do Despertador | 100% na 1ª, 25% depois | |
| Troféu: Despertador de Mesa | 100% na 1ª, 10% depois | Marca a hora de verdade e toca quando alimentado com redstone |
| Lunarita, 4 a 8 lingotes; Engrenagem Espectral, 1 a 3 | 100% | Por jogador |
| Livro Passo de Nuvem II | 40% | |

### 4.5 Critérios de aceite

- [ ] Um sino só não cala. Os dois em 99 ticks, sim. Flecha vale.
- [ ] Terceiro Toque: o jogador aparece ao lado da cama de origem, com a mesma vida e os mesmos itens.
- [ ] Dois jogadores: quem acordou não derruba a luta do outro.
- [ ] A última Cama usada continua sendo o ponto de chegada depois de acordar.
- [ ] Nenhum ataque empurra para fora da arena em 1.000 golpes simulados.
- [ ] Sem som e só com legendas, a luta é vencível. Sem partículas, também.
- [ ] 10 lutas automáticas: mediana entre 2 e 3,5 minutos.

---

## 5. Falso Despertar

`false_clearing`. Uma cópia da Clareira, em ilha própria no Pesadelo, a **900 blocos ou mais** do centro, para ninguém confundi-la na primeira visita. 🔷

### 5.1 Os erros

Vista de longe, é a Clareira. De perto, algo não fecha:

- as runas do portal estão espelhadas, e o redemoinho gira ao contrário;
- as quatro árvores são idênticas, folha por folha;
- um Carneiro de Névoa parado, que nunca pisca e nunca se mexe;
- nenhum som ambiente. Só o passo do jogador, com meio segundo de atraso.

### 5.2 O portal falso

Usá-lo escurece a tela, como a volta normal, e o jogador "acorda" num **quarto comum da Superfície**: cama, janela com sol, bancada, um baú. Fica dentro da própria ilha.

São três quartos iguais em sequência. A porta de cada um leva ao próximo. **Em cada quarto, um objeto está errado**, sorteado de uma lista de 9: o relógio que anda para trás, o quadro que olha, a sombra sem dono, a planta que cresce para baixo, a janela com chuva só de um lado, e assim por diante.

- Tocar no objeto errado abre a porta seguinte. No terceiro, abre-se a saída, com o prêmio.
- Tocar no objeto certo não machuca: as luzes piscam e o erro muda de lugar.
- **Nunca é prisão.** As paredes podem ser quebradas, a Cama do Pesadelo funciona, e após 2.400 ticks a saída se abre sozinha.

**Prêmio:** 1 Página do Diário exclusiva, 2 a 4 Cristais de Vigília, 50% de Despertar II a III.

> **Custo.** Antes eu tinha dado esta ideia como de custo baixo. A cópia da Clareira é. Os três quartos a levam a custo médio. Se for preciso reduzir, eles viram um só.

### 5.3 Critérios de aceite

- [ ] O portal falso nunca muda o destino de volta nem a última Cama do jogador.
- [ ] Vagalumes não guiam até ela.
- [ ] Dois jogadores no mesmo quarto veem o mesmo erro.
- [ ] Sair do jogo dentro de um quarto e voltar: continua lá, com saída possível.

---

## 6. Diário de Sonhos

`dream_journal`. O caderno de alguém que esteve no Plano antes do jogador.

### 6.1 Como se obtém

Receita: Livro, Lavanda Espectral e Pena-de-sono (seção 8.2). 🔷 Um Diário já pronto fica no barril da Cama Esquecida, com 35% de chance. O item pode se perder: **o progresso é do jogador**, não do livro.

### 6.2 A tela

Um livro aberto, duas páginas, desenhado à mão. Sem botões cinza do jogo.

```
 ┌───────────────────────────╥───────────────────────────┐ ╮
 │  ~ Sentinela da Paralisia ║   "Ela só anda quando      │ │ Criaturas
 │                           ║    ninguém vê. Descobri    │ ╯
 │      [ modelo que gira    ║    tarde demais."          │ ╮
 │        com o mouse ]      ║                            │ │ Lugares
 │                           ║  ♥ 40     ⚔ 10             │ ╯
 │                           ║  Deixa: [Essência]         │ ╮
 │  vista 3 vezes            ║  Fraqueza: o momento       │ │ Chefes
 │                           ║  depois do ataque          │ ╯
 │  ◄                        ║                         ►  │ ╮ Pistas
 └───────────────────────────╨───────────────────────────┘ ╯
```

| Aba | Conteúdo |
|---|---|
| **Criaturas** | Todas as do mod, inclusive as amigáveis |
| **Lugares** | Os 17 lugares, com um desenho cada |
| **Chefes** | Os três, com a regra da luta revelada aos poucos |
| **Pistas** | O próximo passo, em uma frase, e o que já foi feito |

**Três estados por página:** *desconhecida* (silhueta e "?"), *vista* (desenho e uma frase do dono do caderno) e *estudada* (números, drops e dica). Vira "vista" ao olhar a criatura por 20 ticks a até 24 blocos, ou ao entrar no lugar. Vira "estudada" ao derrotá-la, ou, nas amigáveis, ao interagir.

**Páginas soltas.** Oito, espalhadas pelos lugares, contam a história do dono do caderno em ordem livre. A última diz por que o Tecelão tece.

### 6.3 Cuidados da tela

- Cabe em 320×240 pixels de interface, a menor área que o jogo garante.
- Usável só com teclado, e o Narrador lê título, estado e texto.
- Página virando em 6 ticks, desligada quando o jogador desliga os efeitos de distorção.
- Textos em `pt_br` e `en_us` conferidos por teste: nenhum passa da área da página.
- Abre sem pausar o jogo em servidor.

### 6.4 Técnica

O progresso usa **estatísticas do jogo**: já são salvas por jogador e já chegam ao cliente quando ele pede. Assim o mod continua sem pacote de rede próprio, como hoje. 🔷 Isso precisa de protótipo (P6), porque os lugares não têm um registro fixo como as criaturas. Se falhar, entra um pacote de rede, com a ponte correspondente.

A checagem de "estou olhando" reaproveita `GazeRules`, da Sentinela.

### 6.5 Critérios de aceite

- [ ] Perder o livro e fazer outro mantém tudo.
- [ ] Dois jogadores têm progressos separados.
- [ ] Mundo da 1.1: criaturas já derrotadas aparecem como estudadas.
- [ ] Nenhuma página mostra uma informação antes do estado que a libera.
- [ ] Abrir a tela com tudo descoberto não derruba os quadros por segundo em mais de 10%.

---

## 7. Montar o Carneiro de Névoa

### 7.1 Amizade e sela

- Oferecer **Lavanda Gigante** a um adulto: 1 chance em 3 de ganhar a confiança. Passa a ter dono e 20 de vida, em vez de 8.
- **Sela de Nuvem** (`cloud_saddle`): 3 Lãs Oníricas, 2 Barbantes, 1 Nuvem Densa. Aparece no modelo, com franja que balança.
- Agachar e tocar: fica ou volta a passear. Continua dando lã.
- O Carneiro Insone aceita a Lavanda, espera o jogador montar e se revela. 🔷

### 7.2 Em movimento

| | Valor |
|---|---|
| Velocidade | Cerca de 7 blocos por segundo. O jogador correndo faz 5,6 |
| Pulo com carga | Até 2,5 blocos de altura |
| Planar | Segurar pulo no ar: desce no máximo 0,12 bloco por tick, por até 60 ticks |
| Vão que vence | Pelo menos 12 blocos, entre ilhas da mesma altura |
| Queda | Nem ele nem quem monta sofrem dano |

**Volta em névoa.** Caindo abaixo de Y 60, onde não há mais ilhas, os dois se desfazem e reaparecem no último chão firme. Uma vez a cada 1.200 ticks. Sem isso, um vão mal calculado mataria a montaria e apagaria os itens do jogador.

**Montado, não se dissolve** ao ser atacado: derrubaria o jogador no vazio.

**Por que não aposenta o resto.** Não sobe além do pulo, não entra em construções e não sai do Plano: a regra de que só jogadores atravessam continua. O Manto serve dentro das torres; as Asas, para subir.

### 7.3 Antes de começar

O aceite da Entrega 10 registra que um Carneiro voltou com **2 de vida em vez de 8** ao reabrir o mundo, inclusive na `1.0.0-rc.4`. Pode ser do teste ou um defeito real. Precisa ser esclarecido antes: com montaria, viraria a morte silenciosa do animal do jogador.

### 7.4 Critérios de aceite

- [ ] Vence um vão de 12 blocos em 20 de 20 tentativas.
- [ ] Servidor dedicado com 150 ms de atraso: sem tremer nem puxar de volta.
- [ ] Volta em névoa nunca coloca dentro de bloco. Sem chão válido, usa o último ponto seguro.
- [ ] Sair do jogo montado e voltar: os dois vivos, no mesmo lugar, com a mesma vida.
- [ ] Carneiros sem dono se comportam exatamente como na 1.1.

---

## 8. Amigáveis novos

Só dois, cada um ligado a um lugar e com uma função.

### 8.1 Ursinho Remendado (`patched_bear`)

Uma pelúcia gasta, de meio bloco, com um braço faltando. Fica no Casarão, encolhido no Hall.

- Dar 1 Lã Onírica conserta o braço. Ele passa a seguir o jogador **dentro do casarão**.
- Na luta, corre até o abajur apagado mais próximo e o acende, a cada 200 ticks. Quando o chefe se esconde, aponta o esconderijo certo; no Esconde-esconde, só cobre os olhos.
- Se atingido, só cai sentado por 100 ticks. Não morre.
- Depois da vitória, pode ser levado para casa: vira bloco e volta a ser criatura ao ser colocado. Fora do casarão, senta, acena e guarda 1 item na mão.

Quem quer desafio luta sem ele. O tempo da luta é medido **sem** o Ursinho.

### 8.2 Coruja-Travesseiro (`pillow_owl`)

Redonda e fofa como um travesseiro, dorme nos galhos do Bosque. Asas de fronha, olhos sempre meio fechados.

- Pousa nas árvores oníricas; acorda e troca de galho com barulho a até 8 blocos. Usa as mesmas regras do Sonâmbulo.
- Solta de tempos em tempos uma **Pena-de-sono** (`slumber_feather`), como a Galinha faz com ovos: a cada 6.000 a 12.000 ticks.
- Presenteada com Frutas Brilhantes, pousa no ombro ou no parapeito mais próximo e fica.
- 10 de vida. Nunca vira hostil, e morrer não dá nada além de 1 pena.

Precisa dividir o limite de criaturas ambientes com Allays e Vagalumes sem empurrá-los para fora. Medir como na Entrega 8.

---

## 9. Blocos, itens e colecionáveis

### 9.1 Blocos de construção

Nascem para os castelos e ficam disponíveis para o jogador. **25 no total.**

| Conjunto | Blocos |
|---|---|
| **Casarão** (9) | `wallpaper_faded`, `wallpaper_striped`, `wallpaper_torn`, `checkered_tiles`, `patchwork_wool`, `toy_blocks`, `porcelain_tiles`, `manor_window`, `picture_frame` |
| **Alvorada** (9) | `dawn_bricks` com escada, laje e muro, `chiseled_dawn_bricks`, `dawn_pillar`, `dawn_glass`, `enamel_block`, `clock_face` |
| **Latão** (4) | `brass_block`, `brass_grate`, `brass_trim`, `brass_lamp` |
| **Móveis** (3) | `wardrobe` (27 espaços), `bedside_table` (9 espaços), `music_box` |

- **`picture_frame`** tem 6 quadros próprios, trocados ao tocar.
- **`clock_face`** se junta em 3×3 e mostra a hora do mundo. No Plano, os ponteiros giram sem parar.
- **`music_box`** toca o tema do Casarão. Com um disco dentro, toca só a melodia dele, em som de caixinha. 🔷 Só para discos do mod.
- **Latão:** Cobre e Pó de Glowstone na fornalha. Não vira ferramenta: já há minérios demais.

Receitas no padrão do jogo e no Cortador de Pedra, onde couber.

### 9.2 Itens dos chefes

**Abajur de Cabeceira** (`night_light`). Bloco com luz 12. Hostis oníricos não nascem nem entram a até 8 blocos, menos chefes e quem nasceu com uma estrutura. Estende a regra da Lavanda (`LavenderWard`), que só vale para os Phantoms. Um toque o apaga.

**Corda do Despertador** (`winding_key`). Zera a recarga dos itens da tag `#somnium:windable` que o jogador carrega: Ampulheta, Pêndulo, Sino de Mão, Asas e Relógio Astral. Recarga própria de 2.400 ticks, 32 usos, reparo com Engrenagem Espectral. Não age em itens do jogo nem nela mesma. 🔷 Contra o Tecelão, a Ampulheta continua sem efeito, então a Corda não encurta aquela luta.

### 9.3 Pelúcias e troféus

| Pelúcia | Origem |
|---|---|
| Bicho-Papão, Despertador, Tecelão | Do próprio chefe. O Tecelão passa a dar a sua: 100% na próxima vitória, 25% depois |
| Carneiro de Névoa, Sentinela, Coruja | Bancada: 2 Lãs Oníricas, 1 Pena-de-sono e 1 item da criatura |

Seis pelúcias, além de dois troféus. São blocos pequenos, viram-se para qualquer lado, empilham-se e fazem um som ao toque. Cada uma tem um detalhe: a Sentinela cobre o rosto quando alguém a olha.

---

## 10. Onde os lugares aparecem

| ID | Bioma | Distância do centro | Meta até o mais próximo |
|---|---|---|---|
| `wardrobe_manor` | Floresta | 800 ou mais | mediana de 900 |
| `dawn_tower` | Campos | 300 ou mais | mediana de 700 |
| `false_clearing` | Pesadelo | 900 ou mais | mediana de 1.200 |

- **Ilha própria**, como a arena: limpa o espaço, traz o chão e não depende do terreno. Pelas medições da Entrega 4, só 41% dos pontos serviam para a Cripta, de 40×40.
- **Como achar:** o baú do Quarto Trancado tem 50% de chance de um **mapa do Casarão**; o do Labirinto de Lavanda, 50% de um **mapa da Torre**. O Diário também dá a pista.
- Usam o conjunto que evita vários outros, criado na Entrega 9. Nenhuma sobreposição em 6 mundos.
- Mundos existentes: só em áreas novas, e só em baús ainda não abertos.

---

## 11. Conquistas

| ID | Título | Pai | Tipo | Critério |
|---|---|---|---|---|
| `dear_diary` | Querido Diário | `root` | Tarefa | Obter o Diário |
| `lights_on` | Deixa a Luz Acesa | `root` | Objetivo | Derrotar o Bicho-Papão |
| `five_more_minutes` | Só Mais Cinco Minutos | `root` | Objetivo | Derrotar o Despertador |
| `rude_awakening` | Acordou Assustado | `root` | Tarefa | Ser acordado pelo Despertador |
| `still_dreaming` | Ainda Estou Sonhando | `root` | Objetivo | Sair do Falso Despertar pela saída |
| `counting_sheep` | Contando Carneirinhos | `root` | Tarefa | Vencer um vão de 12 blocos montado |
| `last_page` | A Última Página | `dear_diary` | Desafio | Completar o Diário |

Total: 25.

---

## 12. Técnica

- **Chefes.** O Tecelão tem altar, participantes e recompensa guardada em classes próprias. Extrair para uso comum **só** o que o Bicho-Papão precisar, e não antes. As regras das duas lutas ficam em código puro, testado sem abrir o jogo, como `FightRules`.
- **Medição.** Reaproveitar o lutador automático (`WeaverFightMeasure`). Ele precisa aprender duas ações: acender luz e acertar os sinos.
- **Luz.** A regra do Bicho-Papão lê a luz do bloco no servidor. Com shader ou luz dinâmica de outro mod, o que se vê pode divergir do que vale. Os abajures precisam deixar claro o alcance.
- **Quartos do Falso Despertar** e **Quarto Gigante** voltam ao estado inicial quando vazios por 200 ticks.
- **Construções grandes.** O Casarão e a Torre passam de 48 blocos em algum eixo com a ilha. Dividir em peças, como a Torre Invertida.
- **Desempenho.** Cada castelo, com todas as criaturas, custa menos de 3 ms por tick. Engrenagens e pêndulo são só do cliente.
- **Tamanho do arquivo.** Registrar antes e depois. Áudio novo é o que mais pesa.

### Protótipos, antes de tudo

| # | Dúvida | Prova | Se falhar |
|---|---|---|---|
| P6 | Estatísticas bastam para o Diário, inclusive lugares | Progresso chega ao cliente sem pacote próprio | Pacote de rede com ponte |
| P7 | Carneiro montado e planando, sem tremer com atraso | 12 blocos com 150 ms | Reduzir o planar e aumentar o pulo |
| P8 | Névoa do Pesadelo deixa ver o Casarão a 64 blocos | Foto no jogo | Marco mais alto ou névoa mais leve no bioma |
| P9 | Mostrador e quadros em 3×3 sem emendas | Foto no jogo | Um modelo único por tamanho |

---

## 13. Roteiro

**Antes:** fechar a 1.1. Segundo o aceite, faltam as partidas de pessoas, o servidor com dois clientes nos lugares novos e a conferência com Sodium, Iris e JEI.

Cada entrega ganha desenho e plano próprios ao começar, como nas anteriores, e termina com a suíte aprovada e servidor dedicado com dois clientes.

| Entrega | Versão | Conteúdo | Pronta quando |
|---|---|---|---|
| **11. Fatia pronta** | 2.0.0-alpha.1 | P6 a P9. Quarto Gigante e Bicho-Papão até a etapa D | **Você aprova a foto e a luta** |
| **11. Segunda rodada** | 2.0.0-alpha.2 | Cinco ataques, Coragem, esconderijos novos, prêmio no baú, fachada | **Você aprova a luta e a fachada** |
| **12. Casarão** | 2.0.0-alpha.3 | Resto do casarão, Ursinho, blocos do Casarão, móveis, recompensas, mapa | Critérios 3.5; lista 2.4 |
| **13. Alvorada** | 2.0.0-alpha.4 | Despertador, Torre, Latão, blocos da Alvorada, recompensas, mapa | Critérios 4.5; listas 2.3 e 2.4 |
| **14. Carneiro e Coruja** | 2.0.0-alpha.5 | Montaria, sela, Coruja, pelúcias e troféus | Critérios 7.4 |
| **15. Diário** | 2.0.0-alpha.6 | Tela, textos, desenhos, páginas soltas | Critérios 6.5 |
| **16. Falso Despertar** | 2.0.0-alpha.7 | Clareira falsa e os três quartos | Critérios 5.3 |
| **17. Aceite** | 2.0.0 | Revisão da 2.5, conquistas, sons, música, README, partidas | Tudo, em mundo novo e em mundo da 1.1 |

**Por que nesta ordem.** A 11 testa o que é mais arriscado: a qualidade. O Diário vem depois dos chefes e criaturas, porque descreve todos eles. A Pena-de-sono, da receita do Diário, sai na 14.

### Assets

| Tipo | Quantidade |
|---|---|
| Chefes | 2 modelos, 10 e 9 animações |
| Criaturas | 2 modelos, mais a sela do Carneiro |
| Construções | Casarão (7 ambientes), Torre (5), Clareira falsa, 3 quartos |
| Blocos | 25 de construção, mais Abajur, 6 pelúcias e 2 troféus |
| Tela | Livro, 4 abas, 17 desenhos de lugares, silhuetas |
| Música | Tema do Casarão (caixinha), do Bicho-Papão, da Torre e do Despertador |

### Cortes possíveis, na ordem

1. Revisão dos três lugares antigos.
2. Três quartos do Falso Despertar viram um.
3. Coruja-Travesseiro, com outra origem para a pena.
4. Páginas soltas do Diário.
5. Entregar a 2.0 só com o Bicho-Papão e deixar a Torre para a 2.1.

**Não cortar:** a Entrega 11 e as aprovações da etapa D. São elas que garantem a qualidade pedida.

### Riscos

1. **Arte.** É a maior quantidade de arte de uma só versão do mod, com a exigência mais alta. A Entrega 11 existe para medir isso cedo.
2. **Tamanho.** Sete entregas, contra quatro da 1.1. A ordem permite publicar algo bom mesmo parando no meio.
3. **Regra da luz pouco clara.** Se o jogador não entender, a luta parece quebrada. Por isso o teste com três pessoas.
4. **Ser acordado pode irritar** em vez de divertir. Observar nas partidas: se for o caso, passar de 3 para 4 Toques.

---

## 14. Decisões para você revisar

| # | Decisão | Motivo | Seção |
|---|---|---|---|
| 1 | Dois mini-chefes na 2.0; João Pestana e Relojoeiro depois | Você pediu para começar por dois, com foco em qualidade | 1 |
| 2 | Aprovação sua no conceito e na foto final de cada peça grande | "Impecável" depende do seu olhar, não só de lista | 2.2 |
| 3 | Fazer um quarto e um chefe até o fim antes do resto | Fixa o padrão e o custo | 2.2 |
| 4 | O Despertador expulsa em vez de matar | É a ideia dele, e combina com o Sonho | 4.3 |
| 5 | Os chefes voltam após 1 dia de jogo | Permite repetir sem virar fábrica de itens | 3.3, 4.3 |
| 6 | Falso Despertar com três quartos | Dá um jogo ao susto; custa mais do que eu havia dito | 5.2 |
| 7 | O progresso do Diário é do jogador, não do livro | Perder o livro não apaga nada | 6.1 |
| 8 | O Carneiro não sai do Plano | Mantém a regra de que só jogadores atravessam | 7.2 |
| 9 | Só dois amigáveis novos | Cada um com função, em vez de enfeite | 8 |
| 10 | Refazer a casca de três lugares antigos | Destoariam ao lado dos novos | 2.5 |

Todos os números são ponto de partida, a confirmar por medição e em jogo.
