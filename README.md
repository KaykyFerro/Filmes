# UniTV Windows Native

Projeto de investigação para um cliente **nativo de Windows** do UniTV Free.

> **Estado atual: bloqueado na integração do serviço.** O APK fornecido é Android e protegido. Este repositório não contém nem anuncia um EXE funcional do UniTV. O lançador anterior que chamava BlueStacks foi removido porque não atendia ao requisito de executar sem Android.

## O que foi confirmado no APK 5.9.0

- Pacote: `com.integration.unitvsiptv`
- Launcher: `com.interactive.brasiliptv.ui.activity.WelcomeActivity`
- SHA-256 do arquivo analisado: `a35e4ef9494b1241686f86afdc83deefa0ef6bce874bab946db015cdf5f2bb16`
- 90 caminhos de API aparecem nas strings do APK.
- O DEX declara apenas sete classes do wrapper SecNeo; a lógica de negócio não está disponível como código Java/Kotlin normal recompilável.
- A base das rotas é dinâmica: `{agreement}://{ip}/api/...`. O APK contém campos como `appApi.dns`, `appApi.host_ip`, `appApi.scheme` e `appApi.session`.
- A reprodução referencia IJKPlayer, FFmpeg, CDN/PCDN e `libranger-jni.so`.
- As bibliotecas nativas empacotadas são ARM64 e ARMv7.

Veja [REVERSE-ENGINEERING.md](REVERSE-ENGINEERING.md) para os detalhes, as rotas identificadas e os limites da análise.

## O que falta para um cliente Windows real

O cliente pode ser escrito para Windows sem executar Android, mas precisa de uma interface autorizada com o serviço. A análise estática não revela a especificação completa de:

1. Descoberta do host/base URL e regras de failover.
2. Autenticação de cliente Windows, sessão e assinatura das requisições.
3. Payloads e esquemas de resposta completos para catálogo, temporadas e episódios.
4. URLs de reprodução, licenças de mídia, headers e política de renovação.
5. Regras de autorização, dispositivos e telas simultâneas.

Esses contratos precisam vir do fornecedor ou de documentação/SDK autorizado. Não serão inventados nem obtidos removendo SecNeo, contornando autenticação, DRM ou verificações de integridade.

## Arquitetura proposta quando houver contrato autorizado

- **Interface:** WinUI 3 ou WPF.
- **Aplicação:** catálogo, busca, detalhes, favoritos e histórico.
- **Integração:** adaptador HTTP para os endpoints oficialmente autorizados.
- **Player:** Media Foundation ou libmpv integrada à janela.
- **Distribuição:** um instalador Windows `.exe`, sem APK, ADB, BlueStacks, Android ou ZIP.

## Como está o repositório

Este repositório contém a análise técnica e a especificação do cliente nativo. Não há build de distribuição enquanto a integração do serviço não puder ser implementada e testada de ponta a ponta.
