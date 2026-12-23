# Somnium: especificação do mod

Versão 1.11 do documento, 23/12/2026. As versões 1.1 a 1.4 ajustam pontos técnicos encontrados ao planejar as entregas. A 1.5 registra a revisão de arte: seção 4.5 e blocos marcados "arte". A 1.6 completa a seção 10 e a 11.1 com o que se mediu ao planejar a Entrega 4. A 1.7 completa a seção 11 ao planejar a Entrega 5: dano em voo, trava de fase e recompensa guardada no altar. A 1.8 troca números da 11.3 pelo que a luta medida pediu. A 1.9 completa as seções 3.1, 3.4, 12 e 14 ao planejar a Entrega 6. A 1.10 registra o que mudou depois das primeiras partidas do autor: Asas, tema do Sonho, conquista do Cristal e pose da Sentinela. A 1.11 detalha a caça da Sentinela. A 1.3 vem da revisão das Entregas 2 a 6 contra o código da 26.4.1; a lista do que mudou está no fim do roteiro. Substitui `plano-inicial.txt` como referência. Onde os dois divergirem, vale este.

**Como ler.** 🔷 marca o que não estava no plano inicial, ou estava em conflito, e foi decidido ao escrever esta especificação. A seção 16 reúne as principais decisões para revisão. O resto vem do plano inicial. Tempos em ticks: 20 ticks = 1 segundo. Dano e vida em HP: 2 HP = 1 coração. Valores de dano valem para a dificuldade Normal.

---

## 1. Visão geral

Somnium adiciona o **Plano da Insônia**, uma dimensão persistente de ilhas flutuantes. O jogador entra ficando noites sem dormir. O centro é Sonho: calmo, com recursos básicos e mobilidade. As bordas são Pesadelo: perigosas, com minério raro, dungeons e o chefe, o **Tecelão de Pesadelos**.

**Ciclo do jogador**

1. Passa 3 noites sem dormir, dorme segurando um Relógio e chega ao centro da dimensão.
2. Coleta Madeira e Lã Oníricas e constrói a Cama do Pesadelo, que vira o atalho permanente.
3. Explora o Sonho e acha, na fronteira, o mapa da arena.
4. Entra no Pesadelo, coleta Cristal e Essência de Vigília e forja o equipamento.
5. Consegue Areia do Tempo e Membrana Estelar e monta a Ampulheta Onírica.
6. Quebra a Ampulheta no altar, enfrenta o Tecelão e leva o Fuso.
7. Usa o Fuso no Relógio Astral ou nas Asas do Crepúsculo e repete a luta para obter o outro.

**Objetivos**

- Sonho e Pesadelo mudam a forma de jogar, não só as cores.
- Os equipamentos são alternativas à Netherite, nunca um nível acima.
- Todo item do mod tem função e origem definidas.
- Funciona em servidor: ninguém perde conteúdo porque outro jogador chegou antes.

**Fora da 1.0**

- 🔷 Ciclos "Sono Profundo" e "Paralisia do Sono", flechas de gravidade e Allays corrompidos: eram citados sem definição.
- 🔷 Machado, pá e enxada de Vigília, e slot de acessório para o Manto.
- Forge, Bedrock e clientes sem o mod. O NeoForge vem depois da 1.0 em Fabric (seção 13).

**O que seria fracasso, mesmo funcionando:** o acesso virar obrigação chata depois da primeira visita; o jogador ficar preso na dimensão; a Netherite perder o sentido.

---

## 2. Identidade e convenções

| Item | Valor |
|---|---|
| Nome exibido | Somnium |
| Mod ID | `somnium` |
| Dimensão | `somnium:insomnia_plane` ("Plano da Insônia") |
| Minecraft | Java 26.4.x, desenvolvido na 26.4.1 |
| Loader da 1.0 | Fabric |
| Dependências | Fabric API, GeckoLib |
| Instalação | Obrigatório no cliente e no servidor |
| Idiomas | `pt_br` e `en_us` |

🔷 IDs em inglês, nomes exibidos traduzidos. Todo ID abaixo usa o namespace `somnium:`, salvo quando houver `minecraft:`.

---

## 3. Entrada, saída e morte

### 3.1 Ritual (primeira entrada)

Condições, todas verificadas no servidor:

1. O jogador está no Overworld.
2. Está há pelo menos **72.000 ticks** (3 dias de jogo) sem descansar, pela estatística `minecraft:time_since_rest`. É o mesmo limite dos Phantoms.
3. Deita em uma cama comum quando o jogo permite dormir.
4. Segura, em qualquer das mãos, um item da tag `#somnium:ritual_focus`.

**Os dois itens aceitos**

| Item | Quando serve |
|---|---|
| Relógio (`minecraft:clock`) | Sempre. É o caminho da primeira entrada. |
| Apanhador de Sonhos (`dream_catcher`) | Alternativa para quem já tem um. A receita exige Madeira Onírica, então só alguém que já entrou pode fazê-lo, inclusive para dar a um amigo. |

Nenhum dos dois é consumido. O ritual continua disponível depois da primeira vez.

Camas de palha também servem. Como elas se destroem ao levantar, a volta nesse caso usa o ponto de renascimento.

🔷 **Execução.** Após 100 ticks deitado, só esse jogador é levado à dimensão. Não depende dos outros jogadores dormirem e não passa a noite. Se ele levantar ou sofrer dano antes, o ritual é cancelado.

> **Atenção na implementação:** o jogo zera `time_since_rest` quando o jogador deita. A condição 2 precisa ser lida **antes** disso e guardada até o fim dos 100 ticks. Cancelar o ritual conta como descanso.

🔷 **Pista.** Com 72.000 ticks sem dormir, na Superfície e sem nunca ter visitado o Plano, o jogador recebe um aviso no chat, repetido a cada 24.000 ticks: "Você não dorme há três noites. Com um Relógio na mão, a cama leva a outro lugar."

### 3.2 Ponto de chegada fixo

🔷 A chegada é na **Clareira do Despertar**, uma ilha própria centrada em X=0, Z=0, com o piso em Y=100. As coordenadas do Overworld não influenciam: qualquer jogador chega ao mesmo lugar, sempre em Sonho.

- Ilha circular de 48 blocos de diâmetro no Bosque de Nuvens, com 4 árvores oníricas.
- Colocada pelo servidor na primeira entrada de qualquer jogador, uma única vez por mundo. O espaço em volta é limpo antes.
- O jogador aparece a 8 blocos do portal de saída, para não sair sem querer.
- Nenhum mob hostil nasce a menos de 128 blocos do centro.

### 3.3 Saídas

| Saída | Como funciona |
|---|---|
| **Portal do Despertar** 🔷 | Arco indestrutível no centro da Clareira. Ficar 40 ticks dentro dele devolve o jogador ao Overworld. |
| **Cama do Pesadelo** | Usada dentro da dimensão, também devolve ao Overworld. Pode ser levada no inventário. |

**Destino da volta:** ao lado da cama pela qual o jogador entrou. Se ela não existir mais ou estiver obstruída, o ponto de renascimento dele. Se também não houver, o spawn do mundo.

Só há um portal. Na primeira visita, quem se afasta precisa voltar a pé ou construir a Cama. Os Vagalumes de Memória indicam o caminho.

### 3.4 Cama do Pesadelo (`nightmare_bed`)

