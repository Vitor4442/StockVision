# StockVision

Backend para controle de empresas, produtos, locais e saldos de estoque. O repositório reúne aplicações Spring Boot independentes para empresas, inventário, autenticação, finanças e notificações.

## Serviços

| Aplicação | Diretório | Porta padrão | Responsabilidade |
| --- | --- | ---: | --- |
| API Gateway | `api-gateway/` | 8080 | Entrada única que encaminha as rotas para os serviços |
| Inventory Service | `inventory/` | 8081 | Produtos, locais, saldos e movimentações |
| Users Service | `users/` | 8082 | Cadastro, login e emissão de tokens JWT |
| Finance Service | `finance/` | 8083 | Contas, categorias, lançamentos e baixas financeiras |
| Notification Service | `notification/` | 8084 | Consumo de alertas de estoque baixo e envio de e-mails |
| Company Service | `company/` | 8085 | Cadastro e gerenciamento de empresas |
| Procurement Service | `procurement/` | 8086 | Pedidos de compra e aprovação |

## Arquitetura

```mermaid
flowchart LR
    Client[Cliente] -->|JWT| Inventory[Inventory Service]
    Client -->|Cadastro e login| Users[Users Service]
    Inventory --> InventoryDB[(PostgreSQL)]
    Users --> UsersDB[(PostgreSQL)]
    Notifications[Notification Service] --> NotificationsDB[(PostgreSQL)]
    Inventory -->|Alerta de estoque baixo| RabbitMQ[RabbitMQ]
    RabbitMQ --> Notifications
    Notifications -->|Busca destinatários inscritos| Users
    Notifications -->|SMTP| Mail[Servidor de e-mail]
```

O Inventory Service publica um alerta quando uma saída deixa o saldo igual ou abaixo do mínimo registrado. O Notification Service consome o evento, consulta os usuários inscritos no Users Service e envia o e-mail. As migrations atuais inicializam o mínimo de estoque como zero.

## Tecnologias

- Java 21 e Maven
- Spring Boot, Spring Web, Spring Data JPA e Spring Security
- PostgreSQL e Flyway
- RabbitMQ para eventos de estoque baixo
- JWT com chaves RSA para autenticação
- Mailpit pode ser usado como servidor SMTP local

## Executar localmente

### Pré-requisitos

- JDK 21
- Docker
- OpenSSL

### Preparar o ambiente

Rode uma vez, na raiz do projeto:

```bash
./scripts/setup-dev.sh
```

O script gera as chaves JWT em `keys/` e cria o `.env` com as senhas e o token interno. Os dois ficam fora do Git e o script nunca sobrescreve o que já existe. As variáveis disponíveis estão em `.env.example`.

O PostgreSQL e o RabbitMQ só aplicam a senha na primeira vez que sobem. Se você já tem um dos dois rodando, coloque a senha atual dele no `.env`.

### Subir tudo com Docker

```bash
docker compose up -d --build
```

A API responde pelo gateway em `http://localhost:8080` e o Mailpit fica em `http://localhost:8025`. Se alguma porta já estiver em uso, troque-a no `.env`.

### Rodar os serviços fora do Docker

Suba só os serviços de apoio:

```bash
docker compose up -d postgres rabbitmq mailpit
```

Depois, inicie cada aplicação em um terminal, trocando `inventory` pelo diretório do serviço:

```bash
cd inventory && ./mvnw spring-boot:run
```

As aplicações leem o `.env` da raiz, tanto pelo terminal quanto pela IDE, e usam por padrão o PostgreSQL em `localhost:5432`, o RabbitMQ em `localhost:5672` e o SMTP em `localhost:1025`. Cada serviço aplica suas migrations ao iniciar. A URL do banco pode ser trocada pela variável `SPRING_DATASOURCE_URL`.

## API

As rotas protegidas recebem o token no cabeçalho `Authorization: Bearer <token>`. Registre um usuário e faça login pelo Users Service para obter o token.

```bash
curl -X POST http://localhost:8082/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ana Silva","email":"ana@example.com","password":"senha-segura-123"}'

curl -X POST http://localhost:8082/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"ana@example.com","password":"senha-segura-123"}'
```

A resposta de login contém `accessToken`; use esse valor nas chamadas autenticadas.

### Produtos

O `ProductService` oferece listagem paginada, busca por ID, busca parcial de SKU sem diferenciar maiúsculas e minúsculas, criação, atualização e ativação. O SKU deve ser único.

| Método | Rota | Descrição |
| --- | --- | --- |
| `GET` | `/v1/products?page=0&size=10` | Lista produtos paginados |
| `GET` | `/v1/products/{id}` | Busca produto por ID |
| `GET` | `/v1/products/search?sku=CAF` | Busca por trecho do SKU; sem `sku`, lista todos |
| `POST` | `/v1/products` | Cria um produto |
| `PUT` | `/v1/products/{id}` | Atualiza um produto |
| `PATCH` | `/v1/products/{id}/activate` | Ativa um produto |

Exemplo de criação:

```bash
curl -X POST http://localhost:8081/v1/products \
  -H 'Authorization: Bearer SEU_TOKEN' \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "Café em grãos",
    "sku": "CAF-001",
    "description": "Pacote de 500 g",
    "price": 49.90,
    "costPrice": 30.00
  }'
```

### Demais rotas

| Serviço | Método e rota | Descrição |
| --- | --- | --- |
| Users | `POST /v1/auth/register` | Cadastra usuário |
| Users | `POST /v1/auth/login` | Autentica e retorna JWT |
| Users | `PATCH /v1/users/me/notifications` | Alterna inscrição em notificações |
| Inventory | `GET, POST /v1/locations` | Lista e cria locais |
| Inventory | `GET, PUT, PATCH, DELETE /v1/locations/{id}` | Consulta, atualiza, alterna status ou remove local |
| Inventory | `GET /v1/stocks` | Lista saldos paginados |
| Inventory | `POST /v1/stocks` | Cria saldo para um produto e local |
| Inventory | `GET /v1/stocks/products/{productId}/locations/{locationId}` | Consulta saldo por produto e local |
| Inventory | `GET /v1/stocks/locations/{locationId}` | Lista saldos de um local |
| Inventory | `POST /v1/stocksMovement/addStock` | Registra entrada |
| Inventory | `POST /v1/stocksMovement/removeStock` | Registra saída |
| Inventory | `POST /v1/stocksMovement/adjusted` | Ajusta saldo |
| Company | `GET /v1/companies` | Consulta os dados da empresa da instalação |
| Company | `PUT /v1/companies` | Cadastra ou atualiza os dados da empresa da instalação |

O Swagger do Inventory Service está em `http://localhost:8081/swagger-ui/index.html`. As rotas da API exigem autenticação, exceto as rotas públicas de cadastro e login.

## Estrutura do repositório

```text
company/         cadastro e gerenciamento de empresas
inventory/       API de catálogo e estoque
users/           autenticação e usuários
notification/    processamento de alertas e envio de e-mail
docs/            documentação e diagramas
docker-compose.yaml
```

Cada aplicação pode ser compilada individualmente, por exemplo, com `cd inventory && ./mvnw verify`.
