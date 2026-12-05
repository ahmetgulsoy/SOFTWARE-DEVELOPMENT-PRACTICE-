# Software Requirements Specification

## Indigenous Craft Platform

**Version 1.3** | 15 November 2026  
**Project:** Indigenous Craft Platform | Phase 1

---

## Document Control

| Item | Value |
| --- | --- |
| Version | 1.3 — clarified image uploads, color master data, dashboard metrics, reports and master-data removal |
| Status | Requirements baseline draft for review |
| Target delivery | 8 December 2026 |
| Development model | Single developer; phased delivery |
| Changes | Clarified direct image upload and object storage, color name + HEX, login-based active-user metrics, simple report statuses, and category/master-data removal rules. |

---

## 1. Introduction

### 1.1 Purpose

This document specifies Phase 1 requirements for a web-based social and discovery platform for handmade and culturally rooted crafts. It provides the baseline for design, implementation, verification and acceptance.

### 1.2 Product Scope

Visitors discover crafts and public profiles. Registered users publish crafts, follow creators, view a timeline of crafts from followed users and comment. Administrators manage shared metadata, requests, reports, accounts, craft visibility and basic platform metrics.

### 1.3 Definitions

| Term | Definition |
| --- | --- |
| Craft | A user-published entry describing a handmade or culturally rooted object. |
| Category | A classification assigned to a craft; a craft may belong to multiple categories. |
| Property | A structured characteristic such as Material, Color or Technique. |
| Common property | A property available independently of selected categories. |
| Category-specific property | A property available when at least one associated category is selected. |
| Master-data value | A reusable value managed in a shared catalog. |
| Free-text value | A user-entered value used when a suitable controlled value is unavailable. |
| Backstory | Optional narrative about the craft’s story, cultural context, origin story or making process. |

---

## 2. Actors and Context

| Actor | Capabilities |
| --- | --- |
| Guest | Browse/search crafts, view details and public profiles, see follower/following counts; cannot follow, comment or view follower/following account lists. |
| Registered User |  Manage own profile/crafts; contribute Backstories; follow/unfollow; view newest-first timeline; comment/edit own comments; submit reports and metadata requests. |
| Administrator | Create and manage shared properties and options within the defined Phase 1 scope, review and resolve metadata requests and reports, deactivate/reactivate accounts, suspend/reactivate crafts, delete comments and view dashboard metrics. |
| Email service | External dependency for verification and password-reset email. |
| Map service | Optional external dependency for craft-origin location. |
| Object storage | External dependency for storing uploaded image files; database stores image references and metadata. |
| Actor | Capabilities |
| --- | --- |

---

## 3. Functional Requirements

