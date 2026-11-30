# Real-time Microservices — API workflow

This project contains a product catalog, inventory, order service, and an API Gateway. The frontend talks to the gateway at `http://localhost:9000`; the gateway routes requests to product (`8080`), order (`8081`), and inventory (`8082`). Gateway API requests require a Keycloak bearer token.

## The core relationship

`skuCode` is the shared identifier. Product owns its name, description, and authoritative price. Inventory owns the on-hand quantity for that SKU. Order owns placed order records. Creating a catalog product does not automatically create stock: initialize stock through the Inventory page after creating the product.

## Workflow

1. **Create a catalog product.** The SKU is required and must be unique.
2. **Set the product's stock.** Inventory verifies that the SKU exists in Product, then creates or updates its on-hand quantity. This operation sets the total quantity; it does not add the submitted number to the existing total.
3. **Check availability.** Inventory returns its current available quantity. The requested quantity is compared with it for a user-friendly result.
4. **Place an order.** The client submits only SKU and quantity. Order reserves inventory atomically, loads the product price from Product, and persists the order. Successful reservations reduce available stock. If product lookup or order persistence fails, Order attempts to release the reservation.
5. **View placed orders.** The Order API returns persisted orders, including the catalog price captured at order time.

```mermaid
sequenceDiagram
    participant UI as Frontend
    participant GW as API Gateway
    participant P as Product Service
    participant I as Inventory Service
    participant O as Order Service

    UI->>GW: POST /api/product (SKU and details)
    GW->>P: Create catalog item
    P-->>UI: 201 product with SKU
    UI->>GW: PUT /api/inventory/{skuCode} (quantity)
    GW->>I: Verify SKU with Product, then set stock
    I-->>UI: Inventory record
    UI->>GW: GET /api/inventory/{skuCode}
    GW->>I: Read available quantity
    I-->>UI: SKU and available quantity
    UI->>GW: POST /api/order (SKU and quantity)
    GW->>O: Place order
    O->>I: Atomically reserve quantity
    I-->>O: Updated quantity or insufficient-stock error
    O->>P: Read authoritative product price
    P-->>O: Product
    O-->>UI: 201 created order
```

## API examples

### 1. Create a product

```http
POST http://localhost:9000/api/product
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

Returns `201 Created`, including the generated product ID and the same SKU. Missing fields or invalid prices should be rejected; duplicate SKU returns `409 Conflict`.

### 2. Set initial or corrected stock

```http
PUT http://localhost:9000/api/inventory/keyboard_001
Authorization: Bearer <access-token>
Content-Type: application/json
```

```json
{ "quantity": 50 }
```

Returns the inventory record:

```json
{ "skuCode": "keyboard_001", "availableQuantity": 50 }
```

`PUT` sets the absolute available quantity. Set it to `0` to mark the item out of stock. Negative values are rejected. The SKU must already exist in Product.

### 3. Read stock and check whether an order quantity is available

```http
GET http://localhost:9000/api/inventory/keyboard_001
Authorization: Bearer <access-token>
```

```json
{ "skuCode": "keyboard_001", "availableQuantity": 50 }
```

If the UI requests 2 units, `2 <= availableQuantity` means available. The legacy boolean endpoint remains supported:

```http
GET http://localhost:9000/api/inventory?skuCode=keyboard_001&quantity=2
```

### 4. Place an order

```http
POST http://localhost:9000/api/order
Authorization: Bearer <access-token>
Content-Type: application/json
```

```json
{
  "skuCode": "keyboard_001",
  "quantity": 2
}
```

The request deliberately has no price field. The order service reads the price from the Product service, reserves inventory, and returns `201 Created` with the saved order. A successful reservation changes stock from 50 to 48.

Expected failures use meaningful HTTP statuses: `400` for invalid input, `404` for an unknown product or stock record, `409` for insufficient stock, and `503` if a dependent service is unavailable.

### 5. List orders

```http
GET http://localhost:9000/api/order
Authorization: Bearer <access-token>
```

The response is the persisted order array. The `price` in each order is the price captured from the catalog when the order was placed.

## Local startup

Start the backing databases and Keycloak, then start the three services and gateway:

| Service | Port | Needs |
| --- | ---: | --- |
| Product Service | 8080 | MongoDB |
| Inventory Service | 8082 | PostgreSQL `inventory_service`, Product Service |
| Order Service | 8081 | PostgreSQL `order_service`, Inventory and Product Services |
| API Gateway | 9000 | Keycloak, all routed services |
| Frontend | 5173 | API Gateway, Keycloak |

### Local credentials

Passwords are read from environment variables and are not stored in tracked configuration. Copy `.env.example` to `.env`, set unique local passwords, then start the Compose services with the root `.env` file:

```powershell
Copy-Item .env.example .env
docker compose --env-file .env -f api-gateway/docker-compose.yml up -d
docker compose --env-file .env -f product-service/docker-compose.yml up -d
```

The inventory and order services also require `INVENTORY_DB_PASSWORD` and `ORDER_DB_PASSWORD` in the environment where each service is launched. The `.env` file is ignored by Git; do not commit real credentials.

The inventory service uses Flyway migrations. The new unique SKU index is installed by `V3__unique_inventory_sku.sql`; let Flyway complete when the service starts. Run `npm install` and `npm run dev` in `frontend` for the UI.

## Important behavior and limitation

Reservation uses one conditional database update, so concurrent requests cannot both reserve the same remaining units. The order service compensates by releasing stock if catalog lookup or order persistence fails after reservation. This is a synchronous, best-effort saga: a process crash between reservation and compensation can leave stock reserved/decremented without an order. For stronger production guarantees, persist reservation/order state and use an outbox or durable saga recovery process.

Old product records with a null SKU cannot be stocked or ordered through this workflow until given a valid SKU. Existing inventory seed rows remain usable, but stock is now consumed by successful order placement.
