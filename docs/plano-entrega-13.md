# Plano: Entrega 13, o Despertador e a Torre da Alvorada

> Execução na própria sessão (superpowers:executing-plans), com um revisor independente no fim.

**Desenho:** `desenho-entrega-13.md`, aprovado pelo autor em 24/12/2026, silhueta A e torre A. **Ramo:** `entrega-13`, a partir de `entrega-12`. **Versão:** `2.0.0-alpha.4`.

**Regras gerais:** as da Entrega 12. **Parada obrigatória depois da tarefa 6**, com fotos e planta: torre em blocos lisos e luta completa com o modelo sem acabamento. As tarefas 7 a 11 só começam com o sim do autor.

## Decisões de construção

| Tema | Decisão |
|---|---|
| Planta | 47×47, com o eixo da torre na coluna 23. Escrita por `docs/ferramentas/torre.py` em três modelos: `dawn_tower/lower`, `middle` e `upper` |
| Alturas (piso) | Relojoaria 0, fundo do poço 12, ponte sob o pêndulo 20, Casa de máquinas 38, Mirante 50 |
| Raios | Relojoaria 13, poço 10, Casa de máquinas 11,5, Mirante 13,4. A arena de luta tem raio 12,5 |
| Pêndulo | Balança de leste a oeste, visto por uma vidraça alta ao sul. O caminho o cruza uma vez, numa ponte logo abaixo do peso |
| Torreão ao norte | Coluna de 7×7 colada à torre, do térreo ao mirante. Traz o último lance de escada e, no miolo, a coluna de ar. Assim o piso da arena fica inteiro |
| Elevador | Aparece quando alguém chega ao mirante pela primeira vez, e fica para todos daquela torre |
| Atalho do Sino | Sacada a leste, na altura da ponte: a coluna de ar dos Allays do jardim chega até lá |
| Terreno | A ilha e a escolha do lugar do Casarão, com medidas próprias e Pedra dos Sonhos |
| Lugar | Conjunto `dawn_tower`, de 300 blocos para fora. Evita os sete conjuntos anteriores; os pequenos e médios passam a evitá-lo |
| Dono da luta | `dawn_hub`, o centro do mostrador do piso, como a caixa de música no Quarto. Ele cria o chefe, que não é salvo no disco |
| Depois da derrota | O chefe continua ali, dormindo. Durante os 24.000 ticks os sinos não o acordam |
| Sinos e chave | Entidades próprias, sem imagem, que seguem o chefe: é o que permite saber onde o golpe ou a flecha acertou |
| Compasso | Um contador da luta. Dar Corda acelera os ataques, não o pulso, para o ritmo continuar legível |
| Toque | Conta 500 ticks do fim do anterior e espera o ataque em curso terminar |

## Tarefas

1. **Torre em volume.** Os três modelos, estrutura, ilha e conjunto. Testes em `DawnTowerGameTest`: `percurso` (jardim, Relojoaria, poço, ponte, Casa de máquinas, mirante, sacada, nos quatro giros), `nemCortadaNemSoterrada`, `distancia` (seis mundos, mediana até 700); `SpacingGameTest` com o conjunto novo.
2. **Pêndulo e elevador.** `TowerPendulum` calcula o ângulo pela hora do mundo, igual no servidor e no cliente. Testes: empurra sem ferir quem está na ponte; a coluna de ar surge na primeira chegada e leva um jogador do térreo ao mirante.
3. **Regras da luta.** `WakerRules`, sem mundo, com teste de unidade: janela do compasso (3 ticks sim, 4 não, nos dois ritmos), sequência sem repetição, dano, vida por jogador, três marcas.
4. **Chefe, Toque e despertar.** `DawnHubBlockEntity`, `Waker`, `WakerPart`. Testes: aviso no primeiro golpe e luta no segundo; um sino só não cala; os dois em 99 ticks calam e atordoam por 80; flecha vale; terceiro Toque leva à cama de origem com a mesma vida e os mesmos itens, e a próxima chegada é na Relojoaria, uma vez; dois jogadores, só um acorda e a luta segue; arena vazia por 200 ticks devolve a vida; derrota, descanso e volta.
5. **Modelo e animações básicas.** Blockbench, a partir de `conceitos/waker_a_inseto.bbmodel`.
6. **Os oito ataques e a medida.** Um arquivo por ataque e um teste por resposta (pular, sair, rebater, bater na chave, acordar). 1.000 golpes simulados sem ninguém fora da arena. `WakerFightMeasure`: dez lutas, mediana entre 2.400 e 4.200 ticks, nenhum ataque acima de 25%. **Parada.**
7. **Blocos.** Alvorada (9) e Latão (4), com receitas, saque e textos; a torre troca os blocos lisos por eles.
8. **Cômodos.** Jardim, Relojoaria, engrenagens girando, mirante; baús; Allays; relógios que voltam a andar.
9. **Acabamento do chefe.** Textura, rosto por vida, animações, olho na tela, borda pulsando, legendas, sons e música.
10. **Prêmio e mapa.** Baú por jogador, Corda, Despertador de Mesa, Pelúcia, XP, mapa no Labirinto.
11. **Prova.** Medida final, fotos, suíte inteira, servidor dedicado, revisão independente e aceite.

## Decisões tomadas na construção

- **Vida 600 e armadura 16**, em vez de 300 e 6: a luta simulada durava 35 s, e a meta é de 2 a 3,5 min.
- **Espaçamento 14, separação 6**: com 22 e 8, a mediana até a Torre era 1.194; ficou em 681, e a meta é 700.
- **Sinos à vista:** no Toque, ele se vira de frente ao agachar, e a caixa do corpo fica baixa; antes, um sino e o corpo tapavam o outro sino.
- **Elevador:** abre para todos daquela Torre depois que o primeiro chega ao mirante.
- **Dar Corda** acelera os ataques, não o compasso. Ponteiros e Badaladas saem sempre do meio do mirante.
- **Torreão** acrescentado nos fundos, para a última escada e o elevador.
- **O cuco** reaproveita o modelo do pássaro do Cuco que já existe.
- **Latão na bancada**, não na fornalha: a fornalha só recebe um ingrediente. Dois Blocos de Cobre e dois Pós de Glowstone dão dois Blocos de Latão.
- **O olho na tela** viaja num efeito curto, sem ícone, renovado pela luta: some sozinho para quem sai.
- **Relógios da Torre:** cada um olha, no cliente, se o Despertador está acordado. Os ponteiros dos quatro grandes são do Mostrador do meio, ampliados.
- **Avisos forçados:** as partículas que avisam golpes aparecem mesmo com as partículas do jogo no mínimo.
- **O prêmio** saiu da caixa de música para uma classe comum aos dois chefes (`VictoryRewards`).
- **Relva de volta:** no terreno cortado em volta da Torre, a pedra à mostra vira relva.
- **Conquistas** ficam na Entrega 17, como as do Bicho-Papão; os gatilhos já existem.

## O que o revisor deve conferir

- Sair do jogo, morrer ou trocar de dimensão durante o Toque: nenhuma marca sobra para a luta seguinte.
- Ser acordado com montaria, planando ou na coluna de ar.
- A Cama da Relojoaria quebrada antes da volta: a chegada cai no lugar de sempre.
- Reiniciar o jogo no meio da luta e no descanso.
- Chunks carregados em qualquer ordem: nem corte, nem árvore dentro da torre.
