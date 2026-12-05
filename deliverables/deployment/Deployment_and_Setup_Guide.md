# Deployment and Setup Guide

**Project:** Indigenous Craft Platform  
**Release:** v0.9  
**Version:** 1.0  
**Date:** 5 December 2026

## 1. Overview

This document provides instructions for configuring, running, testing, and deploying the Indigenous Craft Platform in local and cloud environments.

The application uses Spring Boot, PostgreSQL, Flyway, and Cloudinary and is deployed on Render.

## 2. Prerequisites

| Component | Requirement |
|---|---|
| Java | JDK 21 |
| Version Control | Git |
| Build Tool | Maven Wrapper (included in the repository) |
| Database | PostgreSQL 18 for local Compose setup; PostgreSQL 16 for automated test verification |
| Container Runtime | Podman or Docker with a Compose provider |
| Image Storage | Cloudinary account |
| Cloud Hosting | Render account for cloud deployment |

## 3. Environment Configuration

The application uses environment variables for database connectivity, image storage, and environment-specific configuration.

| Variable | Description / Default |
|---|---|
| `DB_URL` | PostgreSQL JDBC connection URL. Default: `jdbc:postgresql://localhost:5432/indigenous_craft_db` |
| `POSTGRES_USER` | Database username |
| `POSTGRES_PASSWORD` | Database password |
| `CLOUDINARY_CLOUD_NAME` | Cloudinary cloud name |
| `CLOUDINARY_API_KEY` | Cloudinary API key |
| `CLOUDINARY_API_SECRET` | Cloudinary API secret |
| `PORT` | HTTP port. Default: `8080` |
| `ADMIN_REPORTING_TIMEZONE` | Dashboard reporting timezone. Default: `Europe/Istanbul` |
| `MAP_TILE_URL` | Map tile URL template. Defaults to OpenStreetMap standard tiles |
| `MAP_TILE_ATTRIBUTION` | Map provider attribution. Default: © OpenStreetMap contributors |
| `DISCOVERY_MAP_MAX_RESULTS` | Maximum map results. Default: `1000` |
| `GEOCODING_URL` | Forward geocoding endpoint. Default: `https://nominatim.openstreetmap.org/search` |
| `GEOCODING_USER_AGENT` | Geocoding service user agent. Default: `IndigenousCraftPlatform/1.0` |
| `CRAFT_ORIGIN_REVERSE_URL` | Optional reverse geocoding endpoint. Defaults to the sibling `reverse` path of the forward endpoint |

Spring Boot loads the optional `.env` file from the application working directory through:

```properties
spring.config.import=optional:file:.env[.properties]
```

Configuration values are defined using the `KEY=value` format. Process environment variables can override imported properties. Compose independently reads the project `.env` file for variable interpolation.

For cloud deployment, environment variables are configured through Render.

The `.env` file must never be committed to GitHub. Development, testing, and production credentials must be managed separately.

## 4. Local Setup and Execution

### 4.1 Clone the Repository

```bash
git clone https://github.com/ahmetgulsoy/SOFTWARE-DEVELOPMENT-PRACTICE-.git
cd SOFTWARE-DEVELOPMENT-PRACTICE-
```

To reproduce the v0.9 release after its publication:

```bash
git checkout v0.9
```

### 4.2 Set Up PostgreSQL

Configure `POSTGRES_USER` and `POSTGRES_PASSWORD` in the local `.env` file before starting the database.

The repository includes a `compose.yaml` configuration using PostgreSQL 18.

```bash
docker volume create indigenous-postgres-data
docker compose up -d postgres
docker compose exec postgres pg_isready -d indigenous_craft_db
```

Podman can also be used with a compatible Compose provider by replacing `docker` with `podman`.

The database service uses host port `5432` and the database name `indigenous_craft_db`.

Configure `DB_URL` as follows:

```text
jdbc:postgresql://localhost:5432/indigenous_craft_db
```

Existing database volumes must be compatible with the configured PostgreSQL version. Changing initialization credentials does not reset the credentials of an existing database volume.

Flyway automatically creates and updates the database schema during application startup using migrations V1–V13. Hibernate validates the schema against the entity mappings. Manual table creation is not required.

