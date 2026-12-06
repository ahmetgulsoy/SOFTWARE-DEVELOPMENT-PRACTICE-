# Indigenous Craft Platform
## API Documentation — v0.9 Code Freeze

### 1. API Overview

The Indigenous Craft Platform provides HTTP endpoints for account management, craft management, dynamic attributes, craft discovery, map-based search, public user profiles, social interactions, property requests, reporting, moderation, metadata management, and administrative dashboard metrics.

The API documentation follows the OpenAPI 3.0.3 specification and covers the HTTP endpoints documented for the current release.

| Item | Description |
|---|---|
| Application | Indigenous Craft Platform |
| Documentation Version | 0.9 |
| API Specification | OpenAPI 3.0.3 |
| Documentation Interface | This guide and the [consolidated OpenAPI specification](../swagger/openapi.json) |
| Backend Framework | Spring Boot |
| Web Framework | Spring MVC |
| Authentication | Session-based authentication |
| Data Formats | HTML, JSON, URL-encoded forms, Multipart form data |

### 2. API Architecture and Communication

The application follows a layered architecture consisting of Controller, Service, and Repository layers.

HTTP requests are handled by Spring MVC controllers, which delegate business operations to the Service layer. The Repository layer manages database access.

The application supports three main endpoint types:

| Endpoint Type | Description | Response |
|---|---|---|
| MVC Page Endpoint | Retrieves server-rendered Thymeleaf pages. | HTML |
| MVC Form Submission | Processes form submissions and state-changing operations. | HTML, redirect, empty response, or modal JSON error |
| JSON API Endpoint | Provides dynamic data and supports asynchronous frontend interactions. | JSON |

The OpenAPI specification documents existing endpoint behavior without introducing a separate API layer or modifying the application architecture.

### 3. Authentication and Authorization

The application uses Spring Security with session-based authentication.

Following successful authentication, the browser maintains the authenticated session through the `JSESSIONID` cookie.

Protected endpoints require an active account with an authenticated session. Every documented POST and DELETE requires a valid CSRF token, including registration, login, and logout. Send the token in the `X-CSRF-TOKEN` header or the `_csrf` form field. For multipart uploads, use the header so Spring Security can read it before multipart form binding.

The application supports two user roles:

| Role | Description |
|---|---|
| USER | Access to authenticated member functionality, subject to ownership and business rules. |
| ADMIN | Access to member functionality, the Admin Panel, and administrative operations. |

Discovery, attribute lookups, and public profiles are accessible to guests. My Crafts, Craft create and edit pages, Craft writes, follow actions and lists, user reporting, and property-request submission require sign-in. Guests are redirected to `/login` on protected routes, except follow and unfollow redirect to `/register`. On a protected write, CSRF validation can return 403 before the sign-in redirect. Every `/admin` route requires the ADMIN role.

### 4. HTTP Response Codes

The following HTTP status codes are documented according to the endpoint behavior.

| Status Code | Description | Example |
|---|---|---|
| 200 OK | Successful request or rendered MVC page. | Craft detail, search results, Follow response |
| 204 No Content | Operation completed without a response body. | Account status update, successful modal submission, unavailable origin label |
| 302 Found | Redirect to another application page. | Successful registration, login, Craft creation |
| 400 Bad Request | Invalid request parameters or business validation failure mapped to HTTP 400. | Invalid numeric filter, self-follow |
| 403 Forbidden | Request denied due to security or authorization restrictions. | Invalid CSRF token, insufficient privileges |
| 404 Not Found | Requested resource or location cannot be found. | Nonexistent Craft, unresolved location |
| 409 Conflict | Requested operation conflicts with the current resource state. | Following an inactive account or resolving an already reviewed item |
| 500 Internal Server Error | Framework error for an unhandled exception. | A missing or unowned Craft at the edit lookup, or an unmatched image on deletion |

MVC forms may render validation feedback with HTTP 200 or redirect with flash feedback. Errors handled by Spring use its normal error response. The Craft report and property-request modal handlers return a JSON `message` for the errors they handle explicitly.

### 5. API Endpoint Catalogue

Path IDs are numeric. For the complete status and schema definitions for each operation, see the [OpenAPI specification](../swagger/openapi.json).

