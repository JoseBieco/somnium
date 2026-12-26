# Plano: Entrega 17, o fechamento da 2.0

> Execução na própria sessão (superpowers:executing-plans), com um revisor independente no fim.

**Desenho:** `desenho-entrega-17.md`, aprovado em 25/12/2026, Cripta A. **Ramo:** `entrega-17`, a partir de `entrega-16`. **Versão:** `2.0.0`, trocada só na tarefa 8.

**Regras gerais:** as da Entrega 13. **Parada obrigatória depois da tarefa 3**: as três cascas no jogo. As tarefas 4 a 9 só começam com o sim do autor.

## Decisões de construção

| Tema | Decisão |
|---|---|
| Cascas do Observatório e do Moinho | Modelos novos (`observatory_restored`, `windmill_restored`), feitos do modelo antigo com a casca por cima: o interior sai igual por construção |
| Lugares pela metade | `observatory.nbt` e `windmill.nbt` continuam no mod. O mundo grava o nome do modelo de cada lugar, então o que começou antigo termina antigo |
| O Rosto da Cripta | Um modelo (`crypt_face`) como segunda peça da estrutura. `CryptPiece` não muda: Cripta gravada antes só tem a primeira peça e fica como era |
| Cor do Rosto | Pedra do Sonho, clara, passando a pedra e tijolo da Insônia atrás: escuro sobre a névoa escura sumiria |
| Lugar no mundo | `footprint` e conjuntos não mudam: os mesmos pontos de antes |

## Tarefas

1. **Observatório e Moinho.** Testes: casca nova por nome de modelo, baú no mesmo ponto, percurso, nenhum trecho liso acima de 5×5.
2. **Rosto da Cripta.** Teste: segunda peça, percurso da borda a cada baú e volta, olhos acesos a mais de 8 blocos do teto.
3. **Mundos começados.** Teste: uma peça gravada com o modelo antigo, lida de novo, constrói o antigo; uma Cripta gravada só com a primeira peça não ganha rosto. Fotos. **Parada.**
4. **Conquistas (feita).** Seis novas, a do Bicho-Papão na raiz; as já merecidas chegam ao entrar.
5. **Música do Casarão (feita)** sozinha, calada na luta.
6. **Pontas soltas** das Entregas 11 a 16.
7. **Provas finais:** mundo da 1.1.0, dois clientes, Sodium, Iris com shader, JEI, TPS, tamanho do arquivo.
8. **Textos, fotos e versão 2.0.0.**
9. **Revisão independente, correções e aceite.**

## Decisões da primeira parada
- O Rosto cresceu de 24 para 32 blocos (36 com o cabelo): no tamanho do desenho, as árvores o escondiam a 60 blocos.
- `CryptPiece` mudou num ponto: sai a coluna que ficava na frente da boca. Numa Cripta pela metade, o resto dela pode sair cortado; o caminho e os baús não mudam.
- O Moinho e o Observatório passaram de 13 e 17 para 15 e 19 blocos de lado, por causa do beiral. O ponto onde nascem é o mesmo.
- Sem teste automático para "nenhum trecho liso acima de 5×5": conferido em foto.
- Para as pontas soltas: `acordaETrocaDeGalho` (Coruja) falhou uma vez com a suíte cheia e passou 3 de 3 sozinho. Ela sorteia o galho, e o prazo do teste pode não bastar.
- Para os textos: o desenho da Cripta, do Observatório e do Moinho no Diário ainda é o da casca antiga.

## Decisões das conquistas (tarefa 4)
- **Contando Carneirinhos mede o vão, não o voo.** Planando, o Carneiro passa de 12 blocos até sobre a relva. Vale o maior trecho sem nenhum bloco até 8 abaixo, em linha reta entre a saída e a chegada, com o mesmo cavaleiro. A volta em névoa não conta.
- **Ainda Estou Sonhando** pede ter caído no truque ao menos uma vez: quem cava até o corredor não ganha. A cama também não conta. Fica escondida na tela de conquistas até ser ganha, porque o nome e o texto entregariam o truque.
- **Ao entrar no jogo** chegam a vitória antiga sobre o Despertador e o Diário completo. Quem estava fora do jogo na vitória ganha ao voltar, sem precisar abrir o baú. A saída do Falso Despertar e o vão do Carneiro nunca foram guardados: é preciso repetir.
- README e página do mod ainda dizem 18 conquistas: fica para os textos (tarefa 8).

## Decisões da música (tarefa 5)
- **Onde toca:** em qualquer cômodo, da base ao sótão, varanda e escada de fora incluídas. No jardim, não. O jogo reconhece a casa pela caixa de música do Quarto, então vale também para Casarões já prontos em mundos começados.
- **Volume e pausa:** o mesmo arquivo da caixinha, a 45% do volume, perto de 2 dB abaixo das outras músicas de lugar. Entre uma vez e outra há de 15 a 30 segundos de silêncio. Obedece ao controle de Música, não ao de Discos.
- **Luta:** a música do Bicho-Papão entra no lugar, também para quem ficou nos outros cômodos e não vê a barra.
- **Caixinha ou jukebox tocando na casa:** o tema para e espera, senão os dois se atropelariam.
- **Ao sair da casa**, o tema termina sozinho em vez de ser cortado.
