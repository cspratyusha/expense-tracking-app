# Expense Tracking Android App (Java)

This is an Android MVP for personal expense management with OCR-assisted bill entry.

## Features
- Manual expense recording (amount, category, date, notes, service)
- Bill/document upload (image and PDF URI linking)
- OCR for image bills with auto-filled amount/category/notes (ML Kit Text Recognition)
- Monthly total + category-wise spending summary
- Budget and category limits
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

## Core Files
- `app/src/main/java/com/expensetracker/app/MainActivity.java`
- `app/src/main/java/com/expensetracker/app/data/ExpenseRepository.java`
- `app/src/main/java/com/expensetracker/app/data/AppDatabase.java`
- `app/src/main/java/com/expensetracker/app/service/OcrParser.java`
