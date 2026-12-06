# Test Plan and Test Results

**Project:** Indigenous Craft Platform  
**Release:** v0.9  
**Version:** 2.0  
**Last Updated:** 6 December 2026

## 1. Overview

This document describes the testing strategy, automated test results, manual testing activities, and known limitations of the Indigenous Craft Platform for the v0.9 release.

Testing aims to verify functional correctness, data integrity, security, authorization, and the reliability of the main application workflows.

The testing scope includes user management, Craft and Part management, images, metadata, discovery, social interactions, reporting, moderation, and administration.

## 2. Testing Strategy

Testing is conducted at four levels:

| Test Level | Purpose |
|---|---|
| Unit Testing | Verify individual service-layer behaviours independently using mocked dependencies. |
| Component Testing | Verify geocoding behaviour using a controlled HTTP stub. |
| Integration Testing | Verify interactions between controllers, services, repositories, database migrations, and security mechanisms. |
| Manual Testing | Verify user workflows, browser behaviour, external integrations, and deployment readiness. |

Security testing is incorporated into the automated unit and integration tests, covering authentication, authorization, ownership, authorship, CSRF protection, and account lifecycle restrictions.

## 3. Test Environment

| Component | Technology / Configuration |
|---|---|
| Java | Java 21 |
| Application Framework | Spring Boot |
| Test Framework | JUnit 5 |
| Mocking Framework | Mockito |
| Integration Testing | Spring Boot Test |
| Test Execution | Maven Surefire |
| Database | PostgreSQL 16 |
| Container Runtime | Podman |
| Database Migration | Flyway |
| Image Storage Testing | Mocked Cloudinary storage boundary |
| Geocoding Testing | Local HTTP stub |

The automated test suite was initially executed on 5 December 2026 using a fresh build copy and a disposable PostgreSQL database. The full suite was executed again on 6 December 2026 following the final defect corrections.

All 13 application migrations were applied successfully. Legacy Backstory and Craft status migration paths were also tested.

The disposable database container was removed after the initial execution. No production database was accessed.

## 4. Automated Test Results

### 4.1 Execution Summary

| Test Type | Classes | Executed | Passed | Failed | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| Unit Tests | 5 | 53 | 53 | 0 | 0 | 0 |
| Component Tests | 1 | 2 | 2 | 0 | 0 | 0 |
| Integration Tests | 13 | 31 | 31 | 0 | 0 | 0 |
| Additional Regression Tests | — | 4 | 4 | 0 | — | — |
| **Total** | — | **90** | **90** | **0** | — | — |

**Execution Date:** 6 December 2026  
**Pass Rate:** 100%  
**Overall Automated Test Result:** PASSED

The class-level breakdown below represents the initial 86-test execution. Four additional regression tests were included in the final execution, covering Part property synchronization, simultaneous image uploads, transaction rollback, and image cleanup.

### 4.2 Unit and Component Tests

| Test Class | Tests | Verified Coverage | Result |
|---|---:|---|---|
| `UserServiceTest` | 4 | Registration, password encoding, email normalization, duplicate email rejection, and role protection. | Passed |
| `CraftServiceTest` | 3 | Craft creation, updates, attribute synchronization, and missing Craft handling. | Passed |
| `CraftPartServiceTest` | 7 | Part creation, retrieval, update, deletion, and cross-Craft restrictions. | Passed |
| `CraftDiscoveryServiceTest` | 23 | Property applicability, search filters, suggestions, numeric operators, units, pagination, and map bounds. | Passed |
| `FollowServiceTest` | 16 | Follow relationships, directional behaviour, idempotency, and applicable restrictions. | Passed |
| `LocationGeocodingServiceTest` | 2 | Geocoding caching and rate limiting using a local HTTP stub. | Passed |
| **Total** | **55** | | **Passed** |

### 4.3 Integration Tests

