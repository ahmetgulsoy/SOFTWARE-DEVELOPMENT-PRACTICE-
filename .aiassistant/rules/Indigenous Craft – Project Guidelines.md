# Indigenous Craft – Project Guidelines

## 1. Project Context
This is a long-term Spring Boot application for the Indigenous Craft Platform.

## 2. Documentation First
Before implementing or suggesting code changes, review the relevant project documentation:
- SRS: `docs/requirements/SRS_Phase_1_v1.3.md`
- ER Documentation: `docs/design/Documentation of ER Detail - v3.md`
- System Architecture Document
- Use Case Diagrams

Use these documents as the primary sources of truth.

## 3. Preserve Existing Architecture
- Follow the existing package structure and naming conventions.
- Respect existing entities, relationships, DTOs, services, repositories, and controllers.
- Do not introduce new dependencies or technologies without explaining why.
- Avoid unnecessary refactoring.

## 4. Database Consistency
- Follow the documented database schema and entity relationships.
- Do not change existing database structures without explaining the impact.
- Use Flyway for database migrations, following existing conventions.

## 5. Implementation Standards
- Follow Spring Boot and Java best practices.
- Maintain clean, modular, and maintainable code.
- Consider validation, exception handling, security, and transaction management.
- Prefer incremental changes.

## 6. Handling Uncertainty
- Never invent requirements or business rules.
- If documentation is incomplete or contradictory, explain the uncertainty and ask for clarification before making significant decisions.
- Distinguish documented requirements from recommendations.

## 7. Security
- Never hardcode credentials or secrets.
- Never commit `.env`.
- Use environment variables for sensitive configuration.
- Do not expose passwords, API keys, or database credentials.

## 8. Before Making Changes
Before implementing a feature:
1. Identify the relevant requirements.
2. Inspect the existing implementation.
3. Identify affected components.
4. Explain the proposed changes.
5. Implement only after the approach is clear.