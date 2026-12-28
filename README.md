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

## Deploy (free): Neon database + Render web service

1. **Neon** (https://neon.tech): create a project in region **Singapore**, database name `roti`.
   Copy the connection string. It looks like
   `postgresql://user:password@ep-xxxx.ap-southeast-1.aws.neon.tech/roti?sslmode=require`.
2. **Render** (https://render.com): **New → Blueprint**, connect GitHub, pick this repo.
   Render reads `render.yaml` (Docker, free plan, Singapore, branch `development`, health check `/health`).
3. Render asks for two values:
   - `DATABASE_URL`: the Neon connection string from step 1
   - `APP_PASSWORD`: a password you choose. The browser will ask for it (username `owner`).
4. Click **Apply**. The first build takes about 5 to 10 minutes. Tables are created on first start (Flyway).

Without `APP_PASSWORD` the site has no login, so anyone with the link can see and change the data.
Free Render services sleep after 15 minutes idle; the first visit after that takes about a minute.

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
