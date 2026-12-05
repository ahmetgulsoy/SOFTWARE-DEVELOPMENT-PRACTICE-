# Deployment and Setup Guide

## Prerequisites

Use JDK 21 and the checked-in Maven Wrapper, which selects Maven 3.10.0. Local Compose setup requires a Compose provider. The repository's development Compose service uses PostgreSQL 18. The v0.9 automated suite was verified separately against disposable PostgreSQL 16.

## Application environment

Run local Maven and Java commands from the repository root. Spring Boot imports an optional `.env` in the process working directory as Java properties through `spring.config.import=optional:file:.env[.properties]`. Use plain `KEY=value` entries. Process environment variables can override imported properties. Compose independently reads the project `.env` for interpolation. The Compose database service forwards only the PostgreSQL initialization settings declared in `compose.yaml`. Keep local credentials out of version control and supply deployed credentials as runtime environment variables.

| Variable | Purpose or default |
|---|---|
| `DB_URL` | PostgreSQL JDBC URL. Local default is `jdbc:postgresql://localhost:5432/indigenous_craft_db`. |
| `POSTGRES_USER`, `POSTGRES_PASSWORD` | Required database login settings. Compose also uses them to initialize a fresh local volume. |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Required Cloudinary configuration. Use a dedicated non-production account for local image workflows. |
| `PORT` | HTTP port, default `8080`. |
| `ADMIN_REPORTING_TIMEZONE` | Java time-zone ID for dashboard windows, default `Europe/Istanbul`. |
| `MAP_TILE_URL`, `MAP_TILE_ATTRIBUTION` | Tile URL template and attribution. Defaults use OpenStreetMap standard tiles and © OpenStreetMap contributors. |
| `DISCOVERY_MAP_MAX_RESULTS` | Map result limit, default `1000`. |
| `GEOCODING_URL` | Forward geocoder URL, default `https://nominatim.openstreetmap.org/search`. |
| `GEOCODING_USER_AGENT` | Geocoding user agent, default `IndigenousCraftPlatform/1.0`. |
| `CRAFT_ORIGIN_REVERSE_URL` | Optional reverse geocoder URL. With an empty value, the service resolves the sibling `reverse` path from the forward endpoint. |

`POSTGRES_DB` is an initialization variable for the PostgreSQL image. Compose fixes it to `indigenous_craft_db`. Set the application's database name in `DB_URL`.

## Local PostgreSQL and startup

Set `POSTGRES_USER` and `POSTGRES_PASSWORD` for local development before starting the Compose service. Create the external volume in the same container engine and context that will run Compose.

```sh
docker volume create indigenous-postgres-data
docker compose up -d postgres
docker compose exec postgres pg_isready -d indigenous_craft_db
```

The service publishes port 5432 on the host. Check that it is free before startup. If using Podman with a Compose provider, substitute `podman` for `docker` throughout. Reuse the named volume only with a compatible PostgreSQL data directory. For an existing volume, use its initialized database credentials. Changing the environment variables does not reset an initialized role or password.

Start the application from the repository root after PostgreSQL is ready and the application environment is configured.

```powershell
.\mvnw.cmd spring-boot:run
```

```sh
sh ./mvnw spring-boot:run
```

