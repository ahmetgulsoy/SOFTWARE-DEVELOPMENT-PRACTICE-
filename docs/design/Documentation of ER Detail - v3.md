# Entity-Relationship (ER) Model Documentation

## 1. Overview

This document describes the database schema of the Indigenous Craft Platform. It lists the database tables, columns, data types, primary keys, foreign keys, unique constraints, and important relationships.
The data model is extended to support Craft Parts, their properties, and their images compared to v1

The schema supports user management, craft creation, category-based discovery, dynamic craft attributes, user interactions, and content moderation.

## 2. Database Tables

**Notation**

- **PK:** Primary Key
- **FK:** Foreign Key
- **UK:** Unique Key / Unique Constraint
- **NULL:** The column may contain a null value
- **NOT NULL:** The column must contain a value

### 2.1 User Management

#### USER

Stores user account information.

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| first_name | STRING | |
| last_name | STRING | |
| email | STRING | UK |
| password_hash | STRING | |
| role | ENUM | USER, ADMIN |
| status | ENUM | PENDING, ACTIVE, DEACTIVATED, DELETED |
| created_at | DATETIME | |
| last_active_at | DATETIME | |
| deleted_at | DATETIME | NULL |

#### USER_TOKEN

Stores email verification and password reset tokens.

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| user_id | BIGINT | FK → USER.id |
| type | ENUM | EMAIL_VERIFICATION, PASSWORD_RESET |
| token_hash | STRING | UK |
| expires_at | DATETIME | |
| used_at | DATETIME | NULL |
| created_at | DATETIME | |

#### FOLLOW

Represents the relationship between a follower and a followed user.

| Column | Data Type | Constraints |
|---|---|---|
| follower_id | BIGINT | PK, FK → USER.id |
| followed_id | BIGINT | PK, FK → USER.id |
| created_at | DATETIME | |

The composite primary key prevents the same user pair from being recorded more than once.

### 2.2 Craft Management

#### CRAFT

Stores craft information and its owner.

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| user_id | BIGINT | FK → USER.id |
| title | STRING | |
| description | TEXT | |
| latitude | DOUBLE | |
| longitude | DOUBLE | |
| status | VARCHAR(20) | ACTIVE (default), DEACTIVATED, SUSPENDED |
| created_at | DATETIME | |
| updated_at | DATETIME | |

V11 backfills `status` from the former `is_active` flag and removes that flag. The
status and creation-time index supports public queries. Lifecycle changes retain all
Craft records and relationships. V8 stores narratives in `backstory`; the legacy
`craft.backstory` column is retained for rollout compatibility.

#### BACKSTORY

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | Identity primary key |
| craft_id | BIGINT | FK → CRAFT.id, NOT NULL |
| user_id | BIGINT | FK → USER.id, NOT NULL |
| content | TEXT | NOT NULL |
| created_at | DATETIME | NOT NULL |

V8 copied each nonblank legacy narrative unchanged and assigned the Craft owner as its author.

#### CRAFT_IMAGE

Stores image metadata for craft items.

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| craft_id | BIGINT | FK → CRAFT.id |
| storage_key | STRING | |
| content_type | STRING | |
| size_bytes | INT | |
| position | INT | |
| created_at | DATETIME | |

#### CATEGORY

Stores craft categories.

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| name | STRING | |
| slug | STRING | UK |
| created_by | BIGINT | FK → USER.id |
| merged_into_id | BIGINT | FK → CATEGORY.id, NULL |
| deleted_at | DATETIME | NULL |
| created_at | DATETIME | |

The `merged_into_id` column supports linking a category to another category after a merge.

#### CRAFT_CATEGORY

Associates crafts with categories.

| Column | Data Type | Constraints |
|---|---|---|
| craft_id | BIGINT | PK, FK → CRAFT.id |
| category_id | BIGINT | PK, FK → CATEGORY.id |

The composite primary key prevents duplicate craft-category assignments.

### 2.3 Dynamic Attribute Management

#### ATTRIBUTE_DEFINITION

Defines the properties that can be used to describe crafts.

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| name | STRING | UK |
| type | ENUM | TEXT, NUMBER, CHOICE, COLOR |
| multi_select | BOOLEAN | |
| allow_other | BOOLEAN | |
| is_common | BOOLEAN | |
| applicable_level | ENUM | CRAFT, PART, BOTH | NOT NULL
| is_active | BOOLEAN | |
| sort_order | INT | |
| created_at | DATETIME | |

The existing attribute definition structure is retained. An
`applicable_level` field is added to distinguish global Craft properties
from global Part properties.

#### ATTRIBUTE_OPTION

Stores predefined options for attribute definitions.

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| attribute_id | BIGINT | FK → ATTRIBUTE_DEFINITION.id |
| value | STRING | |
| description | STRING | |
| color_hex | STRING | |
| is_active | BOOLEAN | |
| created_at | DATETIME | |

#### CATEGORY_ATTRIBUTE

Associates categories with applicable attribute definitions.