#### 5.1 Accounts

| Method | Endpoint | Description |
|---|---|---|
| GET | `/register` | Display the registration form. The presence of `success` shows confirmation. |
| POST | `/register` | Register a new user account. |
| GET | `/login` | Display the login form. The presence of `error` or `logout` shows feedback. |
| POST | `/login` | Submit `email` and `password`. Redirects to `/discovery` on success or `/login?error` on failure. |
| POST | `/logout` | End the session if present and redirect to `/login?logout`. |

#### 5.2 Discovery

| Method | Endpoint | Description |
|---|---|---|
| GET | `/` | Redirect to the Discovery page. |
| GET | `/discovery` | Search and browse Crafts using available filters. |
| GET | `/discovery/map/crafts` | Return JSON markers for required `south`, `north`, `west`, and `east` bounds, with optional Discovery filters. |
| GET | `/discovery/map/geocode` | Resolve required query `q` to one JSON location, or return 404. |
| GET | `/discovery/map/geocode/options` | Resolve required query `q` to up to five JSON locations in provider order. An unmatched query returns an empty array. |
| GET | `/discovery/filters` | Return JSON filter definitions for optional `categoryIds`. |
| GET | `/discovery/suggestions` | Return a JSON string array for required `attributeId`, optional `categoryIds`, and optional prefix `q`. |

#### 5.3 Craft Management

| Method | Endpoint | Description |
|---|---|---|
| GET | `/crafts/my` | Display Crafts owned by the authenticated user. |
| GET | `/crafts/new` | Display the Craft creation form. |
| POST | `/crafts` | Create a Craft with categories, attributes, Parts, location, and optional images. |
| GET | `/crafts/{id}` | Display Craft details. |
| GET | `/crafts/{id}/origin` | Resolve the origin label for a visible Craft. |
| GET | `/crafts/{id}/edit` | Display the Craft editing form. |
| POST | `/crafts/{id}` | Update an existing Craft and its associated information. |
| GET | `/crafts/attributes` | Retrieve applicable Craft attributes. |
| GET | `/crafts/part-attributes` | Retrieve applicable Part attributes. |
| POST | `/crafts/{id}/images` | Upload Craft images. |
| POST | `/crafts/{id}/images/{imageId}/delete` | Remove a Craft image. |
| POST | `/crafts/{id}/parts/{partId}/images/{imageId}/delete` | Remove a Part image. |
| POST | `/crafts/{id}/deactivate` | Deactivate a Craft. |
| POST | `/crafts/{id}/reactivate` | Reactivate a Craft. |
| POST | `/crafts/{craftId}/comments` | Add a comment as the signed-in member. |
| POST | `/crafts/{craftId}/comments/{id}` | Edit the author's own visible comment. |
| POST | `/crafts/{craftId}/backstories` | Add a Backstory. |
| POST | `/crafts/{craftId}/backstories/{backstoryId}` | Edit an authored Backstory. |
| POST | `/crafts/{craftId}/backstories/{backstoryId}/delete` | Remove an authored Backstory. |
| POST | `/crafts/{id}/reports` | Report a public Craft. |
| POST | `/crafts/{craftId}/comments/{id}/reports` | Report a visible comment. |

Craft forms use multipart when sending files and can use URL-encoded fields when sending only text. `POST /crafts` accepts optional `backstory` text. Nonblank text creates an initial Backstory authored by the Craft creator. Omitted or whitespace-only text creates the Craft without a Backstory.

The update submits the full Part list and removes omitted existing Parts. Editing, image writes, and owner status changes require ownership. Suspended Crafts are read-only for owners. The Backstory endpoints require an active Craft and use `content` when adding or editing a contribution. Only the author may edit or delete a Backstory. Set `returnToEdit=true` to redirect to Craft edit instead of Craft detail, with `#backstories` in either case.

#### 5.4 Public Profiles and Social Interactions

| Method | Endpoint | Description |
|---|---|---|
| GET | `/users/{id}` | Display a public profile with optional `page` (default 0), or an unavailable page for an existing inactive account. |
| POST | `/users/{id}/reports` | Report a user with a public profile. |
| GET | `/users/{id}/followers` | Display an active profile's followers to signed-in members, with optional `page` (default 0). |
| GET | `/users/{id}/following` | Display the active accounts an active profile follows to signed-in members, with optional `page` (default 0). |
| POST | `/users/{id}/follow` | Follow an active user. |
| DELETE | `/users/{id}/follow` | Unfollow a user. |