To start the packaged application, run `.\mvnw.cmd clean package "-DskipTests"` on Windows or `sh ./mvnw clean package -DskipTests` on Unix, then run `java -jar target/indigenous-craft-platform-0.0.1-SNAPSHOT.jar`. The Unix commands invoke the wrapper through `sh` because the checked-in file has no executable bit. Flyway validates and applies pending migrations on startup, and Hibernate validates the schema. At the default port, open [Discovery](http://localhost:8080/discovery).

The [Swagger UI files](swagger/index.html) are separate static documentation. Serve `docs/swagger/` with a static HTTP server so the UI can fetch its sibling `openapi.json`. The Spring Boot JAR and Docker runtime do not include that directory. Swagger UI uses CDN assets and disables interactive submissions.

## Isolated full test suite

The repository has no dedicated Spring test profile or Testcontainers database. The full suite starts Spring Boot and uses PostgreSQL, including Flyway migration tests that create and remove temporary schemas. Use a disposable database with its own role and port. The following PowerShell procedure uses Podman and a fresh build copy under the ignored `target/` directory. The copy includes build inputs and omits `.env`. Docker can be used with the same container commands in an available Docker environment. Run in a dedicated shell from the repository root.

```powershell
$testContainer = 'indigenous-v09-test-' + [guid]::NewGuid().ToString('N').Substring(0, 8)
$testPassword = [guid]::NewGuid().ToString('N')
$testBuild = Join-Path (Get-Location).Path "target/$testContainer"
New-Item -ItemType Directory -Path $testBuild -Force -ErrorAction Stop | Out-Null
Copy-Item -LiteralPath src,pom.xml,.mvn,mvnw.cmd -Destination $testBuild -Recurse -ErrorAction Stop

podman run --detach --rm --name $testContainer -p '127.0.0.1::5432' -e POSTGRES_DB=indigenous_test -e POSTGRES_USER=freeze_test -e "POSTGRES_PASSWORD=$testPassword" docker.io/library/postgres:16
if ($LASTEXITCODE -ne 0) { throw 'Test PostgreSQL failed to start.' }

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
        if ($LASTEXITCODE -eq 0) { break }
        Start-Sleep -Seconds 1
    }
    if ($LASTEXITCODE -ne 0) { throw 'Test PostgreSQL did not become ready.' }

    Push-Location $testBuild
    try {
        .\mvnw.cmd test
        if ($LASTEXITCODE -ne 0) { throw 'Maven test run failed.' }
    } finally {
        Pop-Location
    }
} finally {
    podman stop $testContainer | Out-Null
}
```

Check the JDBC target printed by Flyway and the new reports under `$testBuild/target/surefire-reports/`. Close the dedicated shell to discard its test environment. On Unix, copy `src`, `pom.xml`, `.mvn`, and `mvnw` to a fresh build directory, export the equivalent test settings, and run `sh ./mvnw test` from that copy. Image integration tests mock the storage boundary, and geocoding tests use a local HTTP stub. Live storage, map delivery, and browser workflows belong in staging smoke tests. See the [v0.9 Test Plan and Results](../deliverables/testing/Test_Plan_and_Results.md).

## Render deployment

The repository describes a Docker Web Service backed by PostgreSQL and Cloudinary. For this repository layout, use the Docker runtime with repository-root build context and `./Dockerfile`. Leave the Docker Command override empty to use the image entrypoint. The Dockerfile uses Java 21, resolves dependencies with the Maven Wrapper, builds with `clean package -DskipTests`, copies the JAR to `/app/app.jar`, and starts it with `java -jar app.jar`. Tests run separately from the image build. [Render Docker deployment](https://render.com/docs/docker)

Set `DB_URL` in JDBC form, such as `jdbc:postgresql://<database-host>:5432/<database-name>`, and set `POSTGRES_USER` and `POSTGRES_PASSWORD` separately. For a same-region Render Postgres service, use its internal connection details. The application's configured key is `DB_URL`. A provider URI in `postgresql://` form must be converted to JDBC form before use. Set all three Cloudinary variables at runtime. The Docker build excludes the local `.env`. [Render Postgres connection details](https://render.com/docs/postgresql-creating-connecting)

The application listens on `PORT` when provided, with `8080` as its fallback. Render's platform default is `10000`. Docker's `EXPOSE 8080` is image metadata. This project has no Actuator health endpoint. `/discovery` is a public database-backed route that can serve as an HTTP health-check candidate if the deployment uses an HTTP probe. Verify the configured port and probe before release. [Render port binding](https://render.com/docs/web-services#port-binding) · [Render health checks](https://render.com/docs/health-checks)

For an existing database, verify Flyway history and applied migration checksums against the release artifact. V11 removes the legacy `is_active` column. If the target has not applied V11, rehearse the upgrade on a non-production copy and arrange a cutover that stops older instances before migration. Confirm V13 and successful startup, then run the staging smoke checks in the Test Plan. See the [Phase 1 cutover notes](testing/PHASE_1_ADMIN_IMPLEMENTATION.md#render).

**Render settings requiring dashboard verification** include the connected repository and branch, deployed commit, runtime, root directory, Dockerfile and context overrides, start and pre-deploy overrides, auto-deploy policy, service and database plans, region, live database version and connection, environment settings, effective port, health-check configuration, backup availability, and maintenance options. The repository has no Render Blueprint or dashboard export that establishes these live values.
