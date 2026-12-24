# Plano: segunda rodada do Bicho-Papão

> Execução na própria sessão (superpowers:executing-plans), com um revisor independente no fim.

**Desenho:** `desenho-entrega-11-revisao.md`, aprovado pelo autor em 24/12/2026. **Ramo:** `entrega-11`. **Versão:** `2.0.0-alpha.2`.

**Regras gerais:** `common/` sem `net.fabricmc`; nada vai para a `main`; não tocar em `fabric/runs/client`; um Minecraft por vez; todo som com legenda, todo texto em pt e en; cada ataque novo com teste do aviso, do efeito e da resposta.

## Decisões de construção

| Tema | Decisão |
|---|---|
| Esconderijos | Ordem fixa: 0 baú, 1 leste, 2 sul, 3 oeste, 4 cama. `Hideout.Kind {WARDROBE, BED, CHEST}` e `Hideout.Mood {CALM, STIR, PEEK, FAKE, BURST, SHUT}` pela rede |
| Lugares | Cama 3 blocos ao norte (vão em z de -11 a -5). Baú em x de 8 a 12, z de -12 a -10, com 2 de altura e tampa; por dentro, barreiras |
| Ordem dos ataques | O que serve e saiu há mais tempo, nunca o último. Com os seis abajures acesos, o Sopro passa à frente |
| Descanso | Depois de um ataque longo, pelo menos 20 ticks até o próximo |
| Puxão | Entidade `grabbing_arm`, com vida própria: um golpe ou chão com luz 8 a desfaz |
| Cabides | Uma entidade só, `thrown_hanger`, para o chefe e para o jogador |
| Coragem | Efeito `courage`, dado pela caixa de música; a conta de dano fica em `BogeymanRules` |
| Prêmio | Guardado na caixa de música, entregue ao tocar no baú. Tabelas `gameplay/bogeyman_first` e `bogeyman_again` |
| Abajur de Cabeceira | Ponto de interesse próprio. Criaturas da tag `#somnium:night_light_wary` não nascem nem entram a até 8 blocos |

## Tarefas

1. **Quarto.** `RoomLayout`, `estruturas.py`, `Hideout`, janelas com luz 3. Testes: quatro giros, `nadaNoMesmoLugar`, trancar o baú, luz do piso com 6, 4, 2 e 0 abajures.
2. **Coragem.** Efeito, ícone, `golden` nos abajures. Testes: seis acesos dão o efeito, um apagado o tira em 100 ticks, dano 10 vira 13 e 10 vira 8.
3. **Ataques.** Regras, `Grab`, `Jack`, `Hangers`, `Ceiling`, `Seek`. Testes de aviso, efeito e resposta em cada um.
4. **Prêmio.** Cabide do Papão, Abajur de Cabeceira, capuz, pelúcia, tabelas, XP dos dois chefes. Testes: prêmio por jogador, uma vez só, sobrevive a reinício; o cabide volta e nunca se perde; hostil não nasce nem entra perto do abajur.
5. **Modelos.** Blockbench: baú, colcha, braço, cabide, capuz, pelúcia, abajur e as animações novas do chefe.
6. **Sons.** Um por ação nova, com legenda e crédito.
7. **Fachada.** Volume, foto para o autor, e só então o acabamento.
8. **Prova.** Dez lutas medidas, fotos, suíte, revisão independente, aceite.

## Foco da revisão

- O chefe no teto ou no ar quando o quarto reinicia, o servidor cai ou ele é atordoado.
- Jogador agarrado que morre, sai, entra em barco ou é puxado contra um bloco.
- Cabide do jogador: dono que morre, sai ou troca de dimensão; chunk descarregado com ele no ar.
- Prêmio: inventário cheio, jogador ausente na vitória, dois tocando no baú ao mesmo tempo.
- Esconde-esconde com quatro esconderijos trancados.
