# Phase 1 admin implementation and verification

The administrative stages reuse the existing session login, CSRF protection, USER and ADMIN roles, inactive-session filter, and PostgreSQL/Flyway setup. An authorized database administrator provisions ADMIN accounts through the existing role field. Admins use the standard sign-in page.

## Stage record

| Stage | Delivered | Automated checks at stage completion | Suggested commit |
|---|---|---|---|
| 1 · Access | Protected panel and navigation | 73 passed | `feat(admin): add protected admin panel and navigation` |
| 2 · Metadata | Creation, rename, additive category and option management, descriptions | 34 passed | `feat(metadata): manage shared properties and options` |
| 3 · Requests | Member submission, admin filtering, final independent decisions | 16 passed | `feat(metadata): add shared property request workflow` |
| 4 · Comments | Public comments, author edits and administrator soft deletion | 14 passed | `feat(comments): add author editing and admin soft deletion` |
| 5 · Moderation | Account review and controls, Craft lifecycle, owner read-only access, protected target lookup | 50 passed | `feat(moderation): add Craft suspension and contextual review` |
| 6 · Reports | Member reporting, concurrency-safe duplicate prevention, independent admin decisions | 18 passed | `feat(reports): add contextual reporting and review` |
| 7 · Dashboard | Success-only login events, reporting windows and six metrics | 17 passed | `feat(admin): report calendar-based dashboard metrics` |
| 8 · Verification | Full regression suite, migration checks, ER, API and rollout instructions | 82 passed | `docs(admin): consolidate Phase 1 contracts and rollout checks` |

The [API guide](../design/API%20Documentation.md) lists the HTML and form contracts, and the [OpenAPI specification](../design/openapi.json) covers all 62 controller and authentication operations. The [ER documentation](../design/Documentation%20of%20ER%20Detail%20-%20v3.md) covers physical changes and retained relationships. Full regression combines unit and Spring Boot/MockMvc integration tests with isolated PostgreSQL 16. The final run used committed V1 in build output and passed all 82 tests with zero failures, errors, or skips. Image management tests substitute the storage boundary for Cloudinary.

## File inventory by stage

Java paths below are relative to `src/main/java/com/indigenouscraft`. Test names are relative to `src/test/java/com/indigenouscraft`. Templates and scripts are relative to `src/main/resources`. A shared file can appear in multiple stages.