| Column | Data Type | Constraints |
|---|---|---|
| category_id | BIGINT | PK, FK → CATEGORY.id
| attribute_id | BIGINT | PK, FK → ATTRIBUTE_DEFINITION.id


#### UNIT

Defines supported measurement units.

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| name | STRING | |
| symbol | STRING | |
| unit_group | ENUM | LENGTH, WEIGHT |
| is_active | BOOLEAN | |

#### ATTRIBUTE_UNIT

Associates attribute definitions with supported measurement units.

| Column | Data Type | Constraints |
|---|---|---|
| attribute_id | BIGINT | PK, FK → ATTRIBUTE_DEFINITION.id |
| unit_id | BIGINT | PK, FK → UNIT.id |

#### CRAFT_ATTRIBUTE_VALUE

Stores values assigned to attribute definitions for individual crafts.

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| craft_id | BIGINT | FK → CRAFT.id |
| attribute_id | BIGINT | FK → ATTRIBUTE_DEFINITION.id |
| option_id | BIGINT | FK → ATTRIBUTE_OPTION.id, NULL
| value_text | STRING | |
| value_number | DECIMAL | |
| value_hex | STRING | |
| unit_id | BIGINT | FK → UNIT.id, NULL |

UNIQUE (craft_id, option_id)

The value columns support different attribute types. The optional `unit_id` associates a value with its measurement unit when applicable.


### 2.4 User Interaction

#### COMMENT

Stores comments associated with Crafts (V10). Administrative deletion sets `deleted_at` and retains the row.

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| craft_id | BIGINT | FK → CRAFT.id |
| author_id | BIGINT | FK → USER.id |
| content | STRING | Maximum 1024 characters |
| created_at | DATETIME | |
| edited_at | DATETIME | NULL |
| deleted_at | DATETIME | NULL |

### 2.5 Moderation and Administrative Requests

#### REPORT

Stores reports submitted by users (V12).

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| reporter_id | BIGINT | FK → USER.id |
| target_type | ENUM | CRAFT, COMMENT, USER |
| target_id | BIGINT | Polymorphic target reference |
| reason | ENUM | SPAM, INAPPROPRIATE, MISLEADING, OTHER |
| description | TEXT | Required for OTHER, otherwise optional |
| status | ENUM | PENDING, ACCEPTED, REJECTED |
| decided_by | BIGINT | FK → USER.id, NULL |
| decided_at | DATETIME | NULL |
| created_at | DATETIME | |

The combination of `target_type` and `target_id` identifies the reported entity. Since the target can belong to different tables, `target_id` does not use a conventional foreign key.

A partial unique index prevents concurrent duplicate pending reports for the same reporter and target.
Decisions store the deciding administrator and timestamp. They do not change the target record.

#### REQUEST

Stores requests for new shared property definitions (V9).

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | PK |
| requester_id | BIGINT | FK → USER.id |
| proposed_name | VARCHAR(255) | NOT NULL |
| description | TEXT | NOT NULL |
| status | VARCHAR(20) | PENDING, ACCEPTED, REJECTED |
| decided_by | BIGINT | FK → USER.id, NULL while pending |
| decided_at | DATETIME | NULL while pending |
| created_at | DATETIME | |

Request resolution changes only the request. Property creation is a separate administrative action.

#### LOGIN_EVENT

Records successful form logins (V13).

| Column | Data Type | Constraints |
|---|---|---|
| id | BIGINT | Identity primary key |
| user_id | BIGINT | FK → USER.id, NOT NULL |
| logged_in_at | TIMESTAMP WITH TIME ZONE | NOT NULL |

The time/user index supports counting distinct accounts in a reporting window.

## 3 New Entities

Three new entities are added: `CRAFT_PART`, `PART_PROPERTY`, and
`PART_IMAGE`.

### 3.1 CRAFT_PART

Represents the individual parts that make up a Craft.

  Column        Data Type   Constraints
  ------------- ----------- ---------------
  id            BIGINT      PK
  craft_id      BIGINT      FK → CRAFT.id
  name          STRING      NOT NULL
  description   TEXT        NULL
  sort_order    INT         
  created_at    DATETIME    

Rules: - Each Part belongs to exactly one Craft. - A Craft may have zero
or more Parts. - Parts cannot contain nested subparts. - The Part name
is stored in `CRAFT_PART.name`; a separate global `Title` Part property
is therefore not required.

### 3.2 PART_PROPERTY

Stores property values assigned to individual Craft Parts.
#### Columns

  -----------------------------------------------------------------------------------
  Column            Data Type         Constraints                  Description
  ----------------- ----------------- ---------------------------- ------------------
  `id`              BIGINT            PK                           Unique identifier

  `craft_part_id`   BIGINT            FK → `CRAFT_PART.id`, NOT    Part that owns the
                                      NULL                         property value

  `attribute_id`    BIGINT            FK →                         Shared attribute
                                      `ATTRIBUTE_DEFINITION.id`,   definition
                                      NOT NULL                     

  `option_id`       BIGINT            FK → `ATTRIBUTE_OPTION.id`,  Selected
                                      NULL                         predefined option,
                                                                   when applicable

  `value_text`      VARCHAR / TEXT    NULL                         Text value or
                                                                   custom value for
                                                                   an existing
                                                                   attribute

  `value_number`    DECIMAL           NULL                         Numeric value

  `value_hex`       VARCHAR(7)        NULL                         Custom HEX color
                                                                   value
                                                                   (e.g. `#B8732A`)

  `unit_id`         BIGINT            FK → `UNIT.id`, NULL         Selected unit for
                                                                   a numeric value

  `created_at`      DATETIME                                       Record creation
                                                                   timestamp
  -----------------------------------------------------------------------------------