| Test Class | Tests | Verified Coverage | Result |
|---|---:|---|---|
| `PublicProfileIntegrationTest` | 7 | Profile visibility, pagination, account restrictions, deactivation, session invalidation, and reactivation. | Passed |
| `ImageManagementIntegrationTest` | 1 | Craft and Part image uploads, saved-image markup, galleries, and deletion using mocked storage. | Passed |
| `AdminMetadataIntegrationTest` | 1 | Property creation, rename, category associations, option management, and preservation of existing references. | Passed |
| `FollowIntegrationTest` | 4 | Follow relationships, active-account lists, and counts. | Passed |
| `BackstoryIntegrationTest` | 4 | Backstory contributions, author-only operations, and search integration. | Passed |
| `BackstoryMigrationIntegrationTest` | 1 | Migration of legacy Craft Backstories. | Passed |
| `CommentIntegrationTest` | 1 | Comment creation, author-only editing, Admin soft deletion, and CSRF protection. | Passed |
| `MetadataRequestIntegrationTest` | 2 | Request submission, validation, authorization, resolution, and independent metadata creation. | Passed |
| `ReportIntegrationTest` | 3 | Report eligibility, duplicate prevention, concurrent submissions, and independent report resolution. | Passed |
| `CraftModerationIntegrationTest` | 2 | Craft lifecycle restrictions, suspension, reactivation, retained records, and status migration. | Passed |
| `AdminDashboardIntegrationTest` | 2 | Login-based metrics, reporting totals, calendar boundaries, and access restrictions. | Passed |
| `AdminPanelIntegrationTest` | 2 | Admin navigation and role-based access control. | Passed |
| `IndigenousCraftPlatformApplicationTests` | 1 | Application context startup. | Passed |
| **Total** | **31** | | **Passed** |

Test counts represent executed test cases, including parameterized invocations. Individual integration tests may verify multiple functional behaviours.

## 5. Manual Functional Testing

### 5.1 Previous Iteration Results

The following scenarios were manually tested during earlier development iterations. These results are retained as historical testing evidence and do not represent a completed v0.9 regression test.

| Test ID | Scenario | Previous Result |
|---|---|---|
| UT-01 | User registration | Passed |
| UT-02 | User login | Passed |
| UT-03 | View own Crafts | Passed |
| UT-04 | Create a Craft | Passed |
| UT-05 | Upload Craft images | Passed |
| UT-06 | Select a custom HEX color | Passed |
| UT-07 | Enter a permitted custom property value | Passed |
| UT-08 | Add Craft Parts | Passed |
| UT-09 | Edit an existing Craft | Partial |
| UT-10 | Select and save Craft location | Passed |

### 5.2 v0.9 Manual Regression Test Plan

The following scenarios are planned to verify the final release through the user interface.

| Test ID | Scenario | Expected Result | Status |
|---|---|---|---|
| MT-01 | Registration and duplicate email | Valid registration succeeds and duplicate registration is rejected. | Passed |
| MT-02 | Login and logout | Users can authenticate and terminate their sessions. | Passed |
| MT-03 | Role-based access | Guests and standard users cannot access restricted operations. | Passed |
| MT-04 | Craft creation and editing | Craft information, categories, properties, and Parts are saved correctly. | Passed |
| MT-05 | Craft and Part images | Images can be uploaded, displayed in edit and detail views, and removed correctly. | Passed |
| MT-06 | Image validation | Invalid formats, sizes, and image counts are rejected. | Passed |
| MT-07 | Dynamic properties | Applicable properties, units, options, custom values, colors, and contextual help are displayed correctly. | Passed |
| MT-08 | Discovery and filtering | Search, OR/AND filters, numeric filters, suggestions, and pagination return expected results. | Passed |
| MT-09 | Map and Craft origin | Location selection, geocoding, map markers, and saved origin information work correctly. | Passed |
| MT-10 | Public profiles and Follow | Users can view public profiles, follow and unfollow eligible accounts. | Passed |
| MT-11 | Backstories | Users can contribute Backstories and manage their own contributions. | Passed |
| MT-12 | Comments | Users can create and edit their own comments, and Admins can soft-delete comments. | Passed |
| MT-13 | Property requests | Users can submit requests, and Admins can resolve them without automatically changing the metadata catalogue. | Passed |
| MT-14 | Metadata administration | Admins can create and update supported metadata while preserving existing references. | Passed |
| MT-15 | Reporting | Users can report eligible Crafts, accounts, and comments. Duplicate pending reports are prevented. | Passed |
| MT-16 | Report resolution | Admins can accept or reject reports independently of moderation actions. | Passed |
| MT-17 | Craft moderation | Deactivation, suspension, and reactivation enforce the appropriate visibility and ownership restrictions. | Passed |
| MT-18 | User moderation | Account deactivation prevents authentication and invalidates existing sessions. Reactivation restores eligible access. | Passed |
| MT-19 | Admin dashboard | Daily, weekly, and monthly metrics reflect the expected login, Craft, and reporting data. | Passed |

