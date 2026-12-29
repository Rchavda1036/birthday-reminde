**[Download Latest APK (Direct)](https://github.com/Rchavda1036/birthday-reminde/releases/latest/download/app-latest.apk)**

# Birthday Heads-Up

A complete, **offline-first native Android app** built with **Kotlin, Jetpack Compose, and Material 3** for tracking birthdays and anniversaries with zero paid services, zero login, zero internet permission, and **strictly no phone contacts access (`READ_CONTACTS`)**.

## Key Features

- **Manual Birthday & Anniversary Profiles:** Name, Event Type (Birthday / Anniversary), Day & Month (required), Year (optional), Hide Age toggle, optional Reminder Time (defaults to 9:00 AM), Photo Picker avatar stored in app-private storage, Favourite/Priority toggle, Personal Notes, and Custom Wish Message.
- **Strict Searchable Relationship Dropdown:** `Custom` is always pinned at the top (even while searching), reveals a custom label input, saves custom categories for reuse/filtering, and keeps the full predefined order with sub-options under **Brother** and **Sister**.
- **Smart Offline Reminders:** Automatic default reminder **7 days before** + on-the-day alert + unlimited custom reminders per person (`AlarmManager` exact alarms + `BOOT_COMPLETED` / time change / update recovery).
- **Views & 1-Tap Wishes:** Upcoming Home screen (search, sort, filter by favourites / relationship / event type), monthly Calendar view with birthday & anniversary dots, 1-tap **WhatsApp**, SMS, and Share wishes from profiles and notifications.
- **Home Screen Widget:** Jetpack Glance widget showing the next 5 upcoming events with Light/Dark theme support.
- **Privacy & Encryption:** Room Database encrypted at rest via **SQLCipher** with a 256-bit passphrase protected by **Android Keystore (AES-256-GCM)**.
- **Import, Export & Cloud/Local Backup (SAF):**
  - Import & export **CSV (`.csv`)**, **Excel (`.xlsx` via lightweight pure-Kotlin OpenXML)**, and **vCard (`.vcf` file-only)**.
  - Duplicate prevention on import + automatic alarm rescheduling.
  - Full **AES-256-GCM encrypted backup (`.bhu`)** via Android Storage Access Framework (save directly to Local Storage or Google Drive with zero API keys).
- **Automated APK Builds & Releases:** Every push to `main` (or `master`) builds the APK and publishes `app-latest.apk` directly to GitHub Releases via `.github/workflows/release.yml`, while `.github/workflows/build-apk.yml` runs unit tests and saves CI build artifacts.

## Download Built APK

- **One-click download (recommended):** [Download `app-latest.apk`](https://github.com/Rchavda1036/birthday-reminde/releases/latest/download/app-latest.apk)
- **GitHub Releases:** Open the **Releases** tab on GitHub and download `app-latest.apk` directly (no ZIP extraction required).
- **CI Artifacts:** Open the **Actions** tab, click the latest **Build Android Debug APK** workflow run, and download **`Birthday-Heads-Up-debug-apk`**.

## How to publish a new APK release

Every push to `main` or `master` automatically rebuilds and updates the `latest` GitHub Release with the newest `app-latest.apk`. You can also trigger it manually from **Actions → Release Android APK → Run workflow**.

## Local Build

```bash
./gradlew testDebugUnitTest assembleDebug
```