- **FR-01 Registration:** Guests register with name, surname, email and password.
- **FR-02 Verification:** New accounts require email verification before full authenticated participation.
- **FR-03 Authentication:** Users log in, log out and request password reset.
- **FR-04 Profile:** Registered users view/edit their own profile.
- **FR-05 Account Deactivation:** Users shall be able to deactivate their own accounts. Deactivated accounts and their associated crafts and comments shall remain stored in the system, preserving their original ownership relationships. Admins shall be able to reactivate deactivated accounts.
- **FR-06 Browse:** Guests and registered users browse visible crafts and view details.
- **FR-07 Public profiles:** Public profiles and follower/following counts are visible; guests cannot see the corresponding account lists.
- **FR-08 Craft creation:** Registered users create crafts with title, description, optional Backstory, images, tags, one or more categories, properties and optional craft-origin location. A Craft may also contain multiple Parts, which can be added and managed separately.
- **FR-09 Craft editing:** Users edit their own craft entries.
- **FR-10 Craft Deactivation and Reactivation:** Craft owners shall be able to deactivate their own craft entries through the user-facing interface. Deactivated crafts shall remain stored in the system, including their associated records. Craft owners and Admins shall be able to reactivate deactivated crafts. Crafts suspended by an Admin shall only be reactivated by an Admin.
- **FR-11 Images:** Registered users can upload images from their devices for Crafts. Each Craft supports up to 10 images in JPEG or PNG format. Each image must not exceed 5 MB. The system validates file type and size before accepting an upload.
- **FR-12 Multiple categories:** A Craft can belong to multiple categories. Its associated categories also determine the category context used to filter properties available for its Parts.
- **FR-13 Reusable properties:** A property is reusable across categories. Category and Property have a many-to-many relationship through `CATEGORY_ATTRIBUTE`. A category-specific property may be applicable at the Craft level, the Part level, or both.
- **FR-14 Common properties:** Common properties apply across all categories without explicit association to each category. Common properties shall be defined separately for the Craft and Part levels.
- **FR-15 Dynamic properties:** Category-specific properties appear according to the selected categories and their applicable level. For multiple selected categories, the system shows the union of applicable properties without duplicates. This applies independently to Craft-level and Part-level properties.
- **FR-16 Admin property management:**  Admins shall be able to:
- Create new properties and define their data type, scope (Common or Category-specific), applicable level (Craft, Part or Both), and other supported property configurations.
- Associate category-specific properties with one or more categories.
- Edit existing property names.
- Add new category associations to existing category-specific properties.
- Add predefined options to existing properties.
- Edit descriptions of existing property options.
Removing existing category associations, changing existing property configurations, and deleting or deactivating properties or options are outside the scope of Phase 1.
- **FR-17 Contextual help:** Property values may have short descriptions; where present, the UI provides help such as an info icon or equivalent for both Craft and Part properties.
- **FR-18 Color:** Users can select predefined colors from the color catalog or specify custom colors by entering a HEX code. Colors are displayed with a visual swatch. Color properties may be used at the Craft or Part level according to their applicable configuration. Color groups are not required for Phase 1. 
- **FR-19 Backstory:** A Craft may have multiple optional free-text Backstories, separate from its Description. Backstories capture historical narratives, cultural context, origin stories, making processes or personal experiences associated with the Craft. Registered users, including the Craft owner, can contribute Backstories without being required to follow the Craft owner. Each Backstory is associated with its Craft and the user who contributed it.
- **FR-20 Global search:** Case-insensitive search covers title, description, all associated Backstories, tags, category, structured property values and used free-text values.
- **FR-21 Advanced filters:** Advanced filters:** Filters are category-aware: show common properties and properties applicable to selected categories. Property availability shall respect whether the property applies at the Craft or Part level.
- **FR-22 Filter suggestions:** Suggestions include shared master values and free-text values already used by crafts; “silv” may suggest “Silver”. Do not suggest arbitrary unused values.
- **FR-23 Filter logic:** Multiple values in one property group use OR; different property groups use AND; empty groups do not restrict results.
- **FR-24 Follow:** Registered users follow/unfollow other users; self-follow is not allowed.
- **FR-25 Timeline:** Registered users see a newest-first timeline of crafts from followed users, with pagination.
- **FR-26 Comments:** Registered users comment and edit own comments. Users cannot delete comments; Admin can delete comments.
- **FR-27 Reporting:** Registered users report crafts, comments and users with a reason and optional details.
- **FR-28 Report visibility:** Reported crafts remain visible during review unless Admin acts. Automatic hiding by report-count threshold is out of scope.
**FR-29 Metadata requests:** Registered users may submit requests for new property definitions by providing a proposed property name and a description of the requested property. Admins shall review and resolve these requests as ACCEPTED or REJECTED. Newly submitted requests shall have the PENDING status.

Accepting a request shall not automatically create a property. Admins shall manually create the corresponding property through Metadata Management and define its scope, applicable level, categories, data type and other supported configurations.

