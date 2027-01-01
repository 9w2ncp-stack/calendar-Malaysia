# Kalendar Malaysia

A free, open-source Android calendar project for Malaysia.

## Current foundation
- Native Android app using Kotlin and Jetpack Compose.
- Original interface design, separate from the supplied reference APK.
- Monthly calendar with selectable dates and month navigation.
- Malay-first interface.
- GitHub Actions workflow builds a debug APK automatically.

## Build APK for free
1. Open the **Actions** tab in this repository.
2. Select **Build Android APK**.
3. Run **Run workflow**, or push a commit to `main`.
4. Download the `Kalendar-Malaysia-debug` artifact from the completed workflow.

## Planned modules
- Malaysian public holidays by state and federal territory.
- KPM school holidays by school group.
- Hijri calendar and Islamic dates.
- Prayer times based on selected location.
- Malaysian festivals and events.
- Local reminders and notifications.
- Offline calendar data.

## Data accuracy
Official holiday and school-holiday dates will be added only after checking authoritative Malaysian government sources. Dates that are estimates or awaiting confirmation must be clearly marked.

## License
Project licensing will be selected after reviewing all bundled data sources and third-party dependencies.
