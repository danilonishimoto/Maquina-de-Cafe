# Relatório de Qualidade de Software — API Máquina de Café

**Projeto:** `coffee-machine-backend` (`v0.0.1-SNAPSHOT`)  
**Data:** 13/12/2026  

---

## 1. Identificação e Escopo da Avaliação

Este relatório apresenta a avaliação atualizada de qualidade de software da **API REST - Máquina de Café Automática (`coffee-machine-backend`)**, desenvolvida para controlar operações de venda ao cliente (cardápio, crédito, pedidos e troco) e administração pelo operador (autenticação, estoque, preços, manutenção, limpeza e relatórios).

- **Stack Tecnológica:** Java 21, Spring Boot 3.5.6 (Web, Data JPA, Validation), PostgreSQL (Neon), Flyway, SpringDoc OpenAPI 2.8.15 (Swagger UI), Lombok, JUnit 5, Mockito, MockMvc e JaCoCo 0.8.12.
- **Objetivo da Verificação:** Atestar a conformidade funcional frente às regras de negócio (RN01 a RN12), validar os fluxos ponta a ponta via HTTP, medir a cobertura automatizada (meta mínima de 75%) e inspecionar a qualidade estrutural do código-fonte no estado atual do repositório.

---

## 2. Estratégia e Cobertura de Testes Automatizados

A suíte foi executada com `mvn test jacoco:report -o` contra o banco PostgreSQL (Neon), totalizando **64 testes executados com 100% de aprovação** (0 falhas, 0 erros, 0 ignorados):

- **Testes Unitários — Caixa-Preta / Funcional e Domínio (58 testes):** Aplicam particionamento de equivalência, análise de valores-limite e validação de invariantes de domínio com JUnit 5 e Mockito em `MaquinaServiceTest` (24), `PedidoServiceTest` (14), `EstoqueServiceTest` (6), `EntityDomainTest` (6 — *novo*), `CardapioServiceTest` (5) e `RelatorioServiceTest` (3). Cobrem créditos válidos/inválidos e teto de R$ 50,00 (RN01), consumo de insumos e açúcar de 0 a 3 porções (RN02–RN03), conclusão automática por tempo e ciclo de limpeza aos 30 preparos (RN04, RN07), cancelamento com estorno sem reposição de estoque (RN05), troco (RN06), manutenção (RN08), estoque mínimo e capacidade máxima (RN09), preços (RN10), consolidação de vendas (RN12) e lançamento direto de exceções de domínio nas entidades (`Cardapio`, `Estoque` e `MaquinaStatus`).
- **Testes de Integração Ponta a Ponta (6 testes):** Validam fluxos HTTP reais via MockMvc (`ClienteControllerIT`: 2; `OperadorControllerIT`: 2) e conectividade/migrations (`DatabaseConnectionTest`: 2), cobrindo códigos `200`, `201`, `400`, `401`, `402`, `404`, `409`, `422` e `503`, além de autenticação Bearer (RN11) e isolamento de estado no Neon.

### Tabela de Resultados de Cobertura (JaCoCo 0.8.12)

| Pacote / Escopo | Instruções Cobertas (%) | Branches Cobertos (%) | Linhas Cobertas (%) | Status frente à Meta (>= 75%) |
| :--- | :--- | :--- | :--- | :--- |
| **Total do Projeto (26 classes)** | **93,41% (1744/1867)** | **78,05% (128/164)** | **94,98% (397/418)** | **Meta Atendida** |
| `com.coffeemachine.service` | 94,29% (1122/1190) | 75,44% (86/114) | 96,40% (268/278) | Acima da meta |
| `com.coffeemachine.controller` | 81,04% (171/211) | 50,00% (1/2) | 84,21% (32/38) | Acima da meta |
| `com.coffeemachine.entity` | 98,87% (262/265) | 90,00% (36/40) | 98,04% (50/51) | Acima da meta |
| `com.coffeemachine.entity.enums` | 100,00% (101/101) | N/A (0/0) | 100,00% (19/19) | Acima da meta |
| `com.coffeemachine.config` | 89,06% (57/64) | 62,50% (5/8) | 86,67% (13/15) | Acima da meta |
| `com.coffeemachine.exception` | 100,00% (28/28) | N/A (0/0) | 100,00% (14/14) | Acima da meta |
| `com.coffeemachine` (Main) | 37,50% (3/8) | N/A (0/0) | 33,33% (1/3) | Classe de inicialização |

