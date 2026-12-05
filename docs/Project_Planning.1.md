# Project Planning

## Indigenous Craft Platform — Phase 1

**Version:** 2.2
**Baseline Date:** 18 October 2026
**Last Updated:** 5 December 2026
**Project:** Indigenous Craft Platform | **Phase:** 1

---

## 1. Planning Summary

This plan organizes the one-person development effort into nine milestones from project baseline through final delivery. Target submission is 8 December 2026. Final days are reserved for regression testing, documentation, release preparation, demo and submission rather than new feature development.

| Item | Value |
|---|---|
| Approach | Incremental, milestone-based development |
| Team size | 1 developer |
| Target delivery | 8 December 2026 |
| Tracking | GitHub Issues, Milestones and labels |
| Source control | GitHub repository |
| Target release | v0.9 pre-release |
| Definition of done | Acceptance criteria met, behavior verified, changes committed and documentation updated where needed. |

## 2. Milestone Schedule

| Milestone | Start | Due date | Exit objective |
|---|---|---|---|
| M1 — Scope & Planning Baseline | 10 Oct 2026 | 16 Oct 2026 | Vision, stakeholders, requirements, scope, WBS, schedule, risks and GitHub setup. |
| M2 — Design Baseline | 17 Oct 2026 | 23 Oct 2026 | Use cases, architecture, ERD/data model, property model, search behavior and wireframes. |
| M3 — Foundation & Authentication | 24 Oct 2026 | 30 Oct 2026 | Application setup, database, registration, verification, login/logout and password reset. |
| M4 — Craft Management | 31 Oct 2026 | 6 Nov 2026 | Craft creation/editing, categories, dynamic properties, images, Backstory and origin. |
| M5 — Search & Social | 7 Nov 2026 | 13 Nov 2026 | Global search, category-aware filters, suggestions, follows, timeline and comments. |
| M6 — Admin & Feature Completion | 14 Nov 2026 | 20 Nov 2026 | Metadata management, requests, reports, moderation and dashboard. |
| M7 — Integration & Testing | 21 Nov 2026 | 27 Nov 2026 | Functional/integration tests, authorization, retention behavior and critical defects. |
| M8 — Deployment & Stabilization | 28 Nov 2026 | 4 Dec 2026 | Deployment, smoke tests, response-time check and release stabilization. |
| M9 — Final Delivery | 5 Dec 2026 | 8 Dec 2026 | Final regression, README, known limitations, demo and submission. |

> **Schedule note:** This table preserves the original planning baseline. During implementation, selected features and design decisions evolved, including Craft Parts, Backstory management, metadata management, moderation and UI improvements. Actual progress and schedule deviations are tracked through GitHub Issues and Milestones. Remaining work and deferred features are documented as part of the final release.

## 3. Work Breakdown Structure

| Work package | Included work |
|---|---|
| 1. Project initiation and planning | Vision/problem statement, stakeholders, elicitation, SRS, scope, schedule, WBS, risk register and GitHub setup. |
| 2. Requirements and system design | Use cases/flows, wireframes, architecture, ERD, domain class diagram, authentication design, Category–Property model, search/filter design and external-service decisions. |
| 3. Application foundation | Repository/build configuration, environment variables, database connectivity, Flyway migrations and application skeleton. |
| 4. Identity and profiles | Registration, email verification, login/logout, password reset, profile management, role-based authorization and account-deactivation behavior. |
| 5. Craft management | Craft creation, editing, deactivation and reactivation, categories, common/category-specific properties, Parts, Part properties, Craft and Part images, multiple Backstories, tags, color selection and origin information. |
| 6. Discovery and social | Global search, advanced filters/suggestions, filter logic, map-based discovery, public profiles, follows, paginated timeline and comments. |
| 7. Administration and moderation | Shared property and option management, property requests, reports, account deactivation/reactivation, Craft suspension/reactivation, comment moderation and dashboard metrics. |
| 8. Verification and quality | Unit, functional and integration tests, authorization, ownership validation, data retention, database migration checks, search/filter tests, UI improvements, defect fixing and performance checks. |
| 9. Deployment and delivery | Deployment configuration, smoke tests, API documentation, README/setup, known limitations, final regression, deliverables organization, GitHub Wiki, v0.9 pre-release, demo and submission. |

## 4. Risk Register

| ID | Risk | Impact | Likelihood | Mitigation |
|---|---|---|---|---|
| R1 | Scope growth from evolving requirements and mockup decisions | High | Medium | Keep Phase 1 boundaries explicit, record decisions in the SRS and defer nonessential features. |
| R2 | Category/property model is hard to maintain | High | Medium | Use reusable property definitions, many-to-many category/property associations, category-independent common properties and configurable Craft/Part applicability. |
| R3 | Color values become fragmented | Medium | Medium | Use predefined colors with names and HEX codes, support custom HEX values where permitted and prevent automatic creation of shared color options. |
| R4 | External service integration takes longer than expected or becomes unavailable | Medium | Medium | Use Cloudinary for image storage and Leaflet/OpenStreetMap for map functionality. Isolate provider-specific logic, handle service failures gracefully and document limitations. |
| R5 | Search/filter logic is inconsistent | High | Medium | Test case-insensitivity, same-property OR, cross-property AND, category-aware filters and consistency between grid and map discovery. |
| R6 | Performance target lacks load definition | Medium | High | Define expected traffic/concurrency and a repeatable test profile before validating the response-time target. |
| R7 | Single-developer schedule has little contingency | High | High | Prioritize core flows, review progress regularly, document deferred features and protect M9 for stabilization and delivery. |
| R8 | Dashboard metrics are ambiguous | Medium | Medium | Define active users as distinct registered users with successful login events during the selected daily, weekly or monthly period. Use explicit report statuses and exclude visitor tracking. |
| R9 | Account and Craft lifecycle rules are inconsistent | High | Medium | Distinguish account deactivation, owner-initiated Craft deactivation and administrative Craft suspension. Verify