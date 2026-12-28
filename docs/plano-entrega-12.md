# Plano: Entrega 12, o Casarão dos Armários

> Execução na própria sessão (superpowers:executing-plans), com um revisor independente no fim.

**Desenho:** `desenho-entrega-12.md`, aprovado pelo autor em 24/12/2026, forma A. **Ramo:** `entrega-12`, a partir de `entrega-11`. **Versão:** `2.0.0-alpha.3`.

**Regras gerais:** as da segunda rodada da Entrega 11. O Quarto (`giant_room`) não muda. **Parada obrigatória depois da tarefa 3**, com foto e planta; os cômodos só ganham detalhe com o sim do autor.

## Decisões de construção

| Tema | Decisão |
|---|---|
| Peças | Três modelos: `manor/lower` (térreo e 1º andar, 14 de altura), `manor/upper` (a ala aprovada, com a galeria) e `manor/garden`. Escritos em `docs/ferramentas/casarao.py` |
| Medidas | 48×48 na planta; piso do térreo em y 0, do 1º andar em 7, da galeria em 14 e do Quarto em 18, a partir da base |
| Ala no alto | Igual à aprovada, menos o embasamento de tijolo e as raízes, que eram do chão: viram parede de tábua |
| Subida | Hall de pé-direito duplo, escada que se divide, corredor em L, porta ao sul, escada externa até a varanda |
| Acréscimos | Cozinha a oeste do jantar e torre de escada a sudeste, que vieram do desenho da forma A |
| Sótão | Escada de mão dentro da chaminé, a partir da lareira do corredor |
| Terreno | `ManorStructure` com `ManorIslandPiece`: ilha própria, entre nove pontos vizinhos, fica no que tem a borda mais nivelada, perto do alto do relevo; na altura média ela nascia num poço. Rampa de 12 blocos na borda. Uma peça só do código limpa e aterra; os modelos vêm depois dela |
| Lugar | Conjunto `wardrobe_manor`, `radial_spread`, de 800 blocos para fora, espaçamento 24 e separação 10 (mediana medida: 831 blocos), evitando os seis conjuntos que vêm antes. Os conjuntos pequenos e médios do Pesadelo passam a evitá-lo |
| Caixa de música do jogador | `small_music_box` |

## Tarefas

1. **Volume.** Os três modelos, com cômodos marcados por volumes simples. Teste: `ManorGameTest.percurso` anda da trilha até a varanda e à porta do Quarto sem quebrar nem pôr bloco; outro sobe ao sótão.
2. **Mundo.** Estrutura, ilha, conjunto. Testes: nos quatro giros, nada cortado; soterrada em terra, o interior fica livre; `SpacingGameTest` com o conjunto novo; 6 mundos sem sobrepor; mediana da distância até o mais próximo.
3. **Parada.** Foto de fora a 64 blocos com a névoa, foto de perto e planta dos andares.
4. **Blocos e móveis.** Papel rasgado, piso xadrez, azulejo, quadro; guarda-roupa, criado-mudo, `small_music_box`. Receitas, saque, textos. Teste de cada móvel: guarda, solta ao quebrar, sobrevive a reinício.
5. **Cômodos.** Acabamento de cada um pela lista 2.4. Baús e criaturas. O corredor que ensina a luz.
6. **Ursinho.** Modelo e animações no Blockbench; seguir, acender, apontar, cobrir os olhos, virar bloco. Testes de cada um e de reinício.
7. **Mapa e música.** Mapa no Quarto Trancado; tema da casa.
8. **Medida e prova.** Dez lutas sem e com o Ursinho; fotos; suíte inteira; revisão independente; aceite.

## O que o revisor deve conferir

- Chunks carregados em qualquer ordem: nem corte, nem árvore dentro da casa.
- A caixa de música funciona com o Quarto a 18 blocos do chão, nos quatro giros.
- Cair da varanda ou da galeria durante a luta: a luta termina ou espera, sem prender ninguém.
- Mundos já começados: nada muda no que existe.
- Dois jogadores e o mesmo Ursinho.