### 4.3 Start the Application

Ensure that PostgreSQL is running and the required environment variables are configured.

Run the following commands from the repository root.

**Windows:**

```powershell
.\mvnw.cmd spring-boot:run
```

**Linux / macOS:**

```bash
sh ./mvnw spring-boot:run
```

Unless a different port is configured, the application is available at:

http://localhost:8080/discovery

Administrators use the standard login page. ADMIN accounts are provisioned by an authorized database administrator through the existing user role configuration.

### 4.4 Build and Run the Application Package

**Windows:**

```powershell
.\mvnw.cmd clean package "-DskipTests"
```

**Linux / macOS:**

```bash
sh ./mvnw clean package -DskipTests
```

Run the generated JAR file:

```bash
java -jar target/indigenous-craft-platform-0.0.1-SNAPSHOT.jar
```

Automated tests are executed separately from the packaging process.

## 5. Running Automated Tests

The full automated test suite requires an isolated, disposable PostgreSQL database. The repository does not currently provide a dedicated Spring test profile or a Testcontainers-managed database.

Before executing the tests, configure both datasource and Flyway connections to use the disposable test database. Never execute integration or migration tests against the production database.

**Windows:**

```powershell
.\mvnw.cmd test
```

**Linux / macOS:**

```bash
sh ./mvnw test
```

The v0.9 automated test suite was successfully verified against an isolated PostgreSQL 16 database.

| Metric | Result |
|---|---:|
| Total Tests | 86 |
| Passed | 86 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |

The reproducible isolated test execution procedure is provided in Appendix A.

Detailed test coverage and execution results are available in the [Test Plan and Results](../testing/Test_Plan_and_Results.md).

## 6. Cloud Deployment

The application is deployed on Render using the Dockerfile included in the repository.

### 6.1 Deployment Steps

1. Connect the GitHub repository to a Render Web Service.
2. Select the Docker runtime and configure the deployment branch.
3. Use the repository root as the build context and `./Dockerfile` as the Dockerfile path.
4. Provision or connect a PostgreSQL database.
5. Configure database and Cloudinary environment variables in Render.
6. Trigger the deployment and monitor the build and startup logs.
7. Verify database connectivity, Flyway migrations, and application availability.
8. Perform post-deployment smoke tests.

The Dockerfile builds the application using Java 21 and the Maven Wrapper and starts the packaged application with `java -jar app.jar`.

Database connectivity is configured through `DB_URL` using the PostgreSQL JDBC format:

```text
jdbc:postgresql://<database-host>:5432/<database-name>
```

Database credentials are supplied separately through `POSTGRES_USER` and `POSTGRES_PASSWORD`. For a same-region Render PostgreSQL service, internal connection details should be used.

The application listens on the configured `PORT`, with `8080` as its fallback. Render provides its own runtime port configuration.

Swagger UI is hosted separately through GitHub Pages and is not included in the Spring Boot JAR or Docker runtime.

### 6.2 Database Migration Safety

Previously applied Flyway migration files must not be modified. Schema changes must be introduced through new migrations.

Before deploying database changes, verify migration compatibility, create a database backup, and rehearse the migration in a non-production environment.

Migration V11 replaces the Craft `is_active` column with `status`. When upgrading across this migration, older incompatible application instances must be stopped or isolated before the migration begins.

After migration, recovery requires a compatible application version or a coordinated database restoration.

Confirm successful application startup and migration execution through V13 before completing deployment verification.

Post-deployment verification scenarios are documented in the [Test Plan and Results](../testing/Test_Plan_and_Results.md).

### 6.3 Deployment Configuration Verification

The repository defines the application configuration and Docker build process. Live Render settings, including the deployed branch and commit, database version, runtime environment variables, effective port, health checks, and deployment policies, must be verified through the Render Dashboard.

The local Compose commands have been reviewed against `compose.yaml`, but Compose execution was not independently verified during the documentation review.

## 7. Application and Documentation URLs

