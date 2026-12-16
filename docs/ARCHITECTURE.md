# Arquitetura e estratégia multiplataforma

## Estratégia de distribuição

- Android Mobile: flavor `mobile`, navegação touch-first e barras compactas.
- Android TV: flavor `tv`, launcher Leanback, alvos grandes, foco visível e ordem previsível de D-pad.
- Desktop: Compose Desktop/JVM, janela redimensionável e navegação por teclado/mouse.

Os três alvos compartilham Domain e Data. A camada Presentation é adaptada por plataforma. O Android gera dois APKs distintos por flavor.

## Camadas

1. **Domain:** Media, MediaId, MediaType e contratos de repositório sem dependência Android.
2. **Application:** casos de uso sem UI e sem detalhes de rede.
3. **Data:** DTOs, mapeadores, cache e adaptadores de provedores.
4. **Platform:** HTTP, armazenamento local, player e integração de SO.
5. **Presentation:** telas, estado de UI, navegação e acessibilidade.

## Limites dos provedores

Cada provedor autorizado deve ser implementado como adaptador isolado. DTOs do fornecedor não atravessam para Domain. Normalizar IDs, idiomas, paginação, metadados e erros. Aplicar timeout, cancelamento, rate limits e cache conforme contrato oficial.

## Player

O player é uma fronteira própria. O Domain não deve conhecer IJK, Media3 ou ExoPlayer. A plataforma escolhe o motor compatível; o adaptador converte uma sessão de reprodução autorizada para o contrato interno. Não copiar bibliotecas nativas de terceiros diretamente do APK de referência.

## Regras de UI

TV: todos os controles devem ser alcançáveis pelo D-pad, mostrar foco e evitar gestos exclusivos de toque. Mobile: back navigation, alvos acessíveis e layouts compactos. Desktop: atalhos, foco de teclado, hover e redimensionamento.

## Status

Os módulos Domain/Data e as três shells de UI têm uma primeira implementação demonstrativa. Catálogo real, dados de provedor, reprodução, persistência, sincronização e testes de contrato dependem do contrato oficial/API autorizada.
