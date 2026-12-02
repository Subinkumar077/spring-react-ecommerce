# Real-Time Microservices Workspace

An API-driven product, inventory, and order workspace built from Spring Boot microservices. The React frontend authenticates with Keycloak and sends browser requests through the API Gateway. Product, stock, and order data remain owned by their respective services and databases.

## Project demonstration

[Watch the project demonstration](https://youtu.be/Vr3aJ42pSzA)

## Workflow diagram

![Project workflow](frontend/public/project-workflow.svg)

## Architecture

| Service | Port | Technology | Data store | Responsibility |
| --- | ---: | --- | --- | --- |
| Frontend | 5173 | React, Vite, JavaScript, React Router, Keycloak JS | — | Authenticated product, inventory, and order workspace |
| API Gateway | 9000 | Spring Boot, Spring Cloud Gateway MVC, Spring Security OAuth2 Resource Server | — | JWT validation, CORS, routing, circuit breakers, aggregated API docs |
| Product Service | 8080 | Spring Boot Web MVC, Spring Data MongoDB | MongoDB `product-service`, collection `product` | Product catalog and authoritative SKU/name/description/price |
| Inventory Service | 8082 | Spring Boot Web MVC, Spring Data JPA, Flyway | PostgreSQL `inventory_service`, table `t_inventory` | On-hand quantity, availability checks, atomic reservation/release |
| Order Service | 8081 | Spring Boot Web MVC, Spring Data JPA, RestClient HTTP interfaces | PostgreSQL `order_service`, table `t_orders` | Reserve inventory, read catalog price, persist placed orders |
| Identity | 8181 | Keycloak 26.4 | PostgreSQL `keycloak` | OpenID Connect login and JWT issuer for the gateway |

### Technology versions and libraries

- Java 21
- Spring Boot 4.2.0
- Spring Cloud 2026.0.0 for the Gateway and Order Service dependency management
- MongoDB 8.0 for product records
- PostgreSQL 17 for Keycloak (service databases require separately running PostgreSQL instances or databases)
- Flyway migrations for Inventory and Order schemas/data
- Resilience4j circuit-breaker support in the gateway and Order Service
- React 19, Vite 8, JavaScript, React Router 7, native Fetch API, Lucide React, and `keycloak-js`
- Vanilla CSS and OAuth2 Authorization Code Flow with PKCE (S256)
- JUnit 5, Mockito, Spring Boot Test, and Testcontainers for service tests

## Service responsibilities and APIs

All browser/API-client requests use the Gateway at `http://localhost:9000` and require a Keycloak bearer token. Product and Inventory calls made internally by Order or Inventory use the configured service URLs directly.

### Product Service

Owns catalog records in MongoDB. `skuCode` is the identifier shared with Inventory and Order. Product creation requires a non-empty SKU and rejects a SKU already present in the catalog.

| Method | Gateway endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/product` | List products (`id`, `skuCode`, `name`, `description`, `price`) |
| `GET` | `/api/product/{skuCode}` | Find the catalog product by SKU |
| `POST` | `/api/product` | Create a catalog product |

Example request:

```http
POST /api/product
Authorization: Bearer <access-token>
Content-Type: application/json
```

```json
{
  "skuCode": "keyboard_001",
  "name": "Mechanical Keyboard",
  "description": "Wireless mechanical keyboard",
  "price": 4499
}
```

Returns `201 Created` with the saved product and SKU. An empty SKU is `400 Bad Request`; a duplicate SKU is `409 Conflict`.

### Inventory Service

Owns available stock in PostgreSQL. Setting stock is an absolute quantity assignment: `PUT` with `50` sets the available count to 50; it does not add 50 to the prior value. The SKU must exist in Product before stock can be initialized.

| Method | Gateway endpoint | Description |
| --- | --- | --- |
| `PUT` | `/api/inventory/{skuCode}` | Create/update the available quantity |
| `GET` | `/api/inventory/{skuCode}` | Return SKU and current available quantity |
| `GET` | `/api/inventory?skuCode={skuCode}&quantity={quantity}` | Legacy boolean stock check |
| `POST` | `/api/inventory/{skuCode}/reservations` | Atomically decrement quantity if enough stock remains |
| `POST` | `/api/inventory/{skuCode}/reservations/release` | Restore a reservation during order compensation |

Initialize stock:

```http
PUT /api/inventory/keyboard_001
Authorization: Bearer <access-token>
Content-Type: application/json
```

```json
{ "quantity": 50 }
```

Response:

```json
{ "skuCode": "keyboard_001", "availableQuantity": 50 }
```

The reservation uses a conditional database update (`quantity >= requested`) to prevent concurrent requests from reserving the same remaining units. Unknown stock is `404`; insufficient stock is `409`; invalid quantity is `400`.

### Order Service

Owns persisted orders in PostgreSQL. The client submits SKU and quantity only. Order reserves inventory, obtains the current price from Product, and stores that price with the order.

| Method | Gateway endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/order` | List persisted orders |
| `POST` | `/api/order` | Place an order, reserve stock, and capture catalog price |

Example:

```http
POST /api/order
Authorization: Bearer <access-token>
Content-Type: application/json
```

```json
{
  "skuCode": "keyboard_001",
  "quantity": 2
}
```

On success, returns `201 Created` with the saved order, including its generated order number and product price. Inventory drops from 50 to 48. Invalid input returns `400`, unknown product/stock returns `404`, insufficient stock returns `409`, and a dependent-service outage returns `503`.

If catalog lookup or order persistence fails after stock is reserved, the service attempts to release the reservation. This is synchronous best-effort compensation; process failure between reservation and compensation can still leave stock reduced. A durable production-grade saga/outbox recovery mechanism is a future improvement.

### API Gateway and authentication

The Gateway listens on port 9000, routes Product to 8080, Order to 8081, and Inventory to 8082, and validates bearer JWTs against the configured Keycloak realm issuer. Its CORS policy allows `http://localhost:5173` and the `GET`, `POST`, `PUT`, and preflight `OPTIONS` methods with `Authorization`, `Content-Type`, and `Accept` headers. Change the allowlisted origin when the frontend runs elsewhere.

The frontend uses a public Keycloak client with Standard Flow enabled and PKCE S256. The local client ID is `react-client`; the realm is `spring-microservices-security-relm`. Configure the redirect URI and Web Origin for `http://localhost:5173` in Keycloak.

Aggregated API documentation is available at [http://localhost:9000/swagger-ui.html](http://localhost:9000/swagger-ui.html).

## Data and migrations

| Database | Owner | Contents and schema management |
| --- | --- | --- |
| MongoDB `product-service` | Product Service | `product` collection: SKU, name, description, price |
| PostgreSQL `inventory_service` | Inventory Service | `t_inventory`; Flyway creates schema, seeds initial stock, and adds a unique non-null SKU index |
| PostgreSQL `order_service` | Order Service | `t_orders`; Flyway creates the order table |
| PostgreSQL `keycloak` | Keycloak | Keycloak identity, realm, user, and client configuration |

The repositories provide Docker Compose files for MongoDB and Keycloak/PostgreSQL. The Inventory and Order PostgreSQL databases must also be available and their credentials configured through `INVENTORY_DB_PASSWORD` and `ORDER_DB_PASSWORD`. Do not commit actual credentials.

## Local setup

### Prerequisites

- JDK 21 or later
- Docker Desktop / Docker Engine
- Node.js and npm
- PostgreSQL for Inventory and Order (local installation or containers)

### 1. Configure environment and start infrastructure

At the repository root, copy `.env.example` to `.env`, enter local secrets, and start MongoDB and Keycloak:

```powershell
Copy-Item .env.example .env
docker compose --env-file .env -f api-gateway/docker-compose.yml up -d
docker compose --env-file .env -f product-service/docker-compose.yml up -d
```

Create PostgreSQL databases `inventory_service` and `order_service`, then set `INVENTORY_DB_PASSWORD` and `ORDER_DB_PASSWORD` in the service process environment. The configured Product Service MongoDB URI must match the local MongoDB credentials.

Configure the Keycloak realm and `react-client` as described above. The current Gateway issuer is `http://localhost:8181/realms/spring-microservices-security-relm`.

### 2. Start backend services

Run each service from its own directory in a separate terminal. Start Product, Inventory, and Order before the Gateway.

```powershell
./mvnw.cmd spring-boot:run
```

| Start order | Directory | Port |
| ---: | --- | ---: |
| 1 | `product-service` | 8080 |
| 2 | `inventory-service` | 8082 |
| 3 | `order-service` | 8081 |
| 4 | `api-gateway` | 9000 |

### 3. Start frontend

```powershell
cd frontend
Copy-Item .env.example .env
npm install
npm run dev
```

Open [http://localhost:5173](http://localhost:5173). After authentication, create the product, set its stock from the Inventory page, then place an order using its SKU.

## Automated tests

Unit tests use JUnit 5 and Mockito and do not require running databases. The existing Spring context tests use Testcontainers and require Docker to be available.

Run targeted, non-container unit tests from each service directory:

```powershell
# Product Service
./mvnw.cmd -Dtest=ProductServiceTest test

# Inventory Service
./mvnw.cmd -Dtest=InventoryServiceTest test

# Order Service
./mvnw.cmd -Dtest=OrderServiceTest test

# API Gateway
./mvnw.cmd -Dtest=SecurityConfigTest test
```

Run the complete suite, including Testcontainers context tests, with `./mvnw.cmd test` from each backend service directory. For the frontend, run `npm run build` and `npm run lint` from `frontend`.

### Test coverage

| Service | Test class | Cases covered |
| --- | --- | --- |
| Product | `ProductServiceTest` | SKU mapping on list; product creation and SKU trimming; missing SKU rejected; duplicate SKU rejected; lookup success; lookup not found |
| Inventory | `InventoryServiceTest` | Set stock for known product; reject unknown product and negative stock; read stock; unknown stock; atomic reservation success; insufficient stock conflict; release reservation; reject non-positive availability quantity |
| Order | `OrderServiceTest` | Reserve then persist using catalog price; reject invalid quantity; propagate inventory conflict; release reservation when product lookup fails; release reservation when order persistence fails; list saved orders |
| API Gateway | `SecurityConfigTest` | Local origin, headers, and methods allowed; unconfigured origin rejected |
| Product / Inventory / Order | `*ApplicationTests` | Spring application context starts with Testcontainers-backed database dependencies |
| API Gateway | `ApiGatewayApplicationTests` | Gateway Spring application context starts |

## Repository layout

```text
api-gateway/       Gateway routing, JWT security, CORS, Keycloak Compose file
product-service/   Mongo-backed product catalog and product Compose file
inventory-service/ PostgreSQL stock and reservation service with Flyway migrations
order-service/     PostgreSQL order service and Product/Inventory HTTP clients
frontend/          React + Vite authenticated service workspace
readme.md          Project and API documentation
```

