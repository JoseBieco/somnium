# Entrega 13: o Despertador e a Torre da Alvorada (desenho)

Aprovado pelo autor, com a silhueta A e a torre A. Recorte de `somnium-2.0-especificacao.md` (seções 4, 9.1, 9.2 e 10). Onde divergirem, vale este. Versão: `2.0.0-alpha.4`.

**Por quê:** o Pesadelo já tem um chefe com casa própria. O Sonho ainda não tem nenhum, e o segundo chefe precisa ser outra luta, não um Bicho-Papão claro.

**Seria fracasso:** poucos tipos de ataque, como na primeira rodada do Bicho-Papão; ser acordado parecer castigo; uma torre lisa por fora; uma subida que se faz uma vez e irrita na segunda.

## 1. O Despertador

Folha: `conceitos/despertador-silhuetas.png`. As três foram modeladas no Blockbench.

| Silhueta | A favor | Contra |
|---|---|---|
| **A. O Inseto** (recomendada) | A mais fácil de reconhecer: um despertador, e logo depois as pernas. Não lembra o Bicho-Papão. As pernas finas pedem salto e passo no compasso | Os sinos ficam a 3,5 blocos do chão. Ele se agacha durante o Toque, para a espada alcançar |
| B. O Mordomo | Mãos livres para o martelo e o ponteiro, mais expressão | Braços compridos e corpo de gente, como o Bicho-Papão |
| C. A Tartaruga | Sinos grandes e baixos, fáceis de acertar | Pesada: o salto e os giros perdem graça. O mostrador fica perto do chão |

O rosto muda com a vida: sonolento, atento, furioso. Ao perder, a corda acaba: ele senta, boceja e dorme. Não morre.

## 2. A Torre

Folha: `conceitos/torre-formas.png`.

| Forma | A favor | Contra |
|---|---|---|
| **A. Relógio de torre** (recomendada) | Uma abertura alta mostra o pêndulo por fora. Mostradores nos quatro lados e sinos no topo: lê-se de longe | O poço é estreito, e a escada disputa espaço com o pêndulo |
| B. Pêndulo à mostra | O pêndulo é a própria imagem do lugar | Sobe-se por dentro de um pilar, sem vista. Poucos cômodos |
| C. Jardins em espiral | A subida é toda por fora, com jardins | Lembra um bolo mais que um relógio. Dá para cair em toda a subida |

Cerca de 60 blocos de altura, em ilha própria.

| Lugar | O que se vê | O que se encontra |
|---|---|---|
| **Jardim** | Lavanda, relógio de sol, trilha clara | 2 Allays |
| **Relojoaria** (térreo) | Relógios de várias épocas, cada um parado numa hora; café da manhã posto para um | Baú comum e uma Cama do Pesadelo |
| **Poço do pêndulo** | Escada em volta, o pêndulo passando no meio | Ele empurra, sem ferir. Quem cai pousa em Nuvem Densa |
| **Casa de máquinas** | Engrenagens girando, os quatro mostradores vistos por trás | Baú raro |
| **Mirante** | Arena aberta de 25 blocos. O piso é um mostrador de doze horas | O Despertador, dormindo sob os sinos |

- **Sem hostis.** A subida leva de 2 a 4 minutos na primeira vez.
- **Elevador:** depois que o jogador chega ao mirante uma vez, uma coluna de ar no poço o leva do térreo ao alto. *(novo: a especificação só previa o atalho com o Sino, que continua valendo, até a metade)*
- Todos os relógios da torre voltam a andar quando ele acorda.

## 3. A luta

**Começo.** Bater num dos sinos dele. Um aviso pergunta: "Tem certeza? Ele dorme há muito tempo." O segundo golpe o acorda.

### O compasso

Passos, ataques e música seguem um pulso de 20 ticks, e de 15 na metade final. O pino do rosto pisca a cada pulso.

**Golpe no compasso:** acertar até 3 ticks antes ou depois do pulso causa 50% mais dano, com um som de sino. É a mecânica que ajuda o jogador, como os abajures no Quarto. A chave das costas dá o mesmo bônus, sem somar. *(substitui a regra de "metade do dano" da especificação: reduzir o golpe comum pune quem não achou o ritmo)*

### O Toque

A cada 500 ticks ele planta as pernas, se agacha e começa a tocar, com 100 ticks de aviso crescente.

- **Acertar os dois sinos** a tempo, com arma ou projétil, o cala e o atordoa por 80 ticks.
- **Se tocar**, o olho na tela de cada jogador abre um pouco.
- **No terceiro, o jogador acorda:** vai para a Superfície pela saída normal, sem dano e sem perder nada.
- O Sino de Mão atrasa o Toque em 40 ticks, uma vez por Toque.
- **Volta rápida:** a próxima vez que ele dormir, chega na Cama da Relojoaria, uma vez só. Depois vale de novo a última Cama usada. *(muda a especificação: sem isso, ser acordado custa a viagem inteira)*

