# LexOne Android — Project Setup for New Company

This guide explains how to set up the necessary Google and Firebase services for the LexOne Android app as a new company.

## 1. Google Cloud Console Setup

1.  **Create a New Project:**
    *   Go to the [Google Cloud Console](https://console.cloud.google.com/).
    *   Create a new project named "LexOne".
2.  **Enable APIs:**
    *   Enable **Google Maps Platform** (Maps SDK for Android).
    *   Enable **Places API**.
    *   Enable **Geocoding API**.
3.  **Generate API Key:**
    *   Go to **APIs & Services > Credentials**.
    *   Create an **API Key**.
    *   Restrict the key to the Android app using your package name (`com.app.lexone`) and SHA-1 certificate fingerprint.
    *   Update `app/src/main/res/values/strings.xml` (the `google_android_geo_api_key` or similar if applicable) and `AndroidManifest.xml` with this key.
4.  **Configure OAuth Consent Screen:**
    *   Required for Google Sign-In.
    *   Set the user type to "External" and fill in the required company details.

## 2. Firebase Console Setup

1.  **Create a Firebase Project:**
    *   Go to the [Firebase Console](https://console.firebase.google.com/).
    *   Create a new project and link it to your Google Cloud project.
2.  **Add Android App:**
    *   Register your app using the package name: `com.app.lexone`.
    *   Download the `google-services.json` file and place it in the `app/` directory.
3.  **Register Certificate Fingerprints:**
    *   In Project Settings, add the SHA-1 and SHA-256 fingerprints for your debug and release signing keys.
    *   You can get these by running: `./gradlew signingReport`.
4.  **Enable Authentication Providers:**
    *   Go to **Build > Authentication > Sign-in method**.
    *   Enable **Google** (uses the Web Client ID from the OAuth section).
    *   Enable **Phone** (requires SHA-1 registration).
    *   Enable **Facebook** (requires setup on the [Facebook Developers Portal](https://developers.facebook.com/)).

## 3. Social Login (Facebook)

1.  Create a new app on the Facebook Developers portal.
2.  Add "Facebook Login" as a product.
3.  Add the Android platform with package `com.app.lexone` and your Key Hash.
4.  Update `app/src/main/res/values/strings.xml` with your `facebook_app_id` and `facebook_client_token`.

## 4. Map & Places Configuration

Ensure the `google-services.json` is correctly integrated. The `secrets-gradle-plugin` is used in this project to manage the Google Maps API key securely.
- Add your API Key to `local.properties` as `MAPS_API_KEY=YOUR_KEY`.

## 5. Stripe Setup

1.  Create a [Stripe Account](https://stripe.com/).
2.  Obtain your **Publishable Key** and **Secret Key**.
3.  Register the Publishable Key in the Attorney profile within the app or provide it via the Admin panel if applicable.
