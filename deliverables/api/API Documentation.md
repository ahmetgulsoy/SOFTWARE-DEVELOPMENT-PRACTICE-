# Indigenous Craft Platform
## API Documentation — v0.9 Code Freeze

**Version:** 0.9  
**Date:** 5 December 2026

## 1. API Overview

The Indigenous Craft Platform provides HTTP endpoints for account management, Craft and Part management, dynamic properties, discovery, social interactions, reporting, moderation, and administration.

| Item | Description |
|---|---|
| Application | Indigenous Craft Platform |
| Release | v0.9 |
| API Specification | OpenAPI 3.0.3 |
| HTTP Operations | 65 |
| Live Application | [Indigenous Craft Platform](https://indigenous-craft-platform.onrender.com) |
| API Documentation | [Swagger UI](https://ahmetgulsoy.github.io/SOFTWARE-DEVELOPMENT-PRACTICE-/swagger/) |
| OpenAPI Specification | [openapi.json](openapi.json) |
| Framework | Spring Boot / Spring MVC |
| Authentication | Session-based authentication |
| Data Formats | HTML, JSON, URL-encoded forms, Multipart form data |

Swagger UI provides detailed endpoint definitions, request parameters, response schemas, and examples without requiring local installation.

## 2. API Architecture and Communication

The application follows a layered architecture consisting of Controller, Service, and Repository layers.

Spring MVC controllers handle HTTP requests, delegate business operations to services, and access persistent data through repositories.

The application supports three endpoint types:

| Endpoint Type | Purpose | Response |
|---|---|---|
| MVC Page | Retrieve server-rendered Thymeleaf pages | HTML |
| MVC Form Submission | Process forms and state-changing operations | HTML, redirect, empty response, or modal JSON error |
| JSON API | Support dynamic frontend interactions | JSON |

The OpenAPI specification documents existing HTTP endpoints without introducing a separate API layer.

## 3. Authentication and Authorization

The application uses Spring Security with session-based authentication. Authenticated sessions are maintained through the `JSESSIONID` cookie.

| Role | Access |
|---|---|
| Guest | Discovery, public Crafts and profiles, registration, and login |
| USER | Authenticated member functionality, subject to ownership and business rules |
| ADMIN | Member functionality and administrative operations |

All documented POST and DELETE operations require a valid CSRF token, including registration, login, and logout.

The token is submitted through the `X-CSRF-TOKEN` header or `_csrf` form field. Multipart uploads should use the header.

Protected endpoints require an active authenticated account. Guests are generally redirected to `/login`, while follow and unfollow actions redirect to `/register`. CSRF validation may return HTTP 403 before authentication redirects.

All `/admin` endpoints require the ADMIN role.

## 4. HTTP Response Codes

| Status Code | Description |
|---|---|
| 200 OK | Successful request or rendered MVC page |
| 204 No Content | Successful operation without a response body |
| 302 Found | Redirect following a form submission or navigation |
| 400 Bad Request | Invalid parameters or request validation failure |
| 403 Forbidden | Invalid CSRF token or insufficient authorization |
| 404 Not Found | Missing or unavailable resource |
| 409 Conflict | Operation conflicts with the current resource state |
| 500 Internal Server Error | Unhandled application or framework exception |

MVC forms may return HTML validation feedback with HTTP 200 or redirect with flash feedback. Supported modal submissions return JSON error messages for explicitly handled failures.

Detailed response definitions are available in the OpenAPI specification.

## 5. API Endpoint Catalogue

The catalogue contains 65 HTTP operations, including 63 controller operations and the Spring Security login and logout endpoints.

Path identifiers are numeric. Complete request parameters and response schemas are available through Swagger UI.

### 5.1 Accounts

| Method | Endpoint | Description |
|---|---|---|
| GET | `/register` | Display registration form |
| POST | `/register` | Register a user account |
| GET | `/login` | Display login form |
| POST | `/login` | Authenticate a user |
| POST | `/logout` | Terminate the authenticated session |

### 5.2 Discovery

| Method | Endpoint | Description |
|---|---|---|
| GET | `/` | Redirect to Discovery |
| GET | `/discovery` | Browse and search Crafts |
| GET | `/discovery/map/crafts` | Retrieve map markers within geographical bounds |
| GET | `/discovery/map/geocode` | Resolve a location query |
| GET | `/discovery/map/geocode/options` | Retrieve up to five location suggestions |
| GET | `/discovery/filters` | Retrieve applicable filter definitions |
| GET | `/discovery/suggestions` | Retrieve dynamic property value suggestions |

Discovery supports keyword search, category filtering, dynamic properties, numeric comparisons, pagination, and map-based search.

### 5.3 Craft Management

| Method | Endpoint | Description |
|---|---|---|
| GET | `/crafts/my` | Display owned Crafts |
| GET | `/crafts/new` | Display Craft creation form |
| POST | `/crafts` | Create a Craft with properties, Parts, and optional images |
| GET | `/crafts/{id}` | Display Craft details |
| GET | `/crafts/{id}/origin` | Retrieve Craft origin label |
| GET | `/crafts/{id}/edit` | Display Craft editing form |
| POST | `/crafts/{id}` | Update a Craft and its associated information |
| GET | `/crafts/attributes` | Retrieve applicable Craft properties |
| GET | `/crafts/part-attributes` | Retrieve applicable Part properties |
| POST | `/crafts/{id}/images` | Upload Craft images |
| POST | `/crafts/{id}/images/{imageId}/delete` | Remove a Craft image |
| POST | `/crafts/{id}/parts/{partId}/images/{imageId}/delete` | Remove a Part image |
| POST | `/crafts/{id}/deactivate` | Deactivate a Craft |
| POST | `/crafts/{id}/reactivate` | Reactivate a Craft |
| POST | `/crafts/{craftId}/comments` | Add a comment |
| POST | `/crafts/{craftId}/comments/{id}` | Edit an authored comment |
| POST | `/crafts/{craftId}/backstories` | Add a Backstory |
| POST | `/crafts/{craftId}/backstories/{backstoryId}` | Edit an authored Backstory |
| POST | `/crafts/{craftId}/backstories/{backstoryId}/delete` | Remove an authored Backstory |
| POST | `/crafts/{id}/reports` | Report a public Craft |
| POST | `/crafts/{craftId}/comments/{id}/reports` | Report a visible comment |

**Key business rules:**

- Craft editing, image management, and owner status changes require ownership.
- Suspended Crafts are read-only for their owners.
- Craft updates submit the complete Part list; omitted existing Parts are removed.
- `POST /crafts` accepts optional `backstory` text in multipart and URL-encoded forms. Nonblank text creates an initial Backstory authored by the Craft creator. Omitted or whitespace-only text creates the Craft without a Backstory.
- Backstory writes require an active Craft. Only the author may edit or delete a Backstory.
- Comments require an active Craft, and only the author may edit their visible comments.

### 5.4 Public Profiles and Social Interactions

| Method | Endpoint | Description |
|---|---|---|
| GET | `/users/{id}` | Display a public user profile |
| POST | `/users/{id}/reports` | Report a user |
| GET | `/users/{id}/followers` | Display followers |
| GET | `/users/{id}/following` | Display followed users |
| POST | `/users/{id}/follow` | Follow an active user |
| DELETE | `/users/{id}/follow` | Unfollow a user |

Follow operations and relationship lists require authentication. Self-following is not permitted. Repeated follow or unfollow requests preserve the intended relationship state.

Inactive accounts have unavailable public profiles.

### 5.5 Shared Property Requests

| Method | Endpoint | Description |
|---|---|---|
| GET | `/metadata-requests/new` | Display property request form |
| POST | `/metadata-requests/new` | Submit a new shared property request |

Requests require a proposed property name and description. Successful submissions create a pending request for administrative review.

Accepting a request does not automatically create a property definition.

### 5.6 Administration

All endpoints in this section require ADMIN authorization.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/admin` | Display Admin Panel |
| GET | `/admin/dashboard` | Display administrative metrics |
| GET | `/admin/reports` | Review and filter reports |
| POST | `/admin/reports/{id}/accept` | Accept a pending report |
| POST | `/admin/reports/{id}/reject` | Reject a pending report |
| GET | `/admin/lookup` | Locate a Craft or user for review |
| GET | `/admin/crafts/{id}` | Review a Craft in any status |
| GET | `/admin/crafts/{id}/origin` | Retrieve Craft origin during review |
| POST | `/admin/crafts/{id}/suspend` | Suspend a Craft |
| POST | `/admin/crafts/{id}/reactivate` | Reactivate a Craft |
| GET | `/admin/users/{id}` | Review a user account |
| POST | `/admin/crafts/{craftId}/comments/{id}/delete` | Remove a comment from public view |
| GET | `/admin/metadata-requests` | Review property requests |
| POST | `/admin/metadata-requests/{id}/accept` | Accept a pending property request |
| POST | `/admin/metadata-requests/{id}/reject` | Reject a pending property request |
| GET | `/admin/metadata` | Display metadata management |
| GET | `/admin/metadata/properties/{id}` | Display property management actions |
| POST | `/admin/metadata/properties` | Create a property definition |
| POST | `/admin/metadata/properties/{id}/name` | Rename a property definition |
| POST | `/admin/metadata/properties/{id}/categories` | Associate an existing category |
| POST | `/admin/metadata/properties/{id}/options` | Add a property option |
| POST | `/admin/metadata/properties/{id}/options/{optionId}/description` | Update an option description |
| POST | `/admin/users/{id}/deactivate` | Deactivate a user account |
| POST | `/admin/users/{id}/reactivate` | Reactivate a user account |

**Key business rules:**

- Report resolution and moderation are independent operations.
- Resolved reports and property requests cannot be resolved again.
- Administrators can suspend active or owner-deactivated Crafts and reactivate suspended or deactivated Crafts.
- Administrative comment deletion retains the original record.
- Dashboard periods support `day`, `week`, and `month`. Active-user metrics count distinct users with successful login events during the selected period.
- Property management supports `TEXT`, `NUMBER`, `CHOICE`, and `COLOR` types and `CRAFT`, `PART`, and `BOTH` applicability levels.

## 6. Representative Request and Response Examples

The following examples demonstrate the main HTTP interaction types. Identifiers are illustrative. Authenticated requests require valid session and CSRF values.

### 6.1 User Registration

**Endpoint:** `POST /register`

**Content-Type:** `application/x-www-form-urlencoded`

Example request:

```text
name=Ada
surname=Demir
email=ada@example.com
password=example-only-password
_csrf=<csrf-token>
```

Successful response:

```http
HTTP/1.1 302 Found
Location: /login
```

The Login page displays a one-time confirmation. ?Your account has been created successfully. Please sign in to continue.?

Validation failures return HTTP 200 and render the Register page with form feedback.

### 6.2 Craft Creation with Dynamic Properties and Parts

**Endpoint:** `POST /crafts`

**Content-Type:** `multipart/form-data`

**Authentication:** Required

Example multipart fields:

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

Successful response:

```http
HTTP/1.1 302 Found
Location: /crafts/101
```

The Craft, selected categories, dynamic properties, and associated Part are created through the same submission.

### 6.3 Advanced Craft Discovery

**Endpoint:** `GET /discovery`

**Authentication:** Not required

| Parameter | Purpose |
|---|---|
| `q` | Search keyword |
| `categoryIds` | Selected category identifiers |
| `pv.{id}` | Text or choice property value |
| `pn.{id}` | Numeric property value |
| `po.{id}` | Numeric comparison operator |
| `pu.{id}` | Numeric property unit |
| `page` | Zero-based page index |
| `view` | Grid or map view |

Example request:

```http
GET /discovery?q=basket&categoryIds=7&pn.10=20&po.10=%3E%3D&pu.10=2
```

This request searches for baskets within the selected category with a Width greater than or equal to 20 centimeters, using illustrative metadata identifiers.

Successful response:

```http
HTTP/1.1 200 OK
Content-Type: text/html
```

The response contains the rendered Discovery results.

### 6.4 Map-Based Discovery

**Endpoint:** `GET /discovery/map/crafts`

**Authentication:** Not required

Example request:

```http
GET /discovery/map/crafts?south=36&north=42&west=25&east=35&q=basket
```

Successful JSON response:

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

The endpoint supports existing Discovery filters. If the configured result limit is exceeded, the response contains an empty marker list and `limitExceeded: true`.

### 6.5 Submit a Craft Report

**Endpoint:** `POST /crafts/{id}/reports`

**Authentication:** Required

Example modal request:

```http
POST /crafts/101/reports
Cookie: JSESSIONID=<session-id>
X-CSRF-TOKEN: <csrf-token>
X-Modal-Submission: true
Content-Type: application/x-www-form-urlencoded

reason=OTHER&description=The+listed+origin+is+incorrect
```

Successful response:

```http
HTTP/1.1 204 No Content
```

| Error Status | Scenario |
|---|---|
| 400 | Invalid report submission |
| 403 | Invalid CSRF token or denied access |
| 404 | Missing or unavailable target |
| 409 | Duplicate pending report |

Supported report reasons are `SPAM`, `INAPPROPRIATE`, `MISLEADING`, and `OTHER`. The `OTHER` reason requires a nonblank description.

Report acceptance does not automatically suspend or deactivate the reported resource.

## 7. OpenAPI Specification and Swagger UI

The complete API specification is available through the following resources:

- **[Swagger UI](https://ahmetgulsoy.github.io/SOFTWARE-DEVELOPMENT-PRACTICE-/swagger/)**
- **[OpenAPI Specification — openapi.json](openapi.json)**

The OpenAPI specification documents all 65 HTTP operations, including endpoint paths, request parameters, request bodies, response schemas, authentication requirements, status codes, and representative examples.

Swagger UI is hosted separately through GitHub Pages and is configured for documentation and inspection only. Interactive API request execution (Try it out) is disabled.

No application authentication or local installation is required to browse the published API documentation.

For application setup and deployment instructions, see the [Deployment and Setup Guide](../deployment/Deployment_and_Setup_Guide.md).
