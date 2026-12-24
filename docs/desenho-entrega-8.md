# Entrega 8: criaturas e trégua (desenho)

Aprovado em 23/12/2026. Recorte de `somnium-1.1-especificacao.md` (seções 4, 5, 7 e 8). Onde divergirem, vale este.

**Por quê:** dar perigo ao Sonho sem tirar a calma dele, e fazer da armadura uma escolha: a do próprio bioma dá paz, a do oposto dá força.

**Entra:** Sonâmbulo, Carneiro Insone, Olho da Casca, Cuco; a trégua; o nascimento no Sonho; duas conquistas ("Um dos Nossos" e "Ovelha Negra"); sons, ovos e README.

**Não entra:** estruturas (Entrega 9); trégua com os hostis atuais, com o Tecelão ou com mobs do jogo.

**Seria fracasso:** o Sonho lotar de hostis; o Carneiro Insone se entregar antes da hora; a trégua virar caça grátis; o Sonâmbulo não dar chance a quem para e agacha.

## Como cada um joga

| Criatura | O que o jogador vive |
|---|---|
| Sonâmbulo | Dorme andando. Acorda com o barulho e vai até **onde ouviu**. Quem para, agacha e sai de lado escapa |
| Carneiro Insone | Igual aos do rebanho, mas nunca pisca nem come. A 3 blocos ou com a tesoura, abre a boca e investe em linha reta |
| Olho da Casca | Fechado no tronco. Abre ao ver alguém à sua frente, atira lágrimas e chama Rastejantes e Vexes |
| Cuco | Uma casinha no chão do Abismo. O pássaro salta de dentro; é a hora de bater |

## O que muda em relação à especificação

| Ponto | Decisão | Motivo |
|---|---|---|
| Nascimento do Carneiro Insone | Nasce **junto com o rebanho**, em metade deles (foi um terço na alpha.2; voltou na alpha.3, a pedido, depois de o usuário jogar), e fica, como os outros. Não usa a regra de luz | Medido em 4 lugares: só 1,3% do chão dos Campos tem luz 0, por causa da Lavanda. Pela regra original ele quase nunca nasceria. Metade dos rebanhos de 2 a 4 dá 1 para cada 6 |
| Sonâmbulo acordado | Vai até o último barulho e ataca quem encostar. Não sabe onde o jogador está | A especificação diz que parar e agachar é uma saída. Se ele perseguisse o jogador por 200 ticks, não seria |
| Agachado quebrando ou colocando bloco | Faz barulho mesmo assim | A tabela se contradiz nesse caso. Agachado **andando**, nunca |
| Cuco | A casa e o pássaro são duas entidades. Com a porta aberta, os dois recebem dano normal | O pássaro voa até 12 blocos e precisa ser acertável lá. A vida é uma só |
| Carneiro Insone na beira de ilha | A investida para na borda | Senão ele se jogaria no vazio, sem dar nada |
| Morrer | Também apaga a quebra da trégua, como sair do servidor | O jogador que renasce é novo para o jogo |
| Pacífico | O Olho e o Insone somem e não voltam naquela área | É a consequência de nascerem com a árvore e com o rebanho |

## Abordagens

1. **Uma base comum aos quatro** (escolhida). `TruceMob` decide quem pode ser alvo num ponto só, por onde o jogo passa sempre. Tirar ou quebrar a peça vale na hora.
2. Regra de trégua nos objetivos de cada mob: quatro lugares para esquecer um.
3. Efeito de poção na armadura: aparece na tela, some com leite e não distingue o mob.

## Livre para quem implementa

A forma e as cores dos quatro modelos e o timbre dos sons, dentro do estilo aprovado. O Insone usa o modelo do Carneiro de Névoa.
