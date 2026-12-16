# CART3R Android

Plataforma multiplataforma de catálogo e reprodução de filmes e séries, com experiências para Android Mobile, Android TV e Desktop.

> O repositório começa como uma fundação de produto. Adaptadores específicos dos APKs de referência só devem ser implementados depois da análise dos binários e da confirmação de que as APIs/fontes podem ser usadas legalmente. Nenhuma URL, chave, conta ou endpoint foi presumido.

## Plataformas

| Alvo | Interface | Entrada principal |
|---|---|---|
| Android Mobile | Compose adaptativo, navegação inferior, detalhes e busca | Toque |
| Android TV | Compose for TV / layout 10-foot, foco visível e trilhos horizontais | Controle remoto / D-pad |
| Desktop | Compose Desktop, layout amplo e atalhos | Mouse / teclado |

Os três alvos compartilham domínio e contratos de dados. A apresentação é específica por dispositivo.

## Arquitetura

- **Domain:** entidades, value objects, políticas e contratos de repositório.
- **Application:** casos de uso e orquestração.
- **Data:** DTOs, mapeadores e implementações de repositório.
- **Platform:** armazenamento e integrações específicas da plataforma.
- **Presentation:** componentes e navegação de cada experiência.

Princípios: Clean Architecture, DDD pragmático, SOLID, dependências apontando para o domínio e composição explícita.

## Estado inicial

Esta fundação contém:
- catálogo demonstrativo local para validar UI e navegação;
- interfaces de repositório para trocar o catálogo por fontes reais;
- separação visual Mobile / TV / Desktop;
- testes unitários do domínio;
- workflow de CI para validar o projeto.

Não contém scraping, credenciais, bypass de DRM, nem integração extraída dos APKs. A análise das duas amostras é uma etapa necessária antes de implementar os adaptadores.

## Requisitos

- JDK 17+
- Android Studio recente com SDK Android instalado
- Gradle Wrapper gerado/validado pelo ambiente de build

## Build

Após abrir o projeto no Android Studio ou instalar o Gradle:
- Android debug: `./gradlew :app-android:assembleDebug`
- Android release APK: `./gradlew :app-android:assembleRelease`
- Android App Bundle: `./gradlew :app-android:bundleRelease`
- Testes: `./gradlew test`

O módulo Desktop e os comandos finais de empacotamento devem ser validados no runner com JDK/SDK compatíveis. Não publique builds release sem configurar assinatura em propriedades locais ou secrets do CI.

## Próximas etapas para integrar os APKs

1. Receber os dois APKs como anexos.
2. Identificar package/application IDs, manifests, permissões, bibliotecas e fluxos de rede.
3. Mapear as fontes de catálogo e seus termos de uso.
4. Definir um adaptador por provedor, com timeout, cache, erros tipados e testes de contrato.
5. Reproduzir a linguagem visual observável do Uni TV sem copiar código proprietário ou recursos protegidos indevidamente.
6. Testar em telefone, Android TV real/emulador e desktop.

## Segurança e conformidade

Use somente APIs e fontes autorizadas. Não armazene tokens no repositório. Respeite autenticação, direitos de conteúdo e restrições de distribuição. Mantenha URLs e chaves em configuração segura, nunca hardcoded.
