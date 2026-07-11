# Ender Compass — plano técnico

Base: Minecraft 1.21.1, NeoForge 21.1.235, NeoGradle 7.1.36, Parchment
2024.11.17 e Java 21.

1. Registrar `CompassMemory` como Data Component persistente e sincronizado,
   usando `Codec` e `StreamCodec`; manter records imutáveis para âncoras.
2. Alterar os componentes padrão de `minecraft:compass` e
   `minecraft:recovery_compass` via `ModifyDefaultComponentsEvent`. Isso fornece
   pilha 1 e durabilidade sem substituir os registros vanilla e sem mixin.
3. Tratar registro e abertura pelo evento oficial `PlayerInteractEvent`; toda
   mutação acontece no servidor. Um `SavedData` por dimensão associa posição,
   tipo e UUID e impede que recolocar o bloco ressuscite uma memória antiga.
4. Abrir um `AbstractContainerMenu` associado ao slot e a um UUID do próprio
   componente. Pacotes só carregam UUIDs de entradas; coordenadas nunca são
   aceitas do cliente.
5. Implementar seleção/remoção/combustível no menu e canalização no servidor.
   Teleporte revalida identidade, bloco, combustível, carga, durabilidade e
   chegada segura imediatamente antes do commit.
6. Modificar a Smithing Table por evento/menu oficial se a versão expuser hook
   transacional suficiente. Se não expuser, isolar um mixin mínimo no menu —
   nunca no item — porque preservar a fonte contradiz o consumo fixo vanilla.
7. Rotação: registrar `RangeSelectItemModelProperty`/property equivalente no
   cliente, mantendo os modelos vanilla e retornando ausência de sinal fora da
   dimensão ou quando inválida.
8. Configuração SERVER, traduções, assets, GameTests e testes unitários; executar
   `build`, datagen, GameTest server e smoke-test de servidor dedicado.

## Riscos confirmados

- A durabilidade é propriedade do stack/default component, por isso a alteração
  global deve acontecer antes do congelamento dos registros.
- A fonte preservada na clonagem não é representável por uma receita de
  smithing puramente declarativa; exige uma transação de menu autoritativa.
- Não se deve forçar chunk para navegação. Apenas a conclusão de teleporte pode
  usar ticket temporário e deve removê-lo em `finally`.