- Uso: botão direito, 40 ticks de espera com a tela escurecendo 🔷, em qualquer hora do dia. Dano cancela. O jogador não deita: o sono do jogo zeraria a insônia e contaria para pular a noite.
- No Overworld, leva ao Plano da Insônia. No Plano, leva ao Overworld. Em outras dimensões, mostra uma mensagem e não faz nada.
- Não define ponto de renascimento, não passa a noite, não zera a insônia e nunca explode.
- 🔷 **Atalho de exploração:** a última Cama usada para sair do Plano vira o ponto de chegada seguinte daquele jogador. Se ela for destruída ou ficar obstruída, ele volta a chegar na Clareira. Sem isso, cada ida à arena custaria mais de 1.400 blocos de caminhada.

### 3.5 Morte e camas comuns

- Quem morre renasce no Overworld, no ponto normal. Os itens ficam onde morreu. Cair no vazio destrói os itens, como no End.
- Camas comuns e de palha no Plano não funcionam, não definem renascimento, **não explodem** e não são destruídas. Mensagem: "Você já está dormindo."
- Montarias, animais e entidades não atravessam. Só jogadores.

### 3.6 Critérios de aceite

- [ ] Com 71.999 ticks sem descanso, dormir é normal. Com 72.000 e um Relógio, transporta.
- [ ] Sem item de foco na mão, dormir é normal.
- [ ] Com dois jogadores no servidor, o ritual de um não afeta o outro.
- [ ] Quem entra a partir de X=50.000 chega à Clareira.
- [ ] Destruir a cama de origem e sair pelo portal leva ao ponto de renascimento.
- [ ] Reiniciar o servidor com o jogador dentro do Plano não perde o destino de volta.

---

## 4. A dimensão

### 4.1 Parâmetros

| Parâmetro | Valor |
|---|---|
| Altura | Y mínimo 0, altura 256 |
| Faixa das ilhas 🔷 | Y 70 a 170 |
| Mar | Nenhum. Lagos rasos só como decoração do Bosque. |
| Céu | Horário fixo. Crepúsculo lilás no Sonho, noite com névoa densa no Pesadelo. |
| Clima | Nenhum |
| Vazio | Mata abaixo do Y mínimo |
| Água, Elytra, mapas | Funcionam normalmente |

Base do terreno: configuração semelhante à `floating_islands` do jogo, limitada à faixa acima. No Abismo as ilhas são menores e mais fragmentadas.

### 4.2 Progressão radial

🔷 A progressão é por **distância horizontal do centro**, não por altitude. Com `r` em blocos:

```
chance de Pesadelo  P(r) = 0,85 × limitar((r − 600) / 600, 0, 1)
fatia do Abismo     A(r) = 0,70 × limitar((r − 1000) / 600, 0, 1)
```

| Distância | Sonho | Pesadelo | Abismo dentro do Pesadelo |
|---|---|---|---|
| 0 a 600 | 100% | 0% | 0% |
| 900 | 57,5% | 42,5% | 0% |
| 1.200 | 15% | 85% | 23% |
| 1.600 ou mais | 15% | 85% | 70% |

Os 15% de Sonho distantes funcionam como refúgios. Um ruído de baixa frequência (manchas de 200 a 400 blocos) é comparado a essas chances. O ruído é convertido para distribuição uniforme antes da comparação, senão as porcentagens não se confirmam. No Sonho, Bosque e Campos dividem o espaço meio a meio.

### 4.3 Biomas

| ID | Nome | Tipo | Características |
|---|---|---|---|
| `cloudgrove` | Bosque de Nuvens | Sonho | Grama azul-acinzentada, árvores oníricas tortas de 6 a 19 blocos, em três portes, folhas com partículas, lagos rasos, bordas de Nuvem Densa |
| `spectral_lavender_fields` | Campos de Lavanda Espectral | Sonho | Terreno ondulado, lavanda comum e gigante, Capim Onírico, poucas árvores solitárias, pétalas no ar |
| `paralysis_forest` | Floresta da Paralisia | Pesadelo | Árvores negras sem folhas, teias espectrais, piso de Pedra de Insônia |
| `broken_clock_abyss` | Abismo dos Relógios Quebrados | Pesadelo | Ilhas fragmentadas, engrenagens gigantes de pedra, colunas de Areia do Tempo |

Névoa Solidificada aparece em faixas nos pontos em que Sonho e Pesadelo se encontram.

🔷 A gravidade alterada do Abismo não é efeito de bioma. As alterações de tempo vêm do Espectro do Pêndulo e do chefe, para que o jogador sempre veja a causa.

### 4.4 Critérios de aceite

- [ ] Nenhum bioma de Pesadelo a menos de 600 blocos do centro.
- [ ] Os limites da tabela 4.2 batem com o cálculo, e o ruído convertido fica a até 5 pontos do uniforme em 1 milhão de amostras. (Medir direto nos anéis de 10 mundos teria poucas manchas para ser confiável.)
- [ ] Andar em linha reta por 3.000 blocos não trava o servidor (acima de 18 TPS, 1 jogador).

### 4.5 Estilo visual

16 pixels por bloco, silhuetas fortes, pouco ruído e luz vinda do alto à esquerda. Só brilha o que conta a história: olhos, runas e relógios. No Pesadelo o brilho é só do modelo, sem luz de bloco, para não impedir o nascimento de hostis.

| Bioma | Personalidade |
|---|---|
| Bosque | Árvores-nuvem com copas em camadas e Fios de Luz pendurados, céu azul-lilás, vaga-lumes |
| Campos | Mar de lavanda e capim sob céu rosado, pétalas no vento |
| Floresta | Troncos como gente paralisada, olhos na casca, névoa baixa e fechada |
| Abismo | Engrenagens e Ponteiros Cravados, cinza no ar, brilho âmbar ao longe |

O Portal do Despertar tem runas acesas na moldura, redemoinho animado, faíscas e um tilintar baixo.

---

## 5. Blocos

### 5.1 Terreno e vegetação

| ID | Nome | Dureza / ferramenta | Comportamento |
|---|---|---|---|
| `dream_grass_block` | Grama Onírica | 0,6 / pá | Espalha sobre Terra Onírica |
| `dream_dirt` | Terra Onírica | 0,5 / pá | Aceita plantas comuns |
| `dream_stone` 🔷 | Pedra Onírica | 1,5 / picareta | Pedra-base das ilhas de Sonho |
| `dense_cloud` | Nuvem Densa | 0,4 / qualquer | Anula 100% do dano de queda, sem quicar |
| `solid_mist` | Névoa Solidificada | 0,3 / qualquer | Atravessável. Bloqueia a linha de visão dos mobs hostis, não a do jogador |
| `spectral_lavender` | Lavanda Espectral | instantânea | Luz 12. Repele Phantoms Abissais (12 blocos) e Rastejantes (8 blocos) 🔷 |
| `giant_spectral_lavender` | Lavanda Gigante | instantânea | 3 blocos de altura, luz 12. Encostar concede Queda Lenta por 80 ticks |
| `insomnia_stone` | Pedra de Insônia | 2,0 / picareta | Pedra-base do Pesadelo. Ver 5.4 |
| `time_sand` | Areia do Tempo | 0,5 / pá | Cai para cima. Ver 5.4 |
| `spectral_cobweb` | Teia Espectral | 4,0 / espada ou tesoura | Como a teia comum. Dropa Barbante, ou a si mesma com tesoura |
| `light_strand` (arte) | Fio de Luz | instantânea | Pende de folhas, troncos ou de outro fio. Luz 6. Tesoura |
| `dream_tall_grass` (arte) | Capim Onírico | instantânea | Substituível. Tesoura |
| `paralysis_branch`, `pale_fingers`, `sleepless_eye` (arte) | Vegetação da Floresta | variada | Decorativas, sem luz de bloco |
| `clock_hand` (arte) | Ponteiro Cravado | instantânea | Decorativo do Abismo, sem luz de bloco |
| `wakefulness_ore` | Minério de Vigília | 3,0 / picareta de ferro ou melhor | Dropa 1 Cristal, afetado por Fortuna. 3 a 7 XP |

