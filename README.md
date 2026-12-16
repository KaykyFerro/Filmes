# CART3R

Plataforma de catálogo multimídia com experiências separadas para Android Mobile, Android TV e Desktop.

## Plataformas

| Distribuição | Build variant / target | Experiência |
|---|---|---|
| Android Mobile | `mobileDebug` / `mobileRelease` | Navegação por toque, busca e catálogo |
| Android TV | `tvDebug` / `tvRelease` | Navegação por controle remoto, foco e layout 10-foot |
| Desktop | Compose Desktop / JVM | Janela redimensionável, mouse e teclado |

O Android usa `minSdk 26`. Mobile e TV são flavors independentes do mesmo módulo Android; domínio e contratos de dados são compartilhados. Desktop é um alvo JVM separado.

## Arquitetura

- **Domain:** entidades, value objects, regras e contratos de repositório.
- **Application:** casos de uso e orquestração.
- **Data:** normalização de DTOs e adaptadores de provedores autorizados.
- **Platform:** armazenamento, rede e integração específica de cada sistema.
- **Presentation:** interfaces específicas de Mobile, TV e Desktop.

## Estado real da implementação

Implementado nesta fundação:
- módulos Domain e Data em Kotlin/JVM compartilhados entre Android e Desktop;
- catálogo local demonstrativo para validar a interface;
- flavors Android Mobile e Android TV;
- tela inicial adaptada a toque e D-pad;
- interface Desktop com busca e navegação;
- testes iniciais e CI para compilar os três alvos.

Ainda não implementado:
- APIs de catálogo/reprodução dos APKs de referência;
- autenticação e sessão de provedor;
- favoritos e histórico persistentes;
- temporadas, episódios e player integrado;
- sincronização entre dispositivos;
- builds release assinados.

O catálogo mostrado no app é fictício e existe apenas para validar a UI. Não há integração de reprodução escondida atrás dele.

## APKs de referência analisados

Consulte [docs/APK-ANALYSIS.md](docs/APK-ANALYSIS.md). O arquivo nomeado `Unitv_v4.14.1...` reporta um package diferente no AndroidManifest (`com.naughty.cinegato`), então não foi tratado automaticamente como UniTV. O APK `unitvbox.apk` é o que se identifica como `com.global.unitviptv`.

A análise estática encontrou bibliotecas e hosts, mas não um contrato público/documentado que permita implementar com segurança o catálogo ou a reprodução. Consulte [docs/DATA-PROVIDER-INTEGRATION.md](docs/DATA-PROVIDER-INTEGRATION.md) para os requisitos da integração.

## Build local

Requisitos:
- JDK 17
- Android SDK Platform 35 e Build Tools 35.0.0
- Gradle 8.9 (o projeto ainda não inclui Gradle Wrapper)
- Android Studio recente, opcional para abrir e depurar o projeto

Com Gradle 8.9 instalado:

```bash
gradle :core:domain:test :core:data:test
gradle :app-android:assembleMobileDebug
gradle :app-android:assembleTvDebug
gradle :app-desktop:compileKotlinJvm
```

Saídas Android:
- `app-android/build/outputs/apk/mobile/debug/`
- `app-android/build/outputs/apk/tv/debug/`

Release:
- `gradle :app-android:assembleMobileRelease`
- `gradle :app-android:assembleTvRelease`
- `gradle :app-android:bundleMobileRelease`
- `gradle :app-android:bundleTvRelease`

Configure assinatura localmente antes de distribuir builds release. Não adicione keystore, senhas, tokens ou certificados ao Git.

## Segurança

A aplicação usa HTTPS por padrão (`usesCleartextTraffic=false`) e não herda permissões invasivas dos APKs analisados. Integre somente serviços para os quais você tenha autorização e credenciais próprias.
