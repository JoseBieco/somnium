# Guia de partida para testadores

O que falta saber sobre o Somnium só uma pessoa jogando responde: se dá para descobrir o caminho sozinho, se a luta é justa e se é divertido.

## Para quem organiza

1. Minecraft 26.4.1 com Fabric Loader 0.20.1, e na pasta `mods`: Fabric API, GeckoLib 5.6 e o jar do Somnium.
2. **Mundo novo, Sobrevivência, dificuldade Normal, sem comandos.** Quem quiser pode começar com um baú de ferro, comida e uma cama, para pular a primeira hora.
3. **Não dê dicas.** Diga só: "este mod acrescenta uma dimensão; tente chegar ao fim". Se a pessoa travar por 20 minutos, anote onde e então ajude.
4. Se puder, peça para ela pensar em voz alta. O que ela tenta e não funciona vale mais que a opinião no final.

## O que o jogo ensina em cada passo

| Passo | Onde está a pista |
|---|---|
| 1. Chegar ao Plano | Aviso no chat após 3 noites sem dormir, repetido a cada dia |
| 2. Fazer a Cama do Pesadelo | Livro de receitas, ao pegar os materiais. Conquista "Atalho para os Sonhos" |
| 3. Achar Lunarita e se equipar | Livro de receitas, ao pegar a Lunarita Bruta. Conquista "Prata dos Sonhos" |
| 4. Descobrir a trégua | O bilhete da Cama Esquecida, a descrição da armadura e a conquista "Um dos Nossos" |
| 5. Achar o mapa da arena | Conquista "Rumo ao Mostrador": Observatório, na fronteira do Sonho. Vagalumes levam a Gazebos, Moinhos, Berçários e Labirintos |
| 6. Forjar Vigília | Conquista "Despertar Espectral" diz os materiais e a bancada. "Não Pisque" explica a Sentinela |
| 7. Montar a Ampulheta | Livro de receitas. A descrição dela diz que o altar aceita uma |
| 8. Despertar e vencer | Conquistas "Despertando o Pesadelo" e "Quebra de Ilusão". O altar pede a Ampulheta e depois avisa que guarda a recompensa |
| 9. Gastar o Fuso | Livro de receitas, ao pegar o Fuso. Conquista "Senhor do Tempo e dos Céus" |

O teste automático `ProgressionGameTest` prova que todo item tem origem e que nenhum passo depende de sorte em baú. Ele não prova que o caminho é claro.

## Folha do testador

Anote a hora (ou o dia do jogo) em que cada coisa aconteceu.

| Marco | Hora | Mortes até aqui | Travou? Onde? |
|---|---|---|---|
| Viu o aviso do ritual | | | |
| Entrou no Plano | | | |
| Fez a Cama do Pesadelo | | | |
| Primeira peça de Lunarita | | | |
| Conjunto completo de Lunarita | | | |
| Primeiro lugar que visitou (qual?) | | | |
| Ficou em trégua com uma criatura | | | |
| Achou o mapa | | | |
| Primeira peça de Vigília | | | |
| Conjunto completo de Vigília | | | |
| Fez a Ampulheta | | | |
| Despertou o Tecelão | | | |
| Venceu o Tecelão | | | |
| Usou o Fuso | | | |

**Cada luta contra o Tecelão**

| Nº | Quantos jogadores | Equipamento | Venceu? | Duração | O que matou |
|---|---|---|---|---|---|
| 1 | | | | | |

**No fim**

1. Que golpe do chefe pareceu injusto? Você viu ou ouviu o aviso dele?
2. O que você não entendeu até alguém explicar?
3. Que item você usaria de novo? Qual ficou no baú?
4. Algum som incomodou ou cansou?
5. O jogo travou ou ficou lento? Onde?
6. O mundo pareceu vazio, cheio demais ou na medida? Em que bioma?
7. Você trocou de armadura ao mudar de bioma? Por quê?
8. Que lugar assustou ou divertiu? Qual foi perda de tempo?
9. O Sonho ainda parece um lugar calmo?
