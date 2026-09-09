# LexOne Android — Quick Start & Publishing Guide

Follow this step-by-step checklist ordered by priority to set up accounts, configure services, and publish the LexOne Android app (`com.app.lexone`) to the Google Play Store as fast as possible.

---

## 🚀 Step 1: Create Release Keystore & Extract SHA-1 (Priority 1)

Before configuring Firebase or Google Play Console, generate your release signing key.

1. **Generate `lexoneCert.jks` in Terminal**:
   Run this command from the project root directory:
   ```bash
   keytool -genkey -v -keystore app/lexoneCert.jks -alias key0lexone -keyalg RSA -keysize 2048 -validity 10000
   ```
   *   **Default Password**: `LexOne#123` (or set custom passwords and store them securely).

2. **Extract SHA-1 and SHA-256 Fingerprints**:
   Run the signing report command to display your signing certificate fingerprints:
   ```bash
   ./gradlew signingReport
   ```
   *   Copy the **SHA-1** and **SHA-256** values for both `debug` and `release` variants. You will paste these into Firebase in Step 3.

---

## 📱 Step 2: Google Play Developer Account Setup (Priority 2)

Required to publish the app on the Google Play Store.

1. **Create Account**: Go to [Google Play Console](https://play.google.com/console) ($25 one-time registration fee).
2. **Create New App**:
   *   App Name: **LexOne**
   *   Default Language: Spanish (`es-ES`) or English (`en-US`)
   *   App or Game: **App**
   *   Free or Paid: **Free**
3. **Set Package Name**: Ensure package name matches `com.app.lexone`.
4. **Complete Store Listing**: Fill in App description, short description, app icon (512x512), feature graphic (1024x500), privacy policy URL (`https://lex-one.online/privacy`), and screenshots.

---

## 🔥 Step 3: Firebase Console Setup (Priority 3)

Required for Google Sign-In, Phone Authentication, and FCM Push Notifications.

1. **Create Firebase Project**:
   *   Go to [Firebase Console](https://console.firebase.google.com/).
   *   Create a new project named **LexOne**.
2. **Add Android App**:
   *   Package Name: `com.app.lexone`
   *   App Nickname: `LexOne Android`
   *   Add SHA-1 fingerprint (copied from Step 1).
3. **Download `google-services.json`**:
   *   Download the file and save it in the project at `app/google-services.json`.
4. **Enable Authentication Providers**:
   *   Go to **Build > Authentication > Sign-in method**.
   *   Enable **Google Sign-In**.
   *   Enable **Phone Authentication**.
5. **Add Release SHA-1 & SHA-256**:
   *   Go to **Project Settings > General > Your apps > Android app**.
   *   Add both debug and release SHA-1 / SHA-256 fingerprints.

---

## 🔑 Step 4: Google Cloud Platform (GCP) & API Access (Priority 4)

Linked automatically to your Firebase project.

1. **Google Play Console API Access (For Automated CI/CD Publishing)**:
   *   Go to Google Cloud Console ([console.cloud.google.com](https://console.cloud.google.com/)).
   *   Select the Firebase `LexOne` project.
   *   Go to **IAM & Admin > Service Accounts** -> Create Service Account (Name: `lexone-fastlane`).
   *   Grant Role: **Editor** / **Service Account User**.
   *   Create a **JSON Key** -> Download as `lexone-service-account.json`.
   *   In Google Play Console, go to **Settings > API Access** -> Link the service account and grant "Admin / Release Manager" permissions.

---

## 💳 Step 5: Stripe Account Setup (Priority 5)

Required for attorney subscription plans and service billing.

1. Create or log into [Stripe Dashboard](https://dashboard.stripe.com/).
2. Obtain your **Publishable Key** (`pk_live_...` or `pk_test_...`) and **Secret Key** (`sk_live_...`).
3. Provide the Secret Key to the backend API (`LexOneWeb-API`).

---

## 🌐 Step 6: Social Login — Facebook (Optional)

*Optional: Only required if Facebook Sign-In is enabled.*

1. Create an app on [Facebook Developers Portal](https://developers.facebook.com/).
2. Add product **Facebook Login for Android**.
3. Set package name to `com.app.lexone` and enter Key Hash (generated from `lexoneCert.jks`).
4. Update `app/src/main/res/values/strings.xml` with `facebook_app_id` and `facebook_client_token`.

---

## 🤖 Step 7: Automated Deployment via GitHub Actions (Priority 6)

The project includes an automated deployment pipeline in `.github/workflows/deploy.yml`.

To enable automated Play Store releases on `git push main`:

1. **Convert Keystore to Base64**:
   ```bash
   base64 -i app/lexoneCert.jks -o keystore_base64.txt
   ```
2. **Add GitHub Repository Secrets**:
   Go to your GitHub repo -> **Settings > Secrets and variables > Actions** and add:

   | Secret Name | Value |
   | :--- | :--- |
   | `BASE64_KEYSTORE` | Contents of `keystore_base64.txt` |
   | `KEYSTORE_PASSWORD` | `LexOne#123` (or your keystore password) |
   | `KEY_ALIAS` | `key0lexone` |
   | `KEY_PASSWORD` | `LexOne#123` (or your key password) |
   | `SERVICE_ACCOUNT_JSON` | Contents of `lexone-service-account.json` |

---

## 🛠️ Step 8: Build Verification Commands

Before pushing or uploading to Google Play Console, run local verification:

- **Build Debug APK**:
  ```bash
  ./gradlew clean app:assembleDebug
  ```
- **Build Release App Bundle (.aab) for Google Play**:
  ```bash
  ./gradlew clean app:bundleRelease
  ```
  *Output location*: `app/build/outputs/bundle/release/app-release.aab`
