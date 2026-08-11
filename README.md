# Split View Browser

[English](README.md) | [Español](README.es.md)

A small Android browser that displays two independent WebViews at the same time.

## Features

- Two native WebViews with independent URLs
- Top/bottom layout in portrait and left/right layout in landscape
- Adjustable split from 25% to 75%
- Draggable, translucent settings button
- Immersive fullscreen mode
- JavaScript, DOM storage, cookies, HTTP and HTTPS support
- Keeps the screen awake
- Remembers the selected views and split percentage

## Configure sites

The site list is managed directly from the app:

- Tap the settings button and open **Manage URL list**.
- Use **Add URL** to register a site with a name and a valid HTTP or HTTPS address.
- Tap an existing entry to edit its name or address, or use **Delete** to remove it. The list must retain at least one URL.
- Use **Import JSON** or **Scan QR** to receive a shared list. Before importing it, the app lets you replace the current list or add only the new entries.
- Use **Export JSON** to save or share the complete list as a file, or **Show QR** to transfer it quickly to another device. If the list is too large for a QR code, export it as JSON.

After closing the dialog, the sites are available from the selectors for both views. The app remembers the list and the selected sites.

## Build

Requirements:

- Android Studio with JDK 17
- Android SDK 36
- Internet access for the first Gradle sync

Open the project in Android Studio and run the `app` configuration.

Command-line build, once the wrapper JAR and Android SDK are available:

```sh
./gradlew assembleDebug
```

The debug APK is generated at:

`app/build/outputs/apk/debug/app-debug.apk`

## Security note

Cleartext HTTP traffic is enabled because local devices commonly expose browser interfaces over HTTP. Only add URLs you trust.


## Author and license

Copyright (C) 2026 Christian González G.  
Contact: chgonzalezg@gmail.com

Split View Browser is free software licensed under GPL-3.0-or-later. See `LICENSE` for the complete license, `NOTICE` for third-party components, and `PRIVACY.md` for privacy information.

Temporary project links:

- Website: https://example.com/split-view-browser
- Source: https://github.com/USERNAME/split-view-browser

These placeholders must be replaced before publishing. Donations are intentionally disabled until an official funding page is configured. The project uses only free and open-source QR dependencies so the same build can be distributed through GitHub, F-Droid, and Google Play.