**Geração do Minério de Vigília:** só em Pesadelo, dentro de Pedra de Insônia, veios de até 3 blocos, 🔷 26 tentativas por chunk, em toda a altura das ilhas. O alvo é a média de 2 a 5 minérios por chunk; o número de tentativas se ajusta a ele.

A Lavanda pode ser plantada em Grama ou Terra Onírica, terra comum e Pedra de Insônia. É isso que permite criar zonas seguras no Pesadelo.

### 5.2 Madeiras e construção

| Conjunto | Blocos |
|---|---|
| **Onírica** (`dream_*`) | `dream_log`, `stripped_dream_log`, `dream_wood`, `stripped_dream_wood`, `dream_planks`, `dream_stairs`, `dream_slab`, `dream_fence`, `dream_fence_gate`, `dream_door`, `dream_trapdoor`, `dream_button`, `dream_pressure_plate`, `dream_leaves`, `dream_sapling` |
| **Paralisada** (`paralysis_*`) 🔷 | `paralysis_log`, `paralysis_wood`, `paralysis_planks`, `paralysis_stairs`, `paralysis_slab`, `paralysis_fence` |
| **Pedra de Insônia trabalhada** 🔷 | `polished_insomnia_stone`, `insomnia_bricks`, `insomnia_brick_stairs`, `insomnia_brick_slab`, `insomnia_brick_wall` |
| **Outros** | `dream_wool` (Lã Onírica), `stone_gear` (Engrenagem de Pedra, decorativa) |

As tábuas oníricas deixam a luz passar. As receitas desses conjuntos seguem o padrão do jogo. Todos os blocos de madeira entram nas tags do jogo correspondentes.

### 5.3 Blocos funcionais

| ID | Nome | Função |
|---|---|---|
| `nightmare_bed` | Cama do Pesadelo | Seção 3.4 |
| `dream_catcher` | Apanhador de Sonhos | No Overworld, impede o surgimento natural de Phantoms num raio de 64 blocos. Fica na parede. Não zera a insônia |
| `awakening_portal`, `awakening_frame` | Portal do Despertar | Seção 3.3. Indestrutíveis, sem item |
| `dial_stone` | Pedra do Mostrador | Piso e pilares da arena. Indestrutível, sem item |
| `weaver_altar` | Altar do Tecelão | Invoca o chefe. Indestrutível |
| `weaver_cocoon` | Casulo do Tecelão 🔷 | Onde o chefe dorme. Indestrutível, sem item |
| `weaver_head` | Cabeça do Tecelão | Troféu com partículas. Também usável na cabeça |

### 5.4 Regras especiais

**Pedra de Insônia.** 🔷 Se um jogador ficar parado sobre ela por 60 ticks (menos de 0,1 bloco de deslocamento horizontal), recebe Lentidão I por 60 ticks. O contador zera ao se mover. Só o bloco natural faz isso: a versão polida e os tijolos são seguros para bases.

**Areia do Tempo.** Sem bloco sólido em cima, sobe como a areia comum desce, até encontrar um teto. 🔷 Se subir 64 blocos ou chegar ao limite do mundo sem encontrar teto, vira item.

**Névoa Solidificada.** Mobs hostis não enxergam através dela para escolher ou manter alvo. Mobs que já perseguem perdem o alvo após 60 ticks sem visão. Projéteis atravessam. 🔷 A regra vale num sentido só: quem está fora enxerga através da Névoa, então olhar para a Sentinela através dela a congela. Quem está dentro dela enxerga só uns 4 blocos; isso é efeito de câmera e não muda a regra da Sentinela.

---

## 6. Itens

### 6.1 Materiais

| ID | Nome | Origem |
|---|---|---|
| `wakefulness_crystal` | Cristal de Vigília | Minério de Vigília, Cripta, chefe |
| `wakefulness_essence` | Essência de Vigília | Sentinela da Paralisia, Cripta |
| `stellar_membrane` | Membrana Estelar | Phantom Abissal, Torre, chefe |
| `spectral_gear` | Engrenagem Espectral | Espectro do Pêndulo, Torre |
| `weaver_spindle` | Fuso do Tecelão | Chefe |

Lã Onírica e Areia do Tempo são blocos usados como ingrediente.

### 6.2 Equipamento de Vigília

**A partir da 1.1, a base é a peça de Lunarita ou Umbrita, e não a de Diamante: vale `somnium-1.1-especificacao.md`, seção 3.3.** Ferramentas e armadura mantêm encantamentos, nome e desgaste.

| Peça | Atributos | Efeito próprio |
|---|---|---|
| `wakefulness_sword` | 7 de dano, 1,6 de velocidade, 1.561 de durabilidade | +3 de dano contra `#somnium:oneiric`, exceto o Tecelão (11.3). O alvo atingido não atravessa blocos por 40 ticks |
| `wakefulness_pickaxe` | Igual à de Diamante | 🔷 Quebra Pedra de Insônia natural e Areia do Tempo na hora. Minerar na penumbra concede Pressa I por 60 ticks |
| `wakefulness_helmet` | 3 de defesa | Imune a Cegueira e Escuridão |
| `wakefulness_chestplate` | 8 de defesa | 🔷 −20% de dano recebido de `#somnium:oneiric` |
| `wakefulness_leggings` | 6 de defesa | 🔷 Lentidão e Levitação duram metade |
| `wakefulness_boots` | 3 de defesa | Imune à Lentidão da Pedra de Insônia. −30% de dano de queda |
| **Conjunto completo** | n/a | 🔷 +10% de velocidade na penumbra |

🔷 **Penumbra** é luz 7 ou menos, **ou** estar em um bioma de Pesadelo (tag `#somnium:nightmare`). Sem a segunda parte o efeito nunca funcionaria a céu aberto no Pesadelo: para o jogo, a luz do céu na dimensão é sempre 15, mesmo parecendo noite.

🔷 Defesa, resistência (2), durabilidade e encantabilidade iguais às do Diamante. Sem resistência a empurrão nem a fogo, que continuam exclusivas da Netherite. Reparo com Cristal de Vigília.

`#somnium:oneiric` contém: Phantom, Vex, Phantom Abissal, Phantom Rastejante, Vex Distorcido, Sentinela, Espectro e Tecelão.

### 6.3 Itens únicos

**Pêndulo de Retorno** (`return_pendulum`), durabilidade 64, reparo com Engrenagem Espectral.
- Primeiro uso: salva posição e dimensão por 100 ticks.
- Segundo uso, dentro desse tempo: volta ao ponto salvo. Gasta 1 de durabilidade.
- 🔷 **Disparo automático:** com ponto salvo ativo e o item em qualquer lugar do inventário, um golpe fatal ou a queda no vazio rebobina o jogador, que fica com no mínimo 4 HP. Gasta 4 de durabilidade. A queda no vazio conta ao passar abaixo do Y mínimo da dimensão, antes de qualquer dano: esperar o golpe fatal levaria mais de 100 ticks, e o ponto salvo já teria expirado.
- Recarga de 600 ticks, a partir da volta ou do fim do tempo. A queda acumulada é zerada na volta.
- Não funciona se o jogador mudou de dimensão, nem contra `/kill`.

**Ampulheta Onírica** (`dream_hourglass`), 🔷 8 usos, sem reparo. Duas gastas não se juntam.
- Em combate: bolha de raio 5 por 80 ticks. Projéteis congelam e mobs comuns ficam 80% mais lentos. Não afeta chefes nem jogadores. Gasta 1, recarga de 900 ticks.
- No altar: é consumida inteira, com qualquer durabilidade restante, e desperta o Tecelão.