Requests for new property options or colors are outside the scope of Phase 1.
**FR-30 Moderation:** Admins shall be able to deactivate and reactivate user accounts, suspend and reactivate crafts, and delete comments. Administrative suspension and account deactivation shall retain existing records and associated data. Suspended crafts shall only be reactivated by an Admin. Moderation actions shall be performed manually and independently of report resolution.
- **FR-31 Deactivated accounts:** Deactivated users shall not be able to log in or perform authenticated actions until their accounts are reactivated by an Admin.
- **FR-32 Deactivated and suspended crafts:** Deactivated and suspended crafts shall not appear in normal public browsing, search results, timelines or public user profiles. Associated records shall remain stored in the system.
- **FR-33 Comment moderation:** Admin can delete comments.
- **FR-34 Dashboard:** Admin views total registered users, active users for the selected period, new crafts by day/week/month, and pending/accepted/rejected report counts.
- **FR-35 Active-user metrics:** An active user is a registered user who successfully logged in during the selected reporting period. Login events must be recorded so distinct users can be counted for daily, weekly and monthly periods. Visitor tracking is not required for Phase 1.
- **FR-36 Craft origin:** A craft may have an origin location; this is not the user’s current location.
- **FR-37 Pagination:** Search results and timeline support pagination.

## Craft Part Management

- **FR-38 Part creation:** Registered users can add multiple Parts to their own Crafts. A Craft may contain zero or more Parts.
- **FR-39 Part information:** Each Part shall have a name/title and may include a description.
- **FR-40 Part hierarchy:** The system supports only one level of Parts under a Craft. Parts cannot contain nested subparts.
- **FR-41 Part properties:** Registered users can assign properties to individual Parts using available Global Part Properties and Category-specific Part Properties. Property types, predefined options, multi-selection and custom option entry shall follow the configuration of the associated attribute definition.
- **FR-42 Custom Part properties:** Users can create custom properties for individual Parts when the required property is not available in the existing attribute catalog. These properties shall initially remain local to the relevant Part and shall not automatically become shared attribute definitions.
- **FR-43 Custom Part property suggestions:** Users may request the inclusion of custom Part properties in the shared attribute catalog through the metadata request process defined in FR-29. Users may describe the intended usage of the requested property. Admins determine its applicable level and other configurations when creating the shared property definition. Existing custom Part properties remain local to their respective Parts.
- **FR-44 Part images:** Registered users can upload images for individual Parts. A Part may have zero or more images; uploading an image is not mandatory.
- **FR-45 Primary Part image:** Users can designate one image as the primary image of a Part. Each Part can have at most one primary image. A Part without images has no primary image.
- **FR-46 Part image ordering:** Users can define the display order of images belonging to a Part.

---

## 4. Domain and Data Rules

### 4.1 Category–Property Model

Use a many-to-many relationship between Category and Property. One craft can have multiple categories; one category can use multiple properties; one category-specific property can be associated with multiple categories. Common properties are category-independent and need no per-category associations. When multiple categories are selected, show the union of common and applicable category-specific properties, without duplicates.

Admins may add new category associations to existing category-specific properties. Removing existing category associations is outside the scope of Phase 1.

### 4.2 Values and Master Data

- Property definitions and property values are separate concepts.
- If the UI offers “Other”, store the actual entered value, not the literal word “Other”.
- Free-text values already used by crafts remain searchable and can appear in suggestions.
- Admins control the shared catalog and may add new predefined property options.
- Users cannot directly create shared property definitions. They may submit new property requests for Admin review.
- Custom Part properties remain local to their respective Parts unless a corresponding shared property is manually created by an Admin.
- User suggestions for new predefined options are outside the scope of Phase 1.

### 4.3 Color Strategy

