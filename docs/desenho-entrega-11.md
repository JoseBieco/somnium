# Entrega 11: fatia pronta (desenho)

Aprovado em 24/12/2026, com o conceito A. Recorte de `somnium-2.0-especificacao.md` (seções 2, 3, 12 e 13). Onde divergirem, vale este. Versão: `2.0.0-alpha.1`.

**Por quê:** descobrir cedo se a qualidade pedida é alcançável e quanto custa cada peça, com um só quarto e um só chefe, antes de produzir dois castelos.

**Entra:** os protótipos P6 a P9; o Quarto Gigante; o Bicho-Papão completo, com luta, animações, sons e música.

**Antecipado da Entrega 12:** cinco blocos do Casarão, os que o quarto usa.

**Não entra:** o resto do casarão, o Ursinho, recompensas, mapa e a geração no mundo (Entrega 12). Nesta versão, chega-se ao quarto por comando.

**Seria fracasso:** a luta funcionar e o jogador não perceber que a luz é a chave; o quarto parecer um salão com móveis, e não um quarto de criança gigante.

## Conceito do Bicho-Papão (etapa A)

Folha: `conceitos/bicho-papao-silhuetas.png`. Modelos em volume: `conceitos/bogeyman_*.bbmodel`.

| Conceito | Ideia | A favor | Contra |
|---|---|---|---|
| **A. O Cabide** (recomendado) | Os ombros são um cabide gigante, com o gancho acima da cabeça | Dentro do armário, é só um casaco pendurado. O gancho não se confunde com outra criatura | É o mais estreito: pesa menos em cena |
| **B. O Monte** | Montanha de roupa apoiada nos punhos | O mais ameaçador e pesado | Tem cerca de 5 blocos de largura: não cabe num armário. De longe, lembra um gorila |
| **C. A Interrogação** | Coluna em arco, cabeça pendurada na frente, cobertor arrastando | A mais estranha, ótima de lado | De frente, perde força. Comprida: vira mal perto de móveis |

**Escolhido: A, o Cabide**, em 24/12/2026. Folha de frente, lado e costas, com a paleta: `conceitos/bicho-papao-conceito.png`. A etapa B só começa depois do seu sim a ela.

## O que muda em relação à especificação

| Ponto | Decisão | Motivo |
|---|---|---|
| Luzes do jogador | Ao dar corda na caixa, **toda luz posta por jogador no quarto cai como item** (lava só apaga). Durante a luta, o Sopro derruba qualquer uma a até 6 blocos, não só tochas | Pela regra escrita, 16 tochas iluminam 100% do quarto antes da luta, e lanternas nunca se apagariam. A mecânica sumiria |
| Altura da luz dos abajures | A luz sai a no máximo 1 bloco do chão, mesmo com o abajur alto | Com os 6 acesos, 60% do piso fica em luz 8 ou mais. Com a lâmpada a 3 blocos, só 34% |
| Marco do Casarão na névoa (P8) | O plano B passa a ser névoa mais leve ou uma distância menor, não um marco mais alto | A névoa da Floresta fecha a 72 blocos e conta pela distância: a 64, encobre 88% de tudo, janelas acesas inclusive. Altura não ajuda |

Contas de luz: piso vazio de 27×27, sem a sombra da cama e dos armários. Os valores reais serão medidos em jogo.

Com 2 abajures apagados pelo Sopro, a parte iluminada cai de 60% para cerca de 40%.

## Protótipos

| # | O que se mostra | Quem decide |
|---|---|---|
| P6 | Estatísticas próprias do mod, uma por lugar, chegando ao cliente sem pacote de rede | Teste |
| P7 | Carneiro montado cruzando 12 blocos com 150 ms de atraso | Teste |
| P8 | Fachada em volume a 64 e a 48 blocos, com a névoa atual e com uma mais leve | **Você**, por foto |
| P9 | Mostrador e quadro em 3×3 sem emendas | Foto |

Protótipo é descartável: prova a dúvida e não vira código do mod.

## A luta

Números, ataques e ritmo da seção 3.3, sem outra mudança. A caixa de música é a dona da luta, como o altar é a do Tecelão: o chefe não é salvo e renasce dela, e por isso reiniciar o servidor não o duplica.

## Abordagens

1. **Quarto como modelo pronto e luta com código próprio** (escolhida). O quarto cabe em um modelo só (27×27×14), e a parte do altar que valeria dividir, a recompensa, só entra na Entrega 12.
2. Primeiro uma base comum para chefes, com o Tecelão migrado para ela. Mexe numa luta já medida e aprovada, sem ganho agora.
3. Construir o casarão inteiro em volume e detalhar depois. Adia a resposta sobre qualidade, que é o motivo desta entrega.

## Pronta quando

- [ ] Critérios 3.5, menos recompensas; o de três pessoas fica com você.
- [ ] Lista 2.3 no chefe e 2.4 no que vale para um quarto.
- [ ] Você aprova as fotos (longe, perto, de dentro, no escuro, com e sem shader) e a luta.
- [ ] Registrado quanto custou cada peça.

## Livre para quem implementa

A forma dos móveis, os detalhes do modelo escolhido, os sons, a melodia da caixinha e a ordem dos ataques.

## Ajuste medido

Com 180 de vida e armadura 4, dez lutas automáticas deram mediana de 958 ticks (48 s). Com **400 de vida e armadura 10**, 2.471 ticks (cerca de 2 min), dentro da meta de 2.400 a 4.200. Nenhum outro número mudou.