**Sino de Mão Espectral** (`spectral_hand_bell`), recarga de 120 ticks, raio 16 (18 para o Tecelão 🔷, que voa a 7 blocos do piso).
- Atordoa Vexes Distorcidos por 60 ticks.
- Revela Phantoms Rastejantes com contorno por 200 ticks.
- Faz Allays de Nuvem criarem correntes de ar.
- Dissipa os clones do Tecelão (seção 11).

O Sino comum tem os três primeiros efeitos. Usar um Fragmento de Ametista consome 1 e atordoa Vexes Distorcidos em raio 8.

**Manto de Nuvem** (`cloud_mantle`), peitoral, 3 de defesa, durabilidade 240, reparo com Membrana Estelar.
- Um pulo extra no ar por salto, com cerca de 1,5 bloco de altura. 🔷 Zera a queda acumulada.
- Segurar pulo durante a queda plana por até 60 ticks por salto. 🔷 Planando, desce no máximo 0,1 bloco por tick e não acumula queda.
- 🔷 Ocupa o peitoral: usar o Manto significa abrir mão do Peitoral e do bônus de conjunto de Vigília, ou da Elytra.

**Relógio Astral** (`astral_clock`)
- Uso: alterna entre dia e noite. Custa 5 níveis de XP.
- Agachado: encerra chuva ou tempestade. Custa 3 níveis.
- Só no Overworld, recarga de 1.200 ticks. 🔷 A regra de jogo `somnium:astral_clock` permite desligar em servidores.

**Asas do Crepúsculo** (`twilight_wings`), durabilidade 432, reparo com Membrana Estelar.
- Tudo o que a Elytra faz, mantendo os encantamentos dela.
- Agachar e pular no chão: impulso vertical de cerca de 8 blocos. Gasta 4 de durabilidade, recarga de 200 ticks. 🔷 Com 4 ou menos, não impulsiona.
- Segurar agachar em voo: desce 40% mais devagar.
- 🔷 Pular em voo: uma batida de asas empurra para onde se olha, até a velocidade de um foguete. Gasta 1 de durabilidade, a cada 40 ticks. É a vantagem sobre a Elytra: dá para subir e seguir voando sem pólvora.
- 🔷 Modelo próprio de dois ossos: fechadas, dobram acima dos ombros; em voo, se abrem. A membrana vai da noite, no osso, ao pôr do sol, na borda.

**Disco "Insônia"** (`music_disc_insomnia`): faixa original, comparador 13.

---

## 7. Receitas

### 7.1 Bancada de Trabalho

`.` é espaço vazio. Todas produzem 1 item.

```recipe nightmare_bed
. P .
L L L
T T T
P=minecraft:phantom_membrane L=dream_wool T=dream_planks
```

```recipe dream_catcher
T T T
W W W
S P S
T=dream_planks W=minecraft:cobweb S=minecraft:string P=minecraft:phantom_membrane
```

```recipe spectral_hand_bell
. . .
A B A
. T .
A=minecraft:amethyst_shard B=minecraft:bell T=dream_planks
```

```recipe cloud_mantle
M C M
L M L
L . L
M=stellar_membrane C=wakefulness_crystal L=dream_wool
```

```recipe dream_hourglass
G M G
A N A
G M G
G=minecraft:glass M=stellar_membrane A=time_sand N=minecraft:gold_nugget
```

```recipe return_pendulum
K . K
E R E
A . A
K=minecraft:iron_chain E=spectral_gear R=minecraft:clock A=time_sand
```

```recipe astral_clock
E R E
C F C
E . E
E=spectral_gear R=minecraft:clock C=wakefulness_crystal F=weaver_spindle
```

🔷 **Mudanças em relação ao plano inicial**

- **Ampulheta:** a Areia foi para as laterais. Acima e abaixo do centro ela disputava espaço com a Membrana.
- **Pêndulo:** Correntes e Areia nos cantos. Antes, 2 unidades de cada ocupavam um espaço só.
- **Sino de Mão:** o "Graveto de Madeira Onírica" virou Tábua Onírica. Duas tábuas empilhadas já fazem graveto comum no jogo, então um segundo graveto teria receita ambígua.

### 7.2 Mesa de Ferraria

| Resultado | Molde (consumido) | Base | Material |
|---|---|---|---|
| `wakefulness_sword` | `wakefulness_essence` | `minecraft:diamond_sword` | `wakefulness_crystal` |
| `wakefulness_pickaxe` | `wakefulness_essence` | `minecraft:diamond_pickaxe` | `wakefulness_crystal` |
| `wakefulness_helmet` | `wakefulness_essence` | `minecraft:diamond_helmet` | `wakefulness_crystal` |
| `wakefulness_chestplate` | `wakefulness_essence` | `minecraft:diamond_chestplate` | `wakefulness_crystal` |
| `wakefulness_leggings` | `wakefulness_essence` | `minecraft:diamond_leggings` | `wakefulness_crystal` |
| `wakefulness_boots` | `wakefulness_essence` | `minecraft:diamond_boots` | `wakefulness_crystal` |
| `twilight_wings` | `weaver_spindle` | `minecraft:elytra` | `stellar_membrane` |

Conjunto completo com espada e picareta: 6 Essências e 6 Cristais.

---

## 8. Encantamentos

🔷 Todos são de tesouro: só aparecem em livros nas estruturas e no chefe. Não saem na mesa de encantamento nem com aldeões.

| ID | Nome | Níveis | Onde | Efeito por nível |
|---|---|---|---|---|
| `lucidity` | Lucidez | I a II | Elmo | Náusea, Lentidão e Escuridão duram 25% / 50% menos. Contorno em mobs invisíveis ou camuflados a 8 / 16 blocos, visível só para quem usa |
| `cloud_step` | Passo de Nuvem | I a II | Botas | Ao sair andando de uma borda, 6 / 12 ticks sem cair. Pular encerra o efeito. Recarrega ao tocar o chão |
| `awakening` | Despertar | I a V | Espada, arco | +2,5 de dano por nível na espada e +1,5 no arco contra `#somnium:oneiric`, exceto o Tecelão (11.3). Incompatível com Afiação, Julgamento, Ruína dos Artrópodes e Força |
| `temporal_anchor` | Âncora Temporal | I a III | Calças | 20% / 40% / 60% de resistência a empurrão. Ignora 33% / 66% / 100% das alterações de velocidade do Espectro e do chefe |

---

## 9. Criaturas

### 9.1 Tabela geral

| ID | Nome | Bioma | Vida | Dano | Grupo | Drops | XP |
|---|---|---|---|---|---|---|---|
| `cloud_allay` | Allay de Nuvem | Bosque | 20 | n/a | 1 a 2 | Nada | 0 |
| `mist_ram` | Carneiro de Névoa | Campos | 8 | n/a | 2 a 4 | 1 Lã Onírica | 1 a 3 |
| `memory_firefly` | Vagalume de Memória | Sonho | Invulnerável | n/a | 1 (bando) | Nada | 0 |
| `abyssal_phantom` | Phantom Abissal | Abismo | 30 | 5 | 1 a 2 | 0 a 2 Membrana Estelar | 8 |
| `crawling_phantom` | Phantom Rastejante | Floresta | 24 | 7 | 1 | 0 a 1 Membrana de Phantom | 5 |
| `distorted_vex` | Vex Distorcido | Floresta, Torre | 14 | 6 | 2 a 4 | 0 a 1 Fragmento de Ametista | 3 |
| `paralysis_sentinel` | Sentinela da Paralisia | Floresta, Cripta | 40 | 10 | 1 | 1 Essência de Vigília | 10 |
| `pendulum_specter` | Espectro do Pêndulo | Abismo, Torre | 45 | 6 | 1 | 1 a 2 Engrenagem, 0 a 2 Areia do Tempo | 10 |

