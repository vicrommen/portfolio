# Docker Compose development environment

## Overview

A single `compose.yaml` in the repository root runs the whole system locally: every microservice, built from its own `Dockerfile`, together with its infrastructure. Each microservice owns its database, so a database failure only affects one service. Credentials are kept out of the repository.

## Where it is used

- [compose.yaml](../../compose.yaml): microservices and their databases.
- [.env.example](../../.env.example): variables needed by the environment, with placeholder values.
- [.gitignore](../../.gitignore): keeps the real `.env` file out of Git.

## How it is used

- Database per microservice: `order-service` connects to its own `order-service-db` service (PostgreSQL 18), with its own database and user named `order_service`.
- Startup order: the database declares a healthcheck (`pg_isready`), and `order-service` only starts once the database is healthy.
- Configuration through environment variables: the datasource URL uses the Compose service name as host.
- Pinned versions: images use an explicit version (`postgres:18`), the same one used by the tests.
- Credentials: `compose.yaml` only references required variables (`${ORDER_SERVICE_DB_PASSWORD:?...}`). The values live in an ignored `.env` file, and Compose refuses to start with a clear message if a variable is missing.

## How to verify

1. From the repository root, try to start the environment without credentials:

   ```bash
   docker compose --env-file /dev/null config
   ```

   Expected: an error saying `ORDER_SERVICE_DB_PASSWORD is not set, copy .env.example to .env`.

2. Create your `.env` file and start the environment:

   ```bash
   cp .env.example .env
   docker compose up -d --build
   ```

3. Check that the database is healthy and the service is up:

   ```bash
   docker compose ps
   curl http://localhost:8080/actuator/health
   ```

   Expected: `order-service-db` shows `(healthy)`, and the health endpoint returns `"status":"UP"`.

4. Check that the service is connected to its own database:

   ```bash
   docker compose logs order-service | grep "Database:"
   ```

   Expected: `jdbc:postgresql://order-service-db:5432/order_service (PostgreSQL 18.x)`.

5. Stop the environment:

   ```bash
   docker compose down
   ```

## Related ADRs

- [ADR-0007: Database per microservice](../adrs/architecture/0007-database-per-microservice.md)
- [ADR-0009: Root Compose development environment](../adrs/infrastructure/docker/0009-root-compose-development-environment.md)
- [ADR-0010: Pinned container image versions](../adrs/infrastructure/docker/0010-pinned-container-image-versions.md)
- [ADR-0011: Credentials in environment files](../adrs/infrastructure/docker/0011-credentials-in-environment-files.md)
