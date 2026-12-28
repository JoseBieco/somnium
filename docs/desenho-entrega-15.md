# Entrega 15: o Diário de Sonhos (desenho)

Aprovado pelo autor em 25/12/2026, com o estilo A. Recorte de `somnium-2.0-especificacao.md` (seção 6). Onde divergirem, vale este. Versão: `2.0.0-alpha.6`.

**Por quê:** o mod tem 14 criaturas, 17 lugares e três chefes, e quase nada dentro do jogo os explica. O Toque do Despertador mostrou isso: a regra estava certa e, mesmo assim, foi preciso perguntar. O Diário conta o que você já descobriu, sem estragar o que falta.

**Seria fracasso:** parecer a tela de outro jogo; entregar a resposta antes da descoberta; virar leitura obrigatória; texto pequeno ou cortado.

## 1. O livro

Folha: `conceitos/diario-estilos.png`, no tamanho real da tela, 320×240. A letra das imagens é só para dar a ideia: no jogo, o texto usa a fonte do Minecraft, que respeita o idioma e o tamanho que cada um escolheu.

| Estilo | A favor | Contra |
|---|---|---|
| **A. O caderno costurado** (recomendado) | Parece de alguém: costura, fita adesiva, mancha de xícara. As abas coloridas se distinguem de longe. Papel claro, o mais legível | Lembra menos o céu do Plano |
| B. O livro-relógio | Combina com a Torre e a arena | Frio, de máquina. As quatro abas têm a mesma cor |
| C. As páginas da noite | O mais bonito à primeira vista | Texto claro no escuro cansa, e criaturas escuras somem na página |

## 2. O que há dentro

| Aba | Conteúdo |
|---|---|
| **Criaturas** | As 14 do mod, amigáveis e hostis, com o modelo girando com o mouse |
| **Lugares** | Os 17, com um desenho cada |
| **Chefes** | Bicho-Papão, Despertador e Tecelão. A regra da luta aparece aos poucos |
| **Pistas** | O próximo passo, em uma frase, e as páginas soltas que você achou |

**Cada página tem três estados:**

| Estado | O que mostra | Como se chega |
|---|---|---|
| Desconhecida | Silhueta e "?" | – |
| Vista | O desenho e uma frase de quem escreveu | Olhar a criatura por 1 segundo a até 24 blocos, ou entrar no lugar |
| Estudada | Vida, golpe, o que deixa e uma dica | Derrotar; nas amigáveis, interagir. Nos lugares, abrir o baú |

**Chefes, em quatro passos:** ver; lutar uma vez; perder ou fugir revela a primeira dica; vencer revela tudo. Quem perde sempre leva alguma coisa. *(novo: a especificação não dizia como "aos poucos")*

**Um sinal discreto:** ao ganhar uma página, um risco de lápis e "Nova página no Diário" acima da barra de itens, só para quem tem o Diário. Ele abre direto na página mais nova. *(novo)*

## 3. Quem escreveu

Oito **páginas soltas**, em baús de lugares diferentes, em qualquer ordem. Contam a história de quem esteve no Plano antes:

1. Alguém que consertava relógios parou de dormir para terminar uma encomenda.
2. Na terceira noite, acordou num campo de lavanda e achou bonito.
3. Passou a voltar de propósito. Desenhava tudo.
4. Deu nome aos carneiros. Um deles nunca piscava.
5. Ouviu alguém no armário e riu. Depois não riu mais.
6. O despertador tentou avisar, e foi desligado.
7. No fundo do Abismo, algo tecia. Os fios eram horas que ninguém dormiu.
8. *A última:* o Tecelão tece porque alguém pediu mais tempo. Foi quem escreveu.

A ideia se liga ao que já existe: a Oficina do Relojoeiro, o Despertador que só quer acordar você, e a Ampulheta quebrada no altar. **Diga se a história agrada:** é a parte mais difícil de mudar depois.

## 4. Como se consegue

- **Receita:** Livro, Lavanda Espectral e Pena-de-sono.
- **Pronto:** 35% de chance no barril da Cama Esquecida.
- O progresso é do jogador, não do livro. Perder o Diário não apaga nada.
- **Mundos já começados:** criaturas que você já derrotou aparecem como estudadas.

## 5. Cuidados da tela

- Cabe em 320×240, a menor área que o jogo garante.
- Dá para usar só com o teclado, e o Narrador lê título, estado e texto.
- A página vira em 6 ticks. Quem desliga os efeitos de distorção não vê a virada.
- Português e inglês conferidos por teste: nenhum texto passa da área da página.
- Não pausa o jogo em servidor.

## 6. Paradas para você ver

1. **Volume:** o livro abrindo no jogo, com as quatro abas e três páginas prontas de ponta a ponta: a Sentinela, a Torre e o Despertador. É onde se decide se ele é gostoso de folhear.
2. **Prova:** tudo escrito e desenhado, e a sua leitura.

## 7. Pronta quando

- [ ] Perder o livro e fazer outro mantém tudo.
- [ ] Dois jogadores têm progressos separados.
- [ ] Mundo da 1.1: criaturas já derrotadas aparecem como estudadas.
- [ ] Nenhuma página mostra uma informação antes do estado que a libera.
- [ ] Abrir a tela com tudo descoberto não derruba os quadros por segundo em mais de 10%.
- [ ] Todos os textos cabem, nos dois idiomas.
- [ ] Servidor dedicado, sem pacote próprio, como o protótipo P6 provou.
- [ ] Revisão independente.

## 8. Fora desta entrega

O Falso Despertar e a página dele (Entrega 16) e as conquistas, como "Querido Diário" (17).
