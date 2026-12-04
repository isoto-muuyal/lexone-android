# Mobile Backlog — Replicate Web (Tasker/Lawyer) Features in LexOneAndroid / LexOneIOS

This file tracks web-only features that need mobile equivalents. Features are built against mock data until backend endpoints are ready.

**Before building any Despacho or Cases screen, read [Endpoints.md](./Endpoints.md)** — it documents every despacho (legal office) and cases endpoint (auth, request/response shapes, and which screen each one powers).

---

## 1. Tasker "Clients" module (new)
**Status: ANDROID COMPLETED**
- **Client List** & **Detail** screens.
- Data: `client_id`, `name`, `email`, `phone`, `address`, `chat_id`, `case_ids`.

---

## 2. Tasker "Cases" module (new)
**Status: ANDROID COMPLETED**
- **Case List** & **Detail** screens.
- Document management & Activity history (chronological interactions).

---

## 3. Tasker "Calendar" module (new)
**Status: ANDROID COMPLETED**
- Agenda view for appointments (online/in-person).

---

## 4. Tasker Home Dashboard changes
**Status: ANDROID COMPLETED**
- [x] Stat cards (Total Tasks, Accepted, Earnings, Completed, Pending Earnings) are tappable links.
- [x] "Mis Clientes" preview section (Android UI entry point added).
- [x] Top search bar for quick Case filtering (Android implemented).
- [ ] "Próximas citas" preview section.

---

## 5. "Find Lawyers" — AI-assisted search
**Status: ANDROID COMPLETED**
- [x] Top-level entry point on Home screen (Android card added).
- [x] Conversational chat-style search screen (Android `FindLawyerFragment` implemented).
- [x] Top search bar leading to AI search (Android implemented).

---

## 9. Dashboard Search Bar (New)
**Status: ANDROID COMPLETED**
- Client dashboard: Top search bar for "Search with AI", navigates to AI conversation screen.
- Lawyer dashboard: Top search bar for "Search cases", filters cases client-side by query words matching reference, description, or client name.

---

## 6. Account Settings — "Delete Account" relocation
**Status: ANDROID COMPLETED**
- [x] Relocated from main profile menu to bottom of "Edit Profile" settings.

---

## 7. Despacho (legal office) accounts + Cases sharing (new)
**Status: ANDROID COMPLETED**
- PIN-based despacho signup/signin (4-digit PIN, not password).
- Post-signin roster picker (assistant vs. one of the lawyers), then per-lawyer PIN signin into the normal tasker dashboard.
- "Agregar abogado" form (seat-capped, upsell message on `409` using `lawyer_seat_price`).
- Case detail "Compartir con colegas" — multi-select sharing with despacho colleagues (`GET /tasker/cases/:tasker_id/colleagues`, `POST /tasker/cases/:case_id/assign`).
- See [Endpoints.md](./Endpoints.md) "Despacho (Legal Office) Accounts" and "Cases" for full endpoint contracts.

---

## 8. Tasker subscription plan (new)
**Status: ANDROID COMPLETED**
- Account Plan screen: trial countdown, storage used/limit bar, Basic vs. Pro plan-selection cards.
- Data/endpoints: `GET /tasker/plan/:tasker_id`, `POST /tasker/plan/:tasker_id` — see [Endpoints.md](./Endpoints.md) "Tasker Subscription Plan".

---

## Next Steps
This section lists tasks to be implemented once the corresponding API functionality is completed in the backend project.

1. **Wiring Clients Module:** Connect the Client List/Detail screens to `/web/api/v1/tasker/clients/:tasker_id`.
2. **Wiring Cases Module:** Connect Case List/Detail and document uploads to `/web/api/v1/tasker/cases/:tasker_id`.
3. **Calendar Integration:** Implement the agenda view using `/web/api/v1/tasker/appointments/:tasker_id`.
4. **AI Search Realization:** Replace simulated matching in `FindLawyersActivity` with the `agent_api/` service once ready.
5. **Despacho + Cases Sharing:** Implement §7 above once design/UX for the PIN-based flow is ready.
6. **Subscription Plan Screen:** Implement §8 above, wiring the Account Plan screen to the real endpoints (already live in `node_api`, no mock needed).

---

## 9. Calendar redesign (new)
**Status: ANDROID COMPLETED**

Month-grid calendar for lawyer appointments:
- Navigate months with prev/next arrows.
- Green dot on days that have at least one appointment (Pending custom view implementation, functional list works).
- Tapping a day expands an appointment list below the grid.
- Tapping an appointment opens a detail sheet (title, date/time, type, link/location, notes).
- "Editar Disponibilidad" button navigates to the Availability screen.

