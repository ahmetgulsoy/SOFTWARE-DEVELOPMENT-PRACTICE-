# Indigenous Craft Platform — Use Case Catalogue

**Version:** 2.0 | **Last Updated:** 5 December 2026  
**Project:** Indigenous Craft Platform | **Phase:** 1  
**Release:** v0.9

## 1. Overview

The Indigenous Craft Platform is a web-based social and discovery platform for handmade and culturally rooted crafts.

Users can discover crafts, publish their own creations, manage Craft Parts, contribute Backstories, follow other users, and interact with the community.

Administrators manage shared metadata, review requests and reports, moderate users and content, and monitor platform metrics.

This catalogue describes the main use cases of the current release. Deferred Phase 1 requirements are identified separately.

## 2. Actors

| Actor | Description |
|---|---|
| Guest | An unauthenticated visitor who can browse, search, filter, and view publicly available Crafts and profiles. |
| Registered User | An authenticated user who can manage their Crafts, contribute Backstories, follow users, comment, and submit reports and property requests. |
| Admin | An authorized administrator who manages shared metadata, reviews requests and reports, moderates users and content, and monitors platform metrics. |

## 3. Authentication and Profile

| ID | Use Case | Actor | Description |
|---|---|---|---|
| UC-01 | Register Account | Guest | Creates an account by providing the required registration information. |
| UC-03 | Log In | Guest | Authenticates using valid credentials. |
| UC-04 | Log Out | Registered User, Admin | Ends the current authenticated session. |
| UC-06 | View Own Profile | Registered User | Views their own profile and publicly available account information. |
| UC-09 | View Public Profile | Guest, Registered User | Views another user's public profile, Craft content, and social statistics. |
| UC-10 | View Followers / Following Lists | Registered User | Views the accounts following a user and the accounts followed by that user. |

## 4. Craft Discovery

| ID | Use Case | Actor | Description |
|---|---|---|---|
| UC-11 | Browse Crafts | Guest, Registered User | Browses publicly available Crafts. |
| UC-12 | Search Crafts | Guest, Registered User | Searches Crafts using relevant text, categories, Backstories, and property values. |
| UC-13 | Filter Crafts | Guest, Registered User | Filters Crafts using categories and applicable Craft-level properties. |
| UC-14 | View Craft Details | Guest, Registered User | Views Craft information, images, properties, Parts, Backstories, origin, and comments. |
| UC-15 | View Crafts on Map | Guest, Registered User | Discovers Crafts according to their recorded origin locations. |

## 5. Craft Management

| ID | Use Case | Actor | Description |
|---|---|---|---|
| UC-16 | Create Craft | Registered User | Publishes a Craft with its title, description, categories, properties, images, and optional origin location. |
| UC-17 | Edit Own Craft | Registered User | Updates an existing Craft owned by the current user, subject to its lifecycle status. |
| UC-18 | Deactivate Own Craft | Registered User | Removes their own Craft from public discovery without permanently deleting it. |
| UC-19 | View Own Crafts | Registered User | Views and manages Crafts associated with their account. |
| UC-49 | Reactivate Own Craft | Registered User | Restores a previously deactivated Craft to active status. |
| UC-50 | Manage Craft Images | Registered User | Adds or removes images associated with their own Crafts. |
| UC-51 | Manage Craft Properties | Registered User | Assigns applicable shared properties, predefined options, and permitted custom values to their own Crafts. |

## 6. Craft Part Management

| ID | Use Case | Actor | Description |
|---|---|---|---|
| UC-52 | Manage Craft Parts | Registered User | Adds, updates, or removes individual Parts belonging to their own Crafts. |
| UC-53 | Manage Part Properties | Registered User | Assigns applicable shared properties, predefined options, and permitted custom values to individual Parts. |
| UC-54 | Manage Part Images | Registered User | Adds or removes images associated with individual Craft Parts. |

Craft Parts are managed within the Craft creation and editing workflows.

## 7. Social Interaction and Reporting

| ID | Use Case | Actor | Description |
|---|---|---|---|
| UC-21 | Follow User | Registered User | Establishes a follow relationship with another user. |
| UC-22 | Unfollow User | Registered User | Removes an existing follow relationship. |
| UC-24 | Comment on Craft | Registered User | Adds a comment to a Craft. |
| UC-25 | Edit Own Comment | Registered User | Updates a comment authored by the current user. |
| UC-26 | Report Craft | Registered User | Reports a Craft by providing a reason and relevant details. |
| UC-27 | Report Comment | Registered User | Reports a comment by providing a reason and relevant details. |
| UC-28 | Report User | Registered User | Reports a user by providing a reason and relevant details. |
| UC-30 | Request New Property | Registered User | Submits a request for a new shared property definition. |
| UC-55 | Add Backstory | Registered User | Contributes a narrative associated with a Craft. |
| UC-56 | Edit Own Backstory | Registered User | Updates a Backstory authored by the current user. |
| UC-57 | Delete Own Backstory | Registered User | Removes a Backstory authored by the current user. |

## 8. Administration

### 8.1 Admin Panel and Dashboard