Saque soma até +1 por nível nos drops de mobs hostis. Hostis nascem com luz de bloco 0 e respeitam o limite do jogo.

### 9.2 Comportamentos

**Allay de Nuvem.** Ao ouvir Sino, Sino de Mão ou Bloco Musical a até 16 blocos, cria uma corrente de ar: coluna de raio 1,5 e 24 blocos de altura, por 160 ticks. Recarga de 600 ticks por Allay. Quem está na coluna sobe e não acumula queda. 🔷 A coluna nasce no chão sob o Allay, ou na altura dele se não houver chão a até 8 blocos. Quem estiver nela quando acabar recebe Queda Lenta por 120 ticks, para não cair de 24 blocos. Foge de Vexes Distorcidos a menos de 16 blocos.

**Carneiro de Névoa.** Tosado, dá 1 a 3 Lãs Oníricas e recupera a lã comendo Grama Onírica. Reproduz com Lavanda Espectral. Se atacado, reaparece de 4 a 8 blocos adiante, sempre em chão firme, no máximo uma vez a cada 100 ticks.

**Vagalume de Memória.** 🔷 Um bando é uma única entidade, por desempenho. Se um jogador a até 12 blocos tem um Relógio na mão secundária, o bando o guia ao Portal do Despertar. Se ele já estiver a menos de 64 blocos do portal, guia ao Gazebo ou Moinho mais próximo 🔷. A busca de estrutura roda no máximo uma vez a cada 200 ticks por bando, e só vale resultado a até 512 blocos (32 chunks).

**Phantom Abissal.** Orbita a ilha do alvo e, a cada 60 ticks, dispara areia prateada: 5 de dano e Lentidão I por 60 ticks. Não entra no raio da Lavanda. Não queima.

**Phantom Rastejante.** Parado, fica com 15% de opacidade. Dá o bote se um jogador em pé passar a menos de 4 blocos. Agachado, a distância cai para 1,5. Depois do bote, fica visível por 60 ticks. Não entra no raio da Lavanda.

**Vex Distorcido.** Atravessa blocos. Não tem tempo de vida limitado. Atordoado por sino ou ametista, cai ao chão, não ataca e não atravessa blocos por 60 ticks.

**Sentinela da Paralisia.**
- Congela enquanto **qualquer** jogador em Sobrevivência ou Aventura, a até 32 blocos e com visão livre, a tiver dentro de um cone de 70° à frente dos olhos. Blocos sólidos tiram a visão; a Névoa não.
- Sem ninguém olhando, avança rápido (velocidade 0,42) e ataca corpo a corpo. 🔷 Começa assim que o olhar some, sem demora, e quem a viu vira a presa mesmo que a Névoa ou um galho tape os olhos dela; sem visão, desiste após 60 ticks.
- 🔷 Congelada, recebe 75% menos dano. Armas de Vigília ignoram essa redução.
- 🔷 Depois de atacar, fica 30 ticks parada e vulnerável, mesmo sem ser observada.
- 🔷 A pose de corrida só vale enquanto ela sai do lugar. Vista ou parada, cobre os olhos com as mãos.

A primeira Sentinela pode ser vencida sem Vigília, usando a janela depois do ataque ou insistindo com dano reduzido. Isso é necessário, porque a Essência que forja as armas vem dela.

**Espectro do Pêndulo.** Aura no chão de raio 6 que alterna a cada 80 ticks:

| Fase | Entidades | Velocidade de ataque | Projéteis |
|---|---|---|---|
| Acelerada | +30% | +30% | ×1,3 |
| Lenta | −40% | −40% | ×0,4 |

A cor da aura avisa a troca 20 ticks antes. A cada troca, emite um pulso de 6 de dano mágico na aura. O próprio Espectro não é afetado.

### 9.3 Relações

| Quem | Reage a | Como |
|---|---|---|
| Allay de Nuvem | Vex Distorcido | Foge a menos de 16 blocos |
| Phantom Abissal | Lavanda Espectral | Não entra em raio 12 |
| Phantom Rastejante | Lavanda Espectral | Não entra em raio 8 |

---

## 10. Estruturas

Espaçamento em chunks: distância média / separação mínima.

🔷 **Chão obrigatório.** Entre as ilhas só há vazio, e o jogo colocaria a estrutura no fundo dele. Toda estrutura, menos a arena, só gera se pelo menos 90% da base tiver terra embaixo e o desnível for de até 6 blocos. O que falta é preenchido com o bloco da ilha.

🔷 **Procura de lugar.** Cada estrutura, menos a arena, tenta 9 pontos: o sorteado e os 8 vizinhos a 16 blocos. Nenhuma fica a menos de 64 blocos do centro, para não ser cortada pela Clareira.

🔷 **Hostis.** Dentro da Cripta, da Torre e da arena não há nascimento natural de hostis. Os que vêm com a estrutura não somem com a distância e, mortos, não voltam.

| ID | Nome | Bioma | Espaçamento | Papel |
|---|---|---|---|---|
| `allay_gazebo` | Gazebo dos Allays | Bosque | 12 / 5 | Suprimentos e subida para ilhas altas |
| `hanging_windmill` | Moinho de Vento Suspenso | Campos | 20 / 8 | Mirante e Passo de Nuvem |
| `forgotten_observatory` | Observatório Esquecido | Qualquer, entre r = 600 e 1.200 🔷 | 24 / 8 | Mapa da arena |
| `paralysis_crypt` | Cripta da Paralisia | Floresta | 28 / 10 | Cristal e Essência |
| `inverted_pendulum_tower` | Torre do Pêndulo Invertida | Abismo | 32 / 12 | Engrenagens e Ampulheta |
| `broken_dial` | Mostrador Partido | Anéis 🔷 | Ver 10.2 | Arena do chefe |

### 10.1 Descrição e loot

**Gazebo dos Allays.** 9×9, pavilhão aberto de Madeira Onírica, Sino central, lanternas e 2 Allays de Nuvem garantidos. 1 baú: 2 a 5 Lã Onírica, 1 a 4 Fragmento de Ametista, 3 a 6 Frutas Brilhantes 🔷; 25% de Relógio.

**Moinho de Vento Suspenso.** 13×13, 24 de altura, pás giratórias só visuais, plataformas de Nuvem Densa em volta. 1 baú no topo: 1 a 2 Poções de Queda Lenta, 1 a 3 Membranas de Phantom; 40% de livro Passo de Nuvem I.

**Observatório Esquecido.** 17×17, metade com lavanda, metade tomada por Pedra de Insônia. Relógios parados, estantes e um Apanhador quebrado. 1 baú: **Mapa do Mostrador Partido, 100%**, que marca a arena mais próxima, mesmo que outro mapa já aponte para ela; 1 a 3 livros comuns.

**Cripta da Paralisia.** Labirinto semienterrado de 40×40 em um andar, corredores de 2 blocos divididos por Névoa. Construída com Tijolos de Insônia e trechos de pedra natural, que mantêm a pressão para não parar. 4 a 6 Sentinelas e 3 a 5 Rastejantes, gerados uma vez. 4 baús, cada um com 1 a 3 Cristais; 50% de 1 Essência; 25% de livro Lucidez I ou Despertar I a III.

