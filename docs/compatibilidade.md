# Compatibilidade e desempenho

As medidas da 2.0 são de 26/12/2026, com o jar de produção; as da 1.0, de 23/12/2026, ficam abaixo. A de cinco jogadores da 1.1 está em `aceite-entrega-10.md`.

## 2.0

**Outros mods.** Servidor dedicado e um cliente com Sodium 0.9.4, Iris 1.12.5 com o Complementary Reimagined r5.10.1, JEI 32.5.0.18 e MezzConfig 0.7.6, todos juntos. O mod abriu sem erro. Os três chefes, os lugares novos e os companheiros aparecem com o shader. O JEI mostra as 85 receitas de bancada e as 11 de ferraria. Com o shader, o Hall e o corredor do Casarão ficam bem mais escuros. Xaero's Minimap e Mod Menu não foram testados de novo.

**Desempenho.** Servidor dedicado, cinco jogadores simulados: um lutando com o Despertador, um com o Bicho-Papão, um na Clareira falsa e dois andando. Em 70 segundos, 20,0 TPS em média e 19,9 na pior janela de 5 segundos; 19,6 ms por tick em média, 32,3 no p95 e 46,3 no pior. O limite é 50 ms. O custo de rede com cinco pessoas não foi medido.

**Mundo da 1.1.** Um mundo criado com o jar da 1.1.0, com um lugar de cada tipo, 112 itens, 59 blocos e 12 criaturas, abre na 2.0 sem perder nada.

**Tamanho do jar.** 7,8 MB na 1.1.0 e 14,7 MB na 2.0.0.

## Cinco jogadores (1.0)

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
- **Quem saiu dentro do Plano aparece na Superfície nas mesmas coordenadas.** Pode ser no ar, dentro de pedra ou abaixo do mundo. Volte à Superfície pelo portal antes de remover o mod.
- Faça uma cópia do mundo antes. Salvar sem o mod apaga de vez o que era dele.

## Outros mods (1.0)

Testado em 23/12/2026 num servidor dedicado, com cada mod sozinho e com todos juntos. Em cada rodada: a Névoa por fora e por dentro, os olhos dos mobs no escuro, o contorno da Lucidez, a fase 3 do Tecelão, a bancada e a lista de mods. Nenhuma rodada caiu nem registrou erro do Somnium.

| Mod | Versão | Resultado |
|---|---|---|
| Sodium | 0.9.4 | Funciona. Dentro da Névoa tudo aparecia nítido: o Sodium copiava a neblina antes de o Somnium fechá-la. Corrigido |
| Iris, sem shader | 1.12.5 | Funciona |
| Iris com Complementary Reimagined | r5.10.1 | Funciona, menos a neblina de dentro da Névoa. Os olhos dos mobs não acendiam: o Iris não desenha o tipo de brilho da GeckoLib. Corrigido, usando o dos olhos do Enderman |
| Xaero's Minimap | 26.6.4 | Funciona. O mapa mostra o Plano e os mobs |
| Mod Menu | 22.0.0-rc.3, com Text Placeholder API 3.3.0 | Funciona. Mostra o ícone do mod |
| JEI | 32.5.0.18, com MezzConfig 0.7.6 | Funciona. Mostra as 28 receitas de bancada, as 7 de ferraria e os itens do mod. Testado com o JEI no cliente e no servidor |

**Limite com shader:** o pacote desenha a própria neblina e ignora a do jogo. Quem entra na Névoa Solidificada enxerga através dela. Outros pacotes podem se comportar de outro jeito.