#### 5.5 Shared Property Requests

| Method | Endpoint | Description |
|---|---|---|
| GET | `/metadata-requests/new` | Render the signed-in member form. |
| POST | `/metadata-requests/new` | Submit `proposedName` and `description`. The regular form returns HTML or a redirect. The modal returns 204 or a JSON validation error. |

#### 5.6 Administration

| Method | Endpoint | Description |
|---|---|---|
| GET | `/admin` | Display the server-rendered Admin Panel and module navigation. |
| GET | `/admin/dashboard` | Display metrics for `period=day\|week\|month`, defaulting to `day`. |
| GET | `/admin/reports` | Review reports with optional `targetType` (`CRAFT`, `USER`, `COMMENT`) and `status` (`PENDING`, `ACCEPTED`, `REJECTED`). |
| POST | `/admin/reports/{id}/accept` | Accept a pending report without moderating content. |
| POST | `/admin/reports/{id}/reject` | Reject a pending report without moderating content. |
| GET | `/admin/lookup` | Redirect to the administrative review page by `target=CRAFT\|USER` and `id`. |
| GET | `/admin/crafts/{id}` | Review a Craft in any status. |
| GET | `/admin/crafts/{id}/origin` | Resolve the origin label during Craft review. |
| POST | `/admin/crafts/{id}/suspend` | Suspend an active or owner-deactivated Craft. |
| POST | `/admin/crafts/{id}/reactivate` | Reactivate a suspended or owner-deactivated Craft. |
| GET | `/admin/users/{id}` | Review a user account and its owned Crafts. |
| POST | `/admin/crafts/{craftId}/comments/{id}/delete` | Remove a comment from public view while retaining it. |
| GET | `/admin/metadata-requests` | Review submitted requests with optional `status` (`PENDING`, `ACCEPTED`, `REJECTED`). |
| POST | `/admin/metadata-requests/{id}/accept` | Accept a pending request without creating a property. |
| POST | `/admin/metadata-requests/{id}/reject` | Reject a pending request without changing metadata. |
| GET | `/admin/metadata` | List property definitions and display the creation form. |
| GET | `/admin/metadata/properties/{id}` | Display permitted property management actions. |
| POST | `/admin/metadata/properties` | Create a definition from `name`, `type`, `applicableLevel`, and optional scope, associations, selection flags, units, and options. |
| POST | `/admin/metadata/properties/{id}/name` | Update `name`. |
| POST | `/admin/metadata/properties/{id}/categories` | Add an existing `categoryId`. |
| POST | `/admin/metadata/properties/{id}/options` | Add `value`, optional `description` and applicable `colorHex`. |
| POST | `/admin/metadata/properties/{id}/options/{optionId}/description` | Update `description`. |
| POST | `/admin/users/{id}/deactivate` | Deactivate a user account. |
| POST | `/admin/users/{id}/reactivate` | Reactivate a user account. |

Admin review pages and lists render HTML. Admin Craft origin returns JSON or 204. Lookup redirects based on the required `target` and `id`. Invalid lookup parameters, review filters, and dashboard periods return 400. Resolution actions redirect to their review lists, return 404 for a missing item, and return 409 if it was already resolved.

### 6. Representative Request and Response Examples

The following examples demonstrate the main entities and functional capabilities of the platform.

Account, Craft, Part, and metadata identifiers are illustrative and may vary between environments. HTML responses are simplified excerpts. Session identifiers and CSRF tokens must be replaced with valid runtime values.

#### 6.1 User Registration

**Related Entity:** User

**Endpoint:** `POST /register`

**Endpoint Type:** MVC Form Submission

**Content-Type:** `application/x-www-form-urlencoded`

**Example Request**

```text
name=Ada
surname=Demir
email=ada@example.com
password=example-only-password
_csrf=<csrf-token>
```

**Successful Response**

```http
HTTP/1.1 302 Found
Location: /login
```

The Login page displays a one-time confirmation. ?Your account has been created successfully. Please sign in to continue.?

