# Shelfcheck

![Java 17](https://img.shields.io/badge/Java-17-DA6A28)
![Jakarta EE 11](https://img.shields.io/badge/Jakarta_EE-11-1D759B)
![WildFly 42](https://img.shields.io/badge/WildFly-42-0B7993)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-database-4169E1?logo=postgresql&logoColor=white)
![ActiveMQ Artemis](https://img.shields.io/badge/ActiveMQ-Artemis-C9284D)
![Maven](https://img.shields.io/badge/Maven-build-C71A36?logo=apachemaven&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-container-2496ED?logo=docker&logoColor=white)

Shelfcheck helps secondhand shops look up U.S. Consumer Product Safety Commission (CPSC) recalls. It imports notices from the [public CPSC API](https://www.cpsc.gov/Recalls/CPSC-Recalls-Application-Program-Interface-API-Information) without an API key or user account.

- **Recent recalls** shows the last 30 days of notices and the last successful import.
- **Search** looks up products, brands, and model numbers in saved notices going back to 2016.
- **Weekly checklist** groups notices from the last seven days by product category and provides a print layout.

## How it works

A persistent EJB timer starts the daily import at 6:45 a.m. Eastern. The importer fetches the feed before opening a database transaction. A JTA transaction saves changed notices and publishes their IDs to a durable Artemis JMS queue. A message-driven bean updates the checklist by recall ID, so repeat delivery leaves one entry. Historical imports save their progress in PostgreSQL after each date range.

PostgreSQL stores the notices, checklist, timer state, broker journal, and transaction recovery records. The application targets Java 17 and the WildFly 42 container runs on Java 21.

## Run with Docker

The container needs a reachable PostgreSQL database. Enable PostgreSQL prepared transactions with `max_prepared_transactions` greater than zero so PostgreSQL can participate in the same XA transaction as Artemis. The database user needs permission to create tables and indexes.

Provide `PGHOST`, `PGPORT`, `PGDATABASE`, `PGUSER`, and `PGPASSWORD` in a local `.env` file. Set `PGHOST` to a host reachable from inside the container.

```sh
docker build -t shelfcheck .
docker run --rm --env-file .env -p 8080:8080 shelfcheck
```

Open `http://localhost:8080`. The first import starts automatically, and the archive fills in as date ranges finish.

## Recovery verification

The deployed app was checked for transaction rollback, duplicate delivery, and restart recovery. The [restart recovery write-up](restart-recovery.md) follows one committed JMS message from the queue before restart through delivery after WildFly came back up.
