# stack. service workspace

React + Vite frontend for the Spring Boot microservices. All business requests go through the API Gateway (`http://localhost:9000` by default). The gateway validates Keycloak bearer JWTs.

## Start

```sh
npm install
cp .env.example .env
npm run dev
```

Set the environment values in `.env` to match the running gateway and Keycloak. Vite normally serves at `http://localhost:5173`. Build with `npm run build`.

## Environment

| Variable | Purpose | Default/example |
| --- | --- | --- |
| `VITE_API_BASE_URL` | API Gateway base URL, no trailing slash | `http://localhost:9000` |
| `VITE_KEYCLOAK_URL` | Keycloak base URL | `http://localhost:8181` |
| `VITE_KEYCLOAK_REALM` | Realm matching gateway JWT issuer | `spring-microservices-security-relm` |
| `VITE_KEYCLOAK_CLIENT_ID` | Public browser client ID | `react-client` |

The provided realm spelling matches the gateway issuer in `api-gateway/src/main/resources/application.properties`. Values prefixed `VITE_` are public configuration; never place client secrets there.

## Keycloak client

Create an OpenID Connect client for the SPA with client authentication **Off** (public client), Standard Flow **Enabled**, and PKCE method **S256**. Configure valid redirect URIs and post-logout redirect URIs to the exact frontend origin, for example `http://localhost:5173/*` and `http://localhost:5173/`. Set Web Origins to `http://localhost:5173` (or the exact deployed origin). Keep production origins narrowly scoped. The app uses Authorization Code Flow with PKCE via `keycloak-js`; tokens remain in memory and are refreshed before protected API calls.

The gateway is configured as an OAuth2 Resource Server with JWT issuer `http://localhost:8181/realms/spring-microservices-security-relm` and requires authentication for service routes. It does not use a server-side login session. The client ID can be selected in Keycloak; no secret is needed for this SPA.

## Verified API contracts

| Method | Gateway path | Contract |
| --- | --- | --- |
| `GET` | `/api/product` | ProductResponse array: `id`, `skuCode`, `name`, `description`, `price` |
| `GET` | `/api/product/{skuCode}` | Catalog product lookup by SKU |
| `POST` | `/api/product` | JSON `{ skuCode, name, description, price }`; returns ProductResponse |
| `GET` | `/api/order` | Order array: `id`, `orderNumber`, `skuCode`, `price`, `quantity` |
| `POST` | `/api/order` | JSON `{ skuCode, quantity }`; order service reserves stock and reads price from Product |
| `PUT` | `/api/inventory/{skuCode}` | JSON `{ quantity }`; sets stock after confirming the catalog SKU exists |
| `GET` | `/api/inventory/{skuCode}` | Returns `{ skuCode, availableQuantity }` |
| `POST` | `/api/inventory/{skuCode}/reservations` | Atomically decrements stock if enough is available |
| `POST` | `/api/inventory/{skuCode}/reservations/release` | Releases quantity for order compensation |
| `GET` | `/api/inventory?skuCode=…&quantity=…` | Legacy boolean availability response |

Contracts are defined by the controllers and DTO/model classes in the three services. Gateway routes forward these paths to product `8080`, order `8081`, and inventory `8082`; the browser only calls port `9000`. See the root `readme.me` for the complete workflow and payload examples.

## CORS / deployment

The gateway allows the local Vite origin `http://localhost:5173`, with `Authorization` and `Content-Type` headers and the required `GET`, `POST`, `PUT`, and `OPTIONS` methods. Update the gateway CORS allowlist for a different frontend origin.

## Notes

- Service pages require a Keycloak-authenticated user; after login `/` opens Products.
- Product and order records are fetched from the API, with search, refresh, empty, loading, validation, and error feedback. There is no mock data.
- Inventory can set stock for an existing catalog SKU and return its available quantity. Stock is atomically reserved when an order is placed.
- Orders are listed with fields returned by the actual order entity; the application does not invent status or timestamp values.
