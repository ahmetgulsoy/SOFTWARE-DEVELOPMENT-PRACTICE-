# Test Plan and Test Results

## 1. Overview

This document describes the unit testing and user testing activities performed for the Indigenous Craft Platform.

Testing was conducted at two levels:

- **Unit Testing:** Testing individual service-layer components using JUnit 5 and Mockito.
- **User Testing:** Manually testing application functionality through the user interface to verify the main user workflows.

The tests focus on user registration, craft management, craft parts, and related functionality.

## 2. Unit Testing

### 2.1 Testing Approach

Unit tests were implemented using:

- **JUnit 5** for test execution and assertions.
- **Mockito** for mocking dependencies and verifying interactions.
- **JUnit Jupiter Mockito Extension** for dependency injection of mock objects.

Service dependencies, such as repositories and other services, were mocked to test individual service behaviours independently.

### 2.2 UserServiceTest

**Number of tests: 3**

| Test Method | Description | Result |
|---|---|---|
| `registerUser_shouldSaveUser_whenEmailIsNew()` | Verifies that a user is registered successfully when the email address is not already registered. Also verifies password encoding. | Passed |
| `registerUser_shouldThrowException_whenEmailAlreadyExists()` | Verifies that registration is rejected when the email address already exists. | Passed |
| `registerUser_shouldNormalizeEmail_whenEmailContainsSpacesOrUppercase()` | Verifies that email addresses are trimmed and converted to lowercase before registration. | Passed |

### 2.3 CraftServiceTest

**Number of tests: 3**

| Test Method | Description | Result |
|---|---|---|
| `createCraft_shouldSaveCraftAndParts()` | Verifies craft creation, repository persistence, attribute synchronization, and initial part creation. | Passed |
| `updateCraft_shouldUpdateCraftAndSynchronizeParts()` | Verifies craft updates, existing part updates, new part creation, and removal of deleted parts. | Passed |
| `getCraftById_shouldThrowException_whenCraftDoesNotExist()` | Verifies that an exception is thrown when the requested craft does not exist. | Passed |

### 2.4 CraftPartServiceTest

**Number of tests: 7**

| Test Method | Description | Result |
|---|---|---|
| `createPart_shouldSavePart_whenCraftExists()` | Verifies that a part is created and associated with an existing craft. | Passed |
| `createPart_shouldThrowException_whenCraftDoesNotExist()` | Verifies that part creation is rejected when the associated craft does not exist. | Passed |
| `getPartsByCraftId_shouldReturnParts_whenCraftExists()` | Verifies that parts belonging to an existing craft are retrieved successfully. | Passed |
| `getPartsByCraftId_shouldThrowException_whenCraftDoesNotExist()` | Verifies that an exception is thrown when the requested craft does not exist. | Passed |
| `updatePart_shouldUpdatePart_whenPartBelongsToCraft()` | Verifies that a part can be updated when it belongs to the specified craft. | Passed |
| `updatePart_shouldThrowException_whenPartBelongsToAnotherCraft()` | Verifies that a part cannot be updated through a different craft. | Passed |
| `deletePart_shouldDeletePart_whenPartBelongsToCraft()` | Verifies that a part belonging to the specified craft can be deleted. | Passed |

### 2.5 Unit Test Summary

| Test Class | Number of Tests | Passed |
|---|---:|---:|
| UserServiceTest | 3 | 3 |
| CraftServiceTest | 3 | 3 |
| CraftPartServiceTest | 7 | 7 |
| **Total** | **13** | **13** |

All 13 unit tests passed according to the test execution results.

## 3. User Testing

### 3.1 Testing Approach

Manual user testing was performed through the application's user interface.

The purpose was to verify the main user workflows, including account management, craft creation, craft editing, image handling, and craft properties.

### 3.2 User Test Scenarios

| Test ID | Scenario | Expected Result | Result |
|---|---|---|---|
| UT-01 | User registration | A new user can register successfully. | Passed |
| UT-02 | User login | A registered user can log in successfully. | Passed |
| UT-03 | View own crafts | The user can access and view their own craft list. | Passed |
| UT-04 | Create a new craft | The user can create a new craft. | Passed |
| UT-05 | Upload craft images | The user can upload images when creating a craft. | Passed |
| UT-06 | Select a custom color using HEX | The user can select a color using its HEX value. | Passed |
| UT-07 | Add a missing attribute value | The user can add a custom value when the required value is not available in the predefined list. | Passed |
| UT-08 | Add craft parts | The user can add parts to a craft. | Passed |
| UT-09 | Edit an existing craft | The user can edit existing craft information. | Partial |
| UT-10 | Add craft location | The user can select and save a craft location using the map interface. | Passed |

### 3.3 Observed Limitations

Two limitations were identified during manual testing:

**1. Craft Image Display in Edit Mode**

Users can edit existing craft information; however, previously uploaded craft images are not displayed correctly on the edit page.

**Status:** Partially working. The image display issue requires correction.

**2. Part Image Upload**

The current implementation supports adding craft parts, but uploading images for individual parts is not yet available.

**Status:** Not implemented.

## 4. Overall Test Summary

The application has been tested through both automated unit tests and manual user-interface testing.

- 13 unit tests passed across three service test classes.
- Core user workflows, including registration, login, craft creation, image upload, attribute selection, part creation, and location selection, were successfully tested.
- Two limitations were identified: displaying existing craft images in edit mode and uploading images for individual craft parts.

These limitations should be addressed in subsequent development iterations.

## 5. Conclusion

The completed tests demonstrate that the main user registration and craft management workflows are functioning as expected.

Unit tests provide coverage for important service-layer operations, while manual user testing verifies the application's behaviour from the user's perspective.

Further work is required to complete the identified image-related functionality.