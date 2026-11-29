# Zero Trust

**Zero Trust** is an Android application designed to screen incoming phone calls and help users control which calls are allowed.

## Overview

The application uses Android's Call Screening Service to handle incoming calls according to the user's selected setting.

When call screening is enabled:
- Incoming calls from numbers saved in contacts are allowed.
- Incoming calls from numbers not found in contacts are rejected.

When call screening is disabled:
- Incoming calls are allowed without contact-based filtering.

## Features

- Android call screening integration.
- Contact-based call filtering.
- Enable and disable call screening from the application interface.
- Minimalist dark interface.
- Built with Kotlin and Jetpack Compose.

## Requirements

- Android device.
- Permission to access contacts.
- Android Call Screening role granted to the application.

## Build

1. Clone this repository.
2. Open the project in Android Studio.
3. Allow Gradle to sync.
4. Build the application using **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## Project Information

- **Project:** Zero Trust
- **Package:** `com.zerotrust`
- **Platform:** Android
- **Language:** Kotlin
- **UI:** Jetpack Compose

## Status

The project is under active development.

## License

This project is licensed under the MIT License.
See the [LICENSE](LICENSE) file for details.