# Entrega 14: o Carneiro montado, a Coruja e as pelúcias (desenho)

Aprovado pelo autor em 25/12/2026, com a Coruja A. Recorte de `somnium-2.0-especificacao.md` (seções 7, 8.2 e 9.3). Onde divergirem, vale este. Versão: `2.0.0-alpha.5`.

**Por quê:** o Sonho tem chefe e torre, mas atravessá-lo ainda é a pé. O Carneiro montado dá um jeito próprio de cruzar as ilhas, e a Coruja dá vida aos galhos do Bosque.

**Seria fracasso:** a montaria tremer com atraso de rede; perder o Carneiro, ou os itens, por um pulo mal calculado; a Coruja ser só enfeite.

## 1. Montar o Carneiro

**Antes de tudo, um defeito.** Na Entrega 10, um Carneiro voltou com 2 de vida em vez de 8 ao reabrir o mundo. A causa precisa ser achada e corrigida primeiro: com montaria, seria a morte silenciosa do animal do jogador.

### Amizade
- Oferecer **Lavanda Gigante** a um adulto: 1 chance em 3 de ganhar a confiança. Ele passa a ter dono e 20 de vida.
- **Sela de Nuvem** (`conceitos/sela-de-nuvem.png`): 3 Lãs Oníricas, 2 Barbantes, 1 Nuvem Densa. A franja balança no galope.
- Agachar e tocar: fica ou volta a passear. Continua dando lã.
- **O Sino de Mão chama** o seu Carneiro a até 64 blocos. *(novo: sem isso, ele se perde na primeira ilha em que você descer)*
- O Carneiro Insone aceita a Lavanda, espera você montar e se revela.

### Em movimento

| | Valor |
|---|---|
| Velocidade | Cerca de 7 blocos por segundo; o jogador correndo faz 5,6 |
| Pulo com carga | Até 2,5 blocos |
| Planar | Segurar o pulo no ar, por até 3 segundos |
| Vão que vence | Pelo menos 12 blocos, entre ilhas da mesma altura |
| Queda | Nem ele nem você se ferem |

- **Volta em névoa:** ao cair abaixo das ilhas, os dois reaparecem no último chão firme. Uma vez por minuto.
- **Montado, não se dissolve** ao ser atacado: isso jogaria você no vazio.
- Não sobe além do pulo, não entra em construções estreitas e não sai do Plano. O Manto e as Asas continuam tendo a vez deles.

## 2. A Coruja-Travesseiro

Folha: `conceitos/coruja-silhuetas.png`. As três foram modeladas no Blockbench.

| Silhueta | A favor | Contra |
|---|---|---|
| **A. O Travesseiro** (recomendada) | As pontas do travesseiro são as orelhas e a barra da fronha: as duas ideias numa forma só. Cabe no ombro | A mais simples das três |
| B. O Rolo | Diferente de tudo no mod; deitada no galho, parece um pão | Larga demais para o ombro. Voando, perde a graça |
| C. O Edredom | A mais colorida | Lê-se mais como manta que como coruja, e lembra a cama do Quarto |

- Dorme nos galhos do Bosque. Barulho a até 8 blocos a acorda, e ela troca de galho.
- Solta uma **Pena-de-sono** a cada 5 a 10 minutos.
- Com **Frutas Brilhantes**, vira amiga: pousa no seu ombro, ou fica no poleiro onde você a deixar.
- **No ombro, ela vigia:** pia e vira a cabeça quando um hostil do mod chega a até 12 blocos, mesmo escondido. *(novo: a especificação não dava função a ela depois da amizade)*
- 10 de vida. Nunca vira hostil, e a morte dela dá só uma pena.

## 3. Pelúcias

| Pelúcia | Origem | Detalhe |
|---|---|---|
| Carneiro de Névoa | Bancada: 2 Lãs Oníricas, 1 Pena-de-sono, 1 Lavanda Espectral | Pisca |
| Sentinela | Bancada: 2 Lãs Oníricas, 1 Pena-de-sono, 1 Essência de Vigília | Cobre o rosto quando alguém a olha |
| Coruja | Bancada: 2 Lãs Oníricas, 1 Pena-de-sono, 1 Fruta Brilhante | Abre um olho ao toque |
| Tecelão | Do próprio chefe: 100% na próxima vitória, 25% depois | Os fios brilham no escuro |

Todas fazem um som ao toque, também as do Bicho-Papão e do Despertador, que hoje são mudas.

## 4. Ajuste no Despertador

O Toque precisa se explicar sozinho:

- No primeiro Toque de cada luta, um aviso na tela: "Acerte os dois sinos!".
- O sino que ainda falta calar brilha.

## 5. Paradas para você ver

1. **Montaria:** o Carneiro com a sela, já andando, pulando e planando, para você sentir o movimento. É o que mais depende da sua mão. A Coruja e as pelúcias só começam depois do seu sim.
2. **Prova:** fotos finais e a sua partida.

## 6. Pronta quando

- [ ] A vida do Carneiro é a mesma depois de fechar e abrir o mundo.
- [ ] Vence um vão de 12 blocos em 20 de 20 tentativas.
- [ ] Servidor dedicado com 150 ms de atraso: sem tremer nem puxar de volta.
- [ ] A volta em névoa nunca põe ninguém dentro de bloco.
- [ ] Sair do jogo montado e voltar: os dois vivos, no mesmo lugar.
- [ ] Carneiros sem dono se comportam como antes.
- [ ] A Coruja não empurra Allays nem Vagalumes para fora do limite de criaturas, medido como na Entrega 8.
- [ ] Coruja no ombro: sair do jogo, morrer e trocar de dimensão não a duplicam nem a perdem.
- [ ] Revisão independente.

**Se o planar tremer com atraso:** planar mais curto e pulo mais alto, com o mesmo vão de 12 blocos.

## 7. Fora desta entrega

O Diário, que usa a Pena-de-sono (Entrega 15), e as conquistas (17).
