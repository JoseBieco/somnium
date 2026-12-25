# Plano: Entrega 14, o Carneiro montado, a Coruja e as pelúcias

> Execução na própria sessão (superpowers:executing-plans), com um revisor independente no fim.

**Desenho:** `desenho-entrega-14.md`, aprovado em 25/12/2026, Coruja A. **Ramo:** `entrega-14`, a partir de `entrega-13`. **Versão:** `2.0.0-alpha.5`.

**Regras gerais:** as da Entrega 13. **Parada obrigatória depois da tarefa 5**: o Carneiro montável, para o autor sentir o movimento. As tarefas 6 a 9 só começam com o sim dele.

## Decisões de construção

| Tema | Decisão |
|---|---|
| Quem move | O cliente de quem monta, como no cavalo do jogo; o servidor confere. Sem pacote próprio |
| Sela | Item com o espaço de sela do jogo: aparece, cai na morte e se tira com a tesoura, depois da lã |
| Pulo | A barra de carga do cavalo. No ar, segurar o pulo plana |
| Velocidade | 0,165 no chão, cerca de 7 blocos por segundo; no ar, até 0,35 bloco por tick |
| Planar | Desce 0,08 bloco por tick, não 0,12: com 0,12, um vão de 12 blocos ficaria no limite |
| Volta em névoa | O servidor guarda o último chão firme sob os dois. Abaixo de Y 60, volta para lá; 1.200 ticks de espera |
| Vida | 20 é o valor de base do atributo, gravado com ele |
| Sem dono | Nada muda: dano de queda, sumiço em névoa e passeio como na 1.1 |

## Decisões tomadas na construção

- **A vida ao reabrir:** gravar e ler está certo, em duas reaberturas e com alguém montado. Os 6 pontos da Entrega 10 foram dano sofrido naquele teste; a origem não foi achada.
- **Pulo cheio:** carregado o bastante, segurar mais não tira força. No cavalo do jogo, tira, e um terço da altura se perderia.
- **No ar** ele mantém a velocidade do chão: com o arrasto do jogo, caía a 3 blocos do outro lado.
- **Volta em névoa no tick**, não na inteligência: o jogo a desliga enquanto alguém conduz.
- **Tesoura:** primeiro a lã, depois a sela.
- **Ombro:** a Coruja usa a guarda do jogo, a mesma do papagaio, que já resolve sair, morrer e viajar. Só o desenho e o aviso ao cliente são do mod.
- **Coruja não cai do ombro** em quedas, como o papagaio cairia: entre ilhas, ela nunca vigiaria. Sai na água, ao dormir ou quando se agacha e pula em chão firme. Com as Asas vestidas o gesto não vale: é o mesmo da decolagem.
- **Coruja vai à Superfície** no ombro: o ombro acompanha o jogador, e é assim que ela chega ao poleiro de casa.
- **Halo dos sinos** nas peças que já seguiam cada sino, e não na textura: os dois sinos dividem a mesma pintura.
- **Pelúcia do Tecelão** contada por jogador, para quem já o venceu ganhar na próxima.

## Tarefas

1. **A vida ao reabrir.** `RamReopenMeasure`: mundo de verdade, fechado e reaberto duas vezes. Feito: 8 de 8 em todos. Repetir com dono, sela e jogador montado.
2. **Amizade e sela.** `RamRidingGameTest`: Lavanda Gigante, 20 de vida, sela só em quem tem dono, tosquia e depois sela, ficar e passear, queda sem dano, montado não some em névoa.
3. **Volta em névoa e Sino.** Com espera, sem pôr ninguém dentro de bloco; o Sino chama só o do próprio jogador.
4. **Movimento.** Testes de tela com um jogador de verdade: 20 vãos de 12 blocos, velocidade, altura do pulo; servidor dedicado com 150 ms de atraso.
5. **Modelo.** Sela com franja no Blockbench, galope e planar. **Parada.**
6. **Coruja.** Modelo A, galhos, barulho, pena, amizade, ombro e vigia; limite de criaturas medido.
7. **Pelúcias.** Quatro blocos, sons ao toque em todas, receitas e prêmio do Tecelão.
8. **Toque explicado.** Aviso no primeiro Toque de cada luta; brilho no sino que falta.
9. **Prova.** Suíte, fotos, revisão independente e aceite.
