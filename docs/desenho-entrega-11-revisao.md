# Entrega 11, segunda rodada: o Bicho-Papão depois da primeira partida (desenho)

Aprovado em 24/12/2026, a partir dos sete comentários do autor. Onde divergir de `desenho-entrega-11.md` ou da especificação, vale este. Versão: `2.0.0-alpha.2`; o resto do Casarão passa para a `alpha.3`.

**Por quê:** a luta parecia ter um ataque só. A medida confirma: em 28 ataques seguidos, 13 foram Varrida, 8 Mãos, 6 Bote e 1 Sopro. Três deles pedem a mesma resposta, sair da frente.

## 1. Ataques

Cada esconderijo passa a ter a sua saída, e cada ataque pede uma resposta diferente.

| Ataque | De onde | Aviso | O que faz | Como se responde |
|---|---|---|---|---|
| Bote | Armário | Igual | Igual | Sair da linha |
| **Puxão** (novo) | Cama | A colcha incha e segue o alvo; um braço sai rastejando | Agarra quem estiver a até 9 blocos e o arrasta para baixo da cama. 6 de dano se chegar lá | Bater no braço, ou pisar em chão aceso: ele solta |
| **Caixa-surpresa** (novo) | Baú | A tampa pula, a melodia acelera e para | Salta do baú e cai onde o alvo estava, com onda de 3 blocos. 7 de dano | Contar a melodia e sair da sombra no chão |
| Varrida | Fora | Igual | Igual | Recuar, ou escudo |
| Mãos | Fora | Igual | Igual | Ficar no chão aceso |
| Sopro | Fora | Igual | Igual | Reacender |
| **Cabides** (novo) | Fora | Arranca três cabides das costelas | Lança em leque; eles **voltam**. 4 de dano por acerto | Desviar duas vezes. Um golpe de espada derruba o cabide |
| **Do teto** (novo) | Fora | Sobe e some no escuro; só os dois botões aparecem lá em cima, seguindo o alvo | Despenca. 9 de dano | Levá-lo a cair **no chão aceso**: ele fica atordoado por 60 ticks |
| **Esconde-esconde** (novo) | Todos, uma vez a 60% e outra a 30% da vida | As luzes piscam e os cinco esconderijos se abrem uma fresta, todos com botões acesos | Só um é ele: os botões verdadeiros têm **tamanhos diferentes**, os falsos são iguais. Em 100 ticks, sai do verdadeiro com um Bote mais forte | Achar o verdadeiro e trancar. Trancar um falso só o apaga |

- Nenhum ataque sai duas vezes seguidas, e a Varrida deixa de valer por duas na ordem.
- O Sopro vem antes dos outros quando o Quarto Aceso estiver ligado (item 2).
- Continua sem Cegueira nem Escuridão.

## 2. Quarto Aceso

Com os **seis abajures acesos**, as cúpulas ficam douradas, toca um acorde e todos no quarto ganham **Coragem**: 30% mais dano e 20% menos dano recebido, com ícone próprio. Dura enquanto os seis ficarem acesos, e 5 segundos depois que um apagar. A luta começa com dois acesos, como hoje.

## 3. Quarto mais escuro

As janelas caem de luz 7 para 3 e deixam de clarear o chão. Com tudo apagado, veem-se as janelas, os botões e os avisos dos ataques, e quase nada mais. A regra da luz 8 não muda.

## 4. Móveis

- **A cama encosta na parede norte.** O armário de trás dela sai. Sobra mais chão no meio.
- **O baú de brinquedos vira esconderijo**, no canto nordeste: 5 de largura, 3 de fundo, com tampa que se abre. Tranca-se segurando a tampa, como as portas. O cavalinho continua no canto noroeste.
- Continuam cinco esconderijos: três armários, a cama e o baú.

## 5. Colcha viva

Hoje a colcha fica quase parada. Passa a ter: parada, com um tremor de vez em quando; **algo se mexendo embaixo**, um volume que corre de um lado para o outro; estufada, com os botões na fresta; erguida de repente, quando ele ou o braço saem; e trancada. O mesmo vale para a tampa do baú.

Ele já saía da cama uma vez em cada cinco, mas nada mostrava isso.

## 6. Recompensa

Ao vencer, **o baú de brinquedos se abre com o prêmio de cada jogador**, guardado sem prazo, como no altar do Tecelão.

| Item | 1ª vitória | Depois |
|---|---|---|
| **Cabide do Papão** (novo): arremessa, acerta na ida e na volta, e retorna à mão. 7 de dano por acerto, 250 usos | 100% | 25% |
| Abajur de Cabeceira: onde ele está, hostis do mod não nascem nem entram a até 8 blocos | 100% | 25% |
| Capuz do Bicho-Papão: chapéu e troféu | 100% | 10% |
| Pelúcia do Bicho-Papão | 100% | 25% |
| Umbrita, 4 a 8; Essência de Vigília, 2 a 3 | Sempre | Sempre |
| Livro Lucidez II | 40% | 40% |

**Experiência:** 1.000 na primeira vitória, o que leva do nível 0 ao 26, e 300 nas seguintes. O Tecelão dá 500 e 150 e sobe para **1.500 e 450**, para o chefe final não valer menos.

O prêmio fica no baú, e não no sótão do Casarão, como dizia a especificação.

## 7. Lado de fora

Hoje é uma caixa lisa de tábuas, porque o quarto foi feito para ficar dentro do Casarão. Três caminhos:

1. **Vestir o quarto como a ala alta do Casarão** (recomendado): telhado torto de duas águas, janelas com venezianas, cantos de tijolo, chaminé inclinada, varanda na porta e raízes por baixo. Na próxima entrega, o Casarão cresce em volta dela e nada se perde.
2. Fazer já o Casarão inteiro. Resolve de vez, mas atrasa a luta, que é o que você acabou de jogar.
3. Uma casinha solta, só para esta versão. Mais rápida, e vai para o lixo depois.

A fachada passa por você em foto antes de eu acabar os detalhes.

## Pronta quando

- [ ] Em dez lutas automáticas, nenhum ataque passa de 25% do total e todos aparecem.
- [ ] Mediana entre 2 e 3,5 minutos, já com a Coragem. Se passar, ajusto a vida.
- [ ] Cada ataque novo tem teste do aviso, do efeito e da resposta certa.
- [ ] Os cinco esconderijos prendem o chefe; o prêmio não se perde nem se duplica ao reiniciar o servidor.
- [ ] No escuro total, os avisos ainda se veem em foto.
- [ ] Você joga e aprova.

## Fica de fora

O resto do Casarão, o Ursinho, o mapa e o aparecimento no mundo: próxima entrega.