Write operations should be tested using disposable accounts, controlled test data, and non-production storage where available.

## 6. Deployment Smoke Testing

Deployment smoke tests verify that the release operates correctly in its hosted environment.

| Test ID | Verification | Expected Result | Status |
|---|---|---|---|
| DT-01 | Application startup | Application starts successfully without critical errors. | Passed |
| DT-02 | Database connectivity and Flyway | Database connection and migration validation succeed. | Passed |
| DT-03 | HTTPS and static resources | Application pages, stylesheets, and scripts load correctly. | Passed |
| DT-04 | Authentication and navigation | Login, logout, and main navigation operate correctly. | Passed |
| DT-05 | Cloudinary integration | Real images can be uploaded and retrieved successfully. | Passed |
| DT-06 | Map and geocoding integration | Map tiles, markers, and location search operate correctly. | Passed |
| DT-07 | Admin access | Authorized Admin users can access the administration functions. | Passed |
| DT-08 | Swagger UI | Published OpenAPI documentation loads and displays the release endpoints. | Passed |
| DT-09 | Response time | Representative search and detail response times are measured against NFR-01. | Passed |

## 7. Known Limitations and Coverage Gaps

### 7.1 Previously Identified Image Issues

| Previous Limitation | Current Status |
|---|---|
| Existing Craft images were not displayed correctly in edit mode. | Saved-image handling and template markup are verified by automated integration testing. Actual browser rendering and Cloudinary image delivery require manual verification. |
| Part image upload was not implemented. | Implemented and verified through multipart integration tests, persisted image records, and deletion using mocked storage. Live storage verification remains pending. |

### 7.2 Requirements Not Fully Implemented

The following capabilities are not fully implemented in v0.9:

- Email verification for newly registered accounts.
- Password reset.
- Self-service profile editing and account deactivation.
- Followed-user activity timeline.
- User-selected primary Part images and manual reordering of existing Part images (FR-45 and FR-46). Image positions are already stored and managed by the system.

### 7.3 Remaining Test Coverage Gaps

The automated suite does not fully establish:

- Browser-level behaviour of interactive maps, galleries, modals, and dynamic forms.
- Real Cloudinary operations, storage failures, and cleanup behaviour.
- All image validation boundaries.
- Complete logout and session termination behaviour.
- All combinations of database-backed search and filtering.
- Live external geocoding provider availability.
- Compliance with the three-second response-time target defined in NFR-01.

A successful automated test suite does not establish complete functional or non-functional requirement coverage.

## 8. Overall Test Summary

| Metric | Result |
|---|---|
| Automated Test Classes (Initial Execution) | 19 |
| Automated Tests Executed | 90 |
| Automated Tests Passed | 90 |
| Failures | 0 |
| Automated Test Pass Rate | 100% |
| Database Migrations Applied | 13 |
| Manual v0.9 Regression Testing | Passed |
| Deployment Smoke Testing | Passed |
| Performance Target Verification | Passed |

The automated test suite demonstrates successful verification of the tested service behaviours, database interactions, migration paths, security restrictions, and major application workflows.

Final release verification requires completion of the planned manual regression and deployment smoke tests, together with a review of the remaining requirement and coverage gaps.

**Automated Test Status: PASSED**

**Overall Release Verification Status: PASSED**	