| ID | Use Case | Actor | Description |
|---|---|---|---|
| UC-58 | Access Admin Panel | Admin | Accesses the administration interface and its available management modules. |
| UC-32 | View Admin Dashboard | Admin | Views registered-user counts, login-based active-user metrics, new Craft counts, and report statistics. |

### 8.2 Property and Metadata Management

| ID | Use Case | Actor | Description |
|---|---|---|---|
| UC-36 | Create Property | Admin | Creates a shared property definition with its type, category scope, applicable level, and supported configuration. |
| UC-37 | Rename Property | Admin | Updates the name of an existing shared property while preserving existing references. |
| UC-59 | Add Category Association | Admin | Associates an existing category-specific property with additional categories. |
| UC-39 | Add Property Option | Admin | Adds a predefined option to an existing property, including color options where applicable. |
| UC-40 | Edit Option Description | Admin | Updates the contextual help description of an existing predefined option. |

### 8.3 Property Request Management

| ID | Use Case | Actor | Description |
|---|---|---|---|
| UC-42 | Review Property Requests | Admin | Views and filters submitted requests for new shared properties. |
| UC-43 | Accept / Reject Property Request | Admin | Resolves a pending property request by accepting or rejecting it. |

Accepting a request does not automatically create a property definition.

### 8.4 Report Management

| ID | Use Case | Actor | Description |
|---|---|---|---|
| UC-44 | Review Reports | Admin | Views and filters submitted reports and examines the reported entities. |
| UC-60 | Accept / Reject Report | Admin | Resolves a pending report by accepting or rejecting it. |

Report resolution is independent of moderation actions.

### 8.5 User and Content Moderation

| ID | Use Case | Actor | Description |
|---|---|---|---|
| UC-61 | Review User Account | Admin | Reviews user account information, status, and associated content for moderation purposes. |
| UC-47 | Deactivate User | Admin | Deactivates a user account while retaining its existing records. |
| UC-62 | Reactivate User | Admin | Restores a deactivated user account to active status. |
| UC-63 | Review Craft | Admin | Reviews Craft information and associated content, including deactivated or suspended Crafts. |
| UC-46 | Suspend Craft | Admin | Administratively suspends a Craft and removes it from normal public discovery. |
| UC-64 | Reactivate Craft | Admin | Restores a deactivated or suspended Craft to active status. |
| UC-48 | Delete Comment | Admin | Removes a comment from public presentation while retaining its database record. |

## 9. Important Business Rules

- Guests may access public discovery and profiles but cannot publish Crafts, follow users, contribute Backstories, comment, or submit reports and requests.
- Guests may view follower and following counts but cannot access the corresponding account lists.
- Users may manage their own Crafts, Parts, and images, subject to ownership and lifecycle restrictions.
- Suspended Crafts cannot be edited or reactivated by their owners.
- Deactivated and suspended Crafts are excluded from normal public discovery.
- Account deactivation, Craft deactivation, Craft suspension, and administrative comment deletion retain existing records.
- Users may edit their own comments but cannot delete them. Comment deletion is an administrative operation.
- Craft and Part properties reuse shared attribute definitions according to category scope and applicable level.
- Permitted custom property values do not automatically become shared predefined options.
- Reports require a reason. Additional details are mandatory when the selected reason is OTHER.
- Report acceptance does not automatically trigger moderation. Administrators may perform moderation independently of reports.
- Property requests are limited to new shared property definitions. Acceptance and property creation are separate operations.
- Craft origin represents the origin of the Craft rather than the current location of its creator.
- Active-user metrics are based on distinct users with successful login events within the selected reporting period.

## 10. Deferred and Unverified Use Cases

The following requirements are retained for traceability but are not represented as confirmed functionality of the current release.

| ID | Use Case | Actor | Description |
|---|---|---|---|
| UC-02 | Verify Email | Guest | Verifies the email address associated with a registered account. |
| UC-05 | Reset Password | Guest | Requests a password reset and sets a new password. |
| UC-07 | Edit Profile | Registered User | Updates their own profile information. |
| UC-08 | Deactivate Own Account | Registered User | Deactivates their own account without permanently deleting associated records. |
| UC-23 | View Timeline | Registered User | Views a newest-first timeline of Crafts published by followed users. |
| UC-65 | Create Local Part Property | Registered User | Creates an independently named property for an individual Craft Part. |
| UC-66 | Manage Part Image Order | Registered User | Defines Part image display order and selects a primary image. |

Implementation status and remaining requirements should be tracked against the SRS and release verification results.

Superseded use cases, including category reporting, property-option requests, metadata deactivation, and visitor tracking, are excluded from the current release catalogue.

## 11. UML Relationship Notes

- Actor associations identify the use cases available to each actor.
- The `«include»` relationship represents mandatory reused behavior.
- The `«extend»` relationship represents optional or conditional behavior.
- Craft and Part management use cases may be grouped under their respective functional areas to simplify the diagram.
- Report resolution and moderation are modeled as independent use cases because neither operation requires the other.
- Deferred use cases are excluded from the current release use case diagram.

Existing use case identifiers are retained where applicable. Removed identifiers are not reassigned, preserving traceability to earlier catalogue versions.