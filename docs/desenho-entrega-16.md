# Entrega 16: o Falso Despertar (desenho)

Aprovado pelo autor em 25/12/2026, com o quarto B. Recorte de `somnium-2.0-especificacao.md` (seção 5). Onde divergirem, vale este. Versão: `2.0.0-alpha.7`.

**Por quê:** é o sonho que todo mundo já teve: acordar, começar o dia e perceber que ainda está dormindo. Os dois chefes assustam ou expulsam. Este lugar engana, e quem presta atenção vence.

**Seria fracasso:** virar caça ao pixel; alguém ficar preso; descobrir o truque antes de cair nele; perder itens ou a Cama por ter sido enganado.

## 1. A Clareira falsa

Ilha própria no Pesadelo, a 900 blocos ou mais do centro, com o gramado claro que o jogador conhece no meio do escuro. De longe é a Clareira. De perto:

- as runas do arco estão espelhadas, e o redemoinho gira ao contrário;
- as quatro árvores são idênticas, folha por folha;
- um Carneiro de Névoa parado, que nunca pisca;
- nenhum som ambiente, e cada passo do jogador se repete meio segundo depois.

O Diário não entrega o truque: a página só se abre quando você acorda no quarto, não ao pisar na ilha. *(novo)* Vagalumes não guiam até lá, e nenhum mapa a mostra.

## 2. O quarto

Atravessar o arco escurece a tela, como na volta normal, e você "acorda" num quarto. Folha: `conceitos/falso-despertar-quartos.png`.

| Forma | A favor | Contra |
|---|---|---|
| A. O quarto do relojoeiro | Liga-se à história do Diário | Já parece lugar do mod: entrega o truque |
| **B. A primeira casa** (recomendada) | Blocos comuns do Minecraft, sem nada do mod à vista. É a que mais engana | A menos ligada à história; a última página compensa |
| C. O seu quarto | A ideia mais forte: uma cópia de onde está a sua cama | Cada base é diferente: pode ser enorme, aberta ou debaixo d'água, e os objetos errados podem não caber. A dois, só um reconheceria. É a mais cara e a mais arriscada |

O céu do Plano é escuro, então o sol na janela é pintado no próprio vidro.

## 3. O que está errado

São três quartos iguais em sequência. O primeiro é de manhã, o segundo à tarde, o terceiro à noite. *(novo)* Folha: `conceitos/falso-despertar-erros.png`.

| Objeto | O erro |
|---|---|
| Relógio | Anda para trás |
| Retrato | Segue você com os olhos |
| Sombra | Uma sombra de pé, sem ninguém |
| Planta | Cresce para baixo |
| Janela | Chove só de um lado |
| Vela | A chama desce |
| Pelúcia | Está de costas para você |
| Café | Pinga para cima |
| Cama | Algo respira debaixo da coberta |

- **Um erro no primeiro quarto, dois no segundo, três no terceiro.** *(novo; a especificação punha um em cada)* São sorteados e não se repetem entre os quartos, então cada visita é diferente.
- **Tocar num erro o conserta.** Com todos consertados, a porta se abre.
- **Tocar num objeto certo não machuca:** as luzes piscam e os erros que faltam mudam de lugar.
- Todos veem os mesmos erros, e qualquer um pode consertar.

## 4. Nunca é prisão

- Deitar na cama do quarto leva de volta ao gramado da Clareira falsa. *(novo)*
- As paredes quebram, e a Cama do Pesadelo funciona lá dentro.
- Depois de 2 minutos no quarto, a porta se abre sozinha.
- Nada nasce lá dentro, e nada fere.
- O arco falso nunca muda para onde você volta nem a sua última Cama.
- Sair do jogo dentro do quarto e voltar: você continua lá.
- Vazios por 10 segundos, os quartos voltam ao começo. O que um jogador construiu ali fica.

## 5. A saída

Atrás da terceira porta há um corredor com um baú e dois caminhos: uma escada para o gramado e um arco **de verdade**, com as runas certas, que acorda você na Superfície. *(novo)*

**Prêmio, um por pessoa em cada Clareira falsa:** 2 a 4 Cristais de Vigília, 50% de Despertar II ou III e a **página solta 9**, a última do Diário:

> Acordei. O café ainda estava quente. Escrevi isto antes de reparar que o relógio andava para trás.

O Diário passa a ter 18 lugares e nove páginas soltas.

## 6. Paradas para você ver

1. **Volume:** a ilha e os três quartos de pé, com o truque inteiro funcionando do arco à saída. É onde se decide se a enganação funciona.
2. **Prova:** objetos acabados, sons, página do Diário, prêmio, e a sua partida.

## 7. Pronta quando

- [ ] O arco falso nunca muda o destino de volta nem a última Cama.
- [ ] Vagalumes não guiam até ela.
- [ ] Dois jogadores no mesmo quarto veem os mesmos erros.
- [ ] Sair do jogo dentro de um quarto e voltar: continua lá, com saída possível.
- [ ] Os nove erros se distinguem do objeto certo em foto, sem precisar de zoom.
- [ ] Do arco à saída sem quebrar nem pôr bloco, por teste.
- [ ] A Clareira verdadeira, a página dela e o caminho até ela continuam iguais.
- [ ] Revisão independente.

## 8. Fora desta entrega

A conquista "Ainda Estou Sonhando", a revisão do Observatório, do Moinho e da Cripta, e o fechamento da 2.0 (Entrega 17).
