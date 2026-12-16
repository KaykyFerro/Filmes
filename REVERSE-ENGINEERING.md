# Engenharia reversa estática — UniTV Free 5.9.0

## Identificação

| Campo | Resultado |
|---|---|
| Arquivo | `Unitv.apk` |
| Tamanho | 36.856.982 bytes |
| SHA-256 | `a35e4ef9494b1241686f86afdc83deefa0ef6bce874bab946db015cdf5f2bb16` |
| Package ID | `com.integration.unitvsiptv` |
| Versão nas strings | `5.9.0` / `5.9.0.00` |
| Launcher Activity | `com.interactive.brasiliptv.ui.activity.WelcomeActivity` |

O certificado do pacote mostra o sujeito `C=86, ST=GD, L=SZ, O=XXL, OU=OTT, CN=xxl`. Esse campo é apenas metadado do certificado e não valida a identidade comercial do fornecedor.

## Proteção do pacote

O APK contém um `classes.dex` de aproximadamente 30,2 MB, mas a tabela DEX declara somente sete classes:

- `com.secneo.apkwrapper.AP`
- `com.secneo.apkwrapper.AW`
- `com.secneo.apkwrapper.CP`
- `com.secneo.apkwrapper.H`
- `com.secneo.apkwrapper.H$a`
- `com.secneo.apkwrapper.a`
- `com.secneo.apkwrapper.b`

As classes da aplicação aparecem em strings e referências, porém não como uma base de código Java/Kotlin comum que possa ser simplesmente recompilada. O pacote inclui ainda:

- `assets/info.y` (10.382 bytes), recurso binário.
- `assets/meta-data/manifest.mf` (40.339 bytes), conteúdo não legível como manifesto-fonte.
- `assets/meta-data/rsa.pub` e `rsa.sig`.
- `libDexHelper.so`, `libdexjni.so` e `libranger-jni.so`.

O recurso `info.y` contém marcadores de ferramentas como Xposed/EdXposed, Frida, dump de DEX e unpackers. Isso é consistente com proteção contra instrumentação e extração. Esta análise não tenta neutralizar tais mecanismos.

Também surgem strings `is_emulator`, `is_rooted`, `goldfish` e `isDebuggerConnected`. Elas sugerem verificações de ambiente, mas, como a implementação está protegida, a presença das strings não prova isoladamente como cada verificação é aplicada.

## Motor de reprodução

Bibliotecas identificadas:

- `libijkplayer.so`
- `libijkffmpeg.so`
- `libijksdl.so`
- `libranger-jni.so`

ABIs empacotadas: `arm64-v8a` e `armeabi-v7a`. Não há pastas de bibliotecas `x86` ou `x86_64`.

A tabela de strings contém nomes como `PlayInfo`, `ProgramInfo`, `Sources`, `RangerBean`, `CdnListBeanResult`, `cdn_list`, `cdn_type`, `main_addr`, `peer_num`, `recv_peer_bytes`, `send_peer_bytes`, `live_pcdn_mode` e `icdnLicense`. Isso indica uma camada de reprodução com seleção de fonte/CDN e componentes relacionados a PCDN/peer. Não permite afirmar qual mecanismo é usado para cada título ou sessão.

## Descoberta dinâmica do serviço

Foram encontrados **90 caminhos de API**. O formato das URLs é:

```text
{agreement}://{ip}/api/portalCore/...
```

Também existem propriedades:

- `appApi.dns`
- `appApi.host_ip`
- `appApi.link`
- `appApi.scheme`
- `appApi.session`
- `appApi.titan_ver`
- `appApi.uri`

As rotas `v14/getSlbInfo` e `v15/getSlbInfo`, junto dos modelos `GetSlbInfoBean` e `GetSlbInfoBeanResult`, parecem participar da descoberta/seleção de servidores. Isso é uma inferência baseada nos nomes, não uma especificação de protocolo confirmada.

### Inicialização e autenticação

- `/api/portalCore/v14/getSlbInfo`
- `/api/portalCore/v15/getSlbInfo`
- `/api/portalCore/v3/snToken`
- `/api/portalCore/terminalAuth`
- `/api/portalCore/v8/active`
- `/api/portalCore/v8/login`
- `/api/portalCore/v9/getAuthInfo`
- `/api/portalCore/pwdCheck`
- `/api/portalCore/register`
- `/api/portalCore/qr/token`
- `/api/portalCore/qr/allowLogin`
- `/api/portalCore/v5/qr/getResult`
- `/api/portalCore/v5/heartbeat`
- `/api/portalCore/v5/loginOut`

