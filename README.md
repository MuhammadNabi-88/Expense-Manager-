# Expense Manager
# 💰 Expense Manager

![Expense Manager Dashboard](screenshots/dashboard.png)

A modern, full-stack Expense Manager web app...

A full-stack personal finance tracker. A **Spring Boot 3 / Java 21** REST API handles the business logic and persistence; a responsive dashboard (vanilla JavaScript + Chart.js) is served by the same application, so the whole project ships as one deployable.


## What it does

- Record income and expenses with category, date and an optional note
- Monthly overview: balance, income, expenses, savings rate
- Spending by category (doughnut chart) and a six-month income vs. expense trend
- Search and filter transactions by title, type and category; edit and delete with confirmation
- Server-side validation with field-level messages shown inline in the form
- Responsive layout, keyboard accessible, respects reduced-motion settings

## Tech stack

| Layer      | Technology                                                   |
|------------|--------------------------------------------------------------|
| Back-end   | Java 21, Spring Boot 3.3, Spring Web, Spring Data JPA, Bean Validation |
| Database   | H2 in memory by default, PostgreSQL via the `postgres` profile |
| Front-end  | HTML, CSS (custom properties, grid), vanilla JavaScript, Chart.js |
| Quality    | JUnit 5, MockMvc integration tests                           |
| Delivery   | Multi-stage Dockerfile                                       |

## Architecture

```
browser (static dashboard)  ──HTTP/JSON──►  web        controllers, RFC 7807 error handling
                                             service    business rules, aggregation
                                             repository Spring Data JPA + Specifications
                                             model      Transaction entity, Category, TransactionType
```

Design decisions worth knowing:

- **Money is `BigDecimal`** with scale 2 everywhere, never `double`.
- **Categories belong to a type.** The service rejects "Salary" as an expense with a 400 response.
- **Dynamic filtering** uses JPA `Specification`s instead of one query method per filter combination.
- **Errors are `ProblemDetail` responses**; validation failures include an `errors` map keyed by field name.
- **DTO records** keep the entity out of the API surface.

## REST API

| Method | Endpoint                    | Description |
|--------|-----------------------------|-------------|
| GET    | `/api/transactions`         | List; optional `type`, `category`, `q`, `from`, `to` (ISO dates) |
| GET    | `/api/transactions/{id}`    | Single transaction |
| POST   | `/api/transactions`         | Create (201 + `Location` header) |
| PUT    | `/api/transactions/{id}`    | Update |
| DELETE | `/api/transactions/{id}`    | Delete (204) |
| GET    | `/api/categories`           | Categories with their type |
| GET    | `/api/stats?month=yyyy-MM`  | Monthly totals, category breakdown, 6-month trend |

Example:

```bash
curl -X POST http://localhost:8080/api/transactions \
  -H "Content-Type: application/json" \
  -d '{"title":"Groceries","amount":42.50,"type":"EXPENSE","category":"FOOD","date":"2026-11-18"}'
```



Requirements: JDK 21 and Maven 3.9+.

```bash
mvn spring-boot:run        
mvn test
```

Sample data for the last six months is inserted on startup. Disable it with `SEED_DEMO_DATA=false`.

### Use PostgreSQL

```bash
export SPRING_PROFILES_ACTIVE=postgres
export DB_URL=jdbc:postgresql://localhost:5432/expenses
export DB_USER=postgres
export DB_PASSWORD=secret
mvn spring-boot:run
```

## Deploy for free (Render)

**Live demo:** #### &nbsp;|&nbsp; 
**Source:** this repository

The free tier sleeps when idle, so the first request after a pause can take about 30 to 60 seconds.


👨‍💻 AuthorMuhammad Nabi
<!--  -->
Metzingen, Germany
WebApp Java Developer