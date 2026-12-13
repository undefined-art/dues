# Architecture

Two native apps over one contract. Native UI keeps the binaries small (about 1.4 MB for the
Android release APK) and leaves no cross-platform framework to upgrade.

    shared/assets/strings.json   all user-facing text, bundled by both apps
    shared/fixtures.json         test vectors both test suites run
    ios/Core                     Swift package: model, schedule, storage (no UI imports)
    ios/App                      SwiftUI screens, notifications
    android/app/.../core         the same logic in plain Kotlin
    android/app/.../ui           Compose screens

Dependencies point one way: screens → app model → core.

## Rules

- A change to logic goes into both cores and gets a row in `fixtures.json`.
- A new string needs all four languages; a test checks this.
- The manifest requests no `INTERNET` permission. Adding one breaks the privacy promise.

## Data

`{"version": 1, "subscriptions": [...]}`. Amounts are integers in hundredths, so only currencies
with two decimal places are offered. Dates are `yyyy-MM-dd` without a time zone. Import validates
the whole file before changing anything and merges by `id`. A stored file that cannot be read is
renamed, never overwritten. A format change must raise `version` and keep reading version 1.

## Reminders

iOS schedules the next 60 notifications and refills them on every launch, so a user who does not
open the app for a very long time eventually stops receiving them. Android keeps one inexact alarm
and schedules the next one when it fires, which needs no exact-alarm permission but can be late by
some minutes while the device is dozing.

## Backups

The system backup (iCloud, Android Auto Backup) includes the data file if the user has it enabled.