Os modelos associam chamadas a campos como `userToken`, mas não há documentação suficiente para reconstruir emissão, assinatura, expiração e autorização de uma sessão.

### Catálogo e pesquisa

- `/api/portalCore/getHome`
- `/api/portalCore/getRecommendColumnContents`
- `/api/portalCore/v3/getColumnContents`
- `/api/portalCore/v3/getColumnRecommendResource`
- `/api/portalCore/v3/getShelveData`
- `/api/portalCore/v3/getRecommends`
- `/api/portalCore/v4/getItemData`
- `/api/portalCore/v3/getProgram`
- `/api/portalCore/v3/filterByContent`
- `/api/portalCore/v3/filterGenre`
- `/api/portalCore/v3/searchByName`
- `/api/portalCore/v3/searchByContent`
- `/api/portalCore/getPerson`
- `/api/portalCore/getItemByPerson`
- `/api/portalCore/getNextColumns`

### Reprodução

- `/api/portalCore/v10/startPlayVOD`
- `/api/portalCore/v6/getLiveData`
- `/api/portalCore/v4/startPlayLive`
- `/api/portalCore/v6/startPlayBTV`
- `/api/portalCore/getAllbackProgram`

Há nomes de campos como `totalPlayUrlList`, `playUrl`, `realPlayUrl`, `cdn_list`, `cdn_type` e `main_addr`. Isso não fornece URLs de conteúdo válidas, regras de autorização ou licenças.

### Favoritos, assinatura e perfis

- `/api/portalCore/v2/addFavorite`
- `/api/portalCore/getFavorite`
- `/api/portalCore/delFavorite`
- `/api/portalCore/addSubscribe`
- `/api/portalCore/getSubscribe`
- `/api/portalCore/delSubscribe`
- `/api/portalCore/v2/getFree`
- `/api/portalCore/package/getOrderInfo`
- `/api/portalCore/package/getPackageCustomization`
- `/api/portalCore/device-management/getDevice`
- `/api/portalCore/device-management/deleteDevice`

### EPG e partidas

- `/api/portalCore/epg/v2/getAllMatch`
- `/api/portalCore/epg/v2/getLineUps`
- `/api/portalCore/epg/v2/getMatchDetail`
- `/api/portalCore/epg/v2/getScoreboard`
- `/api/portalCore/epg/v2/getShelveMatch`
- `/api/portalCore/epg/v2/getTeamEvent`
- `/api/portalCore/epg/v3/getFootballMatch`
- `/api/portalCore/epg/v4/getNearestMatch`
- `/api/portalCore/epg/v5/getNearestMatch`

### Outras rotas

O pacote também inclui rotas de cupons, telefone/e-mail, feedback, anúncios, configuração e dispositivos: `apkQueryCoupon`, `apkReceiveCoupon`, `bindPhone`, `checkVerifiCode`, `emailResetPassNotice`, `feedback/userFeedBack`, `adserver/v3/get_content`, entre outras.

## Navegação identificada

O arquivo `assets/therouter/routeMap.json` lista módulos de:

- Home
- Detalhes e categorias VOD
- Tópicos
- Centro do usuário e compras
- Downloads
- Lista Smart TV

## O que falta para um cliente nativo

A análise recuperou a arquitetura e nomes de rotas, mas não recuperou:

1. Host/base URL dinâmico e mecanismo de descoberta completo.
2. Esquemas JSON completos e parâmetros obrigatórios.
3. Algoritmo de assinatura/validação das requisições.
4. Contrato oficial de autenticação e sessão para um cliente Windows.
5. Regras de DRM/licenças e URLs de mídia autorizadas.
6. Política de dispositivos, limites simultâneos e direitos de reprodução.

Sem esses itens, um app Windows só poderia apresentar uma interface vazia ou um player genérico. Um executável que prometa catálogo e reprodução originais com base apenas nestas strings estaria inventando o que não foi encontrado.

## Caminho permitido para continuar

O cliente pode ser escrito nativamente com WinUI 3/WPF e Media Foundation/libmpv, mas a integração de catálogo e reprodução precisa ser fornecida ou autorizada pelo fornecedor. Não é adequado remover SecNeo, contornar autenticação, burlar DRM/licenças, ocultar emuladores ou reutilizar tokens/configurações privadas obtidas de outro dispositivo.

**Conclusão:** não existe código Windows escondido no APK. Há um cliente Android protegido que consulta uma infraestrutura remota dinâmica. Os 90 caminhos encontrados são pistas de arquitetura, não um contrato público completo.
