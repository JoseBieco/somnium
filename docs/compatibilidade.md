# Compatibilidade e desempenho

Medido em 2026-12-23, na branch da Entrega 6, com o jar de produção.

## Cinco jogadores

Servidor dedicado com 1,3 GB, dois clientes reais e três jogadores simulados, cada um numa região: arena com o Tecelão na fase 3, Floresta da Paralisia, Bosque de Nuvens, Campos de Lavanda e Abismo.

| | TPS médio | Pior janela | Tempo por tick |
|---|---|---|---|
| 2 jogadores | 20,0 | n/a | 4,5 ms |
| 5 jogadores, fase 3 o tempo todo, 70 s | 20,0 | 20,0 | 7,0 ms na pior média |
| 5 jogadores, 120 s (chefe só no início) | 20,0 | 20,0 | 8,2 ms na pior média |

O limite para manter 20 TPS é 50 ms. Os simulados carregam área e criaturas, mas não gastam rede: o custo de rede com cinco pessoas não foi medido.

## Tirar o mod de um mundo

Testado numa **cópia**: servidor sem o Somnium, jogador que tinha saído do jogo dentro do Plano.

- O mundo abre, o jogador entra e as regras do jogo continuam como estavam.
- Somem os itens e blocos do mod, as conquistas dele e as estatísticas que citam criaturas dele. Itens comuns ficam.
- **Quem saiu dentro do Plano aparece na Superfície nas mesmas coordenadas.** Pode ser no ar, dentro de pedra ou abaixo do mundo. Volte à Superfície pelo portal e guarde os itens antes de remover o mod.
- Faça uma cópia do mundo antes. Salvar sem o mod apaga de vez o que era dele.

## Outros mods

Ainda não testado. Previstos: Sodium, Iris, JEI, Xaero's Minimap e Mod Menu.