---

## 10. Lawyer Availability screen (new)
**Status: ANDROID COMPLETED**

Weekly schedule screen (Mon–Fri only):
- Toggle switch per day (enabled/disabled).
- When enabled, show start time / end time pickers.
- Save button calls `PUT /web/api/v1/tasker/:tasker_id/availability`.

---

## 12. Case Activities (new)
**Status: ANDROID COMPLETED**

Each case can have a list of activities (tasks/TODOs):
- Description text, due date, status (`en_progreso`, `pausada`, `completada`, `cancelada`).
- Case detail screen shows activities list with status badges.
- Inline form to create a new activity (description, date, status selector).
- Status can be updated inline (tap badge → status picker).

---

## 13. Clickable case rows (new)
**Status: ANDROID COMPLETED**

Any tap on a case row (client name, description, status badge, anywhere) navigates to case detail.

---

## 14. Public lawyer profile page (new)
**Status: ANDROID COMPLETED**

- Shareable URL: `https://lex-one.online/lawyers/:tasker_id`
- "Compartir mi perfil" shortcut on the lawyer's own dashboard header.

---

## 16. Case activities access control (new — security)
**Status: ANDROID COMPLETED**

Mobile app passes `tasker_id` to all case activity endpoints.

---

## 17. Lawyer calendar parity with iOS
**Status: ANDROID COMPLETED**

- Lawyer profile menu contains "Mi calendario" item opening agenda (`CalendarActivity`).
- Availability screen (`EditAvailabilityActivity`) supports all 7 days (always sent with `enabled: false` for days off), slot duration selector (30/45/60/90 min), timezone & device time zone button, preserves `buffer_minutes`, `min_notice_minutes`, `booking_window_days`, shows `is_default` notice, and validates end-after-start time.
- Agenda appointment actions: mark completed, mark no-show, cancel with confirmation, and call client. Hides cancelled appointments and shows status badges.
- Client booking calendar: uses `include_booked=1` with green (available), grey (busy/unavailable), blue (selected) slots, hyphenated booking types (`online`/`in-person`), and automatic slot reloading on HTTP 409 conflict.

---

## 18. Lawyer approval status refresh
**Status: ANDROID COMPLETED**

- Lawyer dashboard (`DashboardFragment`) re-fetches profile on `onResume()` to update `profile_verified` status dynamically without requiring logout.

---

## 19. Subscriptions
**Status: ANDROID COMPLETED**

- Account plan screen (`AccountPlanActivity`) fetches `GET /subscription/me` and displays current plan, status, and renewal/cancel date.
- Complies with Google Play Payments Policy (no external payment links, Basic plan selection kept).

---

## 23. Cédula profesional verification (new)
**Status: ANDROID DONE** (backend, web and iOS also done)

Implemented in: `ui/account/CedulaVerificationActivity.kt` + `activity_cedula_verification.xml`
(new, shared by A and B), `TaskerSignupActivity.kt` (A), `AddLawyerActivity.kt` +
`activity_add_lawyer.xml` (B), `RosterLabels.kt`, `OfficeStaffActivity.kt`,
`DespachoDashboardFragment.kt` (C), `ApiInterface`/`WebApiInterface.verifyCedula`, models in
`WebResponseModels.kt` and `ProfileResponse.errorCode`, strings in `values`, `values-es`, `values-fr`.
D (law office sign-up screen) is still not in the app.

Shared backlog: `../MobileBacklog.MD` §23. Contract (source of truth): `../LexOneWeb-API/CedulaVerification.md`.
iOS reference: `LexOneIOS/LexOne/ViewController/LoginSignup/TaskerSignup/CedulaVerificationPage.swift`.
Web reference: `LexOneWeb-API/web_src/src/components/Cedula/CedulaVerification.js`.

### Goal
No lawyer account can be created without a cédula profesional verified against SEP. The user
uploads the PDF of their cédula; the API reads the number, checks SEP and compares the name the
user typed. Law offices can add **lawyers** (cédula required) or **staff** (no cédula).

### API (already live in the backend code; HTTP is always 200, read `status_code` + `error_code`)

**1. `POST cedula/verify`** on the **mobile** base URL (`/api/v1/`, used by `TaskerSignupActivity`)
and on the **web** base URL (`Constants.WEB_API_URL`, used by `AddLawyerActivity`). No auth.
`multipart/form-data`:

