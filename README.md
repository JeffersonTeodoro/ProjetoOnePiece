# One Piece Market

Marketplace de cartas One Piece TCG. O backend usa Java 21, Spring Boot 3.5, PostgreSQL, Flyway e JWT; a aplicação web usa React, TypeScript e Vite.

## Requisitos

- Java 21
- Maven 3.9+
- Docker com Docker Compose

## Executar com Docker Compose

```powershell
Copy-Item .env.example .env
# Gere e configure um segredo JWT exclusivo antes de iniciar os serviços.
$jwtSecret = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
(Get-Content .env) -replace '^JWT_SECRET_BASE64=.*$', "JWT_SECRET_BASE64=$jwtSecret" | Set-Content .env
# Troque POSTGRES_PASSWORD no .env por uma senha local forte.
docker compose up --build
```

O serviço PostgreSQL 16 usa um volume persistente e precisa passar no healthcheck antes de a aplicação iniciar. A aplicação executa as migrations Flyway ao conectar ao banco. A aplicação web fica disponível em `http://localhost:3000` e encaminha `/api` ao backend; o backend fica em `http://localhost:8080`. As credenciais fornecidas no `.env.example` são somente para desenvolvimento local; configure credenciais seguras fora do repositório em qualquer ambiente compartilhado ou de produção.

O segredo JWT do `.env.example` também é público e serve exclusivamente para desenvolvimento local. Em ambientes reais, defina `JWT_SECRET_BASE64` com pelo menos 32 bytes aleatórios codificados em Base64. Gere um segredo com:

```powershell
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

O Compose de desenvolvimento vincula PostgreSQL e Redis somente a `localhost`. Para produção, não use essas credenciais nem publique o banco: configure secrets fora do repositório, PostgreSQL com TLS e a aplicação atrás de um proxy HTTPS confiável.

Para habilitar o Redis opcional para cache:

```powershell
$env:SPRING_CACHE_TYPE = "redis"
docker compose --profile cache up --build
```

### Executar o frontend sem Docker

Com o backend ativo em `http://localhost:8080`, em outro terminal:

```powershell
cd frontend
npm ci
npm run dev
```

O Vite fica disponível em `http://localhost:5173` e encaminha as chamadas `/api` para a API local. O frontend oferece catálogo e busca de cartas, anúncios reais, lojas públicas e avaliações, autenticação, carrinho, endereços, checkout e acompanhamento de pedidos. Usuários autenticados podem organizar a coleção, consultar snapshots de preço e manter uma lista de desejos local no navegador. A área do vendedor permite gerenciar anúncios/estoque, consultar pedidos e avaliações, solicitar etiquetas quando o provedor estiver configurado e administrar tarifas de frete. A identidade visual usa ilustrações originais em CSS; imagens de cartas são exibidas somente quando fornecidas pelos dados do catálogo ou pelos anúncios. Os tokens de autenticação ficam em `sessionStorage` e são removidos ao sair ou quando a sessão expira.

Para validar o bundle de produção do frontend:

```powershell
cd frontend
npm ci
npm run build
```

Para interromper os serviços, execute `docker compose down`. Os dados do PostgreSQL permanecem no volume `postgres_data`; use `docker compose down -v` somente se quiser removê-los.

## Executar a aplicação localmente

Inicie primeiro o PostgreSQL (por exemplo, com `docker compose up -d postgres`) e configure as variáveis de banco:

```powershell
$env:DB_HOST = "localhost"
$env:DB_PORT = "5433"
$env:DB_NAME = "onepiece_market"
$env:DB_USERNAME = "onepiece_market"
$env:DB_PASSWORD = "local_only_change_me"
$env:JWT_SECRET_BASE64 = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
mvn spring-boot:run
```

O servidor fica disponível em `http://localhost:8080`. A documentação OpenAPI/Swagger UI fica em `/swagger-ui.html`; o healthcheck da aplicação fica em `/actuator/health`.

