# KeyTest

Retro-styled Android app that counts volume and media keypress events while the app is in the foreground.

## Features

- Tracks volume up/down and common media buttons
- Live counter display with a terminal-style UI
- No background services or special permissions required

## Requirements

- Android Studio (latest stable)
- JDK 11+
- Android SDK

## Run

1. Open the project in Android Studio.
2. Sync Gradle.
3. Run on a device or emulator.

## Notes

- Power button events are not delivered to regular apps, so they are not tracked.
