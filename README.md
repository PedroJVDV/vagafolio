# VagaFolio

Plataforma inteligente de vagas para primeira oportunidade em Tecnologia — São Paulo (Capital) e 100% Remoto.

## Arquitetura

```
┌─────────────┐    ┌──────────────────┐    ┌────────────────────┐
│  frontend   │───▶│  core-service    │───▶│  PostgreSQL 16     │
│  Angular 19 │    │  Spring Boot 3.4 │    │  schemas: core,    │
│  Nginx      │    │  JWT + BCrypt    │    │  ingestion, matcher│
└─────────────┘    └──────┬───────────┘    └────────────────────┘
                          │ RabbitMQ
               ┌──────────┼──────────┐
               ▼                     ▼
   ┌─────────────────┐   ┌─────────────────────┐
   │ingestion-service│   │ ai-matcher-service   │
   │IMAP + APIs ext. │   │ PDFBox/POI + IA/LLM  │
   │Filtros SP/Remoto│   │ Score 0..5 + Fallback│
   └─────────────────┘   └─────────────────────┘
```

## Stack

| Camada       | Tecnologia                                                      |
|--------------|-----------------------------------------------------------------|
| Backend      | Java 21, Spring Boot 3.4.2, Spring Security, Spring Data JPA   |
| Mensageria   | RabbitMQ 3.13 (Spring AMQP)                                    |
| Banco        | PostgreSQL 16 (schemas isolados por serviço)                    |
| IA/Parsing   | Apache PDFBox 3.0.3, Apache POI 5.3.0, API OpenAI-compatible   |
| Frontend     | Angular 19 (standalone), TypeScript 5.6, Nginx                 |
| Infra        | Docker multi-stage, Docker Compose                              |
| Libs         | Lombok, JJWT 0.12.6, Jsoup 1.18.3                              |

## Pré-requisitos

- Docker 29+ e Docker Compose v2
- Nenhuma outra instalação local necessária (build ocorre dentro dos containers)

## Executando

1. Copie as variáveis de ambiente:
   ```bash
   cp .env.example .env
   ```

2. Edite `.env` com seus valores (principalmente `JWT_SECRET`, `APP_ENCRYPTION_KEY`, e opcionalmente `ADMIN_SEED_EMAIL` / `ADMIN_SEED_PASSWORD` para criar o primeiro admin).

3. Suba todos os serviços:
   ```bash
   docker compose up --build
   ```

Para habilitar **Entrar com Google**, crie um OAuth Client ID do tipo Web no Google Cloud Console, inclua a origem `http://localhost:4200` nas origens JavaScript autorizadas e informe o Client ID em `GOOGLE_CLIENT_ID` no `.env`. O backend valida a credencial com o Google e só cria contas com e-mail verificado; o ID token e credenciais do provedor não são retornados ao navegador como dados de sessão. O Client ID é público e não deve ser confundido com um client secret.

O login Google autentica a identidade, mas **não concede acesso à caixa de entrada**. A sincronização de vagas por e-mail só acontece se a integração de e-mail for configurada e autorizada separadamente; sem isso, nenhum e-mail é lido/importado.

4. Acesse:
   - **Frontend**: http://localhost:4200
   - **Core API**: http://localhost:8085/actuator/health
   - **RabbitMQ Management**: http://localhost:15672 (vagafolio/changeme_rabbit)

## Microsserviços

### core-service (porta interna 8080, publicada localmente em 8085)
Gateway REST principal: autenticação JWT, CRUD de currículo, listagem de vagas com filtros, painel Admin de APIs externas, configuração de e-mail IMAP e Agente Personalizado.

### ingestion-service (porta 8081)
Coleta periódica de vagas via IMAP/OAuth e APIs externas configuradas pelo Admin. Aplica filtros prioritários (São Paulo Capital, 100% Remoto, Estágio, Júnior).

### ai-matcher-service (porta 8082)
Parsing de currículo (PDF/DOCX/TXT) e cálculo de score de Match 0..5 via LLM (OpenAI-compatible) com fallback heurístico determinístico.

## Endpoints Principais