| Part | Required | Value |
|---|---|---|
| `file` | yes | the PDF (`application/pdf`, max 5 MB) |
| `name` | yes | the name typed in the form, trimmed |
| `cedula_number` | no | 4-10 digits; only after `CEDULA_NUMBER_NOT_FOUND` |

Success: `{ status_code: 200, verification_token, expires_in: 3600, cedula: { numero, nombre, primer_apellido, segundo_apellido, nombre_completo, profesion, institucion, anio_registro, tipo } }`

Errors (`error_code` → Spanish text to show; add es/en/fr strings):

| `error_code` | Action / text (es) |
|---|---|
| `CEDULA_NUMBER_NOT_FOUND` | show the number field + hint "No pudimos leer el número en el PDF. Escribe el número de tu cédula." and let the user verify again with `cedula_number` |
| `CEDULA_NUMBER_MISMATCH` | "El número no coincide con el del PDF." |
| `CEDULA_NUMBER_INVALID` | "El número de cédula debe tener de 4 a 10 dígitos." |
| `CEDULA_NOT_FOUND` | "No encontramos esa cédula en el Registro Nacional de Profesionistas." |
| `CEDULA_NAME_MISMATCH` | "El nombre no coincide con el de la cédula. Usa tu nombre como aparece en ella:" + `cedula.nombre_completo` |
| `CEDULA_NOT_LAW_PROFESSION` | "La cédula no corresponde a una licenciatura en Derecho." |
| `CEDULA_ALREADY_REGISTERED` | "Esta cédula ya está registrada en otra cuenta." |
| `CEDULA_FILE_INVALID`, `CEDULA_FILE_TOO_LARGE` | "Sube el PDF de tu cédula (máximo 5 MB)." |
| `CEDULA_TOO_MANY_ATTEMPTS` | "Demasiados intentos. Intenta de nuevo en unos minutos." |
| `CEDULA_SERVICE_UNAVAILABLE` or network error | "No pudimos verificar la cédula en este momento. Intenta más tarde." |
| `INVALID_PARAMS` | show `message` |

Retrofit (add to `ApiInterface` for the mobile base and to `WebApiInterface` for the web base):

```kotlin
@Multipart
@POST("cedula/verify")
fun verifyCedula(
    @Part file: MultipartBody.Part,                 // name "file", filename "cedula.pdf", "application/pdf"
    @PartMap params: HashMap<String, RequestBody>   // "name", optionally "cedula_number"
): Call<CedulaVerifyResponse>
```

Models (`model/WebResponseModels.kt`):

```kotlin
data class CedulaVerifyResponse(
    @SerializedName("status_code") val statusCode: Int,
    @SerializedName("error_code") val errorCode: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("verification_token") val verificationToken: String? = null,
    @SerializedName("cedula") val cedula: CedulaInfo? = null
)
data class CedulaInfo(
    @SerializedName("numero") val numero: String? = null,
    @SerializedName("nombre_completo") val nombreCompleto: String? = null,
    @SerializedName("profesion") val profesion: String? = null,
    @SerializedName("institucion") val institucion: String? = null,
    @SerializedName("anio_registro") val anioRegistro: Int? = null
)
```

**2. `POST tasker/signup`** (mobile, `ApiInterface.taskerSignUp`): add `cedula_token` to the
`requestMap`. New errors: `CEDULA_REQUIRED`, `CEDULA_TOKEN_INVALID` (expired, 1 h),
`CEDULA_NAME_MISMATCH` (name edited after verifying), `CEDULA_ALREADY_REGISTERED`: show the text
and clear the stored token so the user verifies again. Add `@SerializedName("error_code")
val errorCode: String? = null` to `ProfileResponse`. Success response adds `cedula_verified`,
`cedula_number` (optional to store).

**3. `POST despacho/addlawyer`** (web, `WebApiInterface.addLawyer`): add parts `member_type`
(`lawyer` | `staff`) and, for lawyers, `cedula_token`. Response is now a roster member
(`user_id`, `name`, `email`, `member_type`, `areas_of_expertise`, `status`, `cedula_verified`,
`cedula_number`). Add `errorCode`, `memberType`, `cedulaVerified`, `cedulaNumber` to `AddLawyerResponse`.

**4. `GET despacho/roster`**: `lawyers` no longer includes staff; new `staff` array with the same
member shape. Each member has `member_type`, `cedula_verified`, `cedula_number`,
`cedula_profession`. Add `@SerializedName("staff") val staff: List<LawyerRoster> = emptyList()`
to `DespachoRosterResponse` and the new optional fields to `LawyerRoster`.

### Screens

