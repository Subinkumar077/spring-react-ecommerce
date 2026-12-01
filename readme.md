# Real-Time Microservices E-Commerce

## Project Demo

[Watch the project demonstration](https://youtu.be/Vr3aJ42pSzA)

## Project Workflow

![Project workflow](frontend/public/project-workflow.svg)

An e-commerce application built with Spring Boot microservices and a React frontend. Users can manage products, set inventory, check stock, and place orders.

## Services

| Component | Technology | Responsibility |
| --- | --- | --- |
| Frontend | React, Vite | Product, inventory, and order pages |
| API Gateway | Spring Boot | Routes API requests and validates Keycloak access tokens |
| Product Service | Spring Boot, MongoDB | Stores product details and prices |
| Inventory Service | Spring Boot, PostgreSQL | Tracks available stock and reservations |
| Order Service | Spring Boot, PostgreSQL | Places orders and coordinates stock reservations |
| Authentication | Keycloak | Authenticates frontend users |

The services communicate through the API Gateway. The frontend uses `http://localhost:9000`; direct service ports are listed below.

## Order workflow

1. Create a product with a unique `skuCode`.
2. Set the stock for that SKU in Inventory. Creating a product does not create its inventory record.
3. Check available stock.
4. Place an order with the SKU and quantity. Order reserves stock and gets the current price from Product.
5. View saved orders.

The SKU is shared across Product, Inventory, and Order. A successful order reduces the available stock.

## Run locally

### Requirements

- Java and the included Maven wrappers
- Node.js and npm
- Docker
- PostgreSQL with `inventory_service` and `order_service` databases

### Start databases and Keycloak

Copy `.env.example` to `.env` and set local passwords. Keep `.env` private and do not commit it.

From the repository root, start Keycloak and its database, then MongoDB:

```powershell
docker compose --env-file .env -f api-gateway/docker-compose.yml up -d
docker compose --env-file .env -f product-service/docker-compose.yml up -d
```

PostgreSQL for Inventory and Order must be running separately. Configure the databases and credentials to match each service's `application.properties`. Set `INVENTORY_DB_PASSWORD` and `ORDER_DB_PASSWORD` in the environment where the corresponding Java services run. MongoDB credentials must also match the Product Service configuration.

Configure Keycloak with the realm `spring-microservices-security-relm` and a public client named `react-client`. Use `http://localhost:5173` as the frontend origin.

### Start the services

Run each command in its service directory and in a separate terminal. Start Product, Inventory, and Order before the API Gateway.

```powershell
.\mvnw.cmd spring-boot:run
```

| Service | Port | Directory |
| --- | ---: | --- |
| Product Service | 8080 | `product-service` |
| Order Service | 8081 | `order-service` |
| Inventory Service | 8082 | `inventory-service` |
| API Gateway | 9000 | `api-gateway` |

### Start the frontend

In another terminal:

```powershell
cd frontend
Copy-Item .env.example .env
npm install
npm run dev
```

Open `http://localhost:5173`. The frontend environment file contains the API Gateway and Keycloak settings.

## API

All API requests go through the gateway and require a Keycloak bearer token.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET`, `POST` | `/api/product` | List or create products |
| `GET` | `/api/product/{skuCode}` | Find a product by SKU |
| `GET`, `PUT` | `/api/inventory/{skuCode}` | Read or set available stock |
| `GET` | `/api/inventory?skuCode={skuCode}&quantity={quantity}` | Check stock availability |
| `GET`, `POST` | `/api/order` | List orders or place an order |

The API documentation is available at `http://localhost:9000/swagger-ui.html`.