| Método | Endpoint                              | Acesso    |
|--------|---------------------------------------|-----------|
| POST   | `/api/auth/register`                  | Público   |
| POST   | `/api/auth/login`                     | Público   |
| GET    | `/api/auth/google/config`             | Público (somente status e Client ID público) |
| POST   | `/api/auth/google`                    | Público (credencial validada pelo Google) |
| GET    | `/api/auth/me`                        | Auth      |
| POST   | `/api/resumes`                        | Auth      |
| GET    | `/api/resumes`                        | Auth      |
| GET    | `/api/jobs`                           | Auth      |
| GET    | `/api/agent/summary`                  | Auth      |
| POST   | `/api/agent/chat`                     | Auth      |
| GET/PUT/DELETE | `/api/integrations/email`      | Auth      |
| GET/POST/PUT/DELETE | `/api/admin/external-apis` | Admin     |
| PATCH  | `/api/admin/external-apis/{id}/toggle-public` | Admin |
| POST   | `/api/admin/external-apis/{id}/test` | Admin (testa método, autenticação e body configurados) |

As APIs externas podem ser configuradas pelo Admin com autenticação ausente, por header, no caminho da URL ou na query string. Também é possível selecionar GET/POST e configurar um body JSON para POST. Para Jooble, use a URL base `https://jooble.org/api`, autenticação `PATH` e método `POST`; informe os filtros exigidos pelo provedor no body JSON. A chave fica armazenada criptografada e não deve ser inserida na URL base. O botão **Testar API** verifica o status HTTP e, quando a resposta contém uma lista de vagas, informa quantas foram encontradas; ele não importa vagas. A ingestão automática ocorre a cada 30 minutos, e somente oportunidades identificadas como estágio/júnior e São Paulo capital ou remotas são publicadas. Um HTTP 200 confirma a resposta do servidor, não que ele retornou vagas; confira a contagem exibida pelo teste e os filtros de busca configurados.

Para serviços RapidAPI que exigem os headers `x-rapidapi-key` e `x-rapidapi-host`, selecione autenticação por **Header**, preencha o nome do header como `x-rapidapi-key` e a API Key com a chave emitida pela RapidAPI. Em **Header adicional**, informe `x-rapidapi-host` e, no valor adicional, o hostname indicado pela página da API (por exemplo, `jsearch.p.rapidapi.com`). Configure a URL completa do endpoint de busca e os parâmetros exigidos pelo provedor. O valor do header adicional também é armazenado criptografado e não é retornado pela API administrativa.

## Arquivos locais e segredos

O arquivo `.env` é local e ignorado pelo Git. Use `.env.example` como modelo sem inserir nele chaves reais, senhas pessoais ou credenciais de APIs. Certificados, arquivos de chave privada, configurações locais e dumps de banco também são ignorados. Configure os valores de ambiente no seu computador ou no ambiente de deploy; não os publique no repositório.

## Frontend Angular

| Rota                 | Componente                 | Descrição                                       |
|----------------------|----------------------------|-------------------------------------------------|
| `/login`             | LoginPageComponent         | Login por senha ou Google (rotas só para visitantes) |
| `/register`          | RegisterPageComponent      | Cadastro por senha ou Google (rotas só para visitantes) |
| `/jobs`              | JobsDashboardComponent     | Dashboard de vagas com filtros e Match badge     |
| `/jobs/:id`           | JobDetailsComponent        | Detalhes completos, descrição, atributos e link do anúncio |
| `/resume`            | ResumePageComponent        | Upload e visualização de currículo               |
| `/agent`             | AgentPageComponent         | Agente personalizado com sugestões e chat        |
| `/integrations/email`| EmailConfigPageComponent   | Configuração de leitura de e-mail IMAP           |
| `/admin/apis`        | AdminApisPageComponent     | Painel Admin para gerenciar APIs externas (vazio)|

O menu **Temas**, na barra superior, permite alternar entre Branco, Preto, Dracula e Café. A escolha fica salva neste navegador e a transição usa uma onda suave, respeitando a preferência do sistema por movimento reduzido.

## Pontuação de Match

Cada vaga recebe um score de **0 a 5**:
- **5** — Aderência total ao currículo e perfil
- **4** — Aderência alta com pequenas lacunas
- **3** — Aderência moderada (threshold para recomendação pelo Agente)
- **2** — Aderência baixa
- **1** — Aderência mínima
- **0** — Sem aderência detectada

## Licença

Projeto privado.