**Validation Error Response**

```http
HTTP/1.1 200 OK
Content-Type: text/html
```

```html
<p>Please enter a valid email address.</p>
```

#### 6.2 Craft Creation with Dynamic Attributes and Parts

**Related Entities:** Craft, Category, CraftAttributeValue, CraftPart

**Endpoint:** `POST /crafts`

**Endpoint Type:** MVC Form Submission

**Authentication:** Required

**Content-Type:** `multipart/form-data`

**Example Request — Create a Craft with a numeric attribute, location, and Part**

Send the session cookie and `X-CSRF-TOKEN` header with these multipart fields.

```text
title = Coiled reed basket
description = Hand-coiled reed basket with a wrapped rim.
categoryIds = 7
latitude = 38.42
longitude = 27.14

attributeValues[0].attributeId = 10
attributeValues[0].valueNumber = 24
attributeValues[0].unitId = 2

parts[0].name = Wrapped rim
parts[0].description = The upper edge is wrapped in reed.
parts[0].propertiesSubmitted = false

```

In this example:

- Category ID 7 represents Basketry & Natural Fibers.
- Attribute ID 10 represents Width.
- Unit ID 2 represents Centimeter.
- A Craft Part named Wrapped rim is created as part of the Craft submission.

**Successful Response**

```http
HTTP/1.1 302 Found
Location: /crafts/101
```

The Craft and its associated information are created, and the browser is redirected to the Craft detail page.

#### 6.3 Craft Update and Part Management

**Related Entities:** Craft, CraftPart

**Endpoint:** `POST /crafts/{id}`

**Endpoint Type:** MVC Form Submission

**Authentication:** Required

**Example Request**

The multipart headers below omit the generated boundary for readability.

```http
POST /crafts/101
Cookie: JSESSIONID=<session-id>
X-CSRF-TOKEN: <csrf-token>
Content-Type: multipart/form-data
```

```text
title = Coiled reed basket
description = Hand-coiled reed basket with a wrapped rim.
categoryIds = 7
latitude = 38.42
longitude = 27.14

attributeValues[0].attributeId = 10
attributeValues[0].valueNumber = 24
attributeValues[0].unitId = 2

parts[0].id = 9
parts[0].name = Wrapped rim
parts[0].description = Tightened reed wrapping.
parts[0].propertiesSubmitted = false

parts[1].name = Base
parts[1].description = Coiled base.

```

This update retains Part 9, adds Base, and removes any existing Parts omitted from the request. `propertiesSubmitted=false` preserves the existing Part property values.

**Successful Response**

```http
HTTP/1.1 302 Found
Location: /crafts/my
```

#### 6.4 Retrieve Craft Details

Craft Detail loads the optional origin from `GET /crafts/{id}/origin` after the page renders.
The lookup follows Craft visibility rules, including the suspended-owner exception. Admin
review uses `GET /admin/crafts/{id}/origin` with the administrator session. A resolved origin
returns `200 OK` with `{"label":"Istanbul, Türkiye"}`. Missing or unresolved origins return
`204 No Content`. Responses use `Cache-Control: no-store`. The server caches provider results
for 24 hours and unavailable results for five minutes, using city-level rounded coordinates.

