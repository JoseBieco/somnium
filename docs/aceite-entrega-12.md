# Aceite da Entrega 12 (2.0.0-alpha.3)

24/12/2026, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.0, GeckoLib 5.6.

| Critério do desenho | Situação |
|---|---|
| Do chão, a 64 blocos, com a névoa de 96, lê-se a casa | Conferido em foto |
| Da trilha à varanda sem quebrar nem pôr bloco | Provado nos quatro giros: `ManorGameTest.percurso` |
| Nenhum trecho de parede com mais de 5×5 sem relevo; nenhum cômodo vazio | Conferido em foto, sem medida automática |
| Seis mundos: nenhum cortado, soterrado ou sobreposto | Provado: `ManorWorldsMeasure`, seis sementes, 0 vãos, 0 blocos de terreno ou árvore dentro, 0 lugares por cima, Quarto alcançado em todos |
| Distância até o mais próximo, meta de 900 | Provado: mediana de 831 blocos em seis sementes; o pior caso, 2.623 |
| Luta sem o Ursinho, mediana de 2 a 3,5 minutos | Provado com vida 440: medianas de 2.453, 2.561 e 2.500 ticks em três medidas de dez lutas, sem mortes |
| Luta com o Ursinho, só anotada | 1.960 ticks, cerca de 1 min 38 s, em dez lutas, sem mortes |
| O Ursinho não se perde nem se duplica | Provado: `PatchedBearGameTest`, 8 testes, também no Criativo |
| Mapa em metade dos baús do Quarto Trancado | 22 de 40 baús num mundo de verdade, todos marcando a casa |
| Shaders; dois computadores | **Não provado** |
| Fotos e percurso aprovados | Aprovados pelo autor |

## Vida do Bicho-Papão: de 400 para 440

Com 400, quarenta lutas sem o Ursinho deram medianas de 2.298, 2.255, 2.397 e 2.254 ticks, abaixo do mínimo de 2.400. Os 2.469 da rodada anterior vinham de só dez lutas.

## O corredor

Doze armários inquietos, dois com visita, e cinco abajures apagados. Um armário com luz de bloco 8 ou mais à frente para de se abrir. `ManorGameTest.conteudo` confere armários, baús e criaturas na casa montada; `FurnitureGameTest` confere a regra da luz. Os abajures do corredor, como os do Quarto, não se quebram.

## Revisão independente

Nada crítico. Corrigido:

| Problema | Correção | Teste |
|---|---|---|
| No Criativo, o Ursinho e o item dele se copiavam | A pilha é trocada, não gasta | `criativo`, falhou antes |
| O som do conserto apontava para um arquivo que não existe | Nome certo; a suíte agora confere todos os arquivos de som | `registroEArquivoCombinam` |
| A ilha do Casarão podia, raramente, cortar uma Cripta ou um Observatório | Distância mínima maior para esses dois e para o Mostrador. A grade passou de 28 para 24 chunks, para ele não ficar raro | Pela conta; o caso não foi reproduzido. `SpacingGameTest` e `distancia` |
| Afogar ou sufocar o prendia sentado; o item destruído levava junto o que guardava | Só um agressor o derruba; o item solta o conteúdo | `semAgressor`, falhou antes |
| Segurar o clique punha lã na mão dele, ou o soltava logo depois de pegar | Pausa de 10 ticks | `consertar`, `levar` |
| Levado e trazido de volta ao Casarão, não seguia mais ninguém; em andares diferentes, esperava parado | Volta a seguir se posto na casa; depois de 2 segundos sem caminho, vai até o amigo | Sem teste |
| Disco perdido com `block_drops` desligado; nome do móvel perdido ao quebrar; comparador na metade de cima do guarda-roupa | Como no jogo base | Sem teste |

Ficam como estão:

- Um funil em cima do guarda-roupa não o enche: os espaços são da metade de baixo.
- Num mundo já começado, um Casarão na borda do que foi explorado pode nascer cortado, como qualquer estrutura nova.
- Cair da varanda e ficar mais de 10 segundos fora do Quarto recomeça a luta.
- O tema do Casarão só toca nas Caixinhas de Música; há uma na biblioteca. A casa não o toca sozinha.

## Testes automáticos

492 GameTests e os testes de regras aprovados. Os sete testes de tela passam, em duas partes: os quatro primeiros numa rodada, os três últimos em outra.

- O teste de tela das criaturas achou o Ursinho desenhado dos dois lados, o que riscaria as peças finas. Corrigido.
- O teste da Névoa falhou uma vez porque tirou a foto antes de o terreno aparecer. O teste agora espera; a Névoa não mudou.
- `ManorClientTest` (fotos e mapa) e `ManorWorldsMeasure` rodam à parte, fora da suíte.
