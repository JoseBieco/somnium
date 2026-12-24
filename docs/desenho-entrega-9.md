# Entrega 9: estruturas (desenho)

Proposto em 24/12/2026, para aprovação. Recorte de `somnium-1.1-especificacao.md` (seções 6 e 8). Onde divergirem, vale este. Versão: `1.1.0-alpha.4`, porque a alpha.3 já foi usada no ajuste de arte e criaturas.

**Por quê:** dar o que encontrar entre uma criatura e outra. Quem anda por um bioma deve esbarrar em algo pequeno a cada poucos minutos e em algo que valha a parada de vez em quando.

**Entra:** oito lugares novos, dois por bioma; seus baús; as estátuas; a regra que impede um de nascer em cima do outro.

**Não entra:** mudança nas seis estruturas atuais; conquistas novas; criaturas novas; receitas.

**Seria fracasso:** um lugar em cima do outro; um labirinto sem saída; descobrir de longe qual estátua é a real; o Sonho virar um parque lotado de construções.

## Como cada um joga

| Lugar | Bioma | O que o jogador vive |
|---|---|---|
| Cama Esquecida | Bosque | Uma cama desfeita ao ar livre, criado-mudo e abajur. No barril, um bilhete com uma pista sobre a trégua |
| Berçário de Nuvens | Bosque | Berços de nuvem pendurados por fios de luz, com um sino e 3 Allays. O baú está no berço mais alto: é uma pequena subida |
| Cercado Vazio | Campos | Cerca com a porteira aberta, 3 Carneiros de Névoa e 1 Insone. Qual deles não pisca? |
| Labirinto de Lavanda | Campos | Paredes de folha com 3 blocos de altura. Diferente a cada vez, e sempre se chega ao baú do centro |
| Círculo de Estátuas | Floresta | Seis Sentinelas de rosto coberto em volta de um baú. Uma é de verdade |
| Quarto Trancado | Floresta | Um quarto de criança sem porta. Dois Olhos vigiam do lado de fora; algo rasteja embaixo da cama |
| Ponteiro Caído | Abismo | Um ponteiro gigante cravado torto no chão, que se vê de longe |
| Oficina do Relojoeiro | Abismo | Bancadas, engrenagens e uma parede de relógios. Três deles são Cucos |

## O que muda em relação à especificação

| Ponto | Decisão | Motivo |
|---|---|---|
| Cripta e Torre mais próximas | **Ficam como estão** | Medido em 6 mundos: medianas de 409 e 604 blocos. As metas eram 500 e 700. A conta da especificação superestimava a raridade |
| Não sobrepor | Regra de afastamento própria, com uma lista de conjuntos a evitar | O jogo só deixa um conjunto evitar **um** outro. Na prova em 6 mundos, zero sobreposições |
| Sentinela verdadeira do Círculo | Fica imóvel e muda, igual às outras, até alguém passar a 5 blocos dela **sem olhar**, ou bater nela | A Sentinela comum corre atrás do jogador muito antes de ele chegar. O círculo teria cinco estátuas e uma vaga |
| Posição da verdadeira | Seis modelos, um para cada posição, sorteados | O sorteio de modelo já existe no projeto |
| Estátua no Pacífico | Fica. A verdadeira some, como todo hostil | "Não somem" é critério de aceite |
| Conjunto pequeno do Sonho | Só a partir de 240 blocos do centro | O Cercado traz um Insone, e a regra é nenhum hostil a menos de 200 |
| Bilhete da Cama Esquecida | Papel com nome e duas linhas, traduzidos, sempre no barril | A especificação cita o bilhete, mas não diz o que ele é |
| Cama Esquecida | Não dá para dormir nela: aparece o aviso que já existe, "você já está sonhando" | É a regra atual do Plano para qualquer cama |
| Tesoura usada | Entre 20% e 60% da durabilidade | A especificação não dá número |

## Frequência medida

Mediana da distância até a mais próxima, em 6 mundos, 100 pontos por mundo no bioma certo, a até 1.500 blocos do centro.

| Conjunto | Espaçamento e separação, em chunks | Meta | Medido na prova |
|---|---|---|---|
| Pequenas do Sonho | 11 e 4 | 200 | 146 |
| Pequenas do Pesadelo | 11 e 4 | 200 | 153 |
| Médias do Sonho | 22 e 8 | 400 | 365 |
| Médias do Pesadelo | 22 e 8 | 400 | 346 |

A prova usou só a área de cada lugar, sem os modelos e sem o limite de 240 blocos. A execução mede de novo com tudo pronto.

## Abordagens

1. **Modelos prontos com o tipo de estrutura atual, e código só para o Labirinto** (escolhida). Sete dos oito lugares são dados e modelo.
2. Tudo em código, como a Cripta. Mais variação, muito mais código, e cada ajuste de forma pediria recompilar.
3. Peças encaixadas do jogo (jigsaw). Não conhece ilhas: colocaria metade no vazio.

O gerador da Cripta não serve ao Labirinto: ele tem salas, escada e corredores de 2 blocos fixos em 40×40. Um de corredor simples é menor que a adaptação.

## Mundos já começados

Os lugares só aparecem em áreas novas. Nenhuma estrutura atual muda de lugar.

## Livre para quem implementa

A forma exata dos modelos, dentro das bases da especificação e do estilo aprovado, e o texto do bilhete.