## Configuração

| Variável | Padrão | Uso |
|---|---|---|
| `SERVER_PORT` | `8080` | Porta HTTP |
| `DB_HOST` | `localhost` | Host PostgreSQL |
| `POSTGRES_PORT` | `5433` | Porta PostgreSQL publicada no computador pelo Docker Compose |
| `DB_PORT` | `5432` | Porta PostgreSQL usada pela aplicação quando executada fora do Docker |
| `DB_NAME` | `onepiece_market` | Banco de dados |
| `DB_USERNAME` | — | Usuário do banco |
| `DB_PASSWORD` | — | Senha do banco |
| `DB_POOL_MAX` | `10` | Máximo de conexões Hikari |
| `JWT_SECRET_BASE64` | Obrigatório | Chave HMAC Base64 com pelo menos 256 bits |
| `JWT_ACCESS_TOKEN_TTL` | `PT15M` | Validade do access token (duração ISO-8601) |
| `JWT_REFRESH_TOKEN_TTL` | `P30D` | Validade do refresh token (duração ISO-8601) |
| `SPRING_CACHE_TYPE` | `simple` | Cache local (`simple`) ou Redis (`redis`) |
| `REDIS_HOST` | `localhost` | Host Redis |
| `REDIS_PORT` | `6379` | Porta Redis |
| `REDIS_CACHE_TTL` | `10m` | TTL padrão do cache Redis |
| `LIGA_API_KEY` | — | Chave ReefAPI mantida somente no backend |
| `LIGA_SYNC_ENABLED` | `false` | Habilita sincronização agendada de edições; exige `LIGA_API_KEY` |
| `PAYMENT_PROVIDER_CODE` | — | Código de um adaptador `PaymentGateway` instalado |
| `MP_CLIENT_ID` | — | Client ID da aplicação Mercado Pago |
| `MP_CLIENT_SECRET` | — | Client secret da aplicação Mercado Pago |
| `MP_REDIRECT_URI` | — | Callback OAuth registrado exatamente no painel do Mercado Pago |
| `MP_WEBHOOK_SECRET` | — | Segredo para validar assinatura HMAC dos Webhooks |
| `MP_ENCRYPTION_KEY_BASE64` | — | Chave AES-256 Base64 para tokens OAuth armazenados no banco |
| `PUBLIC_API_URL` | — | Origem HTTPS pública da API, usada na URL de Webhook |
| `PUBLIC_WEB_URL` | — | Origem HTTPS pública do frontend, para retorno do Checkout Pro |
| `SHIPPING_PROVIDER_CODE` | `store-rates` | Cotação por faixas de CEP administradas por cada loja |
| `PUBLIC_BASE_URL` | — | URL pública do frontend usada em links de verificação e recuperação |

O arquivo `.env` é ignorado pelo Git. Não armazene credenciais reais no código, na imagem ou no controle de versão.

Para gerar a chave de criptografia dos tokens Mercado Pago:

