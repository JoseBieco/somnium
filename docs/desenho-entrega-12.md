# Entrega 12: o Casarão dos Armários (desenho)

Aprovado em 24/12/2026, com a forma A. Recorte de `somnium-2.0-especificacao.md` (seções 3.2, 8.1, 9.1 e 10). Onde divergirem, vale este. Versão: `2.0.0-alpha.3`.

**Por quê:** o quarto e a luta estão aprovados, mas só existem por comando. Esta entrega dá a eles uma casa, um caminho e um jeito de achar.

**Seria fracasso:** uma casa bonita por fora e vazia por dentro; o jogador chegar ao chefe sem ter visto a regra da luz; o Casarão cortado ou soterrado pelo terreno.

## 1. Forma

Folha: `conceitos/casarao-formas.png`. O quarto e a ala aprovados entram sem mudança nas três.

| Forma | A favor | Contra |
|---|---|---|
| **A. Quarto no alto** (recomendada) | Sobe-se a casa inteira até ele. Com cerca de 60 blocos, é a mais visível na névoa. Aproveita o sistema de camadas que já existe | A varanda fica a 14 blocos do chão: queda perigosa, precisa de parapeito |
| B. Casa ao lado | Mais larga, com torre e dois telhados | Pede a maior ilha. O quarto se alcança por fora, sem passar pela casa |
| C. Só a ala, com anexos | A mais barata | O Casarão vira uma casa pequena, e o corredor dos armários não cabe |

## 2. Percurso

| Lugar | O que se vê | O que se encontra |
|---|---|---|
| **Jardim** | Trilha de pedra, balanço, brinquedos meio enterrados, topiarias | 1 Sentinela entre as topiarias |
| **Hall** (térreo) | Retratos sem rosto, escada em dois lances, lustre caído | O Ursinho, encolhido junto à escada |
| **Sala de jantar** (térreo) | Mesa posta para seis, cadeiras viradas para a parede | Baú comum |
| **Biblioteca** (térreo) | Estantes até o teto, escada de rodinhas, uma poltrona | Baú de livros. O lugar da página do Diário fica reservado para a Entrega 15 |
| **Corredor dos armários** (1º andar) | Doze armários iguais e abajures apagados | 3 Rastejantes, 2 deles em armários |
| **Galeria** (por fora) | Uma escada na fachada leva à varanda aprovada | Vista da Floresta |
| **Quarto Gigante** | Como está | A luta |
| **Sótão** | Brinquedos guardados, sob o telhado que já existe | Baú raro. Sobe-se por dentro da chaminé, a partir da lareira do corredor |

**O corredor ensina a luta.** Acender um abajur faz as portas próximas pararem de se mexer; no escuro, elas se abrem devagar. É a mesma regra da luz, sem perigo grande.

O Quarto continua inquebrável. O resto pode ser quebrado.

## 3. Ursinho Remendado

Modelo e animações no Blockbench. Dar 1 Lã Onírica conserta o braço, e ele passa a seguir o jogador dentro da casa.

- **Na luta:** acende um abajur apagado a cada 200 ticks e aponta de onde o chefe vai sair.
- **No Esconde-esconde ele não ajuda:** cobre os olhos. Apontar o verdadeiro estragaria o ataque que você aprovou. *(muda a especificação)*
- Atingido, cai sentado por 100 ticks. Não morre.
- Depois da vitória, pode ir para casa: vira bloco, e volta a ser criatura quando colocado. Lá ele senta, acena e guarda 1 item.

## 4. Blocos e móveis

- **Quatro blocos** que faltam: Papel de Parede Rasgado, Piso Xadrez, Azulejo de Porcelana e Quadro, com 6 imagens trocadas ao toque.
- **Três móveis:** Guarda-roupa (27 espaços), Criado-mudo (9 espaços) e Caixinha de Música, que toca o tema do Casarão ou os discos do mod.
- A caixinha do jogador será `small_music_box`: o nome `music_box` já é da caixa que chama o chefe.

## 5. Como aparece no mundo

- Na Floresta da Paralisia, a 800 blocos ou mais do centro, com ilha própria. Meta: mediana de 900 até o mais próximo.
- O baú do Quarto Trancado tem 50% de chance de um **mapa do Casarão**.
- Só em áreas novas do mundo. Não se sobrepõe a outros lugares.
- Música própria da casa, em som de caixinha.

## 6. Paradas para você ver

1. **Volume:** a casa inteira em blocos lisos, já dentro do jogo e com o percurso andável. Uma foto de fora e uma planta. Só detalho os cômodos depois do seu sim.
2. **Prova:** fotos finais e a sua partida.

## Pronta quando

- [ ] Do chão, a 64 blocos, com a névoa de 96, lê-se a casa.
- [ ] Um jogador automático vai da trilha até a varanda sem quebrar nem pôr bloco.
- [ ] Nenhum trecho de parede com mais de 5×5 sem relevo; nenhum cômodo vazio.
- [ ] Em 6 mundos: nenhum Casarão cortado, soterrado ou sobreposto, e a distância dentro da meta.
- [ ] A luta mantém a mediana de 2 a 3,5 minutos **sem** o Ursinho. Com ele, a medida é anotada.
- [ ] O Ursinho não se perde nem se duplica ao reiniciar, nem ao virar bloco.
- [ ] Você aprova as fotos e o percurso.

## Fica de fora

A revisão do Observatório, do Moinho e da Cripta, a página do Diário e a Coruja.
