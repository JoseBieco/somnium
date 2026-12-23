# Somnium

Mod de Minecraft 26.4.1 para Fabric. Acrescenta o Plano da Insônia, uma dimensão de ilhas flutuantes a que se chega ficando sem dormir.

O que o mod é, como instalar e os limites conhecidos estão em [docs/pagina-do-mod.md](docs/pagina-do-mod.md).

## Compilar e testar

Precisa do Java 25.

```
./gradlew build                      # jar em fabric/build/libs
./gradlew :common:test               # regras puras, textos e arquivos de som
./gradlew :fabric:runGameTest        # testes dentro do jogo, sem tela
./gradlew :fabric:runClientGameTest  # testes com tela
```

## Onde está cada coisa

- `common/`: o mod. Não importa nada de Fabric nem de NeoForge.
- `fabric/`: a ligação com o Fabric e os testes dentro do jogo.
- `docs/somnium-especificacao.md`: o que o mod deve fazer.
- `docs/ferramentas/`: geradores de texturas, criaturas, estruturas, sons e músicas.

Licença [MIT](LICENSE).
