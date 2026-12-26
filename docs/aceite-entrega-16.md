# Aceite da Entrega 16 (2.0.0-alpha.7)

25/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

| Critério do desenho | Situação |
|---|---|
| O arco falso nunca muda o destino de volta nem a última Cama | Provado: `travessia` |
| Vagalumes não guiam até ela | Provado: `osSinaisDaIlha` |
| Dois jogadores no mesmo quarto veem os mesmos erros | Por construção: o erro é um estado do bloco, igual para todos. Não foi jogado a dois |
| Sair do jogo dentro de um quarto e voltar: continua lá, com saída possível | Gravar e ler provado (`tempoEReinicio`); a escada aberta a quem volta, também (`escadaNaoSepulta`). Sair e entrar de verdade não foi testado |
| Os nove erros se distinguem em foto, sem zoom | `conceitos/falso-despertar-pronto.png` mostra os nove. Aprovado pelo autor |
| Do arco à saída sem quebrar nem pôr bloco | Provado nos quatro giros: `percurso` |
| A Clareira verdadeira, a página e o caminho continuam iguais | Os testes dela passam sem mudança |
| Prêmio, uma vez por jogador em cada Clareira falsa | Provado com dois jogadores simulados: `premio` |
| Distância | Em seis mundos, a mais próxima do centro: 1.102 a 1.466 blocos |
| Tempo de geração | 50 a 212 ms para os 36 chunks da ilha, e 576 ms na primeira vez |
| Revisão independente | Feita, abaixo |
| Shaders; dois computadores | **Não provado** |
| Partida aprovada | Aprovada pelo autor em 25/12/2026 |

## Revisão independente

Nenhum ponto crítico. Corrigido:

| Problema | Correção | Teste |
|---|---|---|
| Ao reiniciar os quartos, o gramado fechava sobre quem estava na escada | Com alguém no corredor ou na escada, a saída fica aberta | `escadaNaoSepulta`, falhou antes |
| Na escada, o jogador contava como dentro do terceiro quarto, e o tempo da porta corria (achado ao corrigir o anterior) | A escada não é quarto | O mesmo |
| Segurar o botão desfazia o conserto ou expulsava pela cama | Toques a menos de 6 ticks do anterior não contam | `botaoPreso`, falhou antes |
| Redstone ou a falta do chão abriam a última porta, e com ela o prêmio | A porta ignora os dois | `quartoFirme`, falhou antes |
| Um balde apagava os objetos | Não são substituíveis por líquido | `quartoFirme`; a parte do balde não foi vista falhar |
| Um bloco posto no ponto de chegada sufocava quem caísse pelo arco | Chega ao lado; sem lugar, abre espaço | `chegadaSegura`, falhou antes |
| Quem deita numa Cama ao lado do arco podia chegar dentro da película | Marca do jogo que impede | Sem teste |
| A música que já tocava continuava na ilha | Para ao entrar no silêncio | Sem teste |
| Espectador acionava o arco falso | Ignorado | Sem teste |
| O Carneiro parado, depois de manso, nunca andava | Volta a se mexer ao ganhar confiança | Sem teste |
| A última página do Diário mudava de lugar em mundos anteriores | A página nova foi para o fim da lista | Sem teste |

Achado pelo autor ao jogar: o efeito escondido do silêncio aparecia no inventário, com a textura faltando. Ele não aparece mais ali; os outros efeitos, sim. Conferido em foto por `FalseClearingClientTest`.

Ficam como estão:

- Entrar de novo logo depois de sair pelo arco do fim pode encontrar os quartos ainda resolvidos.
- Se o servidor fechar no meio de um piscar, a luz do quarto pode ficar apagada até o reinício.
- A primeira queda conta como duas visitas na legenda do Diário.
- Quem sai do jogo no corredor sem abrir o baú pode achar a porta fechada ao voltar e ter de resolver os quartos outra vez para receber o prêmio.

## Testes automáticos

573 GameTests, `FalseClearingClientTest` e `JournalClientTest` aprovados. Os dois de tela rodaram antes de uma última mudança que só tocou nos testes.

Três testes antigos falhavam às vezes com a suíte cheia: `paradoAindaDaLa` (Carneiro), `soDesceNoChao` (Coruja) e `abajurDeCabeceira`. No da Coruja a causa foi vista: um Phantom Abissal nasceu por acaso e feriu o jogador do teste. Os outros dois têm sintomas compatíveis, mas a causa não foi vista neles. Hostis já não nascem sozinhos nas arenas de teste, e a suíte passou inteira uma vez depois disso.
