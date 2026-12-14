# Coffee Machine Backend

Estrutura inicial do backend em Java 21 + Spring Boot 3.5.6 + Maven + PostgreSQL + Flyway.

## Requisitos

- Java 21 LTS
- Maven 3.9+
- PostgreSQL

## Estrutura de Pacotes

```text
src/main/java/com/coffeemachine/
├── CoffeeMachineApplication.java
├── config/
│   ├── OpenApiConfig.java
│   └── OperatorAuthInterceptor.java
├── controller/
│   ├── ClienteController.java
│   ├── OperadorController.java
│   └── GlobalExceptionHandler.java
├── dto/
│   ├── request/
│   │   ├── AtualizarPrecoRequest.java
│   │   ├── CreditoRequest.java
│   │   ├── LoginRequest.java
│   │   ├── ManutencaoRequest.java
│   │   ├── PedidoRequest.java
│   │   └── ReabastecerRequest.java
│   └── response/
│       ├── CardapioResponse.java
│       ├── CreditoResponse.java
│       ├── ErroResponse.java
│       ├── EstoqueItemResponse.java
│       ├── EstoqueResponse.java
│       ├── LoginResponse.java
│       ├── PedidoResponse.java
│       ├── RelatorioBebidaItemResponse.java
│       ├── RelatorioResponse.java
│       ├── StatusMaquinaResponse.java
│       └── TrocoResponse.java
├── entity/
│   ├── enums/
│   │   ├── EstadoMaquina.java
│   │   ├── ItemEstoque.java
│   │   └── StatusPedido.java
│   ├── Cardapio.java
│   ├── Estoque.java
│   ├── MaquinaStatus.java
│   └── Pedido.java
├── exception/
│   ├── BusinessException.java
│   ├── CapacidadeExcedidaException.java
│   ├── ConflitoOperacaoException.java
│   ├── CreditoInsuficienteException.java
│   ├── MaquinaIndisponivelException.java
│   ├── NaoAutorizadoException.java
│   └── RecursoNaoEncontradoException.java
├── repository/
│   ├── CardapioRepository.java
│   ├── EstoqueRepository.java
│   ├── MaquinaStatusRepository.java
│   └── PedidoRepository.java
└── service/
    ├── AuthService.java
    ├── CardapioService.java
    ├── EstoqueService.java
    ├── MaquinaService.java
    ├── PedidoService.java
    └── RelatorioService.java

src/main/resources/
├── application.properties
├── application-prod.properties
└── db/
    └── migration/
        ├── V1__create_test_table.sql
        ├── V2__create_initial_tables.sql
        ├── V3__populate_initial_tables.sql
        ├── V4__populate_initial_tables.sql
        ├── V5__create_maquina_status_and_pedido_tables.sql
        ├── V6__update_estoque_values.sql
        ├── V7__adjust_cardapio_and_estoque_constraints.sql
        ├── V8__remove_migration_test_table.sql
        └── V9__change_entity_ids_to_bigint.sql

src/test/java/com/coffeemachine/
├── CoffeeMachineApplicationTests.java
├── DatabaseConnectionTest.java
├── controller/
│   ├── ClienteControllerIT.java
│   └── OperadorControllerIT.java
└── service/
    ├── CardapioServiceTest.java
    ├── EstoqueServiceTest.java
    ├── MaquinaServiceTest.java
    ├── PedidoServiceTest.java
    └── RelatorioServiceTest.java
```

## Configuração do Banco de Dados

As credenciais e a URL de conexão são lidas exclusivamente via variáveis de ambiente:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`

1. Copie o arquivo de exemplo para criar seu `.env` local (não versionado):

```bash
cp .env.example .env
```

2. Ajuste os valores no `.env` conforme o seu ambiente PostgreSQL local (referência: banco `coffee_machine_db` e usuário `coffee_app`).

3. Certifique-se de que o banco `coffee_machine_db` e o usuário `coffee_app` existam no PostgreSQL local com as devidas permissões.

## Como Executar Localmente

Carregue as variáveis de ambiente e execute a aplicação via Maven:

```bash
set -a
source .env.prod
set +a

mvn spring-boot:run
```

## Compilação e Testes

Para compilar o projeto:

```bash
mvn clean compile
```

Para executar os testes (requer as variáveis `DB_URL`, `DB_USERNAME` e `DB_PASSWORD` definidas e o PostgreSQL acessível):

```bash
set -a
source .env.prod
set +a

mvn test jacoco:report
```

---

## Front-end (`coffee-machine-frontend`)

Interface web desenvolvida em React + TypeScript + Vite + Three.js (`@react-three/fiber`).

### Requisitos

- Node.js e npm
- Backend da API em execução em `http://localhost:8080`

### Configuração

1. Acesse a pasta do front-end e instale as dependências:

```bash
cd coffee-machine-frontend
npm install
```

2. Crie o arquivo de variáveis de ambiente local a partir do exemplo:

```bash
cp .env.example .env.local
```

3. Ajuste a variável `VITE_API_BASE_URL` no `.env.local`:
   - Para desenvolvimento local usando o proxy do Vite (recomendado quando o backend não possui CORS liberado para a porta do Vite), utilize `/api` (o Vite redireciona `/api` para `http://localhost:8080`).
   - Caso o CORS esteja habilitado ou o backend rode em outro endereço, informe a URL completa (ex.: `http://localhost:8080`).

### Como Executar Localmente

Com o backend já em execução, inicie o servidor de desenvolvimento na pasta `coffee-machine-frontend`:

```bash
npm run dev
```

A aplicação ficará disponível no endereço exibido pelo Vite no terminal (por padrão, `http://localhost:5173`).

### Build e Pré-visualização de Produção

Para gerar o build de produção:

```bash
npm run build
```

Para pré-visualizar localmente o build gerado:

```bash
npm run preview
```

