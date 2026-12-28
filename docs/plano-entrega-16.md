# Plano: Entrega 16, o Falso Despertar

> Execução na própria sessão (superpowers:executing-plans), com um revisor independente no fim.

**Desenho:** `desenho-entrega-16.md`, aprovado em 25/12/2026, quarto B. **Ramo:** `entrega-16`, a partir de `entrega-15`. **Versão:** `2.0.0-alpha.7`.

**Regras gerais:** as da Entrega 13. **Parada obrigatória depois da tarefa 5**: a ilha e os três quartos, com o truque inteiro funcionando. As tarefas 6 a 9 só começam com o sim do autor.

## Decisões de construção

| Tema | Decisão |
|---|---|
| Onde ficam os quartos | Enterrados na própria ilha, 14 blocos abaixo do gramado. Quem quebra a parede acha pedra, e dela sai para o ar |
| Dono das regras | Um bloco invisível a quem joga, o coração, sob o arco: sorteio, portas, tempo, prêmio e reinício. Mesmo papel do miolo da Torre |
| O erro de cada objeto | Um estado do bloco (`wrong`). O mundo o grava e todos o veem igual, sem pacote próprio |
| Resolvido | Nenhum objeto do quarto com `wrong`. Os objetos não se quebram; as paredes, sim |
| Sorteio | Uma ordem dos nove: 1 no primeiro quarto, 2 no segundo, 3 no terceiro. Errar o toque ressorteia só os que faltam daquele quarto |
| Cama | Com erro, o toque conserta. Certa, o primeiro toque pergunta e o segundo devolve ao gramado. Nunca conta como toque errado |
| Olhos, pelúcia e coberta | O servidor muda um estado (`phase`) conforme o jogador mais próximo. A dois, os dois veem o mesmo |
| Relógio, janela, vela e café | Textura animada: não custa nada ao servidor |
| Silêncio e eco dos passos | Efeito curto e escondido, renovado pelo coração, como o do Toque. O cliente cala o ambiente e repete o passo 10 ticks depois |
| Viagem | Só muda a posição, na mesma dimensão. Nenhum dado de volta ou de Cama é tocado |

## Tarefas

1. **Blocos.** Arco e película falsos, coração, nove objetos e porta. Texturas e modelos por `docs/ferramentas/falso.py`; os objetos passam pelo Blockbench na tarefa 6.
2. **Estrutura.** `false_clearing`: ilha própria, gramado, quatro árvores iguais, Carneiro parado, três quartos, corredor e escada. Conjunto próprio a 900 blocos ou mais.
3. **Regras.** `FalseClearingGameTest`: sorteio sem repetir, conserto, toque errado, porta, 2.400 ticks, desistir, reinício em 200 ticks, gravar e ler.
4. **Travessia.** O arco falso leva ao quarto e não toca em volta nem Cama; o arco do fim acorda de verdade.
5. **Sentidos.** Silêncio, eco e fotos. **Parada.**
6. **Acabamento.** Objetos no Blockbench, sons próprios, luz de cada hora do dia.
7. **Prêmio e Diário.** Baú, página solta 9, página do lugar e desenho.
8. **Medidas.** Distância em seis mundos e tempo de geração.
9. **Prova.** Suíte, fotos, revisão independente e aceite.

## Decisões da primeira parada
- O gramado fica 3 blocos acima do ponto mais alto medido em volta (até y 213), e não na altura do Casarão: na primeira foto a ilha nasceu no fundo de uma cratera.
- `awakening_portal` ganhou `axis`: sem ele, a película some quando a ilha nasce girada. O arco da Clareira verdadeira usa o valor padrão.
- O relevo que sobra sob o gramado vira relva e terra do Sonho até 4 blocos, mesmo onde havia pedra do Pesadelo.
- Para o acabamento: as partículas do Pesadelo ainda aparecem dentro dos quartos; sons próprios; objetos no Blockbench; prêmio e página solta 9.
- `paradoAindaDaLa` (Carneiro) falhou uma vez em quatro execuções: ver o aceite.

## Decisões do acabamento
- Vinte modelos feitos no Blockbench (`docs/modelos/false_*.bbmodel`). `falso.py` os converte; o que se mexe (mostrador, rosto, chama, vapor, vista) continua em textura própria.
- O relógio certo bate uma vez por segundo, e o errado, duas vezes e meia: dá para achá-lo de ouvido.
- O baú do corredor é um bloco próprio: paga uma vez a cada um, só com a terceira porta aberta. Os baús dos quartos são cenário e não estudam a página.
- Um toque a menos de 6 ticks do anterior não conta: com o botão preso, o jogo repete o toque e desfazia o conserto.
- Quem está no corredor ou na escada sempre encontra a saída do gramado aberta, por onde quer que tenha entrado.
- A página `false_clearing` fica no fim da lista do Diário: o registro da última página guarda a posição.
