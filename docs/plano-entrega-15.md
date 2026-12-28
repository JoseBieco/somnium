# Plano: Entrega 15, o Diário de Sonhos

> Execução na própria sessão (superpowers:executing-plans), com um revisor independente no fim.

**Desenho:** `desenho-entrega-15.md`, aprovado em 25/12/2026, estilo A. **Ramo:** `entrega-15`, a partir de `entrega-14`. **Versão:** `2.0.0-alpha.6`.

**Regras gerais:** as da Entrega 14. **Parada obrigatória depois da tarefa 5**: o livro no jogo com a Sentinela, a Torre e o Despertador completos. As tarefas 6 a 9 só começam com o sim do autor.

## Decisões de construção

| Tema | Decisão |
|---|---|
| Onde fica o progresso | Estatísticas do jogo, com um **tipo próprio** (`somnium:journal`). No tipo comum, a tela de Estatísticas listaria todas as páginas e entregaria os nomes |
| Chaves | `<página>/seen`, `/studied`, `/fought`, `/lost`, e `latest` para abrir na página mais nova |
| Hostis | Estudada também vale pelas mortes que o jogo já conta: é o que cobre mundos da 1.1 |
| Amigáveis | Qualquer toque estuda |
| Vista | A cada 10 ticks, a criatura mais perto do centro da mira, a até 24 blocos e sem bloco no caminho. Duas conferências depois da primeira, com a mesma, contam |
| Disfarces | Quem está escondido não é visto: Sentinela em disfarce, Olho fechado, Rastejante camuflado, Insone não revelado, invisíveis. O Diário não pode estragar o susto |
| Lugares | Pela estrutura do jogo sob os pés; a Clareira, pela distância. Estudado ao abrir um recipiente do lugar. Clareira e Mostrador não têm baú: entrar basta |
| Chefes | Os três altares avisam: lutou, perdeu, venceu. As vitórias já guardadas entram ao abrir o livro |
| Números | Lidos dos atributos da criatura, não escritos à mão |
| Abrir a tela | Um gancho que só o cliente preenche. O cliente pede as estatísticas ao abrir |
| Desenhos dos lugares | Fotos do jogo reduzidas e passadas a tinta sépia pelo gerador `diario.py` |

## Tarefas

1. **Progresso.** `JournalGameTest`: olhar conta depois de 20 ticks, atrás de parede não, disfarçada não; matar estuda; tocar estuda amigável; entrar e abrir baú num lugar; chefes em quatro passos; dois jogadores separados; vitória antiga entra ao abrir.
2. **Livro.** Item, receita, 35% no barril da Cama Esquecida, aviso só para quem o carrega.
3. **Tela.** Quatro abas, setas, teclado, Narrador, virada de 6 ticks.
4. **Três páginas completas:** Sentinela, Torre e Despertador, nos dois idiomas.
5. **Prova em jogo:** `JournalClientTest`, com fotos, teclado, texto dentro da página nos dois idiomas e nada revelado antes da hora. **Parada.**
6. As outras 31 páginas, com os desenhos dos lugares.
7. As oito páginas soltas e a aba Pistas inteira.
8. Medida de quadros por segundo e mundo da 1.1.
9. Suíte, revisão independente, aceite.

## Foco da revisão

- Página que revela nome, número ou dica antes da hora, também pelo Narrador.
- Custo da conferência do olhar com muitos jogadores.
- Estatística nova em mundo antigo, e mundo novo aberto sem o mod.
- Tela em janela pequena e em idioma sem tradução.
- Progresso contado para espectador ou no Criativo.
