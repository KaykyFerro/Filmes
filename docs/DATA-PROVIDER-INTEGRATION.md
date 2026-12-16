# Integração de fontes de dados

## Fonte implementada: Cinemeta

Cinemeta é um add-on oficial do ecossistema Stremio que oferece catálogo e metadados para filmes e séries. O manifesto em `https://v3-cinemeta.strem.io/manifest.json` declara recursos `catalog` e `meta`, além de tipos `movie` e `series`.

Base URL: `https://v3-cinemeta.strem.io`

Rotas usadas:
- `GET /catalog/movie/top.json`
- `GET /catalog/series/top.json`
- `GET /catalog/{type}/top/search={encodedQuery}.json`
- `GET /meta/{type}/{id}.json`

O adaptador encontra-se em `core/data/.../CinemetaMediaRepository.kt`. O transporte HTTP:
- exige HTTPS;
- usa timeouts de conexão/leitura;
- limita respostas a 5 MiB;
- identifica status HTTP sem expor o corpo de erro;
- recebe JSON e converte para o modelo Domain.

Metadados normalizados: ID IMDb, título, tipo, sinopse, URL do pôster, imagem de fundo, ano, gêneros, nota IMDb, diretores, elenco, duração e país. Quando o objeto de série contém `videos`, os episódios também são mapeados com ID, temporada, número, título, data, resumo e miniatura.

Catálogos declarados no manifesto e suportados pelo adaptador:
- `top`: populares;
- `year`: lançamentos por ano (o parâmetro `genre` do provedor representa o ano neste catálogo);
- `imdbRating`: mais bem avaliados;
- extras `search`, `genre` e `skip` para pesquisa, filtro e paginação.

O Android e o Desktop expõem os filtros populares, lançamentos, avaliação e gêneros. O contrato de dados também aceita deslocamento `skip` para carregar páginas adicionais.

**Limitação:** Cinemeta não declara o recurso `stream` no manifesto atual. Esta integração não fornece reprodução de vídeo, links HLS/DASH, nem acesso a catálogos de provedores fechados.

## O que foi encontrado nos APKs

### UniTV (`com.global.unitviptv`)

A análise estática identificou nomes de operações internas para home, recomendações, busca por título/conteúdo, filtros de gênero, programas/detalhes e favoritos. Também aparecem operações de autenticação/terminal e inicialização de playback.

Esses nomes não constituem uma API pública: o backend usa configuração de servidor dinâmica e fluxos de sessão. O APK não contém um contrato estável com base URL pública, modelo de autenticação reutilizável e condições de acesso para um cliente de terceiros. Por isso, essas rotas não foram conectadas.

### FilmBR (`com.starshort.minishort`)

A inspeção encontrou o host `filmbr.i2s1n.com` e classes/telas relacionadas a filme, série, episódios, busca e downloads. A amostra inclui proteção/obfuscação e não revela um esquema público de endpoints de catálogo. O domínio sozinho não documenta como pedir dados, paginar, autenticar ou resolver reprodução.

Não foi implementado cliente especulativo para esse host. Requisições cegas contra rotas inferidas não são uma integração confiável e podem depender de sessão, assinatura, conta ou autorização.

## Para adicionar fonte privada ao CART3R

Forneça documentação do operador, endpoint de integração destinado a terceiros e credenciais próprias do CART3R. O adaptador deverá implementar:
- base URL HTTPS oficial;
- autenticação documentada e renovação de sessão;
- contratos JSON e paginação;
- mapeadores para `Media`, `Season` e `Episode`;
- limites de taxa, cache, timeout, cancelamento e erros tipados;
- testes de contrato com respostas sanitizadas.

Não envie senha pessoal, cookie de sessão, token copiado de outro aplicativo ou credenciais privadas em commits. Não contorne DRM, verificação de assinatura, controles de conta ou restrições de playback.

## Player separado

A camada Domain não conhece um motor de reprodução. Quando houver fonte licenciada, implemente um adaptador específico para Android Mobile, Android TV e Desktop. A sessão precisa ser resolvida pelo provedor para a conta autorizada. Metadados e disponibilidade de stream são dados diferentes.
