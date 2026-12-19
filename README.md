# Folio Press

A small art-print store built with **Java 21, Spring Boot, React and PostgreSQL**. Visitors can browse six original prints, filter by subject, change quantities and place a simulated order. No card or delivery information is collected.

![Folio Press landscape artwork](web/horizon.jpg)

## Try it locally

With Docker running, start the entire store in demo mode:

```sh
docker build -t folio .
docker run --rm -p 127.0.0.1:8080:8080 folio
```

Open [localhost:8080](http://localhost:8080). Demo mode uses in-memory H2. Accounts and order history reset when the process restarts. Use a made-up username and a unique demo password.

For persistent carts, set a local database password and start PostgreSQL with the app instead:

```sh
export POSTGRES_PASSWORD="$(openssl rand -hex 18)"
docker compose up --build
```

PowerShell users can set `$env:POSTGRES_PASSWORD` to a unique local value before starting Compose. Stop the previous container first so port 8080 is free. Compose keeps PostgreSQL data in a local volume.

## A five-minute walkthrough

1. Filter by Landscape. Add two copies of Dusk in Jaipur. The server returns ₹2,598.
2. Change the quantity, place a demo order, and view the receipt in order history.
3. Create a demo account. Signed-in users have their own cart and order history, separate from the guest session.
4. Add a print and sign out. Sign back in to see the saved cart.

## Design decisions

- **React and Vite** serve the catalog and a keyboard-accessible modal bag. The frontend calls relative API URLs. The Docker build packages the UI inside the Spring Boot JAR.
- **Spring Security** manages sessions, CSRF protection and BCrypt password hashes. The server derives ownership from the session or signed-in principal. A client cannot specify a shopper ID or price.
- **Spring Data JPA** stores shoppers, quantities and order snapshots. Catalog prices are whole Indian rupees. Quantity updates are absolute, so retrying the same update does not increment it.
- **Checkout** locks the shopper row, recalculates totals, writes the receipt and clears the bag in one transaction. A second checkout on the empty cart is rejected.
- **Trade-offs** include a fixed catalog, no stock reservation, separate guest and account bags, and no payment processor. For production, add database migrations, abuse controls, guest cleanup, monitoring and payment reconciliation.

## API

| Method | Path | Purpose |
| --- | --- | --- |
| GET | /api/health | Readiness check |
| GET | /api/session | Current user, CSRF token and cart |
| GET | /api/prints | Catalog |
| POST | /api/register | Create a demo account |
| POST | /api/login | Sign in with URL-encoded username and password |
| POST | /api/logout | End the session |
| PUT | /api/cart/{print} | Set quantity from 0 to 10. Zero removes the line |
| POST | /api/orders | Place a simulated order |
| GET | /api/orders | Read the last ten orders for this shopper |

Send the session cookie and the `X-CSRF-TOKEN` header on writes. Fetch a fresh session after authentication changes.

## Development and tests

Use JDK 21, Maven 3.9 and Node 22. Run `mvn spring-boot:run` in the root. In another terminal run `cd web && npm install && npm run dev`. Vite proxies the API to the Java process.

- `mvn test` runs the integration tests against H2.
- `node smoke.mjs` exercises the running Docker app, including registration, session separation, checkout and login persistence. Run it against a disposable local database.
- The Docker build runs the tests before packaging. The GitHub Actions workflow also starts the container and runs the smoke checks.

## Deploy

Use the root Dockerfile and health path `/api/health`. The port defaults to 8080 or reads `PORT`. For a hosted PostgreSQL instance, set `DB_URL` to a JDBC PostgreSQL URL and provide `DB_USER` and `DB_PASSWORD` through your host's environment settings. Use the database provider's required TLS settings. Do not commit credentials.

[Shobhit Gupta](https://github.com/shobhit860) · [LinkedIn](https://www.linkedin.com/in/shobhit-gupta-b40b62205/)
