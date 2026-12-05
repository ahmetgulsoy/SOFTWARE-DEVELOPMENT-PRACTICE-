# System Architecture Documentation

## Indigenous Craft Platform — Phase 1

**Version:** 1.1 | **Last Updated:** 5 December 2026  
**Project:** Indigenous Craft Platform | **Phase:** 1

---

## 1. Overview

The Indigenous Craft Platform is a web-based application for discovering, sharing, and managing handmade and culturally rooted crafts. It supports craft browsing and searching, Craft Part management, user profiles, social interactions, Backstory contributions, and administrative management.

The system follows a **Modular Monolith** architecture: all functional modules run within one Spring Boot application while maintaining logical responsibility boundaries. The web interface uses **Thymeleaf**, **Bootstrap**, and JavaScript, with **PostgreSQL** as the relational database.

The application integrates with Cloudinary for image storage and OpenStreetMap services for map-based discovery and location resolution.

## 2. Architectural Style

### 2.1 Modular Monolith

The application is organized into logical functional modules but deployed as a single Spring Boot application. Modules share the same runtime and database and are not independently deployed services.

This approach keeps development, testing, and deployment manageable while allowing code to be organized by functional responsibility.

### 2.2 Layered Design

The application uses the following layers where applicable:

| Layer | Responsibility |
|---|---|
| Controller | Handles HTTP requests, processes user input, and returns views, redirects, or JSON responses. |
| Service | Implements business rules, validations, workflows, transaction management, and external-service interactions. |
| Repository | Performs persistence and query operations through Spring Data JPA / Hibernate. |

The normal request flow is **Controller → Service → Repository → Database**.

Entities represent persistent domain objects, while DTOs support data transfer, form processing, and structured responses where appropriate.

When a module requires functionality owned by another module, service-level communication is preferred over direct access to another module's Repository.

### 2.3 Server-Side Rendering

Spring MVC controllers return Thymeleaf templates populated with application data. Bootstrap provides responsive styling, while JavaScript supports interactive functionality, including:

- Dynamic category-aware property forms.
- Single-choice and multi-choice property selection.
- Contextual help for property options.
- Image previews and galleries.
- Search suggestions and filtering.
- Interactive map and location selection.

Pagination is used for browsing and listing functionality where applicable.

The application also exposes JSON endpoints to support asynchronous frontend interactions. A separate React frontend or Single Page Application (SPA) is not part of this architecture.

## 3. Deployment Architecture

The application and PostgreSQL database operate as separate runtime components. The same application architecture is used in local development and cloud deployment, with environment-specific configuration.

### 3.1 Local Development Environment

The Spring Boot application runs locally using Java 21 and Maven, while PostgreSQL runs in a container managed through Podman.

The application connects to PostgreSQL using JDBC through the configured database connection.

Database persistence is managed independently of the application runtime.

### 3.2 Cloud Deployment Environment

The Spring Boot application is packaged as a container image using a Dockerfile and deployed as a web service on Render.

The deployed application connects to a separately hosted PostgreSQL database using environment-specific connection settings.

| Component | Responsibility |
|---|---|
| Render Web Service | Runs the Spring Boot application, including all functional modules, frontend templates, security, and persistence logic. |
| PostgreSQL Database | Stores persistent application data, relationships, metadata, and moderation records. |
| Cloudinary | Stores uploaded Craft and Part images independently of the application container. |
| OpenStreetMap Services | Provide map tiles and geographical location resolution. |

The application container does not store persistent database files or uploaded images.

**JPA/Hibernate runs inside the Spring Boot application, not inside the PostgreSQL database.**

### 3.3 Environment Configuration

Environment-specific settings are provided through configuration properties and environment variables.

Sensitive values, including database credentials and Cloudinary API credentials, are not hardcoded or committed to the source code repository.

Local development uses a `.env` file excluded from Git, while cloud deployment uses environment variables configured in Render.

## 4. Application Modules

The application contains five logical functional modules and a shared Common component area.

| Module | Main responsibilities |
|---|---|
| **User** | User accounts, authentication, profiles, follow relationships, account status, and login-event recording. |
| **Craft** | Craft creation and management, Craft Parts, Craft and Part images, category associations, Backstories, origin information, discovery, search/filtering, and comments. |
| **Property** | Reusable property definitions, options, units, category-property associations, common properties, Craft/Part applicability, property values, and validation. |
| **Moderation** | Reports, property requests, account moderation, Craft suspension/reactivation, and comment moderation workflows. |
| **Admin** | Administrative screens, shared metadata management, property request review, report review, moderation controls, and dashboard metrics. |

`Common` represents shared technical functionality rather than a separate business module. It covers cross-cutting concerns such as security configuration, shared validation, error handling, and external-service integration components.