| Resource | URL |
|---|---|
| GitHub Repository | https://github.com/ahmetgulsoy/SOFTWARE-DEVELOPMENT-PRACTICE- |
| Deployed Application | https://indigenous-craft-platform.onrender.com |
| Swagger UI | https://ahmetgulsoy.github.io/SOFTWARE-DEVELOPMENT-PRACTICE-/swagger/ |

Project documentation is maintained under the `deliverables/` directory.

Test account credentials are provided separately through the designated submission channel and are not included in public documentation.

---

## Appendix A – Isolated Test Execution Script

The following PowerShell procedure creates a disposable PostgreSQL 16 database and an isolated build directory without copying the local `.env` file.

Run the script in a dedicated PowerShell session from the repository root. The procedure uses Podman; Docker can be used with equivalent container commands.

```powershell
$testContainer = 'indigenous-v09-test-' + [guid]::NewGuid().ToString('N').Substring(0, 8)
$testPassword = [guid]::NewGuid().ToString('N')
$testBuild = Join-Path (Get-Location).Path "target/$testContainer"

New-Item -ItemType Directory -Path $testBuild -Force -ErrorAction Stop | Out-Null

Copy-Item -LiteralPath src,pom.xml,.mvn,mvnw.cmd `
    -Destination $testBuild -Recurse -ErrorAction Stop

podman run --detach --rm --name $testContainer `
    -p '127.0.0.1::5432' `
    -e POSTGRES_DB=indigenous_test `
    -e POSTGRES_USER=freeze_test `
    -e "POSTGRES_PASSWORD=$testPassword" `
    docker.io/library/postgres:16

if ($LASTEXITCODE -ne 0) {
    throw 'Test PostgreSQL failed to start.'
}

try {
    $portMapping = podman port $testContainer 5432/tcp

    if ($LASTEXITCODE -ne 0 -or $portMapping -notmatch '^127\.0\.0\.1:(\d+)$') {
        throw 'Expected a loopback-only test port.'
    }

    $testPort = $Matches[1]

    $env:SPRING_DATASOURCE_URL = "jdbc:postgresql://127.0.0.1:${testPort}/indigenous_test"
    $env:SPRING_DATASOURCE_USERNAME = 'freeze_test'
    $env:SPRING_DATASOURCE_PASSWORD = $testPassword

    $env:SPRING_FLYWAY_URL = $env:SPRING_DATASOURCE_URL
    $env:SPRING_FLYWAY_USER = $env:SPRING_DATASOURCE_USERNAME
    $env:SPRING_FLYWAY_PASSWORD = $env:SPRING_DATASOURCE_PASSWORD

    $env:CLOUDINARY_CLOUD_NAME = 'isolated-test'
    $env:CLOUDINARY_API_KEY = 'test'
    $env:CLOUDINARY_API_SECRET = 'test'

    $env:GEOCODING_URL = 'http://127.0.0.1:1/search'
    $env:CRAFT_ORIGIN_REVERSE_URL = 'http://127.0.0.1:1/reverse'

    for ($attempt = 0; $attempt -lt 30; $attempt++) {
        podman exec $testContainer pg_isready -h 127.0.0.1 -U freeze_test -d indigenous_test

        if ($LASTEXITCODE -eq 0) {
            break
        }

        Start-Sleep -Seconds 1
    }

    if ($LASTEXITCODE -ne 0) {
        throw 'Test PostgreSQL did not become ready.'
    }

    Push-Location $testBuild

    try {
        .\mvnw.cmd test

        if ($LASTEXITCODE -ne 0) {
            throw 'Maven test run failed.'
        }
    } finally {
        Pop-Location
    }

} finally {
    podman stop $testContainer | Out-Null
}
```

Verify the JDBC target reported by Flyway and review the generated test reports under:

```text
$testBuild/target/surefire-reports/
```

Close the dedicated PowerShell session after execution to discard its temporary environment variables.

For Unix environments, copy `src`, `pom.xml`, `.mvn`, and `mvnw` into a fresh build directory, configure equivalent isolated test settings, and execute `sh ./mvnw test`.

Image integration tests mock the storage boundary, and geocoding tests use a local HTTP stub. Live Cloudinary, map delivery, and browser workflows are verified separately through deployment smoke tests.
