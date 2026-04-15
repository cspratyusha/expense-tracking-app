# Expense Tracking Android App (Java)

This is an Android MVP for personal expense management with OCR-assisted bill entry.

## Features
- OTP login screen with backend auth token
- Backend expense sync API integration
- Manual expense recording (amount, category, date, notes, service)
- Bill/document upload (image and PDF URI linking)
- OCR for image bills with auto-filled amount/category/notes (ML Kit Text Recognition)
- Monthly total + category-wise spending summary
- Monthly charts (pie chart + six-month trend bar chart)
- Budget and category limits
- Budget breach notifications (near 90% and exceeded)
- Frequency-based spending control (weekly cap per service like Swiggy)
- Smart affordability assistant
- Savings goal tracking

## Tech Stack
- Language: Java
- UI: Android XML Views (Android SDK)
- Database: Room (SQLite)
- OCR: Google ML Kit Text Recognition

> Note: Tess4J is primarily desktop/server-oriented and not ideal for Android APK deployment. For easy Android deployment, this app uses on-device ML Kit OCR.

## Run
1. Open project in Android Studio.
2. Let Gradle sync.
3. Run on emulator/device (API 26+).

## Backend setup for OTP login and sync
1. Update `BACKEND_BASE_URL` in `app/build.gradle` with your server URL.
2. Implement these endpoints on backend:
   - `POST /api/auth/send-otp` with body `{ "phoneNumber": "+91..." }`
   - `POST /api/auth/verify-otp` with body `{ "phoneNumber": "+91...", "otp": "123456" }`
     - Return `{ "success": true, "token": "jwt_token_here" }`
   - `POST /api/expenses` with `Authorization: Bearer <token>`
3. Relaunch app and login from `LoginActivity`.

## If app closes immediately
1. Uninstall old app build from the device/emulator.
2. Rebuild and run again.
3. Check Logcat for `MainActivity` tag if startup still fails.

## APK Release Setup (Signed APK)
1. Generate or copy your keystore to `keystore/release-keystore.jks`.
2. Copy `signing.properties.example` to `signing.properties`.
3. Fill real values in `signing.properties`:
   - `storeFile`
   - `storePassword`
   - `keyAlias`
   - `keyPassword`
4. Build signed APK:
   - Android Studio: `Build > Generate Signed Bundle / APK > APK`.
   - Or terminal: `./gradlew assembleRelease` (Windows: `gradlew.bat assembleRelease`).
5. Output APK path:
   - `app/build/outputs/apk/release/app-release.apk`

## Core Files
- `app/src/main/java/com/expensetracker/app/MainActivity.java`
- `app/src/main/java/com/expensetracker/app/data/ExpenseRepository.java`
- `app/src/main/java/com/expensetracker/app/data/AppDatabase.java`
- `app/src/main/java/com/expensetracker/app/service/OcrParser.java`
- `app/src/main/java/com/expensetracker/app/service/NotificationHelper.java`
