# Roti Ledger

A small website for a home roti business. The owner types in every entry by hand. There is no login.

## How the money works

1. **Set Price**: the price of 1 roti (₹) and how many rotis 1 kg of flour makes (default 20).
2. **Flour Intake**: the customer gives X kg of flour, so we owe them X × 20 rotis. Nothing is charged here.
3. **Rotis Provided**: we hand over N rotis. **Amount = N × price per roti.** This is where money is charged.
   Each entry saves its own price, so a later price change never changes old bills.
4. **Payments**: money received (Cash / UPI / Other).
5. **Pending** = amount − paid. A negative value is shown as an advance.

The Dashboard shows cards (flour taken, rotis owed, rotis provided, amount, received, pending) and each customer's balance.
**Export Excel** downloads one .xlsx file with 4 sheets: Customers, Flour Intake, Rotis Provided, Payments.

## Run on this computer

Needs: Java 21, Maven, Node, and Postgres with an empty database called `roti`.

```bash
./run-local.sh        # builds the page and the jar, then starts on http://localhost:8090
```

Tests (use the database `roti_test`): `cd backend && mvn test`

## Deploy (free)

1. Create a free Postgres on **Neon** and copy its connection details.
2. Create a **Web Service** on **Render** from this folder using the `Dockerfile`.
3. Set these environment variables on Render:
   - `DB_URL` = `jdbc:postgresql://<neon-host>/<db>?sslmode=require`
   - `DB_USERNAME`, `DB_PASSWORD` from Neon
4. Health check path: `/health`. Tables are created automatically on first start (Flyway).

> There is no login, so anyone who has the link can see and change the data. Keep the link private.
> If you want to share it, add a simple password first.

## API

| Method | Path | What it does |
|---|---|---|
| GET / PUT | /api/settings | price per roti, rotis per kg |
| GET / POST | /api/customers | list / add |
| PUT / DELETE | /api/customers/{id} | edit / delete (only when the customer has no entries) |
| GET / POST | /api/intakes?customer_id= | flour intake |
| GET / POST | /api/deliveries?customer_id= | rotis provided |
| GET / POST | /api/payments?customer_id= | payments |
| DELETE | /api/intakes/{id}, /api/deliveries/{id}, /api/payments/{id} | fix a wrong entry |
| GET | /api/dashboard | totals for the cards |
| GET | /api/export/excel | .xlsx download |
