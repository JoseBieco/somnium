# Entrega 17: o fechamento da 2.0 (desenho)

Aprovado pelo autor em 25/12/2026, com a Cripta A. Recorte de `somnium-2.0-especificacao.md` (seções 2.4, 2.5, 11 e 13). Onde divergirem, vale este. Versão: `2.0.0`.

**Por quê:** a 2.0 já tem os sonhos. Falta que os lugares antigos não pareçam de outro mod ao lado do Casarão e da Torre, que o jogo reconheça o que o jogador fez, e que tudo tenha sido provado junto, não só em partes.

**Seria fracasso:** um mundo da 1.1 perder algo ao abrir na 2.0; uma casca nova bloquear um caminho antigo; publicar com uma prova dada como feita sem ter sido.

## 1. As três cascas

Folha, com fotos de hoje e desenhos: `conceitos/cascas-novas.png`. Planta, baús e criaturas não mudam. Vale para todos a lista 2.4: relevo a cada 5 blocos, três materiais por fachada, beiral, base mais larga e caminho de chegada.

**Observatório.** Hoje é uma cúpula lisa de um material só de cada lado. Ganha costelas na cúpula, latão no lado do Sonho e pedra partida no do Pesadelo, janelas claras de um lado e roxas do outro, beiral, porta com moldura e um telescópio que sai pela fenda, com a lente acesa.

**Moinho.** Hoje é um cilindro com uma fresta. Ganha base de pedra que se mistura à lã, cunhais, janelas acesas em dois andares, varanda com mãos-francesas, telhado com beiral, cata-vento de latão e porta com alpendre. As pás continuam as mesmas.

**Cripta.** Hoje é um piso com um portal de 6 blocos, e some na névoa. Precisa de um marco sobre a escada:

| Forma | A favor | Contra |
|---|---|---|
| **A. O Rosto que Dorme** (recomendada) | Entra-se pela boca. Os olhos quase fechados acendem na névoa. Diz "paralisia do sono" sem texto e não se parece com nenhum outro lugar | A mais difícil de esculpir: de lado lê-se menos. Pede ajuste dentro do jogo |
| B. A Torre do Sino | A mais visível, com janelas acesas no alto | Mais uma torre, depois do Casarão, da Alvorada e da Invertida |
| C. Os Troncos Curvados | A mais barata, e combina com a Floresta | Some entre as árvores, que têm a mesma cor: repete o defeito de hoje |

O marco fica só em cima da escada, com cerca de 22 blocos de altura. O labirinto não muda.

**Mundos já começados.** Os lugares prontos ficam como estão. Um lugar pela metade na borda do explorado termina com a casca antiga, para não sair cortado: os modelos antigos continuam no mod. *(novo)*

## 2. Conquistas

A especificação pede sete. A do Bicho-Papão já existe desde a Entrega 11, com o nome "Não tem monstro nenhum": fica como está, só passa a sair da raiz, porque dá para vencê-lo antes do Tecelão. Entram seis, e o total fecha nos 25 previstos.

| Nome | Como se ganha | Tipo |
|---|---|---|
| Querido Diário | Ter o Diário de Sonhos | Tarefa |
| A Última Página | Completar o Diário: criaturas, lugares, chefes e as nove páginas soltas | Desafio |
| Acordou Assustado | Ser acordado pelo Despertador | Tarefa |
| Só Mais Cinco Minutos | Derrotar o Despertador | Objetivo |
| Ainda Estou Sonhando | Sair do Falso Despertar por uma das duas saídas do fim | Objetivo |
| Contando Carneirinhos | Vencer um vão de 12 blocos montado no Carneiro | Tarefa |

Quem já venceu o Despertador ou completou o Diário numa versão de teste recebe a conquista ao entrar no jogo. *(novo)*

## 3. Música

O tema do Casarão só toca na caixinha da biblioteca. Passa a tocar sozinho, baixo, enquanto o jogador está na casa, e se cala quando começa a luta. *(novo)*

## 4. Provas finais

| O quê | Como |
|---|---|
| Mundo da 1.1 de verdade | Criar um com o jar da 1.1.0, com lugares, baús e itens, e abri-lo na 2.0. Nada some |
| Dois jogadores | Servidor dedicado com dois clientes neste computador: as três lutas, o quarto falso, o Carneiro e a Coruja |
| Sodium, Iris com shader e JEI | Os arquivos já estão aqui, da prova da 1.0. Uma foto de cada chefe e de cada lugar novo |
| Desempenho | Servidor com os lugares novos carregados: 20 TPS |
| Tamanho do arquivo | Anotado antes e depois |
| Pontas soltas | A lista "Ficam como estão" das Entregas 11 a 16: corrigir o que o jogador percebe, anotar o resto |

Dois computadores de verdade e a partida de uma pessoa do zero ao fim só o autor pode fazer. O `guia-de-partida.md` ganha os passos da 2.0.

## 5. Textos

README, página do mod, compatibilidade, créditos e histórico, em português e inglês, com fotos novas dos chefes e dos lugares. Os números (criaturas, lugares, blocos, conquistas) saem de contagem no código, não de memória.

## 6. Paradas

1. **As três cascas no jogo**, em foto e andando por elas, antes do resto.
2. **A 2.0.0 pronta**, com a folha de aceite, para a partida do autor.

Juntar os ramos na `main`, marcar a versão e publicar só com o sim do autor, em pergunta própria.

## 7. Pronta quando

- As três cascas passam na lista 2.4 e se leem a 64 blocos com a névoa do bioma. Do chão até cada baú antigo ainda se anda sem quebrar nada.
- As 25 conquistas podem ser ganhas, cada nova com um teste.
- As provas da seção 4 foram feitas, ou estão marcadas como não feitas.
- A suíte inteira passa, e um revisor independente leu a entrega.

**Fora desta entrega:** João Pestana, Relojoeiro Cego, Tecelão Desperto, NeoForge e qualquer lugar ou criatura nova.