Shared colors have a name and HEX code and are displayed with a visual swatch (e.g. Crimson / #DC143C). The platform provides an initial list of basic colors.

Crafts and Parts may reference shared color records or use custom HEX values where permitted by the property configuration.

Custom color values shall not automatically become shared master-data records. Admins manage predefined color options through Metadata Management.

Color suggestion and approval workflows, as well as color groups, are outside the scope of Phase 1.


### 4.4 Master-Data Management

- Admins may create new property definitions, edit property names, add category associations, add predefined options and edit option descriptions.
- Existing category associations shall not be removed in Phase 1.
- Existing property configurations, including data type, scope, applicable level and selection type, shall not be modified after creation.
- Deletion and deactivation of categories, property definitions and predefined options are outside the scope of Phase 1.
- Category merge functionality is outside the scope of Phase 1.
- Existing master-data references shall be retained to preserve data integrity.

### 4.5 Account and Content Retention

- Admin account deactivation is a moderation action that retains existing records and may be reversed by an Admin.
- Craft deactivation is a reversible action performed by the Craft owner. Deactivated crafts may be reactivated by their owners or Admins.
- Craft suspension is an administrative moderation action. Suspended crafts may only be reactivated by an Admin.
- Craft deactivation and suspension retain all associated records, including images, properties, Parts, Backstories, comments and reports.
- User-initiated account deletion is distinct: crafts/comments remain under “Deleted user”, follow relationships are removed and re-registration does not relink historical content.
- Deactivated accounts cannot perform authenticated actions.
- Deactivated and suspended crafts are excluded from public discovery, search, timelines and public user profiles.
- Report resolution and content moderation are independent operations.

### 4.6 Backstory Model

- A Craft may have zero or more Backstories.
- Each Backstory belongs to exactly one Craft and is associated with exactly one registered user as its author.
- A registered user may contribute Backstories to Crafts published by other users without following them.
- Backstories are maintained separately from the Craft Description and Comments.

---

## 5. Non-Functional Requirements

| ID | Requirement |
| --- | --- |
| NFR-01 Performance | Craft detail, search and timeline should respond within 3 seconds under a documented test profile; define traffic/concurrency before testing. |
| NFR-02 Usability | Show relevant category-specific properties plus common properties; provide contextual help where descriptions exist. |
| NFR-03 Search consistency | Apply case-insensitive search and documented OR/AND filter rules consistently. |
| NFR-04 Security | Enforce authentication, role authorization and ownership checks server-side. |
| NFR-05 Data integrity | Keep category/property links, master values, ownership and moderation status consistent. |
| NFR-06 Maintainability | Admins shall be able to create property definitions, add predefined options and add category/property associations without requiring source code changes for each new definition, option or association. |	
| NFR-07 Logging | Minimal operational/error logging is required; detailed audit logging is not required for Phase 1. |
| NFR-08 Color usability | Do not rely on color alone; expose a name alongside the swatch. |
| NFR-09 Image handling | Validate image format and size; store Craft and Part image files in Cloudinary and maintain image references and metadata in the relational database. |

---

## 6. Out of Scope

- Personalized or machine-learning recommendations.
- Nested comment replies.
- Automatic report-threshold-based hiding.
- Full blog/CMS for technique education; short contextual descriptions are sufficient.
- Unrestricted user-created property types.
- Advanced semantic search or ML-based ranking.
- User suggestions for new predefined property options and colors.
- Deletion and deactivation of shared metadata.
- Removal of existing category/property associations.
- Modification of existing property configurations, except property names and option descriptions.
- Category merge functionality.
- Administrator role assignment and revocation through the application UI.
- Automatic moderation actions triggered by report resolution.
- Automatic property creation triggered by metadata request acceptance.
- Detailed moderation action history and direct tracking of associations between reports and moderation actions.

---

## 7. Open Design Decisions

| Decision | Next action |
| --- | --- |
| Traffic profile | Clarify expected visitors/concurrent users and define a repeatable performance test. |
| Dashboard metrics | Use successful login events to count distinct active users in daily, weekly and monthly periods; define the exact reporting window in implementation. Visitor tracking is out of scope. |
| Map/email providers | Select options appropriate to scope and deployment. |
| Performance test profile | Define representative data volume and concurrency for verifying the 3-second response-time target. |
---

## 8. Validation and Acceptance

Before baseline approval, check each requirement for clarity, consistency, testability and traceability to design/implementation tasks. Review this SRS against the scope document, use cases, mockup decisions and project plan.