### Os ataques

Oito, cada um com uma resposta diferente. Nenhum sai duas vezes seguidas.

| Ataque | O que faz | Como se responde |
|---|---|---|
| **Martelada** | Anel no chão que cresce até 10 blocos | Pular |
| **Ponteiros** | Os dois ponteiros varrem a arena numa volta | Pular o curto, andar com o longo |
| **Mola** | Salta sobre o alvo; uma marca mostra onde cai | Sair da marca |
| **Badaladas** | As doze horas do piso se acendem em ordem e batem uma a uma | Ler a ordem e trocar de fatia |
| **Cuco** | Uma portinha se abre no rosto e o pássaro dispara em linha | Desviar, ou rebatê-lo: volta e o atordoa |
| **Engrenagens** | Três rodas rolam e quicam no parapeito | Seguir a trajetória. Um golpe as muda de rumo |
| **Dar Corda** | A chave gira e ele dobra o ritmo por 100 ticks | Bater na chave antes de completar: ele gira ao contrário e tonteia |
| **Só Mais Cinco Minutos** | Na metade final, duas vezes: deita, dorme e recupera vida. Um pijama de nuvem o cobre | Acordá-lo com um golpe em qualquer sino |

Empurrões nunca jogam alguém para fora do parapeito.

| Atributo | Ponto de partida |
|---|---|
| Vida e armadura | 600, +50% por jogador extra, até 1.024; armadura 16. Com 300 e 6, as dez lutas duravam 35 s; assim, 2 min 5 s |
| Meta de duração | 2 a 3,5 minutos, em dez lutas automáticas |
| Fim sem vencedor | Arena vazia por 200 ticks: volta a dormir, com vida cheia |
| Volta | 24.000 ticks depois de vencido |

O Toque é som e imagem: sinos inchando, borda da tela pulsando e legenda. A luta precisa ser vencível sem som.

## 4. Prêmio

O baú do mirante se abre com a parte de cada jogador.

- **Corda do Despertador:** zera a recarga da Ampulheta, do Pêndulo, do Sino de Mão, das Asas e do Relógio Astral. Recarga de 2 minutos, 32 usos.
- **Despertador de Mesa:** troféu que marca a hora de verdade e toca com redstone.
- **Pelúcia do Despertador**, Lunarita, Engrenagens Espectrais e, às vezes, o livro Passo de Nuvem II.
- **XP:** 800 na primeira vitória, 250 depois. O Bicho-Papão dá 1.000 e o Tecelão, 1.500.

## 5. Blocos

- **Alvorada (9):** tijolos com escada, laje e muro, tijolo talhado, pilar, vidro, esmalte e o Mostrador, que se junta em 3×3 e marca a hora.
- **Latão (4):** bloco, grade, moldura e luminária. Cobre e Pó de Glowstone na fornalha.

## 6. Como aparece no mundo

- Nos Campos de Lavanda, a 300 blocos ou mais do centro. Meta: mediana de 700 até a mais próxima.
- O baú do Labirinto de Lavanda tem 50% de chance de um **mapa da Torre**.
- Só em áreas novas. Não se sobrepõe a outros lugares, nem os deixa mais raros que a meta de cada um.
- Tema próprio da Torre e da luta.

## 7. Paradas para você ver

1. **Volume:** a torre em blocos lisos, dentro do jogo e com a subida andável, e a luta funcionando com o modelo sem acabamento. Fotos e planta.
2. **Prova:** fotos finais, e a sua partida.

## 8. Pronta quando

- [ ] Do chão, a 64 blocos, lê-se uma torre de relógio.
- [ ] Do jardim ao mirante sem quebrar nem pôr bloco, nos quatro giros.
- [ ] Um sino só não cala. Os dois em 99 ticks, sim. Flecha vale.
- [ ] Terceiro Toque: o jogador aparece ao lado da cama de origem, com a mesma vida e os mesmos itens, e a próxima chegada é na Relojoaria.
- [ ] Dois jogadores: quem acordou não derruba a luta do outro.
- [ ] Nenhum ataque joga para fora da arena em 1.000 golpes simulados.
- [ ] Nenhum ataque passa de 25% do total em dez lutas.
- [ ] Mediana entre 2 e 3,5 minutos em dez lutas automáticas.
- [ ] Vencível sem som e sem partículas.
- [ ] Seis mundos: nenhuma torre cortada, soterrada ou sobreposta.
- [ ] Servidor dedicado e revisão independente, como nas anteriores.

## 9. Fora desta entrega

As outras pelúcias (Entrega 14), a página do Diário sobre a Torre (15) e a revisão do Observatório, do Moinho e da Cripta (17).
