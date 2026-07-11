# Ender Compass

Mod NeoForge para Minecraft Java 1.21.1 que expande os itens vanilla Compass e
Recovery Compass com memória persistente baseada em Data Components.

## Estado

Este repositório contém a fundação compilável: MDK oficial, configuração de
servidor, alteração segura dos componentes padrão dos itens vanilla, modelo de
dados imutável/validado e traduções. O fluxo completo de âncoras, menu,
teletransporte e Smithing Table ainda não está implementado; veja `PLAN.md`.

## Desenvolvimento

Requer JDK 21.

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
./gradlew build
./gradlew runClient
./gradlew runServer
./gradlew runGameTestServer
./gradlew runData
```

O artefato é gerado em `build/libs/`.

## Decisões

- Nenhum item substituto e nenhum mixin: `ModifyDefaultComponentsEvent` altera
  pilha/durabilidade dos registros vanilla.
- Dados particulares usam `DataComponentType` persistente e sincronizado, com
  `Codec`, `StreamCodec`, limites e cópias imutáveis.
- A futura rede será autoritativa no servidor; o cliente nunca fornecerá uma
  coordenada de teletransporte.
