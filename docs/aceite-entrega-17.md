# Aceite da Entrega 17 (2.0.0)

26/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

| Critério do desenho | Situação |
|---|---|
| Observatório, Moinho e Cripta com a cara nova | No jogo, `conceitos/cascas-no-jogo.png`. O autor ainda não disse se aprova |
| Lugares nos mesmos pontos, baús ao alcance | Provado pelos testes dos três lugares |
| 25 conquistas, cada uma com teste | Provado |
| Mundo da 1.1 de verdade | Provado, abaixo |
| Dois jogadores | Provado com dois clientes de verdade num servidor, no mesmo computador, abaixo |
| Shader e JEI | Provado com os dois juntos, abaixo |
| 20 TPS com os lugares novos | 20,0 em média, 19,9 na pior janela de 5 s |
| Tamanho do arquivo | 7,8 MB na 1.1.0; 14,7 MB na 2.0.0 |
| Revisão independente | Feita, abaixo |
| Dois computadores de verdade; partida de uma pessoa do zero ao fim | **Não provado.** Só o autor pode fazer |

## Mundo da 1.1

Um mundo criado com o jar da 1.1.0, com um lugar de cada um dos 14 tipos, 112 itens, 59 blocos e 12 criaturas, aberto na 2.0 (o jar da alpha.7, com o código das tarefas 1 a 6) e, para comparar, de novo na 1.1.0.

- Nada se perdeu: blocos, itens, baús e arena iguais nas duas versões.
- O Moinho e a Cripta que estavam pela metade terminam com a cara antiga. A Cripta fica sem 6 blocos da coluna que saiu da frente da escada. O Observatório pela metade não foi medido aqui: a amostra já estava inteira.
- Um Allay de Nuvem perdeu 6 de vida nas duas versões. É o pulso do Espectro do Pêndulo, que estava ao lado na grade do teste. Deve explicar também o Carneiro que voltou com 2 de vida na prova da 1.1, que ficou sem causa na Entrega 14.

## Dois clientes

Servidor dedicado e dois jogos abertos. Os dois veem os mesmos blocos, a mesma barra, a mesma música e o mesmo estado:

- **Falso Despertar:** acordam no mesmo quarto, um vê o conserto do outro, e cada um recebe o prêmio uma vez.
- **Carneiro e Coruja:** A cruza o vão pelo teclado; B o vê montado, com a sela, e a Coruja no ombro dele.
- **Bicho-Papão:** vida para dois, e B cai no meio da luta e volta a ela. Cada um tira o prêmio.
- **Despertador:** um cala um sino e o outro cala o outro. No terceiro Toque só quem está em sobrevivência acorda. Cada um tira o prêmio.
- **Tecelão:** cada um tira o seu Fuso.

Na primeira de cinco rodadas da luta com o Despertador, um dos Toques não deixou marca em ninguém. Não se repetiu nas quatro seguintes, e a causa não foi achada. Para o jogador, seria um Toque a mais antes de acordar.

## Shader e JEI

Sodium, Iris com o Complementary Reimagined e JEI, todos juntos, sem erro do mod. Fotos em `conceitos/fotos-com-shader.png`: os dois chefes novos, os lugares novos e os companheiros. Na do quarto falso a câmera estava dentro do teto, por isso se vê o lado de fora; com o jogador no chão ele é fechado. O Observatório com shader não saiu na foto, que foi tirada antes de o mundo carregar, e o Tecelão só foi fotografado sem ele. O Hall e o corredor do Casarão ficam bem mais escuros com esse pacote. O JEI mostra as 85 receitas de bancada e as 11 de ferraria.

## Revisão independente

Nenhum ponto crítico. Corrigido:

| Problema | Correção | Teste |
|---|---|---|
| Lançado de quem já estava no ar, sobre o vazio, o Cabide do Papão se perdia se a pessoa morresse ou saísse | Sem chão embaixo, ele fica parado no ar | `cabideLancadoDoVazioFicaNoAr`, falhou antes |
| "Ainda Estou Sonhando" saía para quem caiu no truque uma vez e depois cavou até a escada | Só conta com os três quartos resolvidos | `aindaEstouSonhando`, falhou antes |
| Números e promessas errados no README e no histórico: altura do Moinho, teto da vida dos chefes, prêmio do Bicho-Papão, páginas do Diário, volta à Torre, o que o Ursinho faz | Corrigidos | Sem teste |

Ficam como estão:

- Com um amigo que resolva os quartos, quem só entra no corredor do fim também ganha "Ainda Estou Sonhando".
- `antigoTerminaAntigo` confere o molde e a altura do lugar antigo, não cada bloco. O mundo da 1.1, acima, cobre o Moinho e a Cripta.
- `contandoCarneirinhos` move o Carneiro por posição. Com um jogador de verdade foi provado o salto, não a conquista.

## Testes automáticos

- Suíte inteira, com as correções da revisão: 589 de 589.
- Telas: Diário (texto cabendo nas páginas em pt-BR e inglês), Clareira falsa e vitrine passam. Os testes de tela do Casarão e da luta com o Bicho-Papão passaram nas tarefas 5 e 6 e não foram repetidos.
- As provas com dois clientes, shader, JEI e TPS são de antes das duas correções da revisão. Elas só mexem no Cabide que perde o dono e numa conquista, e têm testes próprios.
- O arquivo `somnium-fabric-26.4.1-2.0.0.jar` foi refeito depois das correções: 14.733.475 bytes.

## O que ninguém conferiu

- A 2.0 em dois computadores, e uma partida inteira de uma pessoa.
- O som: os testes dizem o que toca e quando, mas ninguém ouviu a música do Casarão nem o eco dos passos.
- Xaero e Mod Menu com a 2.0.