Module responsibilities are kept logically separate. For example, Craft management uses property-related services for dynamic property retrieval and validation.

The Admin module provides administrative entry points and management interfaces while reusing the relevant domain services for business operations.

These modules represent logical responsibility boundaries within the monolithic application rather than independently deployed services.

## 5. Request and Data Flow

### 5.1 Standard Page Request

A typical page request follows these steps:

1. A guest, registered user, or administrator requests a page through the browser.
2. Spring Security evaluates authentication and authorization requirements.
3. A Spring MVC Controller receives the request and invokes the relevant Service.
4. The Service applies business rules and calls the appropriate Repository when database access is required.
5. Spring Data JPA / Hibernate uses JDBC to interact with PostgreSQL.
6. The result returns through the Service and Controller.
7. Thymeleaf renders the HTML response, which is returned to the browser.

### 5.2 Interactive Requests

Browser-side JavaScript may send additional HTTP requests to application endpoints for interactive functionality, such as:

- Retrieving category-specific property definitions and options.
- Loading search and filter suggestions.
- Retrieving Craft locations for map-based discovery.
- Searching geographical locations.
- Supporting dynamic Craft and Part form interactions.

The backend returns JSON responses where structured data is required.

### 5.3 External-Service Requests

When an operation requires an external service, the relevant application service or integration component communicates with the provider.

For example, image upload operations interact with Cloudinary, while location search and reverse geocoding interact with Nominatim.

External-service communication is kept separate from database persistence responsibilities.

### 5.4 API Documentation

The application provides MVC page endpoints, form submission endpoints, and JSON endpoints.

These endpoints are documented using the **OpenAPI 3.0.3 specification**, supported by representative request and response examples.

The OpenAPI documentation describes the existing HTTP interface without introducing a separate API application or changing the server-side rendering architecture.

## 6. External Integrations

### 6.1 Image Storage

Cloudinary is used as the external image-storage provider for Craft and Part images.

The application manages image upload, validation, deletion, and access rules through its image-management functionality.

Image references and associated metadata are stored in PostgreSQL, while the actual image files are stored in Cloudinary.

The browser uses stored image URLs to retrieve and display images.

This approach keeps image files independent of the application container and avoids storing large binary image files directly in the relational database.

### 6.2 Email Delivery

Email verification and password reset are part of the Phase 1 requirements.

Email delivery is treated as a separate integration concern. An email-service abstraction and an SMTP-based provider may support these workflows.

Email-related functionality that is not available in the delivered release is documented as a known limitation or deferred feature.

### 6.3 Map Display

The browser uses Leaflet to display interactive maps for Craft origin selection and map-based discovery.

Leaflet requests map tiles directly from the configured OpenStreetMap tile service. Spring Boot supplies Craft location data and applies the relevant discovery and filtering rules.

Map tiles do not need to pass through the backend.

The OpenStreetMap tile service is used in accordance with its attribution and usage requirements.

### 6.4 Geocoding and Location Resolution

The application integrates with OpenStreetMap Nominatim through the `LocationGeocodingService`.

Two types of geocoding are supported:

| Operation | Purpose |
|---|---|
| Forward Geocoding | Converts a geographical search query into coordinates for location search and selection. |
| Reverse Geocoding | Resolves stored latitude and longitude into a human-readable geographical location. |

Craft origin coordinates are stored in PostgreSQL and used for map-based discovery.

Reverse geocoding allows the Craft Detail page to display a human-readable location, such as city and country, instead of raw coordinates.

Caching and rate-limiting mechanisms are used to reduce unnecessary external requests. External geocoding failures are handled without preventing the normal rendering of the Craft Detail page.

Geocoding endpoints and related integration settings are configurable.

## 7. Security and Access Control

Spring Security provides authentication and authorization through session-based authentication.

The application supports two authenticated user roles, `USER` and `ADMIN`, in addition to unauthenticated guest access.

| Access level | Access |
|---|---|
| Guest | Public Craft browsing, searching, map-based discovery, and permitted public profile viewing. |
| Registered User (`USER`) | Guest capabilities plus Craft and Part management, Backstory contributions, social interactions, reports, and property requests. |
| Administrator (`ADMIN`) | Authorized administrative, metadata management, report review, moderation, and dashboard operations. |

Security and access-control mechanisms include:

- Session-based authentication using the application session cookie.
- Role-based authorization for administrative endpoints.
- CSRF protection for state-changing requests.
- Server-side ownership validation for user-owned resources.
- Server-side validation of submitted data and property configurations.
- Account-status validation and session invalidation where required.
- Protection of restricted administrative review functionality.
- Environment-variable-based management of sensitive credentials.

Deactivated accounts are prevented from accessing authenticated functionality.

