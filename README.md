# CART3R

Plataforma de catálogo multimídia com experiências separadas para Android Mobile, Android TV e Desktop.

## Plataformas

| Distribuição | Build variant / target | Experiência |
|---|---|---|
| Android Mobile | `mobileDebug` / `mobileRelease` | Navegação por toque, busca e catálogo |
| Android TV | `tvDebug` / `tvRelease` | Navegação por controle remoto, foco e layout 10-foot |
| Desktop | Compose Desktop / JVM | Janela redimensionável, mouse e teclado |

O Android usa `minSdk 26`. Mobile e TV são flavors independentes do mesmo módulo Android; domínio e contratos de dados são compartilhados. Desktop é um alvo JVM separado.

## Downloads

<details>
<summary><strong>Build com player e fontes M3U · CI #76 · 16/12/2026</strong></summary>

Os pacotes abaixo foram gerados a partir do commit `2c09bc9688563f8b9aae505729f726e84a8696e5`. O job Android concluiu com sucesso (testes, Mobile APK, TV APK e compilação Desktop). O instalador Windows também foi empacotado e enviado como artefato.

| Plataforma | Download | Conteúdo |
|---|---|---|
| Android Mobile + Android TV | [Baixar APKs (.zip)](https://github.com/KaykyFerro/Filmes/actions/runs/49716332074/artifacts/16961572312) | APKs `mobileDebug` e `tvDebug` com importação M3U e player HLS/MP4 |
| Windows Desktop | [Baixar instalador (.zip)](https://github.com/KaykyFerro/Filmes/actions/runs/49716332074/artifacts/16962630973) | MSI com catálogo, capas e importação M3U; reprodução encaminhada ao VLC instalado |

**Android:** extraia o ZIP e instale o APK correspondente ao dispositivo. Abra a seção **Fontes**, informe uma URL M3U HTTPS autorizada e carregue a playlist. Escolha um item para abrir o player.

**Windows:** extraia o ZIP e execute o MSI. Para reproduzir, instale o [VLC](https://www.videolan.org/vlc/), abra **Fontes**, importe a playlist e clique em **Assistir**. O VLC abre como aplicativo externo, não dentro da janela CART3R.

> **Importante:** estes são artefatos de depuração, não builds release assinados para distribuição pública. Os artefatos do GitHub Actions expiram em **16/03/2027**. Para consultar outras execuções e builds futuros, acesse [GitHub Actions](https://github.com/KaykyFerro/Filmes/actions).

[Ver execução CI #76](https://github.com/KaykyFerro/Filmes/actions/runs/49716332074)

</details>

## Fontes de vídeo e reprodução

A versão 0.3.1 adiciona a seção **Fontes** para importar uma playlist M3U fornecida pelo usuário:
- Carregamento de playlist M3U por URL HTTPS.
- Leitura de `#EXTINF`, título, grupo/categoria e logotipo.
- Limite de 5 MB, timeouts de conexão/leitura, redirecionamentos HTTPS limitados e remoção de streams duplicados.
- Apenas URLs HTTPS são aceitas para evitar downgrade para tráfego sem criptografia.
- Android Mobile e Android TV usam Media3 1.6.1/ExoPlayer com interface de reprodução integrada, suporte a HLS e formatos progressivos compatíveis. A versão 1.6.1 foi escolhida para manter a compatibilidade com o compileSdk 35 configurado no projeto.
- Windows Desktop abre a URL no VLC instalado no computador. O VLC é um pré-requisito separado; o instalador CART3R não distribui as bibliotecas nativas do VLC.

A playlist precisa ser fornecida por um serviço ao qual o usuário tenha acesso autorizado. Essa integração é um formato de fonte genérico, **não uma implementação das APIs privadas da UniTV ou do FilmBR**. Os APKs analisados não forneceram documentação pública suficiente para confirmar os contratos dos seus backends. O CART3R não contorna autenticação, DRM ou controles de acesso.

## Fonte de dados conectada

O adaptador `CinemetaMediaRepository` já consulta o catálogo público do Cinemeta:
- Destaques de filmes e séries.
- Busca remota por título.
- Metadados detalhados por ID.
- Sinopse, ano, gêneros, pôster e imagem de fundo.
- Nota IMDb, direção, elenco, duração, país e episódios quando fornecidos pelo catálogo.
- Filtros de populares, lançamentos, avaliação e gênero.
- Normalização para o modelo interno `Media`.

O aplicativo Android Mobile/TV e o Desktop já usam essa fonte em vez do repositório demonstrativo. As consultas são feitas por HTTPS, com limites de timeout e tamanho de resposta. O catálogo é metadado, não fonte de reprodução.

Cinemeta publica recursos `catalog` e `meta`; o manifesto atual não declara `stream`. Por isso, CART3R não inventa URL de vídeo nem tenta extrair streams do catálogo.

## Arquitetura

- **Domain:** entidades, value objects, regras e contratos de repositório.
- **Application:** casos de uso e orquestração.
- **Data:** normalização de respostas JSON e adaptadores dos provedores.
- **Platform:** rede, armazenamento e integração específica de cada sistema.
- **Presentation:** interfaces específicas de Mobile, TV e Desktop.

## Estado real da implementação

Implementado:
- módulos Domain e Data compartilhados;
- adaptador HTTP JSON por HTTPS;
- integração Cinemeta para catálogo, busca e detalhes;
- testes unitários com respostas simuladas e testes de mapeamento;
- flavors Android Mobile e Android TV;
- UI adaptada a toque e D-pad;
- consulta online e pesquisa remota nas duas experiências Android;
- Desktop com consulta online, busca e painel de detalhes;
- workflow de CI.

Ainda não implementado:
- endpoints privados do UniTV/FilmBR;
- autenticação de provedor ou API key privada;
- temporada/episódios detalhados além do que o catálogo fornece;
- player e streams licenciados;
- favoritos/histórico persistentes;
- sincronização entre dispositivos;
- builds release assinados.

O repositório mantém o catálogo de demonstração para testes locais, mas ele não é usado como fonte principal na UI atual.

## APKs de referência analisados

Consulte [docs/APK-ANALYSIS.md](docs/APK-ANALYSIS.md). O `unitvbox.apk` é o pacote que se identifica como `com.global.unitviptv`. O arquivo chamado `Unitv_v4.14.1...` identifica-se como Cinegato no manifesto. FilmBR apresenta recursos de vídeo e filme/série, mas não expõe um contrato de API pública documentado.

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

O aplicativo Android permite somente HTTPS (`usesCleartextTraffic=false`) e não herda permissões invasivas dos APKs analisados. O adaptador Cinemeta não pede senha ou token. Para provedores que exigem credenciais, use credenciais emitidas para o CART3R e guarde-as fora do Git.
