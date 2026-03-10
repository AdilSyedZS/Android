# PDF Reader - Android App

A modern, feature-rich PDF reader app for Android built with Jetpack Compose and Material Design 3.

## Features

- **PDF Viewing** - Open and view PDF files with smooth scrolling
- **Page Navigation** - Navigate pages with swipe, slider, or go-to-page dialog
- **Zoom Controls** - Pinch-to-zoom and button-based zoom (50% - 500%)
- **Bookmarks** - Save and manage bookmarks across documents
- **Recent Files** - Quickly access previously opened PDFs
- **Dark Mode** - Toggle between light and dark themes
- **Horizontal/Vertical Scroll** - Choose your preferred reading orientation
- **File Info** - View document metadata (name, size, page count)
- **External File Support** - Open PDFs from other apps via share/open intents
- **Edge-to-Edge UI** - Modern immersive design with transparent system bars

## Architecture

The app follows a clean MVVM architecture:

```
com.pdfreader.app/
├── data/
│   ├── model/          # Data classes (PdfDocument, Bookmark, RecentFile)
│   └── repository/     # DataStore-based preferences repository
├── ui/
│   ├── theme/          # Material 3 theming (colors, typography)
│   ├── components/     # Reusable composables (PdfPageView, Dialogs)
│   ├── screens/        # Screen composables (HomeScreen, PdfViewerScreen)
│   ├── viewmodel/      # ViewModel with state management
│   └── MainActivity.kt # Single activity entry point
├── util/               # PDF renderer helper, file utilities
└── PDFReaderApp.kt     # Application class
```

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose with Material Design 3
- **PDF Rendering**: Android PdfRenderer API (no third-party dependencies)
- **State Management**: StateFlow + Compose collectAsState
- **Navigation**: Single-activity with state-based navigation
- **Persistence**: DataStore Preferences with Gson serialization
- **Min SDK**: 26 (Android 8.0)
- **Target SDK**: 34 (Android 14)

## Building

### Prerequisites

- Android Studio Hedgehog (2023.1.1) or later
- JDK 17
- Android SDK 34

### Build Steps

1. Clone the repository
2. Open in Android Studio
3. Sync Gradle and build
4. Run on device or emulator

```bash
./gradlew assembleDebug
```

## Permissions

- `READ_EXTERNAL_STORAGE` (Android 12 and below only) - for accessing PDF files

## Screenshots

The app features:
- A clean home screen with tabs for Recent Files and Bookmarks
- A full-featured PDF viewer with overlay controls
- Material You dynamic theming support on Android 12+

## License

This project is open source and available under the MIT License.