**Torre do Pêndulo Invertida.** Pendurada sob uma ilha grande, 5 andares de 9 blocos, 45 no total, percorrida de cima para baixo. Colunas de Areia do Tempo e engrenagens. 1 Espectro por andar a partir do 2º e grupos de Vex no 3º e no 5º. Só gera se houver 48 blocos livres abaixo da ilha e se ela tiver de 4 a 40 blocos de espessura 🔷. Desce-se por furos com escada de mão, em cantos alternados, e dá para voltar pelo mesmo caminho 🔷. 1 baú por andar: 1 a 2 Engrenagens, 0 a 2 Membranas Estelares; 20% de Âncora Temporal I a II. Baú final: 50% de Ampulheta pronta e 1 livro Âncora Temporal I a III garantido 🔷.

### 10.2 Distribuição das arenas

🔷 Várias arenas, em anéis concêntricos, com o mesmo sistema das fortalezas do jogo: `distance` 32, `spread` 3, `count` 19, bioma preferido Abismo. O primeiro anel tem 3 arenas, entre cerca de 1.250 e 2.850 blocos do centro: a faixa do anel é 1.408 a 2.688, e o jogo ainda desloca cada uma em até 112 blocos por eixo para achar o Abismo. A arena aceita qualquer bioma do Plano, para nunca deixar de gerar, e traz a própria ilha.

---

## 11. O Tecelão de Pesadelos

`nightmare_weaver`: criatura aérea colossal, entre um Phantom esquelético e uma mariposa espectral, cercada por anéis de engrenagens quebradas e fios de sombra.

### 11.1 Arena: o Mostrador Partido

- Plataforma circular de 36 blocos de diâmetro, piso em Y=100, sem muros.
- 12 pilares no raio 15, com 4 a 7 blocos de altura. Servem de cobertura.
- 6 ilhas de Nuvem Densa de 4×4, 6 blocos abaixo da borda, cada uma com corrente de ar permanente que devolve à plataforma. 🔷 As permanentes dão 3 segundos de Queda Lenta a quem passa, para a volta não ferir.
- Espaço livre de 24 blocos acima do piso.
- 🔷 O piso fica no meio da faixa das ilhas (Y 70 a 170). A estrutura limpa o terreno num cilindro de raio 28, de Y 90 a 148, antes de construir: o relevo vai até 124, e uma árvore passa mais 20.
- 🔷 Piso, pilares, altar e casulo são sempre indestrutíveis. Blocos colocados por jogadores são permitidos, mas os mergulhos do chefe os quebram, se `mob_griefing` permitir. Pilar e piso param o mergulho.

### 11.2 Invocação e tentativas

- O chefe dorme em um casulo no centro. **Só** quebrar uma Ampulheta Onírica no altar o desperta. 🔷 A opção do sino com Membrana Estelar foi removida: ela tornava a Ampulheta desnecessária.
- 🔷 **Novas tentativas são grátis.** Depois de receber uma Ampulheta, o altar fica carregado até o chefe morrer. Se todos morrerem, basta tocar o altar. No Pacífico ele não desperta.
- Derrotado o chefe, o casulo se refaz em 1.200 ticks e exige nova Ampulheta.

### 11.3 Atributos

| Atributo | Valor |
|---|---|
| Vida | 350 HP com 1 jogador |
| Escala 🔷 | +50% por jogador adicional a até 48 blocos na invocação, até o teto de 1.024 HP que o jogo permite (5 jogadores ou mais) |
| Armadura | 6 |
| Imune a | Queda, sufocamento, Lentidão, Levitação, empurrão |
| 🔷 Tag | Está em `#somnium:oneiric` (vale o Peitoral) e em `#somnium:no_flat_bonus`, que a espada e Despertar consultam para não somar bônus fixo |
| Vulnerável a | +25% de dano de arma de Vigília **ou** com Despertar. Não acumula entre si nem soma os bônus fixos da espada e do encantamento 🔷 |
| Dano em voo 🔷 | Um quarto. Pairando, atordoado ou exausto, recebe tudo. Medido com 5 lutas de um jogador automático de Diamante com Proteção IV, espada e arco sem encantamento: mediana de 4,5 minutos. Com Afiação V, Força II e Poder V: 2,6 minutos |
| Trava de fase 🔷 | Um golpe nunca leva a vida abaixo de 65% ou de 30% de uma vez |
| Alcance 🔷 | Dano vindo de mais de 28 blocos do centro não conta |

**Limite da luta.** Se nenhum jogador vivo ficar a até 48 blocos do centro por 200 ticks, o chefe volta ao casulo e regenera 5% da vida por segundo. Quem tocar o altar antes do fim retoma a luta com a vida atual e a mesma vida máxima. 🔷 Curado por inteiro, a próxima luta é nova e conta os jogadores outra vez. 🔷 O tempo com a arena descarregada conta; o tempo com o servidor desligado, não: quem lutava retoma de onde parou. 🔷 Criativo conta como presença, mas não é alvo; Espectador não conta.

### 11.4 Fases

As trocas de fase seguem a porcentagem da vida máxima. "Aviso" é o tempo entre o sinal e o efeito.

**Fase 1, Fios de Sombra (100% a 65%).** Orbita a 6 a 8 blocos de altura. Um ataque a cada 90 ticks. Sequência: Agulhas, Teia, Agulhas, Teia, Mergulho.

| Ataque | Aviso | Efeito |
|---|---|---|
| Agulhas de Insônia | 16 ticks: asas abrem, partículas roxas, som de corda esticando | 5 projéteis em leque, 7 de dano cada. Escudo bloqueia |
| Teia Temporal | 30 ticks: linhas translúcidas em X ou cruz sob o jogador | Linhas sólidas por 60 ticks: 5 de dano mágico e Lentidão II por 60 ticks, uma vez por jogador 🔷 |
| Mergulho Rasante | 24 ticks: grito agudo, mira travada | Linha reta, 12 de dano. 🔷 Alcança até as ilhas em volta. **Se errar ou for bloqueado com escudo 🔷, paira a 1,5 bloco do chão por 50 ticks** |

**Fase 2, Espelho de Ilusões (65% a 30%).** Transição de 40 ticks invulnerável, céu escurece. Um ataque a cada 70 ticks. Mantém os ataques da Fase 1 e acrescenta:

| Ataque | Recarga | Aviso | Efeito |
|---|---|---|---|
| Clones Oníricos | 440 ticks | 20 ticks: névoa no centro | 3 Tecelões em pontos opostos, por até 240 ticks. Clones têm 1 HP e projéteis sem dano. Acertar um aplica Cegueira por 60 ticks |
| Chamado da Paralisia | 600 ticks | 20 ticks | Invoca Vexes Distorcidos até o máximo de 2 ativos |

Como achar o verdadeiro: só as engrenagens dele giram no sentido horário e só ele faz tique-taque grave. O Sino de Mão destrói os clones e atordoa o real por 50 ticks, uma vez por uso de Clones. 🔷 Se alcançar um dos três, atinge todos. 🔷 Com clones em campo, o Mergulho dá lugar às Agulhas: só o verdadeiro mergulharia.

**Fase 3, Colapso Temporal (30% a 0%).** O mostrador acende em azul e dourado. Um ataque a cada 56 ticks. Sem Clones. A cada 3 ataques comuns, executa a Espiral Final.

| Ataque | Recarga | Aviso | Efeito |
|---|---|---|---|
| Inversão de Gravidade | 360 ticks | 24 ticks: chão pulsa para cima | Levitação VI por 40 ticks (cerca de 10 blocos), cortada de uma vez |
| Bolsões de Areia do Tempo | 300 ticks | 20 ticks | 2 esferas de raio 4 por 160 ticks. Projéteis ficam 85% mais lentos |
| Espiral Final | A cada 3 ataques | 24 ticks por mergulho | 3 mergulhos de 12 de dano, com 20 ticks entre eles. **Depois cai exausto no centro por 90 ticks** |

Respostas à Inversão: Manto, Pêndulo, poção de Queda Lenta ou balde de água.