```powershell
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

## Configuração de produção

Ative `SPRING_PROFILES_ACTIVE=prod` e configure `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` e `DB_SSL_ROOT_CERT`. O perfil exige TLS PostgreSQL com verificação de certificado e hostname, desativa Swagger/OpenAPI, limita o Actuator a health checks e não expõe mensagens ou stack traces de erros. Configure também `JWT_SECRET_BASE64` e, para habilitar pagamentos, as variáveis `MP_*`; não use os valores de exemplo em ambientes reais. O proxy deve terminar TLS, substituir os cabeçalhos `Forwarded`/`X-Forwarded-*` e ser o único caminho público para a aplicação.

O limitador de autenticação usa PostgreSQL para aplicar limites compartilhados entre instâncias: 30 solicitações por minuto em login/refresh e 5 por minuto em cadastro e recuperação de senha, por IP e endpoint. Em produção, restrinja o acesso direto à aplicação ao proxy confiável para que os endereços de origem não possam ser falsificados.

## Estrutura

O código Java usa a raiz `br.com.onepiecemarket`. Configurações transversais ficam em `config`, identidade em `user`, autenticação em `auth` e migrations versionadas em `src/main/resources/db/migration`.

## Autenticação

| Método | Endpoint | Acesso |
|---|---|---|
| `POST` | `/api/v1/auth/register` | Público |
| `POST` | `/api/v1/auth/login` | Público |
| `POST` | `/api/v1/auth/refresh` | Público; consome o refresh token e o rotaciona |
| `POST` | `/api/v1/auth/logout` | Access token Bearer obrigatório; revoga a sessão |
| `GET` | `/api/v1/auth/me` | Access token Bearer obrigatório |

O access token JWT tem curta duração e carrega o identificador da sessão; requests autenticados também verificam se a sessão continua ativa, permitindo revogação efetiva no logout. Refresh tokens aleatórios são armazenados apenas como hashes SHA-256, rotacionados a cada uso e protegidos contra reutilização concorrente. Novas contas recebem somente o papel `USER`; papéis privilegiados não são aceitos no cadastro público. Senhas são armazenadas com BCrypt.

Verificação de e-mail e recuperação de senha usam tokens aleatórios de uso único, armazenados como hashes, com expiração e revogação de sessões após redefinição. O envio exige um `EmailNotificationProvider` configurado; sem ele, os endpoints retornam `503` explicitamente. Endereços são privados e associados ao usuário autenticado.

## Vendedores e lojas

| Método | Endpoint | Acesso |
|---|---|---|
| `POST` | `/api/v1/stores` | Usuário autenticado; cria perfil de vendedor, loja e associação `OWNER` |
| `GET` | `/api/v1/stores` | Público; lista somente lojas aprovadas |
| `GET` | `/api/v1/stores/{slug}` | Público; retorna somente loja aprovada |
| `GET` | `/api/v1/stores/me` | Usuário autenticado; lista apenas lojas das quais participa |
| `PUT` | `/api/v1/stores/{id}` | Associação à loja e papel `OWNER` ou `ADMIN` |
| `GET` | `/api/v1/stores/{id}/members` | Membro da loja, exceto `STAFF` |
| `POST` | `/api/v1/stores/{id}/members` | `OWNER` ou `ADMIN`; adiciona usuário existente |
| `DELETE` | `/api/v1/stores/{id}/members/{memberId}` | `OWNER` ou `ADMIN`; o proprietário não pode ser removido |

O cadastro cria vendedores e lojas em estado `PENDING`; somente lojas e perfis de vendedor aprovados aparecem nas rotas públicas. Perfis são `BUSINESS` ou `INDIVIDUAL`, independentes do papel `SELLER` do usuário e de planos comerciais. Um usuário pode pertencer a várias lojas. Os papéis por loja são `OWNER`, `ADMIN`, `MANAGER` e `STAFF`; autorização verifica a associação no banco a cada operação e não aceita um `store_id` informado pelo cliente como prova de permissão. Endereço completo só aparece nas respostas autenticadas da própria loja; a página pública divulga apenas cidade/estado e contatos marcados como públicos.

## Marketplace, coleção e operações

O catálogo centraliza cartas, edições, impressões e snapshots de preços; impressões e variantes não compartilham histórico de preço. A integração ReefAPI usa os endpoints e envelopes documentados em [LigaOnePiece](https://reefapi.com/docs/ligaonepiece.md), registra consumo e só sincroniza por tarefas administrativas/agendadas. A chave `LIGA_API_KEY` nunca é exposta nos endpoints públicos. A sincronização está desativada por padrão.

Anúncios e estoque pertencem a lojas e o carrinho é privado por usuário. O endpoint `GET /api/v1/listings/seller?storeId=...` lista anúncios de uma loja somente após validar a associação e o papel do usuário autenticado; conhecer ou enviar um `storeId` não autoriza acesso. O checkout cria um pedido principal e subpedidos por loja, captura preços/endereço, reserva estoque atomicamente, guarda cotações e expira reservas não pagas. Pedidos e pagamentos só mudam de estado por operações autorizadas e callbacks assinados. Coleções pessoais são isoladas por usuário e distinguem estimativa de preço de revenda garantida.

Os endpoints incluem `/api/v1/cards`, `/api/v1/listings`, `/api/v1/collections/me`, `/api/v1/cart`, `/api/v1/checkout`, `/api/v1/orders/me`, `/api/v1/seller/orders`, `/api/v1/seller/payouts`, `/api/v1/plans` e `/api/v1/admin/**`. Swagger UI está disponível em `/swagger-ui.html`.

**Pagamentos Mercado Pago:** lojas aprovadas conectam suas próprias contas por OAuth em `POST /api/v1/stores/{storeId}/payments/mercadopago/connect`; apenas `OWNER` e `ADMIN` podem iniciar ou consultar a conexão. O callback registrado é `GET /api/v1/payments/mercadopago/oauth/callback`. Tokens são cifrados com AES-256-GCM em repouso e renovados via refresh token. O checkout cria uma preferência por pedido de vendedor e aplica a comissão configurada como `marketplace_fee`. Webhooks exigem assinatura HMAC válida e o estado/valor é confirmado consultando a API do Mercado Pago com a conta conectada; eventos duplicados são deduplicados. Consulte a [documentação oficial de Webhooks](https://www.mercadopago.com.br/developers/pt/docs/your-integrations/notifications/webhooks) e configure o URL público. Não configure um segredo real no frontend.

**Frete por loja:** cada loja configura tarifas fixas para faixas inclusivas de CEP, em BRL. Use `GET/POST /api/v1/stores/{storeId}/shipping-rates`, `PUT /api/v1/stores/{storeId}/shipping-rates/{rateId}` e `DELETE /api/v1/stores/{storeId}/shipping-rates/{rateId}`; somente `OWNER` e `ADMIN` daquela loja podem gerenciá-las. CEPs aceitam `00000000` ou `00000-000`; intervalos ativos da mesma loja não podem se sobrepor. O prazo estimado é opcional. Sem tarifa aplicável, o checkout é recusado (nunca presume frete grátis). O checkout grava o rótulo, a faixa de CEP, o valor e o prazo no snapshot do pedido. A integração Correios permanece desativada neste modelo; etiquetas e rastreamento ainda precisam de integração aprovada.

**Integrações ainda pendentes:** notificações por e-mail permanecem indisponíveis até um adaptador real ser configurado. Pagamentos Mercado Pago exigem credenciais, URLs HTTPS, conta conectada por cada loja e homologação no ambiente do provedor. Assinaturas gratuitas podem ser ativadas; cobrança recorrente de planos pagos aguarda integração.

Endpoints de conexão da loja: `POST /api/v1/stores/{storeId}/payments/mercadopago/connect` e `GET /api/v1/stores/{storeId}/payments/mercadopago/connection`. A resposta do checkout inclui uma URL por pedido de vendedor; o pedido principal permanece `PENDING_PAYMENT` até todos os pedidos dos vendedores serem pagos.

Operações administrativas de suspensão, aprovação, comissões, planos e moderação são autorizadas por papel e registradas em `audit_logs`. A taxa de comissão inicia em zero e é configurável pela administração; valores comerciais não são fixados no código.

## Testes

```powershell
mvn test
```

Os testes de integração PostgreSQL usam Testcontainers e são automaticamente ignorados quando o Docker não está disponível. Para validar as migrations e o mapeamento Hibernate contra PostgreSQL, execute os testes com o Docker em execução. No ambiente sem Docker, a suíte unitária pode passar, mas a validação real do banco fica pendente.
# ProjetoOnePiece
