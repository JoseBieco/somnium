# Aceite da Entrega 15 (2.0.0-alpha.6)

25/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

| Critério do desenho | Situação |
|---|---|
| Perder o livro e fazer outro mantém tudo | O progresso está nas estatísticas do jogador, não no item: não há o que perder. Sem teste próprio |
| Dois jogadores têm progressos separados | Provado: `JournalGameTest` |
| Mundo da 1.1: criaturas já derrotadas aparecem estudadas | Provado com um mundo sem nada do Diário e mortes escritas no arquivo de estatísticas, como o jogo grava: `JournalClientTest`. Não foi aberto um mundo criado pela 1.1 de verdade |
| Nenhuma página mostra uma informação antes da hora | Provado nas páginas testadas, também pelo Narrador, e conferido na revisão. Exceção: a pista 3 cita a Sentinela e o que ela deixa |
| Abrir a tela não derruba os quadros em mais de 10% | **Não cumprido sem limite de quadros:** 1280 no jogo, 1109 no menu do próprio Minecraft, 992 numa página de lugar, 751 na do Tecelão. São 0,23 e 0,55 ms por quadro: pela conta, 1% a 3% a 60 quadros por segundo e 3% a 7% a 144 |
| Todos os textos cabem, nos dois idiomas | Provado: `JournalClientTest` mede as 34 páginas e as 8 soltas |
| Servidor dedicado, sem pacote próprio | Os GameTests rodam no servidor dedicado; a revisão não achou classe de cliente no código comum. Não foi jogado com cliente e servidor separados |
| Revisão independente | Feita, abaixo |
| Shaders; dois computadores | **Não provado** |
| Partida aprovada | Aprovada pelo autor em 25/12/2026 |

## Revisão independente

Nenhum ponto crítico. Corrigido:

| Problema | Correção | Teste |
|---|---|---|
| Quem perdia sozinho podia nunca ganhar a dica: a arena descarregava antes de o altar dar a luta por perdida | Perde na hora quem morre, acorda, sai da dimensão ou do jogo | `derrotaNaHora`, falhou antes |
| O Vagalume da Memória não podia ser estudado: nada clica nele | Estuda-se seguindo-o com o Relógio | `FireflyGameTest.guiaEEspera` |
| A dica da Sentinela ensinava a bater nela olhada, quando ela sente só um quarto do golpe | Texto novo: bater logo depois do golpe dela | Conferido no código |
| O Narrador lia a página de antes de o progresso chegar | Lê de novo quando a página muda | Sem teste |
| A página solta recém-usada só aparecia na segunda abertura | O pedido sai um tick depois | `JournalClientTest`, falhou antes |
| Oficina: os três Cucos estão no chão, não na parede | Texto corrigido | Conferido no gerador |
| Aviso de página nova para criatura já derrotada em mundo antigo | Só avisa se havia o que descobrir | `morteAntigaNaoENovidade`, falhou antes |
| Perder sem que o altar tivesse contado a luta deixava a página em branco | Perder também abre a página | `perderTambemAbre`, falhou antes |
| Num rebanho, passar de um Carneiro a outro zerava o olhar | Até contar, vale a espécie | `rebanhoNaoAtrapalha`, falhou antes |

Ficam como estão:

- A pista 3 nomeia a Sentinela e a Essência de Vigília: é o próximo passo da aventura. Decisão do autor.
- No Criativo, olhar, visitar, matar e lutar com o Tecelão contam; lutar com o Bicho-Papão e o Despertador, não.
- A página solta sem número, que só existe no Criativo, pode abrir na folha errada.
- O livro lembra a última página aberta mesmo ao trocar de mundo.
- "Vista N vezes" sobe ao alternar o olhar entre duas criaturas da mesma espécie.

## Decisões

- O golpe do Phantom Abissal nos atributos passou de 2 para 5, o que a areia dele já feria: a luta não muda.
- Com a página na mão e sem Diário na mochila, o jogo só avisa: nada se guarda.

## Testes automáticos

561 GameTests aprovados e `JournalClientTest` aprovado. Depois da suíte só mudou o desenho da tela (menos trabalho por quadro) e os vultos; a tela foi testada de novo antes de os vultos serem refeitos. Os outros testes de tela não foram repetidos.