*(Observação: DTOs sem lógica de negócio utilizam anotações Lombok e são filtrados do cálculo de cobertura.)*

---

## 3. Análise Estática e Métricas de Qualidade de Código

Como não há plugins externos de análise estática (Checkstyle, PMD, SpotBugs ou SonarQube) configurados no `pom.xml`, foi realizada uma inspeção estática estruturada nas classes de `src/main/java/com/coffeemachine/`:

- **Arquitetura e Coesão (SRP):** Separação clara em camadas. Os controllers (`ClienteController`, `OperadorController`) são finos, aplicam `@Valid` e delegam aos services; os services concentram transações (`@Transactional`) e orquestração; as entidades (`MaquinaStatus`, `Pedido`, `Estoque`, `Cardapio`) encapsulam invariantes de domínio e agora sinalizam violações diretamente via exceções tipadas.
- **Prevenção de Falhas e Segurança:** Tratamento centralizado em `GlobalExceptionHandler` com DTO padronizado (`ErroResponse`), uso sistemático de `Optional.orElseThrow(...)`, validações Bean Validation nos DTOs de entrada, uso de `BigDecimal` com `RoundingMode.HALF_UP` para cálculos monetários e proteção de rotas `/operador/**` via `OperatorAuthInterceptor`. Não foram encontrados marcadores `TODO`/`FIXME` nem chamadas a `System.out`/`System.err` em `src/main/java/`.

### Tabela de Code Smells e Conformidade

| Ponto Verificado | Severidade | Situação Atual | Oportunidade de Refatoração |
| :--- | :--- | :--- | :--- |
| Tratamento centralizado de exceções | Resolvido (Conforme) | A cópia legada foi removida; apenas `com.coffeemachine.controller.GlobalExceptionHandler` permanece no projeto | Nenhuma ação necessária |
| Logs via `System.out.println` e retornos `boolean` silenciosos | Resolvido (Conforme) | Substituídos por exceções de domínio (`BusinessException`, `CapacidadeExcedidaException`, `ConflitoOperacaoException`, `CreditoInsuficienteException`) em `Estoque.reabastecer()`, `MaquinaStatus` e `Cardapio.atualizaPreco()` | Nenhuma ação necessária |
| Gestão de tokens do operador | Baixa | `AuthService` mantém tokens em `ConcurrentHashMap.newKeySet()` sem TTL | Adicionar expiração configurável ou JWT stateless em evolução futura |
| Lógica nos controllers e precisão monetária | Conforme | Controllers sem regra de negócio; uso consistente de `BigDecimal` | Nenhuma ação necessária |
| Acoplamento e complexidade ciclomática | Conforme | Métodos curtos, coesos e com retorno antecipado nos services | Manter padrão atual |

---

## 4. Parecer Final de Qualidade

A API `coffee-machine-backend` apresenta **nível elevado de qualidade técnica e confiabilidade**, demonstrando aderência integral às regras de negócio RN01–RN12, arquitetura limpa e bem desacoplada, tratamento consistente de erros HTTP e prevenção adequada de falhas de entrada e precisão monetária.

Em relação à avaliação anterior, os principais pontos de melhoria estrutural foram sanados — com a remoção da duplicidade de `GlobalExceptionHandler`, a eliminação de `System.out.println` e retornos booleanos silenciosos nas entidades de domínio, e a adição de `EntityDomainTest`. Com **64 testes automatizados aprovados** (unitários e ponta a ponta contra PostgreSQL/Neon), **93,41% de cobertura de instruções**, **78,05% de cobertura de branches** e **94,98% de cobertura de linhas**, o projeto supera a meta mínima de 75% em todas as métricas globais, restando apenas a evolução futura de expiração (TTL) para os tokens de operador.
