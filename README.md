# Coffee Machine Backend

Estrutura inicial do backend em Java 21 + Spring Boot 3.x + Maven + PostgreSQL + Flyway.

## Requisitos

- Java 21 LTS
- Maven 3.9+
- PostgreSQL

## Estrutura de Pacotes

```text
src/
├── main/
│   ├── java/com/coffeemachine/
│   │   ├── CoffeeMachineApplication.java
│   │   ├── config/
│   │   ├── controller/
│   │   ├── dto/
│   │   ├── entity/
│   │   ├── repository/
│   │   └── service/
│   └── resources/
│       ├── application.properties
│       └── db/migration/
└── test/
    └── java/com/coffeemachine/
        └── CoffeeMachineApplicationTests.java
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
source .env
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
source .env
set +a

mvn test
```
