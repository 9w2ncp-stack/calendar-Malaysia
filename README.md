# Kalendar Malaysia

A free, open-source native Android calendar for Malaysia.

## Build status
- Android APK build pipeline: GitHub Actions.
- Official stable baseline: Build #104 (v1.0.1), user-confirmed on 2027-01-02.
- Integrated six-phase candidate: v1.1.0 (versionCode 3), under development on `feature/settings-backup-full-icon`; not yet approved as stable.
- Calendar dataset for 2027 added in `app/src/main/assets/calendar_2027.json`.

## Current foundation
- Kotlin and Jetpack Compose.
- Original Malay-first interface.
- Monthly calendar with date selection and month navigation.
- Free GitHub Actions APK build workflow.
- Initial 2027 federal holiday dataset and KPM school term/break dates, with source references and caveats.

## Integrated v1.1.0 candidate

Latest compile repair: the Android exact-alarm settings intent now assigns its package URI to the intent's own `data` property (avoids shadowing the calendar JSON state).
The six upgrade tracks are being integrated into one candidate release rather than split into separate APK releases. Existing calendar data, local event records and JSON backup format must remain compatible.

- Exact reminder alarms are used when Android grants exact-alarm access; otherwise the app retains an inexact fallback and exposes the Android access screen.
- Existing state-aware holiday/school-break calendar, Hijri estimate labels, JAKIM zone timetable, personal events, offline JSON backup/restore and theme/language settings remain in the integrated QA scope.
- Build #104 remains the official baseline until the v1.1.0 signed APK passes build and device QA and the user confirms it.

## Roadmap (not yet complete)
1. State selection and correct state-specific public holiday filtering.
2. Render public holidays and school breaks directly in calendar and event list.
3. Hijri calendar with clearly identified estimated dates and official-date corrections (moon-sighting dates remain subject to Malaysian announcements).
4. Prayer-time schedules by selected JAKIM zone, with GPS-assisted zone selection and offline cache.
5. Local reminders, notification channels, exact alarm access handling and reboot/package-replacement rescheduling.
6. User-created events, search, widgets and export/import.
7. Offline-first data and update mechanism with source/version labels.
8. UI, accessibility, device compatibility and end-to-end QA.

## Official/source references
- KPM Academic Calendar 2027: https://www.kabinet.gov.my/storage/2026/12/Kalendar-Akademik-Tahun-2027.pdf
- Kelantan Government 2027 public holiday circular: https://support.kelantan.gov.my/images/Pekeliling/kelepasanAm/HariKelepasanAMKerajaanNegeriBagiTahun2027.pdf
- KPM circular landing page: https://www.moe.gov.my/surat-siaran-kpm-bil1-tahun-2027-kalendar-akademik

## Data accuracy
Dates dependent on moon sighting are marked as subject to official announcement. The current JSON is an initial reference dataset, not a complete authoritative state-by-state gazette. Do not use it as a definitive legal/HR holiday calendar until state-specific gazettes are checked and implemented.

## Build signed release APK
1. Open the **Actions** tab.
2. Select **Build Android APK**.
3. Run **Run workflow**, or push to the working feature branch.
4. Download `Kalendar-Malaysia-release` only after the workflow succeeds. Keep signing secrets private.

## License
Project licensing will be selected after reviewing all bundled data sources and third-party dependencies.
