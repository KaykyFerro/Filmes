# UniTV Windows

Lançador Windows de arquivo único para executar o APK original do UniTV Free dentro do BlueStacks. O instalador/lançador incorpora o APK no executável, instala-se no perfil do usuário, cria atalhos e automatiza a instalação/abertura do pacote no Android runtime.

> **Isto não converte o aplicativo Android em código nativo Windows.** O UniTV continua sendo o APK original e é executado no BlueStacks. O BlueStacks é um runtime de terceiros e deve ser instalado separadamente a partir do site oficial.

## Requisitos

- Windows 10/11 x64.
- BlueStacks 5 instalado.
- Uma instância Android 13 (Beta) com ABI personalizada **ARM 64-bit**. O APK traz bibliotecas ARM64 e ARMv7; uma instância sem ABI ARM não executará essas bibliotecas nativas.
- Virtualização de hardware habilitada no firmware/Windows.

A documentação oficial do BlueStacks descreve a seleção de Android 13 (Beta) e ABI personalizada ARM 64-bit:
https://support.bluestacks.com/hc/pt-br/articles/360058929011-O-que-é-Application-Binary-Interface-ABI-no-BlueStacks-5

Download oficial do BlueStacks:
https://www.bluestacks.com/download.html

## Uso

1. Instale o BlueStacks 5 pelo site oficial.
2. No Multi-instance Manager, crie uma instância Android 13 (Beta), selecione ABI personalizada ARM 64-bit e conclua o download.
3. Execute UniTV.exe.
4. Na primeira execução, o lançador instala-se em %LOCALAPPDATA%\Programs\UniTVWindows, extrai o APK embutido, cria atalhos no Desktop e no Menu Iniciar, instala o aplicativo no BlueStacks e abre o UniTV.
5. Nas próximas execuções, use o atalho **UniTV**.

O programa não altera o APK, não modifica o wrapper de proteção, não oculta o ambiente virtualizado, não contorna DRM/autenticação e não extrai nem injeta credenciais.

## APK

O arquivo assets/Unitv.apk é deliberadamente excluído do Git. O executável de distribuição é construído localmente a partir do APK fornecido, evitando publicar o binário proprietário no repositório público.

SHA-256 validado do APK fornecido:

a35e4ef9494b1241686f86afdc83deefa0ef6bce874bab946db015cdf5f2bb16

Para compilar a partir do código-fonte, coloque o APK validado em assets/Unitv.apk e execute .\build.ps1 em PowerShell com Go instalado.

## Limitações

- Não é um port nativo; a janela do player continua sendo fornecida pelo BlueStacks.
- A primeira execução exige o BlueStacks e a instância ARM64 configurada.
- O aplicativo pode exigir conta, ativação, configuração ou disponibilidade do próprio serviço. O lançador não contorna esses requisitos.
- Compatibilidade de login, catálogo e reprodução precisa ser validada no Windows real com o serviço online. A compilação do lançador não comprova que o serviço do UniTV esteja operacional.

## Desinstalação

Execute UniTV.exe --uninstall a partir do terminal para remover o lançador e seus atalhos. A instância BlueStacks e os dados do app não são removidos.
