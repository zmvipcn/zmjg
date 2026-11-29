# Salary Management Native Android App

This is the native Android app for salary tracking, supporting offline usage with automatic sync.

## Tech Stack

- **Language**: Kotlin
- **Architecture**: MVVM + Repository Pattern
- **Database**: Room (SQLite)
- **Network**: Retrofit + OkHttp
- **Dependency Injection**: Hilt
- **UI**: Jetpack Compose (optional) or XML layouts

## Project Setup

### Prerequisites

- Android Studio Arctic Fox or later
- JDK 17
- Android SDK 34 (Android 14)
- Minimum SDK: Android 8.0 (API 26)

### Build Configuration

```gradle-kts
// build.gradle.kts (project level)
plugins {
    id("com.android.application") version "8.2.0" apply false
    id("org.jetbrains.kotlin.android") version "1.9.20" apply false
    id("com.google.dagger.hilt.android") version "2.48" apply false
    id("com.google.devtools.ksp") version "1.9.20-1.0.14" apply false
}
```

### Local Properties

Create `local.properties`:
```properties
sdk.dir=/path/to/your/android/sdk
```

## API Endpoints

The backend provides RESTful APIs at `/api/*`:

### Authentication
- `POST /api/auth/login` - Login
- `GET /api/auth/logout` - Logout  
- `GET /api/auth/me` - Current user info

### Projects
- `GET /api/project/current` - Active projects list
- `POST /api/project/create` - Create new project
- `PUT /api/project/{id}` - Update project
- `POST /api/project/{id}/default` - Set default
- `POST /api/project/{id}/end` - End project
- `GET /api/project/history` - History projects
- `GET /api/project/{id}/detail?year=2026&month=11` - Project detail with calendar

### Work Records
- `POST /api/workrecord/save?project_id=1&date=2026-11-28` - Save single record
- `POST /api/workrecord/batch-save` - Batch save (offline sync)
- `DELETE /api/workrecord/delete?id=123` - Delete record
- `GET /api/workrecord/calendar?project_id=1&year=2026&month=11` - Monthly records

## Running

1. Open this directory in Android Studio
2. Sync Gradle files
3. Connect device/emulator
4. Run `app` module

## Key Features

- **Offline First**: All data stored locally in Room database
- **Auto Sync**: Background service syncs when network available
- **Manual Sync**: One-click sync button in "My" tab
- **Session Management**: Token-based auth with interceptors
- **Permissions**: Location and Camera access requested at runtime
