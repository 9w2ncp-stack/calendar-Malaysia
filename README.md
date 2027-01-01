# Kalendar Malaysia

A free, open-source native Android calendar for Malaysia.

## Build status
- Android APK build pipeline: GitHub Actions.
- Latest verified build at the time of this update: successful debug APK build on commit `d0496f1`.
- Calendar dataset for 2027 added in `app/src/main/assets/calendar_2027.json`.

## Current foundation
- Kotlin and Jetpack Compose.
- Original Malay-first interface.
- Monthly calendar with date selection and month navigation.
- Free GitHub Actions APK build workflow.
- Initial 2027 federal holiday dataset and KPM school term/break dates, with source references and caveats.

## Roadmap (not yet complete)
1. State selection and correct state-specific public holiday filtering.
2. Render public holidays and school breaks directly in calendar and event list.
3. Hijri calendar with clearly identified estimated dates and official-date corrections.
4. Prayer-time calculations by selected location and recognized Malaysian authority parameters.
5. Local reminders, notification channels, exact alarm handling and reboot rescheduling.
6. User-created events, search, widgets and export/import.
7. Offline-first data and update mechanism with source/version labels.
8. UI, accessibility, device compatibility and end-to-end QA.

## Official/source references
- KPM Academic Calendar 2027: https://www.kabinet.gov.my/storage/2026/12/Kalendar-Akademik-Tahun-2027.pdf
- Kelantan Government 2027 public holiday circular: https://support.kelantan.gov.my/images/Pekeliling/kelepasanAm/HariKelepasanAMKerajaanNegeriBagiTahun2027.pdf
- KPM circular landing page: https://www.moe.gov.my/surat-siaran-kpm-bil1-tahun-2027-kalendar-akademik

## Data accuracy
Dates dependent on moon sighting are marked as subject to official announcement. The current JSON is an initial reference dataset, not a complete authoritative state-by-state gazette. Do not use it as a definitive legal/HR holiday calendar until state-specific gazettes are checked and implemented.

## Build APK for free
1. Open the **Actions** tab.
2. Select **Build Android APK**.
3. Run **Run workflow**, or push a commit to `main`.
4. Download the `Kalendar-Malaysia-debug` artifact from the successful workflow run.

## License
Project licensing will be selected after reviewing all bundled data sources and third-party dependencies.