#### Rules

-   Each property value belongs to exactly one `CRAFT_PART`.
-   Each Part property must reference an existing shared attribute
    through `attribute_id`. Phase 1 does not support user-defined
    property names; therefore, there is no `custom_name` column.
-   Predefined choices are reused from `ATTRIBUTE_OPTION`. A selected
    predefined option is stored as a separate `PART_PROPERTY` row with
    `option_id` populated.
-   For a predefined option row, `value_text`, `value_number`, and
    `value_hex` are NULL.
-   For a value that is not present in the predefined options,
    `option_id` is NULL and the value is stored in the appropriate typed
    column:
    -   `value_text` for TEXT values and custom values entered for an
        existing CHOICE attribute when `allow_other` is enabled.
    -   `value_number` for NUMBER values.
    -   `value_hex` for custom COLOR values.
-   For a multi-select attribute, each selected predefined option is
    stored in a separate row. Multiple rows may therefore share the same
    `craft_part_id` and `attribute_id`.
-   When `allow_other` is enabled for a CHOICE attribute, a user-entered
    value can be stored in an additional row with `attribute_id`
    populated, `option_id` NULL, and `value_text` populated. The custom
    value remains associated with the existing attribute; it does not
    create a new property definition.
-   For non-option values, exactly one of `value_text`, `value_number`,
    or `value_hex` should be populated.
-   `unit_id` is optional and is used for NUMBER attributes when a unit
    is applicable.
-   The selected `option_id` must belong to the same attribute
    referenced by `attribute_id`. This relationship must be validated by
    the application or enforced with an appropriate database constraint.
-   A uniqueness constraint on (`craft_part_id`, `option_id`) should
    prevent the same predefined option from being selected more than
    once for the same Part.

### 3.2 PART_IMAGE

Stores images associated with individual Craft Parts.

  Column          Data Type   Constraints
  --------------- ----------- --------------------
  id              BIGINT      PK
  craft_part_id   BIGINT      FK → CRAFT_PART.id
  image_url       STRING      NOT NULL
  is_primary      BOOLEAN     DEFAULT FALSE
  sort_order      INT         
  created_at      DATETIME    

Rules: - A Part may have zero or more images. - Image upload is
optional. - A Part may have at most one primary image. - A Part without
images has no primary image.

## 4. Key Relationships Summary

## Entity Relationships and Cardinality

| Relationship | Cardinality |
|---|---|
| USER — CRAFT | One-to-many |
| USER — USER_TOKEN | One-to-many |
| USER — FOLLOW | One-to-many in each follower/followed role |
| CRAFT — CRAFT_IMAGE | One-to-many |
| CRAFT — CATEGORY | Many-to-many through CRAFT_CATEGORY |
| CATEGORY — ATTRIBUTE_DEFINITION | Many-to-many through CATEGORY_ATTRIBUTE |
| ATTRIBUTE_DEFINITION — ATTRIBUTE_OPTION | One-to-many |
| ATTRIBUTE_DEFINITION — UNIT | Many-to-many through ATTRIBUTE_UNIT |
| CRAFT — CRAFT_ATTRIBUTE_VALUE | One-to-many |
| ATTRIBUTE_DEFINITION — CRAFT_ATTRIBUTE_VALUE | One-to-many |
| CRAFT — ATTRIBUTE_OPTION | Many-to-many through CRAFT_ATTRIBUTE_OPTION |
| CRAFT — CRAFT_PART | One-to-many |
| CRAFT_PART — PART_PROPERTY | One-to-many |
| ATTRIBUTE_DEFINITION — PART_PROPERTY | One-to-many (optional for custom properties) |
| UNIT — PART_PROPERTY | One-to-many (optional) |
| CRAFT_PART — PART_IMAGE | One-to-many |
| CRAFT — COMMENT | One-to-many |
| USER — COMMENT | One-to-many |
| USER — REPORT | One-to-many in reporter and decision-maker roles |
| USER — REQUEST | One-to-many in requester and decision-maker roles |

## 5. Design Notes

- The dynamic attribute structure allows each craft category to use different properties without adding dedicated database columns for every property.
- Relationship tables represent many-to-many associations using composite primary keys.
- Nullable foreign keys represent optional relationships.
- `REPORT.target_type` and `REPORT.target_id` form a polymorphic reference rather than a conventional foreign key.
- Enumerated fields restrict values to the defined sets shown in the schema.
- The ER diagram should be used alongside this document to view the relationships graphically.
