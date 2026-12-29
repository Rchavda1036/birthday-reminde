**[Download Latest APK — v1.1.0 (Universal)](https://github.com/Rchavda1036/birthday-reminde/releases/download/v1.1.0/BirthdayAnniversaryReminder-v1.1.0.apk)**

# Birthday & Anniversary Reminder (Birthday Heads-Up)

A complete, **offline-first native Android app** built with **Kotlin, Jetpack Compose, and Material 3** for tracking birthdays, anniversaries, and meaningful milestones with zero paid services, zero login, zero internet permission, and **strictly no phone contacts access (`READ_CONTACTS`) or Play Protect-restricted permissions**.

## Key Features

- **Manual Birthday & Anniversary Profiles:** Name, Event Type (Birthday / Anniversary), Day & Month (required), Year (optional), Hide Age toggle, optional Reminder Time (defaults to 9:00 AM), Photo Picker avatar stored in app-private storage, Favourite/Priority toggle, Personal Notes, and Custom Wish Message.
- **Modern Adaptive Logo:** Sleek midnight-indigo folded calendar badge with a ribbon-heart emblem and glowing 4-point celebration spark (`mipmap-anydpi-v26` adaptive + Android 13+ monochrome themed icon + crisp PNG fallbacks for older Android versions).
- **Strict Searchable Relationship Dropdown:** `Custom` is always pinned at the top (even while searching), reveals a custom label input, saves custom categories for reuse/filtering, and keeps the full predefined order with sub-options under **Brother** and **Sister**.
- **Reliable Offline Reminders:** Automatic default reminder **7 days before** + on-the-day alert + unlimited custom reminders per person using exact `AlarmManager` alarms backed by a **WorkManager safety net** and `BOOT_COMPLETED` / time-change recovery with same-day deduplication.
- **Smooth 60/120fps & Tablet/Foldable Support:** GPU-composited transitions, retained instant tab switching, off-main-thread filtering/sorting/DB/file parsing, 8 selectable accent color themes (Light / Dark / System), 2-column Home grid and split Calendar view on wide screens/tablets in both portrait and landscape.
- **1-Tap Wishes & Glance Widget:** Send custom messages or templates via WhatsApp, SMS, or Share from profiles and notifications, plus a Light/Dark Jetpack Glance home screen widget showing the next 5 upcoming events.
- **Privacy & Encryption:** Room Database encrypted at rest via **SQLCipher** with a 256-bit passphrase protected by **Android Keystore (AES-256-GCM)**.
- **Import, Export & Cloud/Local Backup (SAF):** CSV (`.csv`), Excel (`.xlsx`), vCard (`.vcf` file-only), and full **AES-256-GCM encrypted backup (`.bhu`)** via Android Storage Access Framework (Local Storage or Google Drive with zero API keys).

## Download Built APK

- **Direct download (v1.1.0 universal APK):** [BirthdayAnniversaryReminder-v1.1.0.apk](https://github.com/Rchavda1036/birthday-reminde/releases/download/v1.1.0/BirthdayAnniversaryReminder-v1.1.0.apk)
- **GitHub Releases:** Open the **Releases** tab to download the universal APK (`armeabi-v7a`, `arm64-v8a`, `x86_64`).

## Release Signing (In-Place Updates)

To sign every release with your permanent keystore (v1 + v2 + v3) so future updates install directly over previous versions, add these 4 secrets in **GitHub Repository → Settings → Secrets and variables → Actions**:
- `ANDROID_KEYSTORE_BASE64` (base64-encoded `.jks`/`.keystore` file)
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

## Local Build

```bash
./gradlew testDebugUnitTest assembleRelease
```
