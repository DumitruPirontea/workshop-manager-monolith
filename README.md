# Workshop Manager · Modular monolith

A Java 25 and Spring Boot 4.2 REST API for a repair shop. Follow a car from customer registration to a completed repair. The example shows how an order and its inventory reservations stay consistent when two mechanics need the same part.

## Run locally

Install Docker with Compose and run this command from the repository root.

```sh
docker compose up --build
```

The first build downloads the JDK and Maven dependencies. Once the API starts, open [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) or check [service health](http://127.0.0.1:8080/actuator/health). The [OpenAPI document](http://127.0.0.1:8080/v3/api-docs) is available as JSON.

Compose binds both services to the local machine. The demo profile creates missing demo users. If the customer and parts tables are both empty, it also creates two customers, two vehicles, three parts and three orders in different stages. A fresh dashboard shows 47.50 in completed revenue.

| User | Password | Access |
| --- | --- | --- |
| admin | admin123 | Manage customers, vehicles, inventory and repairs |
| mechanic | mechanic123 | Read the catalog and manage repairs |

These credentials are public and intended for local demos. Keep the environment private. Demo rows persist in PostgreSQL even after the profile is disabled.

## Try a repair in Swagger

1. Execute `POST /api/auth/login` with `{"username":"mechanic","password":"mechanic123"}`.
2. Copy the returned `accessToken` into **Authorize**. Paste only the token.
3. Call `GET /api/work-orders?status=IN_PROGRESS` and find the brake service order.
4. Use its ID in `PATCH /api/work-orders/{id}/status` with `{"status":"COMPLETED"}`.
5. Check `GET /api/dashboard` and `GET /api/parts?search=BRK-01`. On fresh demo data, revenue rises by 105.00 to 152.50. The brake pad stock falls from three to two and the reservation clears.
6. Repeat the status change. The API returns 409 and stock stays at two.

Alternatively, open the [Bruno collection](bruno) and select **Local**. Run the entire collection in sequence. It keeps tokens and IDs in memory, creates new demo records on every run, and covers both completion and cancellation.

```sh
cd bruno
npx --yes @usebruno/cli@4.4.0 run --env Local
```

## Architecture

One deployable application contains feature packages for auth, customers, vehicles, inventory, work orders and the dashboard. Controllers use request and response records. Services own transaction boundaries. Spring Data JPA manages persistence and a read-only SQL projection computes dashboard totals. The modules share a PostgreSQL schema and some JPA relationships.

```mermaid
erDiagram
    CUSTOMERS ||--o{ VEHICLES : owns
    VEHICLES ||--o{ WORK_ORDERS : has
    WORK_ORDERS ||--o{ WORK_ORDER_PARTS : contains
    PARTS ||--o{ WORK_ORDER_PARTS : supplies
    USERS {
        bigint id PK
        varchar username UK
        varchar role
    }
```

[Flyway V1](src/main/resources/db/migration/V1__create_initial_schema.sql) defines the schema. Hibernate validates it on startup.

### Transaction rules

- An order starts as `PENDING`, moves to `IN_PROGRESS` and can then become `COMPLETED`. Either open state allows cancellation. Closed orders cannot change.
- Assigning a part stores its current price on the order line. A conditional SQL update reserves units only when there is enough stock. One line per part is allowed. Remove and add the line again to change its quantity.
- Order mutations lock the order row. Closing an order processes inventory in ascending part ID order. Completion consumes reserved units. Cancellation releases them and preserves the lines.
- Available stock equals physical stock minus reservations. Low stock includes equality with the minimum. The dashboard counts completed revenue only.
- Money uses `BigDecimal` and `NUMERIC(12,2)`. A failed operation rolls back the line and stock changes together.

## API overview

| Resource | Operations |
| --- | --- |
| `/api/auth` | POST /login, GET /me |
| `/api/customers` | List, search, get, create, update and delete |
| `/api/vehicles` | Same operations with an optional customerId filter |
| `/api/parts` | CRUD, search, lowStock filter and PATCH /{id}/stock with a positive quantity |
| `/api/work-orders` | List by vehicleId or status, get, create, update and PATCH /{id}/status |
| `/api/work-orders/{id}/parts` | POST a partId and quantity, DELETE /{partId} |
| `/api/dashboard` | GET counts, revenue and the five newest orders |

Lists use zero-based pages, for example `/api/customers?search=Alex&page=0&size=10&sort=lastName,asc`. Validation errors return 400, invalid credentials 401, forbidden operations 403, missing resources 404 and conflicts 409.

## Development and testing

With JDK 25 and Docker running, start only PostgreSQL and launch the API in PowerShell.

```powershell
docker compose stop backend-monolith
docker compose up -d --wait postgres
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```

The optional local `.env` file follows [.env.example](.env.example). Compose accepts `DB_PORT` and `API_PORT` for alternative host ports. If running Java outside Compose with a different database port, also set `SPRING_DATASOURCE_URL`. Existing PostgreSQL volumes keep their initialized credentials.

Run the suite with Docker available. Testcontainers creates independent PostgreSQL 18 instances.

```powershell
.\mvnw.cmd -B -ntp verify
```

On Linux or macOS use `./mvnw`. [GitHub Actions](.github/workflows/verify.yml) runs verification and checks Compose configuration on pushes and pull requests.

Both repositories share the `workshop-manager` Compose project and its PostgreSQL volume. If you also run the [Angular frontend](https://github.com/DumitruPirontea/workshop-manager-frontend), run `docker compose down` from its folder to stop all three services and keep the data. Otherwise run it here. The demo uses an ephemeral JWT key. Tokens expire after 30 minutes or on API restart. Clients log out by discarding their token. There is no refresh or revocation service. The Angular client and distributed backend belong to separate projects.

## External identity

The [distributed demo](https://github.com/DumitruPirontea/workshop-manager-microservices) runs a separate instance with the `keycloak` profile. That profile disables local demo users, password login and local token issuance. Compose supplies the external issuer, signing key endpoint, audience and role claim. The standalone demo still uses the local issuer.
