# Project Scope Definition

## Indigenous Craft Platform — Phase 1

**Version:** 2.2 | **Date:** 5 December 2026  
**Project:** Indigenous Craft Platform | **Phase:** 1

---

## 1. Project Overview

The Indigenous Craft Platform is a web-based social and discovery environment for handmade and culturally rooted crafts. It enables creators to document crafts, share their stories, discover related work, and connect with other creators.

## 2. Purpose and Objectives

- Provide a searchable catalogue of crafts with images, descriptions, Backstories, tags, categories, structured properties, Parts, and origin information.
- Enable registered users to publish and maintain crafts, contribute Backstories, follow creators, view a timeline, and comment.
- Support reusable property definitions, category-specific properties, and common properties at both Craft and Part levels.
- Provide Admin tools for metadata management, property requests, moderation, reports, and basic platform metrics.
- Deliver a demonstrable Phase 1 web application by 8 December 2026.

## 3. In-Scope Features

### 3.1 Accounts and Profiles

- Registration, email verification, login/logout, and password reset.
- Profile view/edit and user-initiated account deactivation with retained ownership and associated records.
- Guest browsing and public profiles; show follower/following counts but not account lists to guests.

### 3.2 Craft Management

- Create, view, edit, deactivate, and reactivate own craft entries, subject to moderation rules.
- Title, description, tags, images, multiple categories, structured properties, and optional craft-origin location.
- Multiple optional Backstories associated with a Craft, maintained separately from its description and contributed by registered users.
- Support for multiple Parts within a Craft, including Part descriptions, properties, and optional images.
- Category-aware dynamic properties and category-independent common properties, applicable at the Craft level, Part level, or both.
- Support for predefined property options and custom values where permitted by the property configuration.
- Support for local custom Part properties and requests for their inclusion in the shared property catalogue.
- Visual color selection using predefined colors with names and HEX codes, as well as custom HEX values where permitted.
- Short contextual explanations for technical property values where descriptions exist.

### 3.3 Discovery and Social

- Case-insensitive global search across title, description, Backstories, tags, categories, and property values.
- Advanced category-aware filters with suggestions from master data and free-text values already used by crafts.
- OR within a property group; AND across different property groups.
- Grid-based and map-based Craft discovery using recorded craft-origin locations.
- Follow/unfollow, newest-first paginated timeline, comments, and editing of own comments.
- Reports for crafts, comments, and users.

### 3.4 Administration

- Create and manage shared property definitions, including data types, Common/Category-specific scope, applicable levels, predefined options, and supported units.
- Edit property names, add category associations and predefined options, and maintain option descriptions.
- Review and resolve requests for new shared properties using Pending, Accepted, and Rejected statuses.
- Review and resolve reports independently of content moderation actions.
- Deactivate and reactivate user accounts, suspend and reactivate crafts, and delete comments while retaining associated records.
- View basic platform metrics, including total registered users, active users based on successful logins, new crafts by day/week/month, and report counts by status.

## 4. Out of Scope

- Personalized recommendations or machine-learning ranking.
- Nested comment replies and discussion threads.
- Nested Craft Parts or multi-level Part hierarchies.
- Automatic report-threshold-based hiding and automatic moderation triggered by report resolution.
- Full blog/CMS for technique education.
- Unrestricted user-created shared property definitions or property types.
- User requests for new predefined property options and colors.
- Automatic creation of shared properties following request acceptance.
- Deletion and deactivation of shared metadata, removal of existing category/property associations, and modification of existing property configurations beyond permitted updates.
- Category merging and color grouping.
- Permanent account and Craft deletion.
- Visitor tracking and advanced platform analytics.
- Marketplace payments, shipping, and order management.
- Native mobile applications.
- Production-grade high-availability or large-scale distributed infrastructure beyond course needs.

## 5. Deliverables

| Deliverable | Description |
|---|---|
| Requirements baseline | SRS with Phase 1 functional/non-functional requirements and relevant design decisions. |
| Project management baseline | Scope definition, WBS, schedule, milestones, and risk register. |
| System design package | Use cases/flows, architecture, ERD/data model, domain class diagram, UI wireframes, and design decisions. |
| Working application | Phase 1 web app covering authentication, craft and Part management, search/filtering, social features, and administration. |
| API documentation | OpenAPI specification covering release endpoints, with representative request and response examples. |
| Verification package | Test cases/results, functional checks, response-time checks against a documented profile, and known defects or limitations. |
| Deployment and documentation | Demo deployment, README/setup guide, known limitations, release notes, and final presentation. |
| Final release package | GitHub v0.9 pre-release tagged on the main branch, deliverables folder, and Wiki page linking to all deliverables. |

## 6. Stakeholders and User Groups

| Stakeholder | Interest / Responsibility |
|---|---|
| Developer | Requirements, design, implementation, testing, deployment, and documentation. |
| Course instructor | Reviews progress, requirements, planning, and final deliverables. |
| Guest visitors | Discover crafts and public creator profiles. |
| Registered users | Publish crafts, contribute Backstories, maintain profiles, follow users, comment, and submit reports and property requests. |
| Administrator | Manage metadata, requests, reports, accounts, craft moderation, and dashboard metrics. |
| External providers | Image storage, map and geocoding services, and email services where applicable. |

## 7. Constraints and Assumptions

- One-person project with a target deadline of 8 December 2026.
- Development is organized into nine milestones.
- Pagination is preferred over infinite scrolling.
- Craft origin refers to the craft, not the user's current location.
- A Craft may contain multiple Parts, but nested Parts are not supported.
- Account deactivation retains existing records and ownership relationships. Deactivated accounts may only be reactivated by an Admin.
- Craft deactivation and administrative suspension retain all associated records. Deactivated crafts may be reactivated by their owners or Admins, while suspended crafts may only be reactivated by an Admin.
- Deactivated and suspended crafts are excluded from normal public discovery, search results, timelines, and public user profiles.
- Existing shared metadata references are preserved to maintain data integrity.
- Report resolution and moderation actions are independent operations.
- Response-time target is 3 seconds for craft detail, search, and timeline under a documented test profile.
- Cloudinary is used for image storage, while Leaflet and OpenStreetMap support map-based functionality, including geocoding services.
- Environment-specific configuration and sensitive credentials are managed through environment variables and are not committed to the source code repository.

## 8. Scope Acceptance Criteria

- Every in-scope feature is represented in the SRS and traceable to planned work.
- Out-of-scope features are explicitly excluded from Phase 1 commitments.
- Scope and planning documents use the same milestone schedule and 8 December 2026 deadline.
- The application demonstrates guest discovery, authenticated craft and Part management, category-aware filtering, social interaction, and essential admin workflows.
- Authentication, authorization, ownership, moderation, and data-retention rules are consistently enforced.
- Implemented features are verified through relevant functional and automated tests.
- Known limitations, deferred features, and differences between the planned scope and delivered release are documented before submission.
- The deployed application, API documentation, v0.9 pre-release, and project deliverables are accessible through the submitted links.