Craft visibility and modification permissions depend on the Craft's status: `ACTIVE`, `DEACTIVATED`, or `SUSPENDED`.

Owner-initiated deactivation and administrative suspension are treated as separate lifecycle operations. Report resolution does not automatically trigger moderation actions.

Access restrictions are enforced on the server side and do not rely solely on frontend visibility controls.

## 8. Build and Deployment Workflow

Source code, database migrations, tests, and technical documentation are maintained in a GitHub repository.

### 8.1 Build and Deployment

The application uses Maven for dependency management, compilation, testing, and packaging.

The deployment workflow consists of:

1. Implement and verify changes in the local development environment.
2. Execute relevant automated and functional tests.
3. Commit and push verified changes to the GitHub repository.
4. Build the application container using the Dockerfile.
5. Deploy the application to Render using the configured environment variables.
6. Verify application startup, database migrations, and deployed functionality through smoke tests.

### 8.2 Database Schema Management

Flyway is used for version-controlled database schema migrations.

Migration files are maintained alongside the application source code and executed during application startup.

Previously applied migration files are preserved to maintain migration history and checksum consistency. New schema changes are introduced through additional versioned migration files.

Hibernate validates the application entity mappings against the database schema rather than managing schema evolution independently.

Database migrations are tested locally before deployment to the cloud environment.

### 8.3 Testing and Release Management

Automated unit and integration tests support verification of business rules, authorization, persistence, and regression scenarios.

Deployment smoke tests verify the availability and essential functionality of the deployed application.

The final delivery is associated with the `v0.9` GitHub pre-release, tagged from the intended commit on the `main` branch.

Release documentation identifies implemented functionality, known limitations, test results, and deployment information.

## 9. Architectural Decisions and Trade-offs

| Decision | Rationale |
|---|---|
| Modular Monolith | Separates functional responsibilities without the operational overhead of microservices. |
| Spring Boot with Thymeleaf | Supports server-side rendered pages without a separate frontend deployment. |
| Controller–Service–Repository layering | Separates HTTP handling, business logic, and persistence. |
| PostgreSQL with JPA/Hibernate | Provides relational storage, referential integrity, and object-relational mapping within the application. |
| Metadata-driven property model | Supports configurable Craft and Part properties without requiring application code changes for every new property definition. |
| Separate application and database runtimes | Allows application deployment and database persistence to be managed independently. |
| Cloudinary image storage | Keeps uploaded image files independent of the application container and relational database. |
| Leaflet and OpenStreetMap | Provide map-based discovery and geographical location functionality without maintaining a separate geographical database. |
| Flyway migrations | Provide repeatable and version-controlled database schema evolution. |
| Session-based authentication | Supports the server-side rendering architecture without introducing unnecessary token-management complexity. |
| Container-based Render deployment | Provides a manageable and reproducible cloud deployment approach for a single-developer project. |

### Benefits

- One application is simpler to build, test, and deploy than multiple microservices.
- Logical modules and layers provide clear responsibility boundaries.
- Thymeleaf reduces the complexity of maintaining a separate frontend application.
- Metadata-driven properties support extensibility without introducing new database columns for each property.
- Database persistence and image storage are independent of the application container.
- Versioned migrations support controlled database evolution across environments.
- External-service integration components reduce coupling between business logic and service providers.

### Trade-offs

- All functional modules share the same application runtime and deployment lifecycle.
- Modules cannot be independently deployed or scaled as separate services.
- Logical module boundaries must be maintained through code organization and service-level communication.
- Dynamic property definitions introduce additional validation and query complexity.
- Image and geographical functionality depend on external-service availability and usage limits.
- In-memory geocoding caches are not retained across application restarts.
- Application and database configuration must be managed consistently across local and cloud environments.
- Database schema changes require careful coordination with application deployment.

## 10. Summary

The Indigenous Craft Platform uses a **Spring Boot Modular Monolith** with Thymeleaf server-side rendering, Bootstrap, JavaScript, and PostgreSQL persistence.

The application is organized into the logical `User`, `Craft`, `Property`, `Moderation`, and `Admin` modules, supported by shared technical functionality.

The application follows Controller–Service–Repository layering and uses Spring Security for authentication and authorization, Spring Data JPA / Hibernate for persistence, and Flyway for database schema management.

Local development uses a locally running Spring Boot application and containerized PostgreSQL. Cloud deployment uses a containerized Spring Boot application hosted on Render with a separate PostgreSQL database.

Cloudinary provides image storage, while Leaflet and OpenStreetMap services support map-based discovery, location selection, and reverse geocoding.

This architecture balances implementation simplicity, extensibility, data integrity, and maintainability while remaining appropriate for the project's single-developer scope.