- **Stage 1** added `controller/AdminPanelController.java`, `templates/admin/index.html`, `templates/fragments/admin-navigation.html`, and `AdminPanelIntegrationTest.java`. Updated `templates/fragments/layout.html` and `templates/discovery.html`.
- **Stage 2** added `controller/AdminMetadataController.java`, `service/AdminMetadataService.java`, `dto/PropertyDefinitionRequest.java`, `dto/PropertyOptionRequest.java`, `templates/admin/metadata.html`, `templates/admin/property.html`, `static/js/admin-metadata.js`, and `AdminMetadataIntegrationTest.java`. Updated `dto/PropertyDisplay.java`, `service/CraftPropertyDisplayService.java`, `templates/crafts/create.html`, `templates/crafts/edit.html`, `templates/crafts/detail.html`, and admin navigation.
- **Stage 3** added `controller/MetadataRequestController.java`, `service/MetadataRequestService.java`, `repository/MetadataRequestRepository.java`, `entity/MetadataRequest.java`, `enums/ReviewStatus.java`, `dto/MetadataRequestForm.java`, `templates/metadata-request.html`, `templates/admin/metadata-requests.html`, and `MetadataRequestIntegrationTest.java`. Updated `config/SecurityConfig.java`, `service/UserService.java`, Discovery and shared navigation, admin navigation, and `BackstoryMigrationIntegrationTest.java` to pin its migration target to V8.
- **Stage 4** added `controller/CommentController.java`, `service/CommentService.java`, `repository/CommentRepository.java`, `entity/CraftComment.java`, `dto/CommentForm.java`, `templates/fragments/comments.html`, and `CommentIntegrationTest.java`. Integrated comments into the Craft Detail view.
- **Stage 5** added `controller/CraftDetailController.java`, `enums/CraftStatus.java`, and `CraftModerationIntegrationTest.java`. Updated `controller/{AdminPanelController,AdminUserController,CommentController,CraftController}.java`, `entity/Craft.java`, `repository/{CraftRepository,CraftSearchRepository}.java`, `service/{CraftService,CraftImageService,PartImageService}.java`, `templates/admin/index.html`, `templates/crafts/{detail,my-crafts}.html`, `templates/fragments/comments.html`, `templates/users/public-profile.html`, `BackstoryIntegrationTest.java`, `PublicProfileIntegrationTest.java`, and `service/CraftServiceTest.java`.
- **Stage 6** added `controller/ReportController.java`, `service/ReportService.java`, `repository/ReportRepository.java`, `entity/Report.java`, `enums/{ReportReason,ReportTargetType}.java`, `dto/ReportForm.java`, `templates/admin/reports.html`, `templates/fragments/report-form.html`, and `ReportIntegrationTest.java`. Updated `config/SecurityConfig.java`, `controller/{CraftDetailController,PublicProfileController}.java`, `service/{CommentService,UserService}.java`, `repository/CommentRepository.java`, Craft Detail, comments, public profile and admin navigation.
- **Stage 7** added `controller/AdminDashboardController.java`, `service/{AdminDashboardService,LoginEventService}.java`, `repository/LoginEventRepository.java`, `entity/LoginEvent.java`, `enums/DashboardPeriod.java`, `config/RecordingLoginSuccessHandler.java`, `templates/admin/dashboard.html`, and `AdminDashboardIntegrationTest.java`. Updated `config/SecurityConfig.java`, `repository/{CraftRepository,ReportRepository}.java`, `application.properties`, admin navigation, and `AdminPanelIntegrationTest.java`.
- **Stage 8** added this record and `docs/design/openapi.json`. Updated the API guide, ER documentation, use-case catalogue note, shared navigation, and `AdminMetadataIntegrationTest.java` with checks for unchanged saved property references.

## Flyway migrations

| File under `src/main/resources/db/migration` | Change |
|---|---|
| `V9__create_request.sql` | New property request table and decision integrity constraint |
| `V10__create_comment.sql` | Craft comment table and Craft/time index |
| `V11__add_craft_status.sql` | Backfills and constrains status, adds a visibility/time index, and removes the old boolean |
| `V12__create_report.sql` | Report table, decision constraints, and partial unique index for pending reports |
| `V13__create_login_event.sql` | Successful login events and time/user index |

The tracked schema has no legacy requests, comments, or reports to convert. An installation with extra tables or a divergent Flyway history needs a separate review before rollout. Migration tests cover an empty database, V7 to V8 with retained narrative content, and V10 to V11 with both legacy Craft states.

## Manual functional checklist

Use a non-production database and separate browser sessions for an admin, two members, and a guest.