### 11.5 Recompensas

🔷 **Participante** é quem causou dano ao chefe ou esteve a até 28 blocos do centro durante a luta.

| Item | Chance | Quantidade | Regra |
|---|---|---|---|
| Fuso do Tecelão | 100% | 1 por participante 🔷 | Não aumenta com Saque |
| Membrana Estelar | 100% | 4 a 8 | +1 por nível de Saque |
| Cristal de Vigília | 100% | 2 a 4 | +1 por nível de Saque |
| Livro Lucidez II ou Passo de Nuvem II | 50% | 1 | |
| Disco "Insônia" | 100% na 1ª vitória do jogador, 15% depois | 1 | Por participante 🔷 |
| Cabeça do Tecelão | 100% na 1ª vitória do jogador, 25% depois | 1 | Por participante 🔷 |

Experiência: 500 se for a primeira vitória de algum participante, 150 nas demais. 🔷 Os itens por participante ficam guardados no altar, sem prazo: cada um toca e recebe os seus. Quem morreu longe ou saiu do servidor não perde o Fuso. Os demais caem no chão, para quem pegar.

### 11.6 Critérios de aceite

- [ ] Um jogador com armadura de Diamante encantada, espada, arco e escudo vence em 4 a 8 minutos.
- [ ] Sair a 49 blocos por 10 segundos encerra a luta. Voltar e tocar o altar retoma.
- [ ] Descarregar o chunk ou reiniciar o servidor durante a luta preserva fase, vida e carga do altar.
- [ ] Todo ataque pode ser evitado por quem reage ao aviso.
- [ ] Ao fim da luta não sobram clones, Vexes invocados, teias ou bolsões.
- [ ] Com 3 jogadores, a vida é 700 e cada um recebe 1 Fuso.

---

## 12. Conquistas

Aba "Plano da Insônia", fundo de Pedra de Insônia. 🔷 O jogo só mostra a aba depois da primeira conquista. Por isso `root` vale para qualquer entrada.

| ID | Título | Pai | Tipo | Critério |
|---|---|---|---|---|
| `root` | Três Noites em Claro | n/a | Tarefa | Estar no Plano, por qualquer entrada 🔷. O texto fala do ritual |
| `shortcut` | Atalho para os Sonhos | `root` | Tarefa | Entrar usando a Cama do Pesadelo |
| `no_fall` | Sem Queda, Sem Medo | `root` | Tarefa | Cair mais de 15 blocos sobre Nuvem Densa |
| `overworld_peace` | Paz na Superfície | `root` | Objetivo | Posicionar um Apanhador de Sonhos no Overworld |
| `cloud_maestro` | Maestro das Nuvens | `root` | Tarefa | Ativar uma corrente de ar com o Sino de Mão |
| `dont_blink` | Não Pisque | `root` | Tarefa | Derrotar uma Sentinela |
| `first_crystal` | Olhos Abertos | `root` | Tarefa | Obter um Cristal de Vigília 🔷. O Cristal também libera as 8 receitas que o usam |
| `spectral_awakening` | Despertar Espectral | `first_crystal` | Objetivo | Forjar qualquer peça de Vigília |
| `back_in_time` | De Volta no Tempo | `root` | Desafio | Ser salvo do vazio pelo Pêndulo com menos de 6 HP |
| `to_the_dial` | Rumo ao Mostrador | `root` | Tarefa | Obter o Mapa do Mostrador Partido |
| `wake_nightmare` | Despertando o Pesadelo | `to_the_dial` | Tarefa | Quebrar uma Ampulheta no altar |
| `broken_illusion` | Quebra de Ilusão | `wake_nightmare` | Objetivo | Dissipar os clones com o Sino de Mão |
| `insomnia_end` | Fim da Insônia | `wake_nightmare` | Desafio | Derrotar o Tecelão |
| `lord_of_time` | Senhor do Tempo e dos Céus | `insomnia_end` | Desafio | Criar o Relógio Astral e as Asas do Crepúsculo |

---

## 13. Arquitetura técnica

### 13.1 Caminhos considerados

| Caminho | A favor | Contra |
|---|---|---|
| **Módulo comum + módulo Fabric (escolhido)** | Um loader para testar agora; NeoForge entra sem reescrever o conteúdo | Exige disciplina na fronteira desde o início |
| Só Fabric, sem separação | Começo mais rápido | Portar depois significa mexer em quase tudo |
| Fabric e NeoForge juntos | Alcance maior no lançamento | Dobra os testes, e o NeoForge 26.4.1 ainda está em beta |

### 13.2 Estrutura

```
somnium/
├─ common/     conteúdo, lógica, geração, dados e assets. Sem Fabric nem NeoForge
├─ fabric/     inicialização, implementação das pontes, metadados
└─ neoforge/   criado só depois da 1.0
```

**Regra:** nada em `common/` importa `net.fabricmc` ou `net.neoforged`. O módulo é compilado sem a Fabric API, então a violação quebra o build.

O que passa por ponte específica de cada loader, e só isto:

1. Registro de conteúdo.
2. Eventos sem equivalente no jogo base.
3. Registros que o jogo mantém privados: atributos e regras de nascimento de entidades, renderizadores, pontos de interesse e inflamabilidade. No módulo Fabric parte deles aparece como pública, mas em `common/` não compila.

🔷 Não há pacote de rede próprio. O jogo já envia ao servidor as teclas de pulo e de agachar, o que basta para o Manto e para as Asas.

Os dados por jogador (destino da volta, última Cama, primeira vitória) usam o `SavedData` do próprio jogo, sem ponte.

Ponto de partida: MultiLoader-Template, que já tem versão para a 26.4.1, sem o módulo NeoForge.

### 13.3 Ferramentas

| Item | Versão |
|---|---|
| Java | 25 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.170.0+26.4.1 |
| Loom / Gradle | 1.20.2 / 9.9.4 (as do template) |
| GeckoLib | 5.6. `com.geckolib:geckolib-common-26.4.1` em `common/`, `com.geckolib:geckolib-fabric-26.4.1` em `fabric/` |
| Nomes | Os oficiais da Mojang: o jogo não é mais ofuscado |

### 13.4 Preferir dados a código

Em JSON: receitas, loot, tags, conquistas, encantamentos, biomas, ruído, estruturas, sons de blocos e tipo de dimensão. Código só para o que o jogo não oferece:

- uma função de densidade radial, usada tanto pela fonte de biomas `multi_noise` do jogo quanto pelo relevo;
- distribuição de estrutura com limite de raio, usada pelo Observatório. Precisa estender `RandomSpreadStructurePlacement`: `/locate`, mapas e Vagalumes ignoram qualquer outra classe;
- a checagem de chão das estruturas (seção 10);
- entidades, itens com lógica, ritual, portal e chefe.

### 13.5 Cuidados específicos da 26.4

- `SoundType` foi removido. Os sons de blocos são dados (`block_sound_set`).
- Renderizadores são registrados nos registros de cliente do próprio jogo. A Fabric API retirou os dela.
- O comportamento das camas vem dos atributos `gameplay/bed_rule` e `gameplay/straw_bed_rule` da dimensão, os dois com: dormir nunca, renascimento nunca, sem explosão, com a mensagem da seção 3.5.
- Descascar tronco virou dado (`block_transformer/axe`). Sobrescrever esse arquivo quebraria outros mods; o tronco trata o machado no próprio bloco.
- O raio de busca de estruturas é contado em células de espaçamento, não em chunks. Raio 32 com espaçamento 12 varreria mais de 4.000 células.
- Árvores trocam o bloco sob o tronco por terra comum, a menos que `below_trunk_provider` diga outra coisa.
- Muitos tutoriais e exemplos são anteriores a essas mudanças. Conferir cada API no código do jogo antes de usar.

