# Lessons Learned & Pitfalls Avoided

This document records issues, bugs, and edge cases encountered during the development of `LexOneAndroid` to prevent repeating past mistakes.

---

## 1. Dual API Base URLs (`API_URL` vs. `WEB_API_URL`)
- **Issue**: Requests for new features (e.g. Clients, Cases, Despacho PIN Auth) were failing with `404 Not Found` when mistakenly sent to `API_URL`.
- **Lesson**: Legacy endpoints use `Constants.API_URL` (`https://lex-one.online/api/v1/`), while newer web-parity features use `Constants.WEB_API_URL` (`https://lex-one.online/web/api/v1/`). Always verify which base URL an endpoint belongs to before wiring Retrofit calls.

---

## 2. Relocation of "Delete Account" Action
- **Issue**: "Delete Account" was previously located on `ProfileFragment`. Moving it to `EditProfileActivity` required relocating dialog handlers and API triggers.
- **Lesson**: When relocating actions between Fragments and Activities, ensure all confirmation dialogs, loading indicators, and session invalidation flows are fully tested in the new container Activity.

---

## 3. Case Activities Authorization (`tasker_id`)
- **Issue**: Modifying case activities or statuses failed with 403/Unauthorized when `tasker_id` was omitted from request parameters.
- **Lesson**: Security policies require explicit inclusion of `tasker_id` in all case activity endpoints for access control verification.

---

## 4. Despacho PIN-based Sign-In Flow
- **Issue**: Despacho legal offices authenticate via a 4-digit numeric PIN rather than standard passwords, followed by a multi-step roster picker for lawyers and staff.
- **Lesson**: Maintain state across the 2-step PIN authentication (`OfficeStaffActivity`) before navigating into `HomeActivity` to prevent invalid authentication tokens.

---

## 5. Firebase & Social Auth Fingerprints
- **Issue**: Google Sign-In and Phone Auth failures in new development environments.
- **Lesson**: Ensure SHA-1 and SHA-256 fingerprints are registered in Firebase Console for all debug keystores and CI build runners (`./gradlew signingReport`).

---

## 6. UI Development Ahead of API Endpoints
- **Issue**: Development blocked while waiting for backend APIs.
- **Lesson**: Build complete UI screens and mock data models (`WebResponseModels.kt`) first. Document exact backend wiring tasks under "Next Steps" in `MobileBacklog.MD`.

---

## 7. Local vs. CI Keystore Configuration
- **Issue**: `validateSigningDebug` failed locally with `Keystore file '/Users/.../app/lexoneCert.jks' not found`. In CI/CD (`deploy.yml`), `lexoneCert.jks` is created dynamically from base64 GitHub secrets and cleaned up after build, so it is not checked into git.
- **Lesson**: `app/build.gradle` checks `if (ksFile.exists())` before configuring custom signing. When `lexoneCert.jks` is missing locally, Gradle falls back to standard Android debug signing (`~/.android/debug.keystore`).

---

## 8. Template Decoupling & Provider Authority
- **Issue**: Residual package references (`com.app.tudoayuda`) in provider authorities or notification channels can cause package collisions or installation conflicts on devices and the Google Play Store.
- **Lesson**: `FileProvider` authority is configured dynamically using `${applicationId}.provider` in `AndroidManifest.xml` and `resValue "string", "file_provider", "${applicationId}.provider"` in `app/build.gradle`. Notification channel IDs use `lexone_notification_channel_id`.
