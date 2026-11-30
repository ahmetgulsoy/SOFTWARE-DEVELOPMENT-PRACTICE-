# Indigenous Craft Platform – API Documentation

## 1. Overview

This document describes the HTTP endpoints provided by the Indigenous Craft Platform.

The application is developed using Spring Boot and follows a layered architecture consisting of Controller, Service, and Repository layers.

The current application primarily uses Spring MVC controllers and Thymeleaf for server-side rendering.

## 2. Authentication

The application uses Spring Security for authentication and authorization.

Authentication is required for operations restricted to registered users, such as creating crafts.

Guest users have limited access to publicly available craft content.

## 3. Endpoint Documentation

### 3.1 User Registration

**Purpose:** Allows a new user to register on the platform.

| Property | Description |
|---|---|
| HTTP Method | POST |
| Endpoint | To be verified from UserController |
| Authentication | Not required |
| Request | Registration form data |
| Response | Registration result / view |
| Expected errors | Validation errors, duplicate email |

**Request fields:** First name, last name, email, password.

### 3.2 Create Craft

**Purpose:** Allows an authenticated user to create a new craft.

| Property | Description |
|---|---|
| HTTP Method | POST |
| Endpoint | To be verified from CraftController |
| Authentication | Required |
| Request | Craft form data, attributes, images and optional location |
| Response | Redirect or view result |
| Expected errors | Validation errors, unauthorized access |

**Main data:** Craft title, description, backstory, category, attributes, images, latitude and longitude.

### 3.3 Get Crafts

**Purpose:** Allows visitors to browse available crafts.

| Property | Description |
|---|---|
| HTTP Method | GET |
| Endpoint | To be verified from CraftController |
| Authentication | Not required for public discovery |
| Request | Optional search and filter parameters |
| Response | Rendered craft listing page |

## 4. Documentation Status

The endpoint paths, exact request fields, response structures and HTTP status codes must be verified against the implemented controllers and DTOs before this document is considered final.

## 5. OpenAPI / Swagger

OpenAPI documentation and Swagger UI integration are pending implementation and verification.