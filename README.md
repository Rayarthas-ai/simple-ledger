# SimpleLedger

SimpleLedger is a small, local-only Android expense tracker for personal daily bookkeeping.

## Goals

- Fast expense entry
- Local Room database only
- No login
- Receipt text translation downloads an on-device English-to-Chinese model when needed; receipt contents are translated on device
- No ads
- No cloud sync
- Network permission is used only for downloading the translation model

## Tech Stack

- Kotlin
- Jetpack Compose
- Room
- ViewModel
- Flow / StateFlow
- DataStore
- Material 3
- Gradle Kotlin DSL

## Current Features

- Quick expense entry with PHP / CNY / USD
- Configurable default currency, with per-record currency override
- Receipt capture and gallery import with on-device Chinese/Latin OCR, amount extraction, and keyword-based category suggestion
- Manual item name, amount, category, date, and currency entry
- Fixed category IDs stored in the database
- Transaction history with edit and delete, including date and item name
- Statistics by week, month, quarter, and year
- Per-currency statistics without mixing currencies
- Current-month versus previous-month expense bar chart
- Category pie chart drawn with Compose Canvas
- Expense trend line chart drawn with Compose Canvas
- Unit tests for money conversion, date ranges, aggregation, and trend zero filling

## Verification

This workspace does not currently include `gradlew`, and the local machine does not expose a `gradle` command. Android build and tests still need to be verified in an Android/Gradle environment:

```bash
./gradlew test
./gradlew assembleDebug
```

See `PROJECT_STATUS.md` for the current implementation status and device verification checklist.
