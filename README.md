# Split View Browser

[English](README.md) | [Español](README.es.md)

A small browser for Android phones, tablets, and TV that displays two independent WebViews at the same time.

It uses Android System WebView to display websites. Available web features and compatibility depend on the WebView version installed on the device. You choose the sites to open; those sites have their own privacy practices. See [PRIVACY.md](PRIVACY.md) for details.

## Features

- Two native WebViews with independent URLs
- Top/bottom layout in portrait and left/right layout in landscape
- Drag the divider between the views to resize them
- Close the second view with its X button to give the first view the full screen
- Draggable, translucent toolbar controls
- Android TV home screen launcher and remote control cursor that hides after three seconds of inactivity
- D-pad scrolling at page edges and remote control toolbar dragging
- Visible focus outline in settings dialogs
- Custom request headers per URL, grouped with each site in the editor
- Immersive fullscreen mode
- JavaScript, DOM storage, cookies, HTTP and HTTPS support
- Keeps the screen awake
- Remembers the selected views and divider position

## Configure sites

The site list is managed directly from the app:

On a fresh install, the two views start at an equal size. The first opens the [project website](https://cgonzalez.github.io/split-view-browser/), and the second opens the [source repository](https://github.com/cgonzalez/split-view-browser). These are the only two initial entries in the URL list.

- Tap the settings button and open **Manage URL list**.
- Use **Add URL** to register a site with a name and a valid HTTP or HTTPS address.
- Each site has one card containing its name, URL, and a collapsible **Headers** section. Add name/value pairs there if the site needs custom request headers. They are sent on the initial page load.
- Edit an entry's name, address, or headers, or use **Delete** to remove it. The list must retain at least one URL.
- Use **Import JSON** or **Scan QR** to receive a shared list. Before importing it, the app lets you replace the current list or add only the new entries.
- Use **Export JSON** to save or share the complete list as a file, or **Show QR** to transfer it quickly to another device. If the list is too large for a QR code, export it as JSON.

After closing the dialog, the sites are available from the selectors for both views. The app remembers the list and the selected sites.

Custom headers are stored locally and included in JSON and QR exports. An export with headers prompts for confirmation because header values may contain credentials. Share such exports only with trusted recipients.

## Android TV remote control

The app appears in the TV app launcher with its own banner. Use the D-pad to move the on-screen cursor and **OK/Enter** to select. The cursor disappears after three seconds without remote activity. At the top or bottom edge of a scrollable page, keep pressing the corresponding arrow to scroll that WebView. Each view scrolls independently.

To reposition a floating toolbar, place the cursor over it, hold **OK** until dragging starts, move it with **Left/Right**, then release **OK**. Press **Back** while dragging to cancel. Settings dialogs show a blue outline around the focused control.

To resize the two views, place the cursor on the divider, hold **OK**, then use **Left/Right** in landscape or **Up/Down** in portrait. Release **OK** to keep the size, or press **Back** to cancel.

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

For a release build, run `./gradlew assembleRelease` with JDK 17. The project does not include a release signing key; Gradle's release APK is unsigned and must be signed with your own key before installation or distribution.

## Security note

Cleartext HTTP traffic is enabled because local devices commonly expose browser interfaces over HTTP. Only add URLs you trust. Avoid exporting or sharing lists containing sensitive header values unless the recipient needs them.


## Author and license

Copyright (C) 2026 Christian González G.  
Contact: chgonzalezg@gmail.com

Split View Browser is free software licensed under GPL-3.0-or-later. See `LICENSE` for the complete license, `NOTICE` for third-party components, and `PRIVACY.md` for privacy information.

Project links:

- Website: https://cgonzalez.github.io/split-view-browser/
- Source: https://github.com/cgonzalez/split-view-browser

The project uses only free and open-source QR dependencies so the same build can be distributed through GitHub, F-Droid, and Google Play.

## Sponsor

You can support the development of Split View Browser through [GitHub Sponsors](https://github.com/sponsors/cgonzalez).
