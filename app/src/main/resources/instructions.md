# LexOne Android Backend & Services Migration Instructions

This file documents the changes made to point the Android application to the new LexOne backend and relocation of services.

## 1. Backend Configuration

The application now includes a base URL for the new Node-based Web API.

- **File**: `app/src/main/java/com/app/lexone/utils/Constants.kt`
- **Constant**: `WEB_API_URL`
- **Value**: `https://lex-one.online/web/api/v1/`

All new modules (Clients, Cases, Calendar) should use this base URL for their API calls.

## 2. Service Relocations

### Delete Account
In alignment with the web version, the "Delete Account" functionality has been moved from the main profile menu to the Account Settings (Edit Profile) screen.

- **Previous Location**: `ProfileFragment` (Main menu)
- **New Location**: `EditProfileActivity` (Bottom of the scrollable settings)

## 3. New Modules (In Progress)

The following modules are planned for replication from the web version:

- **Clients**: CRM-lite view for lawyers.
- **Cases**: Tracking legal engagements with document management and activity history.
- **Calendar**: Agenda view for client meetings and court visits.
- **AI Search**: Chat-style lawyer discovery UI.

Developers should build the UI/navigation for these modules using mock data initially (matching the shapes defined in `LexOneWeb-API/MobileBacklog.MD`) and wire them to the real endpoints under `WEB_API_URL` as they become available.

## 4. Authentication

The app uses Firebase for Phone/Social login. For a new company setup, ensure the `google-services.json` is updated and SHA-1 hashes are registered in the Firebase Console.