- Confirm all four Admin Panel links work. Open each module directly as a standard member and confirm access is denied. Confirm an administrator can use standard member features.
- Create a category-specific Choice property for BOTH levels with an option and description. Verify that selecting the category enables it for Crafts and Parts. Save Craft and Part values, rename the property, add a second category, add an option, and edit its description. Reopen the saved Craft and verify that existing values remain attached. Check Discovery filters and a common property with no category selection.
- Submit two property requests. Accept one and reject the other. Verify requester and decision details, and confirm the property catalog did not change.
- Post a comment, edit it as its author, and check that another member cannot edit it. Soft-delete it as the admin and verify its absence from public detail. Check a previously filed report can still open the deleted comment in admin review.
- Deactivate an account with an active session. Verify the next authenticated operation and a fresh login are denied. Reactivate it in admin review and verify login works again.
- Deactivate a Craft as its owner and verify editing and reactivation still work. Suspend an active Craft and an owner-deactivated Craft. Verify suspended Craft owners can view detail but cannot edit, change images, or reactivate it. Confirm neither non-active status appears in public Detail for other viewers, Grid, Map, profile listings or used-value suggestions. Reactivate as admin and verify images, Parts, properties, Backstories and comments remain.
- Report a Craft, account and comment. Verify self-reports, duplicate pending reports and OTHER without a description are refused. Accept and reject reports, verify target visibility is unchanged, then submit again for a resolved target. Independently moderate the target and verify its report remains accessible.
- Check the three dashboard period options. Compare the count change after two fresh successful logins by one previously uncounted account, a failed login, and a new Craft. Verify each report status total.

## Local and Render rollout

### Local

1. Use Java 21 and the existing local PostgreSQL setup. Confirm `DB_URL` points at a disposable local test database when running tests. Keep existing database and Cloudinary credentials in the local `.env` or process configuration.
2. On Windows run `.\mvnw.cmd test` against that test database. On Unix run `./mvnw test`. To start locally, use `.\mvnw.cmd spring-boot:run` or `./mvnw spring-boot:run`. Startup applies pending Flyway migrations automatically.
3. Use an existing admin test account. Optionally set `ADMIN_REPORTING_TIMEZONE` to a valid Java timezone ID. The default is `Europe/Istanbul`.

### Render

1. Confirm the release contains the exact previously applied migration files. The working tree currently shows an unrelated indentation change in V1. Flyway can reject deployed schemas when that change alters the checksum. Verify V1 against the deployed release artifact and package the release with the matching migration before proceeding. Keep V9–V13 as new migrations. Include V8 if it is still pending.
2. Rehearse on a backed-up or restored non-production copy of the database. On the planned production release, take a current backup and verify its recovery path. Check the target's Flyway history and pause automatic deploys for the cutover.
3. Schedule a maintenance window and block traffic before the incompatible V11 migration. Drain in-flight requests and stop or isolate every previous-version application instance, including private callers. Render normally overlaps web service versions. Paid web services can block public requests with Maintenance Mode, and private traffic still needs to be drained. Use a planned out-of-service cutover where Maintenance Mode is unavailable. [Render deployments](https://render.com/docs/deploys) · [Render Maintenance Mode](https://render.com/docs/maintenance-mode)
4. Deploy the updated application through the existing Docker service using the existing database and Cloudinary environment settings. Flyway applies the migrations during startup. No manual schema SQL is required. Confirm V13 and successful startup, test public visibility, owner restrictions, admin access, and image references before reopening traffic.
5. After V11 succeeds, recover by rolling forward with a status-aware build. The older binary requires `is_active` and is incompatible with the migrated schema. Coordinate any backup restoration as a separate data recovery decision because writes after the backup would need reconciliation.

## Remaining Phase 1 gaps and limitations

- FR-05 self-deactivation, user-initiated account deletion, FR-25 timeline and FR-42 new local Part property definitions remain separate work. Existing custom values remain supported. The SRS is the requirements source, including these unimplemented items.
- The current registration flow activates new accounts immediately. Email verification (FR-02), password reset (the remaining part of FR-03), and self-service profile editing (part of FR-04) remain implementation gaps outside this task.
- New property configuration is fixed after creation except for the approved changes. Numeric properties use the existing supported-unit model. Report and request views currently filter server-side without pagination.
- Admin lookup uses known record IDs. Cloudinary operations were verified at the application boundary using test storage. The live service and production database were untouched.
- Active-user history starts when login-event recording is deployed. If event storage fails, login still succeeds and the application logs that an event could not be counted. Existing Craft creation timestamps are local wall-clock values; keep the deployment JVM timezone consistent with the historical writer timezone when interpreting those values.