**A. Lawyer sign-up (`ui/account/TaskerSignupActivity.kt`, `activity_tasker_signup.xml`)**
1. Keep the current validation. When it passes, open the cédula step (new
   `CedulaVerificationActivity` or a full-screen bottom sheet) with the trimmed name from `edtName`.
   Skip the step only if a token from the last hour exists **for the same name**.
2. Cédula step UI (same as iOS): intro text, "Nombre a verificar: {name}", button
   "Seleccionar PDF" → `registerForActivityResult(ActivityResultContracts.OpenDocument())`
   with `arrayOf("application/pdf")`; read bytes via `contentResolver.openInputStream(uri)`,
   reject > 5 MB locally; show the file name; "Verificar cédula" button (disabled until a file is
   picked) with a progress indicator; hidden numeric `EditText` (max 10 digits) shown on
   `CEDULA_NUMBER_NOT_FOUND`.
3. On success show "✓ Cédula verificada", `nombre_completo`, número, profesión, institución and a
   "Continuar con el registro" button that returns the token (`setResult` / callback) and then
   calls `callSignup()` with `requestMap["cedula_token"] = token`.
4. Call timeout for `cedula/verify`: 45 s (the SEP lookup can take ~10 s).
5. The name `InputFilter` must keep accented letters (it does today: only emoji + length filters).
6. The Google button (`R.id.btnGoogle`) is empty today: leave it. If it is implemented later for
   lawyers, call the **web** `tasker/socialsignin`; on `status_code 412` / `CEDULA_REQUIRED`
   show the cédula step and repeat the call with `cedula_token`.

**B. Add member (`ui/account/AddLawyerActivity.kt`, `activity_add_lawyer.xml`)**
1. Title "Agregar integrante". At the top, a `RadioGroup`: "Abogado (requiere cédula)" /
   "Staff". Default Abogado.
2. Abogado: name field label "Nombre completo (como en la cédula)", show `edtExpertise`, and the
   same cédula step (reuse the component from A, web base URL) using the typed name. The "Agregar"
   button stays disabled until verified; editing the name clears the token.
3. Staff: hide expertise and the cédula step; send `member_type=staff`, no token.
4. Fix the existing response handling: the API answers HTTP 200 with `status_code` in the
   body. Today `response.isSuccessful` shows "added" even on errors and `response.code() == 409`
   never fires. Check `body.statusCode == 200` for success, `409` with `lawyer_seat_price` for the
   seat limit, and `error_code` starting with `CEDULA` for cédula errors (clear the token).
5. Repeated `areas_of_expertise`: send one part per area (`List<MultipartBody.Part>` built with
   `MultipartBody.Part.createFormData("areas_of_expertise", area)`), not one comma string.

**C. Office roster (`ui/account/OfficeStaffActivity.kt`, `ui/home/tasker/DespachoDashboardFragment.kt`)**
1. Show `lawyers` and then `staff` (section header "Staff"). Staff sign in with their PIN exactly
   like lawyers (`despacho/lawyersignin`).
2. Lawyers with `cedula_verified` show "Cédula {cedula_number}" with a check icon.
3. When lawyer seats are full, still allow adding staff (disable only the "Abogado" option).

**D. Law office sign-up**: there is no Android screen today (`WebApiInterface.despachoSignUp`
is unused); offices register on the web. If a screen is added, it must include the "Primer
abogado del despacho" block: `lawyer_name`, `lawyer_email` (≠ office email), `lawyer_pin` +
confirmation, and the cédula step with `name = lawyer_name`; send `cedula_token`.

### Acceptance criteria
- Lawyer sign-up cannot finish without a verified cédula; the request includes `cedula_token`.
- A PDF without text (photo/scan) asks for the number and verifies with `cedula_number`.
- Each `error_code` above shows its message; expired/invalid token errors force a new verification.
- Changing the name after verifying requires verifying again.
- Add member: lawyer requires cédula; staff does not; staff appear in their own roster section and
  can sign in with their PIN; seat-limit and errors use the body `status_code`.
- es/en/fr strings in `values`, `values-es`, `values-fr`; no hardcoded user-facing text.

### Testing
- Staging must set `CEDULA_ALLOWED_PROFESSIONS=*` to test with a non-law cédula
  (e.g. `12345678` = Jesica Jeanette Menez Matias, Comunicación Humana). In production only law
  degrees pass.
- Name match ignores accents/case/order; the first surname and at least one given name are required
  (`Jesica Menez` ✔, `Jesica Matias` ✘).
- A cédula can only be used once: use a different one per test account, or a fresh DB.
