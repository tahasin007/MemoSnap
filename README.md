# MemoSnap

MemoSnap is a notes and checklist app for Android, built with Kotlin and Jetpack Compose.
It works offline, needs no account and asks for no permissions.

<p align="center">
  <img src="./assets/home_light.png" alt="Notes in the light theme" width="200" />
  <img src="./assets/editor_light.png" alt="Editing a formatted note" width="200" />
  <img src="./assets/home_dark.png" alt="Notes in the dark theme" width="200" />
  <img src="./assets/checklist_dark.png" alt="A checklist in the dark theme" width="200" />
</p>

## Features

- **Notes and checklists** that save themselves while you type. One can be converted into the other.
- **Text formatting** with a toolbar: bold, italic, strikethrough, headings and lists.
- **Photos** in notes.
- **Categories and tags.** Search by text, or type `#` and a tag name.
- **Priorities, due dates, pinning and an archive.** Due dates are shown, but do not notify you yet.
- **Undo** after deleting a note.
- **Light and dark theme**, with ten note colors that adapt to both.

## Building

You need JDK 17 or later and the Android SDK 37. The app runs on Android 8.0 (API 26) and later.

```bash
git clone https://github.com/tahasin007/MemoSnap.git
cd MemoSnap
./gradlew installDebug
```

To work on it in Android Studio, use a version that supports Android Gradle Plugin 9.1.

Run the checks that GitHub Actions runs on every pull request and every push to `main`:

```bash
./gradlew testDebugUnitTest lintDebug assembleRelease
```

The tests need no device. They run the real ViewModels, screens and database with Robolectric.

## Architecture

The app follows MVVM with a repository layer. [ARCHITECTURE.md](ARCHITECTURE.md) explains the structure,
the main decisions and how to change the database.

## Built with

[Jetpack Compose](https://developer.android.com/compose) and Material 3,
[Navigation](https://developer.android.com/guide/navigation),
[Room](https://developer.android.com/training/data-storage/room),
[Hilt](https://developer.android.com/training/dependency-injection/hilt-android),
[Coil](https://coil-kt.github.io/coil/) and [Robolectric](https://robolectric.org).
