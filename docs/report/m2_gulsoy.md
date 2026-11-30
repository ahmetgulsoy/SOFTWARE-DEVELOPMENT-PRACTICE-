# Milestone 2 Report – Indigenous Craft Platform

**Student:** Ahmet Gulsoy  
**Project:** Indigenous Craft Platform – Phase 1  
**Milestone:** Milestone 2  
**Report Date:** 30 November 2026  
**Development Team:** 1 Developer

---

## 1. Project Overview

The Indigenous Craft Platform is a web-based social and discovery platform for handmade and culturally rooted crafts. It aims to provide a space where visitors can discover crafts and creators, while registered users can publish and manage their crafts and participate in social interactions.

The application is developed as a modular monolithic Spring Boot application using Thymeleaf for server-side rendering, Bootstrap and JavaScript for the user interface, and PostgreSQL for data persistence.

The main objective of this milestone was to implement a working application covering the core authentication and craft management workflows, containerize the application, and deploy it to a publicly accessible environment.

## 2. Project Links and Deliverables

| Deliverable | Location |
|---|---|
| GitHub Repository | https://github.com/ahmetgulsoy/SOFTWARE-DEVELOPMENT-PRACTICE-|
| Deployed Application | https://indigenous-craft-platform.onrender.com |
| Updated SRS | `docs/SRS_Phase_1_v1.3.md` |
| ER Documentation | `docs/design/Documentation of ER Detail - v3.md` |
| System Architecture | `docs/design/System Architecture Document v1.md` |
| API Documentation | `docs/design/API Documentation.md` |
| Test Plan and Results | `docs/testing/TEST_PLAN_AND_RESULTS.md` |
| Installation Instructions | `README.md` |
| AI Usage Documentation | `AI_USAGE.md` |
| Pre-release | https://github.com/ahmetgulsoy/SOFTWARE-DEVELOPMENT-PRACTICE-/releases/tag/v0.2.0|
| Demo Video | https://drive.google.com/file/d/1jbLhGrH53gg5d292y3mXvi8iPk8uCyew/view?usp=sharing |

**API documentation note:** API endpoints and their usage are documented in the repository's Markdown API documentation. Interactive Swagger UI / OpenAPI documentation has not yet been integrated into the application.


## 3. Implementation Summary

The following functionality has been implemented during this milestone.

### 3.1 User Authentication

- User registration through the web interface.
- User login and logout.
- Password encoding using Spring Security's password encoder.
- Duplicate email validation and email normalization.

### 3.2 Craft Management

- Creation of new crafts by registered users.
- Viewing and listing the user's own crafts.
- Editing existing craft information.
- Uploading craft images through Cloudinary.
- Adding multiple Parts to a Craft.
- Managing Part names and descriptions.

### 3.3 Dynamic Properties and Attributes

- Selection of predefined attribute values.
- Support for custom values when a suitable predefined value is unavailable.
- HEX-based custom color selection.
- Dynamic property definitions for Craft and Part levels.
- Association of properties with Crafts and Parts.

### 3.4 Craft Images and Part Images

Craft image upload functionality has been implemented and tested in the deployed application using Cloudinary.

Part image upload functionality has also been implemented in the development environment. However, this functionality has not yet been deployed to the public application and remains subject to deployment and verification.

### 3.5 Craft Origin Location

The application provides a map-based interface for selecting a Craft's origin location. Selected latitude and longitude coordinates are stored with the Craft.

Leaflet and OpenStreetMap are used for map interaction, while Nominatim is used for location search.

### 3.6 Deployment

The application has been containerized using Docker and deployed to Render.

The deployed environment consists of:

- A Spring Boot application running as a web service.
- A separate managed PostgreSQL database.
- Cloudinary for external image storage and delivery.

Environment-specific configuration and sensitive credentials are provided through environment variables. The `.env` file is excluded from Git using `.gitignore`.

The deployed application was manually tested through its main user workflows.

## 4. Requirement Status

The following table summarizes the implementation status of the main functional areas at the time of this milestone.