The reverse endpoint defaults to the `reverse` path beside the configured forward geocoder.
Set `CRAFT_ORIGIN_REVERSE_URL` to override it. Craft editor searches use
`GET /discovery/map/geocode/options?q=...`, which returns up to five results in provider order
using the same result shape as Discovery's single-result lookup. Forward and reverse requests
share an in-process limit of one upstream request per second. Deployments using public
Nominatim must configure an identifying User-Agent and enforce the limit across all instances.
[Nominatim usage policy](https://operations.osmfoundation.org/policies/nominatim/)

**Related Entity:** Craft

**Endpoint:** `GET /crafts/{id}`

**Endpoint Type:** MVC Page

**Authentication:** Not required

**Example Request**

```http
GET /crafts/101
```

**Successful Response**

```http
HTTP/1.1 200 OK
Content-Type: text/html
```

```html
<h1>Coiled reed basket</h1>
<p>
    Published by
    <a href="/users/42">Ada Demir</a>
</p>
```

If the requested Craft cannot be found or is unavailable through this endpoint, a 404 response is documented.

#### 6.5 Retrieve Applicable Craft Attributes

**Related Entities:** AttributeDefinition, CategoryAttribute, AttributeOption, Unit, AttributeUnit

**Endpoint:** `GET /crafts/attributes`

**Endpoint Type:** JSON API

**Example Request**

```http
GET /crafts/attributes?categoryIds=7
```

**Successful Response — Selected attribute definition**

```http
HTTP/1.1 200 OK
Content-Type: application/json
```

```json
[
  {
    "id": 10,
    "name": "Width",
    "type": "NUMBER",
    "multiSelect": false,
    "allowOther": false,
    "options": [],
    "units": [
      {
        "id": 2,
        "name": "Centimeter",
        "symbol": "cm"
      },
      {
        "id": 5,
        "name": "Foot",
        "symbol": "ft"
      },
      {
        "id": 4,
        "name": "Inch",
        "symbol": "in"
      },
      {
        "id": 3,
        "name": "Meter",
        "symbol": "m"
      },
      {
        "id": 1,
        "name": "Millimeter",
        "symbol": "mm"
      }
    ]
  }
]
```

The frontend uses the returned attribute definitions to dynamically generate the appropriate input fields and supported unit selections.

#### 6.6 Advanced Craft Search

**Related Entities:** Craft, Category, CraftAttributeValue

**Endpoint:** `GET /discovery`

**Endpoint Type:** MVC Page

**Authentication:** Not required

The Discovery endpoint supports keyword search, category filtering, dynamic property filtering, numeric comparisons, and pagination.

| Parameter | Description |
|---|---|
| q | Search keyword |
| categoryIds | Selected category identifiers. Repeat the parameter for multiple IDs. |
| pv.{id} | Text or choice-based property value |
| pn.{id} | Numeric property value |
| po.{id} | Numeric comparison operator (`=`, `<`, `<=`, `>`, `>=`). Defaults to `=`. |
| pu.{id} | Supported unit ID, required for numeric properties that use units. |
| page | Zero-based page index, default 0. Grid view treats negative values as zero. |
| view | `map` selects the map, case-insensitively. Other values select the default grid view. |

**Example Request — Combined search and filtering**

```http
GET /discovery?q=basket&categoryIds=7&pv.1=Reed%2C%20straw%20and%20grass&pn.10=20&po.10=%3E%3D&pu.10=2
```

This request searches for Crafts matching the keyword basket, the Basketry category, the selected Material value, and a Width greater than or equal to 20 centimeters using the selected unit.

**Successful Response**

```http
HTTP/1.1 200 OK
Content-Type: text/html
```

```html
<article>
    <h3>Coiled reed basket</h3>
    <a href="/crafts/101">View Details</a>
</article>
```

An unsupported numeric comparison operator or invalid filter parameter may result in HTTP 400.

#### 6.7 Map-Based Craft Discovery

**Related Entity:** Craft

**Endpoint:** `GET /discovery/map/crafts`

**Endpoint Type:** JSON API

**Authentication:** Not required

**Example Request**

```http
GET /discovery/map/crafts?south=36&north=42&west=25&east=35&q=basket
```

The geographical bounds define the visible map area. Existing Discovery filters can also be applied to map-based searches.

**Successful Response**

```http
HTTP/1.1 200 OK
Content-Type: application/json
```

```json
{
  "markers": [
    {
      "craftId": 101,
      "title": "Coiled reed basket",
      "imageUrl": null,
      "latitude": 38.42,
      "longitude": 27.14
    }
  ],
  "totalCount": 1,
  "limitExceeded": false
}
```

**Alternative Response — No matching Crafts**

```json
{
  "markers": [],
  "totalCount": 0,
  "limitExceeded": false
}
```

**Alternative Response — Result limit exceeded**

```json
{
  "markers": [],
  "totalCount": 1200,
  "limitExceeded": true
}
```

The frontend uses the result limit information to determine whether the user should narrow the search area or apply additional filters.

#### 6.8 Dynamic Property Suggestions

**Related Entities:** AttributeDefinition, CraftAttributeValue

**Endpoint:** `GET /discovery/suggestions`

**Endpoint Type:** JSON API

**Example Request**

```http
GET /discovery/suggestions?attributeId=1&q=reed&categoryIds=7
```

**Successful Response**

```http
HTTP/1.1 200 OK
Content-Type: application/json
```

```json
[
  "Reed, straw and grass"
]
```

If no matching values are available, the endpoint returns an empty JSON array.

#### 6.9 Public User Profile

**Related Entities:** User, Craft, Follow

**Endpoint:** `GET /users/{id}`

**Endpoint Type:** MVC Page

**Authentication:** Not required

**Example Request**

```http
GET /users/42
```

**Successful Response**

```http
HTTP/1.1 200 OK
Content-Type: text/html
```

```html
<h1>Ada Demir</h1>
<ul aria-label="Profile statistics">
    <li><strong>1</strong> Crafts</li>
    <li><strong>4</strong> Followers</li>
    <li><strong>2</strong> Following</li>
</ul>
```

**Alternative Response — Deactivated Account**

```http
HTTP/1.1 200 OK
Content-Type: text/html
```

```html
<h1>Profile unavailable</h1>
<p>This account is currently deactivated.</p>
<a href="/discovery">Back to Discovery</a>
```

#### 6.10 Follow a User

**Related Entities:** User, Follow

**Endpoint:** `POST /users/{id}/follow`

**Endpoint Type:** JSON API

**Authentication:** Required for the Follow operation

**Example Request**

```http
POST /users/42/follow
Cookie: JSESSIONID=<session-id>
X-CSRF-TOKEN: <csrf-token>
```

No request body is required. The follower is identified through the authenticated session.

**Successful Response**

```http
HTTP/1.1 200 OK
Content-Type: application/json
```

```json
{
  "following": true,
  "followerCount": 4
}
```

**Possible Error Responses**

| Status | Scenario |
|---|---|
| 400 | Invalid profile ID or self-follow |
| 403 | Missing or invalid CSRF token or denied access |
| 404 | Target account not found |
| 409 | Target account is pending or deactivated |

Repeated requests leave the final Follow relationship state unchanged.

#### 6.11 Unfollow a User

**Related Entities:** User, Follow

**Endpoint:** `DELETE /users/{id}/follow`

**Endpoint Type:** JSON API

**Authentication:** Required

**Example Request**

```http
DELETE /users/42/follow
Cookie: JSESSIONID=<session-id>
X-CSRF-TOKEN: <csrf-token>
```

**Successful Response**

```http
HTTP/1.1 200 OK
Content-Type: application/json
```

```json
{
  "following": false,
  "followerCount": 3
}
```

The response provides the updated relationship state and follower count.

#### 6.12 Open the Admin Panel

**Endpoint:** `GET /admin`

**Endpoint Type:** MVC Page Endpoint

**Authentication:** An ADMIN session is required.

```http
GET /admin
Cookie: JSESSIONID=<session-id>
```

Returns `200 OK` with HTML navigation to Dashboard, Reports, Metadata Requests, and Metadata Management. A guest receives a `302 Found` redirect to `/login`. An authenticated standard user receives `403 Forbidden`.

#### 6.13 Submit a Shared Property Request

`GET /metadata-requests/new` renders the form for signed-in members. Submit a CSRF-protected
`POST /metadata-requests/new` with `proposedName` and `description`. For example,
`proposedName=Fiber+origin&description=Describe+where+the+fiber+was+grown`.
The proposed name must be nonblank and at most 255 characters. The description must be nonblank. Successful submissions redirect to `/metadata-requests/new` with confirmation. Invalid regular submissions render the form with status 200 and validation feedback. Admin resolutions record the administrator and timestamp. A repeated resolution of an already resolved request returns `409 Conflict`.

The Craft editor modal sends the same form POST with `X-Modal-Submission: true`. A
successful submission returns `204 No Content` and creates a pending request.
Validation failures return `400 Bad Request` with a JSON body of the form
`{"message":"Enter a description."}`. The session and CSRF requirements also apply.

#### 6.14 Comment on a Craft

Send `content=I+recognize+this+weave.` in a session-authenticated, CSRF-protected form POST to `/crafts/101/comments`. Comments require an active Craft and nonblank content of at most 1,024 characters. Success and form validation failures both return 302 to `/crafts/101#comments`, with feedback on validation failure.

Edit a visible comment through `POST /crafts/101/comments/9`. A different author receives 403. A missing or deleted comment returns 404. Admin deletion retains the original content and author and redirects to Craft detail. Submit `returnToReview=true` to return to administrative Craft review. Both redirects include `#comments`.

#### 6.15 Craft and Account Moderation

Submit a CSRF-protected `POST /admin/crafts/42/suspend` to suspend Craft 42. The response
redirects to `/admin/crafts/42`. Owner edits, image writes and reactivation of a suspended
Craft return `403`. Only the owner can view a suspended Craft at its public detail URL. Administrators use the review URL. Other requests to the public detail URL return `404`. Invalid Craft status transitions return 409. Administrative account POSTs return 204 by default. When the form submits `returnToProfile=true`, they redirect to account review. Account reactivation returns 409 for an account awaiting email verification.

#### 6.16 Submit a Report

Signed-in members can send CSRF-protected form POSTs to `/crafts/{id}/reports`,
`/users/{id}/reports`, and `/crafts/{craftId}/comments/{id}/reports`. For example,
`reason=OTHER&description=The+listed+origin+is+incorrect`. Use `SPAM`, `INAPPROPRIATE`, `MISLEADING`, or `OTHER` as the reason. `OTHER` requires a nonblank description. The form returns to the target with feedback, including
for self-reports and duplicate pending reports. A missing or unavailable target returns
`404`. Admin resolutions are final and a repeated decision returns `409`.

The Craft Detail modal sends the same Craft report POST with `X-Modal-Submission: true`.
Success returns `204 No Content` and creates a pending report. Invalid submissions
return `400 Bad Request`, unavailable targets return `404 Not Found`, and duplicate
pending reports return `409 Conflict`. These modal errors carry a JSON `message` field.
The session and CSRF requirements also apply.

#### 6.17 Administrative Dashboard

`GET /admin/dashboard?period=week` returns HTML for an authenticated administrator. The period defaults to `day` and accepts `day`, `week`, or `month` case-insensitively. Other values return 400.
Time-based metrics use inclusive start and exclusive end boundaries, with Monday as
the first day of the week. Set `ADMIN_REPORTING_TIMEZONE` to a Java timezone identifier
to override the default `Europe/Istanbul`. The active-user metric counts distinct users with a recorded successful login in the selected period. Login history begins when event recording is deployed. The period also applies to newly created Crafts. Registered-user and report-status counts are current totals.

#### 6.18 Manage a Property Definition

An administrator can send this URL-encoded form with a valid session and CSRF token. Category 7 must exist.

```http
POST /admin/metadata/properties
Cookie: JSESSIONID=<session-id>
X-CSRF-TOKEN: <csrf-token>
Content-Type: application/x-www-form-urlencoded

name=Fiber+origin&type=CHOICE&applicableLevel=BOTH&common=false&categoryIds=7&options%5B0%5D.value=Forest&options%5B0%5D.description=Fiber+gathered+from+a+forest.
```

A successful creation returns 302 to the new property detail, for example `/admin/metadata/properties/42`. A validation or integrity error redirects to the catalog with feedback.

- Types are `TEXT`, `NUMBER`, `CHOICE`, and `COLOR`. Levels are `CRAFT`, `PART`, and `BOTH`.
- Omitted `common`, `multiSelect`, and `allowOther` default to false. Category-specific properties require category IDs. Common properties omit them. Numeric properties may specify active unit IDs.
- Choice and color properties support options and multi-select. Only choice supports `allowOther`. An option requires a nonblank value of at most 80 characters. Color options also require a six-digit `colorHex`. Option descriptions may contain up to 300 characters. A blank description clears it.
- Rename, category linking, option creation, and description updates redirect to the property detail with feedback. A missing required property, category, or option returns 404.

### 7. OpenAPI Specification

The [consolidated OpenAPI 3.0.3 document](../swagger/openapi.json) covers the application controllers and the login and logout form endpoints. It includes:

- Endpoint paths and HTTP methods.
- Functional endpoint groups.
- Request parameters and request body schemas.
- Response schemas and content types.
- Authentication and CSRF requirements.
- HTTP response codes.
- Representative request and response examples.
- Reusable parameter and response definitions.