### 13.6 Riscos e protótipos

**Todos aprovados em 22/12/2026**, sem usar nenhuma alternativa. Medições em `prototipos.md`, no projeto.

| # | Risco | Prova de sucesso | Alternativa se falhar |
|---|---|---|---|
| P1 | Biomas radiais e ilhas | Mapa de 4.000×4.000 bate com a tabela 4.2 | Faixas fixas, sem mistura |
| P2 | Névoa bloqueia só a visão dos mobs. O teste de visão do jogo usa a colisão, e a Névoa não tem | Zumbi perde o alvo atrás da Névoa; jogador atravessa | Névoa aplica efeito que reduz a detecção |
| P3 | Areia que sobe | Coluna de 40 blocos sobe sem perder itens nem derrubar o TPS | Bloco estático que só empurra o jogador para cima |
| P4 | Ritual lê a insônia antes de o jogo zerar | Critérios 3.6 passam em servidor dedicado | Contador próprio de insônia |
| P5 | Projéteis lentos ou congelados | Flecha para, retoma a direção e não dessincroniza no cliente | Destruir projéteis dentro da bolha |

---

## 14. Assets

| Tipo | Lista |
|---|---|
| Modelos animados (GeckoLib) | 8 criaturas, Tecelão, casulo |
| Modelos vestíveis | Armadura de Vigília, Manto, Asas do Crepúsculo |
| Modelos de bloco especiais | Cama, Apanhador, Portal, Altar, Cabeça, Lavanda Gigante, Engrenagem de Pedra |
| Texturas de item | 5 materiais, 6 peças de Vigília, 6 itens únicos, disco, 8 ovos de criatura |
| Sons | Ambiente por bioma, cada criatura (parada, dano, morte), avisos do chefe, sinos, correntes de ar |
| Música | Sonho, Pesadelo, chefe, disco "Insônia" |

Animações do Tecelão: voo, abrir asas, grito, mergulho, pairar, exausto, transição, morte. As engrenagens precisam girar nos dois sentidos, porque isso identifica os clones.

**Acessibilidade:** todo aviso do chefe tem sinal visual **e** sonoro, com legenda. O sentido das engrenagens nunca é a única pista.

As trilhas e os sons precisam ser originais ou ter licença que permita redistribuição. 🔷 Na 1.0 são todos sintetizados pelos geradores do projeto, no estilo que o autor aprovou em 23/12/2026: música lenta (no Sonho, uma canção de ninar em piano abafado, calma, com coro distante e sem vento nem ruído), ambientes graves e discretos, criaturas de pedra, metal e sopro, e avisos do chefe curtos e bem distintos entre si. Sons novos seguem esse estilo. O Phantom Rastejante não faz som parado, porque entregaria a camuflagem, e o Vagalume, intocável, só tem o som parado.

---

## 15. Entregas

Cada entrega é jogável e só termina com os critérios cumpridos em **servidor dedicado**, não só em um jogador.

| # | Entrega | Conteúdo | Pronta quando |
|---|---|---|---|
| 0 | Protótipos | P1 a P5 | Cada risco tem resultado registrado |
| 1 | Entrar e sair | Projeto, dimensão, 4 biomas com terreno básico, Clareira, ritual, portal, Cama | Critérios 3.6 e 4.4 passam. Lã Onírica só por comando |
| 2 | Sonho | Blocos e madeira, Allay, Carneiro, Vagalume, Apanhador, Sino de Mão | A Cama pode ser feita em sobrevivência, do zero |
| 3 | Pesadelo | Blocos, minério, 5 hostis, Vigília, Pêndulo, Ampulheta, Manto, encantamentos | O conjunto de Vigília pode ser feito em sobrevivência |
| 4 | Estruturas | As 5 estruturas, loot e mapa. A arena gera sem chefe | O mapa leva à arena em 10 seeds |
| 5 | Chefe | Tecelão, recompensas, Relógio Astral, Asas | Critérios 11.6 passam |
| 6 | Acabamento | Conquistas, sons, música, traduções, balanceamento | Um jogo completo do zero ao Fuso, sem comandos |

Depois da 1.0: módulo NeoForge e, se ainda fizer sentido, os itens cortados da seção 1.

**Testes automáticos mínimos** (GameTest): condições do ritual, destino da volta, Nuvem Densa, Pedra de Insônia, Areia do Tempo, Pêndulo em golpe fatal e no vazio, congelamento da Sentinela, trocas de fase do chefe e loot por participante.

---

## 16. Decisões para você revisar

Tudo aqui pode mudar. As primeiras têm mais impacto.

| # | Decisão | Motivo | Seção |
|---|---|---|---|
| 1 | A última Cama usada para sair vira o ponto de chegada | O spawn fixo sozinho tornaria as idas à arena longas | 3.4 |
| 2 | Relógio e Apanhador servem no ritual, mas só o Relógio garante a primeira entrada | O Apanhador exige madeira de dentro da dimensão | 3.1 |
| 3 | Sino com Membrana não invoca mais o chefe | Deixava a Ampulheta sem função | 11.2 |
| 4 | Tentar o chefe de novo é grátis até vencer | Evita refazer a coleta a cada derrota | 11.2 |
| 5 | 1 Fuso por participante | Ninguém fica sem recompensa no servidor | 11.5 |
| 6 | O Pêndulo salva sozinho no golpe fatal, só com ponto salvo ativo | Um jogador morto não consegue ativá-lo | 6.3 |
| 7 | Sentinela congelada recebe 75% menos dano, com janela após o ataque | Evita vencê-la só olhando, sem travar a progressão | 9.2 |
| 8 | Efeitos do Peitoral, das Calças e do conjunto de Vigília | Estavam sem definição | 6.2 |
| 9 | Ampulheta com 8 usos em combate | Ser descartável não compensaria o custo | 6.3 |
| 10 | Conteúdos cortados da 1.0 | Citados sem definição | 1 |
| 11 | A Sentinela congela mesmo vista através da Névoa | O roteiro dizia o contrário, mas a Névoa não tira a visão do jogador | 5.4 |
| 12 | "Penumbra" inclui os biomas de Pesadelo | Só por luz, o bônus do conjunto não funcionaria lá fora | 6.2 |
| 13 | O Pêndulo salva do vazio ao cruzar o Y mínimo | Pelo golpe fatal, o tempo do ponto sempre acabaria antes | 6.3 |
| 14 | Estruturas exigem 90% de chão | Evita estruturas no vazio | 10 |
| 15 | A Picareta de Vigília quebra Pedra de Insônia e Areia na hora | "Velocidade máxima" não dizia quanto | 6.2 |
| 16 | O pulo extra do Manto zera a queda, e planar desce 0,1 bloco por tick | Faltavam os valores | 6.3 |
| 17 | Baú final da Torre dá Âncora Temporal I a III | O nível não estava escrito, e o III não existia em lugar nenhum | 10.1 |
| 18 | Vagalumes guiam a Gazebo e Moinho | As outras estruturas ficam fora do alcance da busca deles | 9.2 |
| 19 | O Tecelão recebe um quarto do dano em voo e paira 50 ticks ao errar o Mergulho | Medido: com metade e 70 ticks a luta durava uns 3 minutos | 11.3 |
| 20 | O jogo avisa do ritual uma vez por dia, após 3 noites sem dormir, até a primeira visita | A aba de conquistas só aparece depois de entrar, então nada ensinaria | 3.1 |
| 21 | Textos usam "Superfície", como o jogo em português | "Overworld" não aparece no Minecraft traduzido | 12 |

Os números de vida, dano, loot e espaçamento são ponto de partida e só se confirmam jogando.