| Requirement / Feature | Status | Notes |
|---|---|---|
| User registration | Completed | Tested through the UI |
| User login and logout | Completed | Tested through the UI |
| Guest craft browsing | Completed | Guests can browse available crafts |
| Create crafts | Completed | Tested in the deployed application |
| View own crafts | Completed | Tested through the UI |
| Edit crafts | Partial | Craft information can be edited, but existing images are not displayed correctly in the edit interface |
| Craft image upload | Completed | Cloudinary upload tested in the deployed application |
| Add craft Parts | Completed | Part creation tested |
| Part properties | Completed  | Tested through the UI |
| Part image upload | Partial | Implemented locally, but not yet deployed or verified in the public application |
| Dynamic Craft attributes | Completed | Predefined and custom values tested |
| Custom HEX color selection | Completed | Tested through the UI |
| Custom attribute values | Completed | Users can enter values when predefined options are insufficient |
| Craft origin location | Completed | Map-based selection and saving tested |
| Global search and advanced filters | Not Implemented | Planned for the next milestone |
| Follow / Unfollow | Not Implemented | Planned for the next milestone |
| Timeline | Not Implemented | Planned for the next milestone |
| Comments | Not Implemented | Planned for the next milestone |
| Reporting and moderation | Not Implemented | Planned for the next milestone |

**Status definitions:**

- **Completed:** Implemented and verified in the relevant environment.
- **Partial:** Implemented with limitations or not yet fully deployed and verified.
- **Not Implemented:** Not available in the current application.

## 5. Updated Requirements and Design Documentation

### 5.1 SRS Updates Since Milestone 1

The current SRS is maintained as version 1.3.

The following areas are reflected in the updated requirements baseline:

| Area | Change / Clarification | Reason |
|---|---|---|
| Craft Management | Craft Parts functionality and Part information requirements clarified | Support multi-component crafts |
| Attribute Management | Craft-level and Part-level properties distinguished | Support dynamic property assignment at different levels |
| Custom Values | Custom values and predefined master-data values clarified | Maintain reusable attribute definitions |
| Color Management | Color representation using name and HEX code clarified | Support consistent color selection |
| Image Management | Part image requirements added, including primary image and ordering | Support images associated with individual Parts |
| Origin Location | Craft-origin location clarified | Distinguish craft origin from user location |

These changes are reflected in `docs/SRS_Phase_1_v1.3.md`.

The detailed version history should be read alongside the Milestone 1 requirements baseline.

### 5.2 Design and Architecture

The application follows a modular monolithic architecture based on Spring Boot.

The implementation follows a layered structure:

- **Controller Layer:** Handles incoming web requests and coordinates user interactions.
- **Service Layer:** Contains application business logic.
- **Repository Layer:** Handles database operations through Spring Data JPA.
- **Entity Layer:** Represents persistent domain objects.
- **DTO Layer:** Transfers and validates data between application layers.

Thymeleaf is used for server-side rendering, supported by Bootstrap and JavaScript.

PostgreSQL is used as the relational database. Flyway manages database schema changes through versioned migrations, and Hibernate validates the schema against the application entities.

Cloudinary is used for external image storage. Environment variables are used for sensitive and environment-specific configuration.

The design documentation includes:

- Entity-Relationship Model: `docs/design/Documentation of ER Detail - v3.md`
- System Architecture: `docs/design/System Architecture Document v1.md`

The ER model includes user management, craft management, categories, dynamic attributes, craft parts, part properties, images, comments, reports and administrative requests.

## 6. Testing

Testing was performed at two levels.

### 6.1 Unit Testing

Unit tests were implemented using JUnit 5 and Mockito.

| Test Class | Number of Tests | Passed |
|---|---:|---:|
| UserServiceTest | 3 | 3 |
| CraftServiceTest | 3 | 3 |
| CraftPartServiceTest | 7 | 7 |
| **Total** | **13** | **13** |

The tests cover user registration, email normalization, duplicate email validation, craft creation and updating, Part synchronization, Part creation, retrieval, updating, deletion and exception handling.

All 13 unit tests passed according to the test execution results.

### 6.2 User Testing

Manual user testing was performed through the application's user interface.

The tested scenarios included:

- User registration and login.
- Viewing the user's own crafts.
- Creating new crafts.
- Uploading craft images.
- Selecting colors using HEX values.
- Adding custom attribute values.
- Adding Parts to crafts.
- Editing existing crafts.
- Selecting and saving craft locations using the map interface.

The tests identified two remaining limitations:

1. Existing craft images are not displayed correctly on the craft edit page.
2. Part image upload has been implemented locally but has not yet been deployed and verified.

Detailed test cases and results are documented in:

`docs/testing/TEST_PLAN_AND_RESULTS.md`

## 7. Deployment and Installation

### 7.1 Deployment

The application is publicly accessible at:

https://indigenous-craft-platform.onrender.com

The Spring Boot application is deployed as a Docker-based web service on Render. The application uses a separate managed PostgreSQL database and Cloudinary for image storage.

### 7.2 Installation Instructions

The project can be run locally using Docker/Podman or the Spring Boot Maven Wrapper.

**System Requirements**

- Java Development Kit (JDK) 21.
- Git.
- Docker or Podman with container support.
- PostgreSQL 16 or a compatible configured PostgreSQL instance.
- Internet connection for downloading dependencies and accessing external services.

**Setup Steps**

1. Clone the GitHub repository.
2. Create a local `.env` file based on `.env.example`.
3. Configure the required database and Cloudinary environment variables.
4. Start the PostgreSQL database using the provided container configuration.
5. Build and run the Spring Boot application using the Maven Wrapper or Dockerfile.
6. Open the application in a browser at the configured local address.

Flyway automatically applies the database migrations during application startup.

The `.env` file must not be committed to Git. Only variable names and placeholder values should be included in `.env.example`.

Further setup details and project configuration are available in the repository's `README.md`.

## 8. Remaining Work and Next Milestone

The following features and improvements remain for the next development milestone:

1. **Search:** Implement global craft search and category-aware advanced filtering.
2. **Follow:** Implement follow and unfollow functionality between users.
3. **Timeline:** Display a newest-first timeline of crafts from followed users.
4. **Comments:** Enable registered users to comment on crafts and edit their own comments.
5. **Reporting:** Allow registered users to report crafts, comments and users.
6. **Craft Edit Image Display:** Correct the display of previously uploaded craft images on the edit page.
7. **Part Image Deployment:** Deploy and verify the implemented Part image upload functionality.
8. **Final Verification:** Perform regression testing and verify the remaining features in the deployed environment.

## 9. API Documentation

The application's endpoints are implemented through Spring Boot Controllers using HTTP methods such as GET, POST, PUT and DELETE.

API endpoint descriptions, request structures and response examples are documented in:

`docs/design/API Documentation.md`

Interactive Swagger UI / OpenAPI documentation has not yet been integrated into the application during this milestone.

The existing Markdown documentation is therefore provided as the API reference for this release.

## 10. Individual Contributions

The project was developed individually.

The responsibilities included requirements analysis, system design, database modelling, implementation, user interface development, database integration, Cloudinary integration, containerization, deployment, testing and documentation.

The architectural direction and major design decisions were defined by the developer. AI tools were used as supporting resources during implementation, technical problem-solving and deployment activities.

## 11. AI Usage

AI tools were used as development support throughout the project.

The developer independently defined the project's requirements, architectural direction and major design decisions.

AI assistance was primarily used for:

- Technical guidance during Spring Boot implementation.
- Troubleshooting development and integration issues.
- Reviewing implementation approaches and identifying potential issues.
- Assistance with Docker/container configuration and deployment troubleshooting.
- Refining technical documentation and improving explanations.

All generated suggestions and code-related guidance were reviewed and validated by the developer. The final implementation and architectural decisions remained the developer's responsibility.

A more detailed usage record is provided in `AI_USAGE.md`.

## 12. Pre-release Information

**Release version:** `v0.2.0`  
**Git tag:** `v0.2.0`  
**GitHub Release URL:** https://github.com/ahmetgulsoy/SOFTWARE-DEVELOPMENT-PRACTICE-/releases/tag/v0.2.0

The `v0.2.0` pre-release represents the Milestone 2 submission version of the Indigenous Craft Platform.

## 13. Demo

A demonstration video has been recorded to present the implemented application workflows.

**Demo Video:**

https://drive.google.com/file/d/1jbLhGrH53gg5d292y3mXvi8iPk8uCyew/view?usp=sharing

The demonstration presents the main available user workflows, including authentication, craft management, image upload, dynamic properties, Part creation and craft location selection.

## 13. Conclusion

Milestone 2 resulted in a containerized and publicly deployed application supporting the core authentication and craft management workflows.

The implementation has been verified through 13 passing unit tests and manual user-interface testing.

Craft image upload, Part creation, dynamic properties and map-based craft location selection are available in the deployed application. Part image upload has been implemented but remains to be deployed and verified. The craft edit image display issue is also documented as a known limitation.

Search, social interaction and moderation functionality remain planned for the next development milestone.

The project is now ready for the next phase of implementation, testing and final stabilization.