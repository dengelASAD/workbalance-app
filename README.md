# WorkBalance

WorkBalance is an Android workforce-management app for employee records, temporary coverage planning, duty assignments, and payroll review. It is built with Java and Android views, stores core app data in SQLite, and offers optional Firebase-backed features.

## Screenshots

| Roles | HR | Department manager | Finance | Employee |
| --- | --- | --- | --- | --- |
| ![Role selection](screenshots/roles.png) | ![HR dashboard](screenshots/HR.png) | ![Manager dashboard](screenshots/Manager.png) | ![Finance dashboard](screenshots/Finance.png) | ![Employee dashboard](screenshots/Employee.png) |

## Features

- Role-based screens for HR administrators, department managers, finance managers, and employees.
- Employee directory with create, view, update, and delete workflows.
- Skill- and capacity-based matching for temporary coverage requests.
- Team duty assignment, employee consent, handover notes, and hours tracking.
- Payroll review and employee feedback workflows.
- SQLite persistence for core features; these features work offline.
- Optional Firebase Authentication, Cloud Firestore, and Realtime Database integrations.

## Technology

- Java 17
- Android Gradle Plugin 8.7.3 and Gradle 8.9 (Gradle Wrapper included)
- Android SDK 34; minimum Android version 7.0 (API 24)
- SQLite, AndroidX, Material Components, and optional Firebase services

## Build and run

### Requirements

- Android Studio with JDK 17
- Android SDK Platform 34 and Android SDK Build Tools 34.0.0
- Internet access for the first Gradle sync and dependency downloads

### Android Studio

1. Clone this repository and open its root folder in Android Studio.
2. Select JDK 17 for Gradle and install the required Android SDK components if prompted.
3. Sync the project, then run the `app` configuration on an API 24+ device or emulator.

### Command line

On Windows:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

On macOS or Linux:

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/`.

## Firebase (optional)

The checked-in `app/google-services.json` is a placeholder for the package `com.workbalance.app`; it is not connected to a live Firebase project. To use cloud features, create your own Firebase project, register this Android package, and replace the placeholder with your project's configuration. Enable only the Firebase services you use and configure security rules that enforce the access your application requires. Do not use permissive development rules with real data.

SQLite-based features continue to work without Firebase. Cloud features require a valid project configuration and network access.

## Sample data and privacy

The bundled database files provide fictional demonstration employees and payroll records. Seeded demo accounts use the shared password `demo123`; use these accounts only with the sample data. Never commit real employee, account, or payroll information to a public repository. Database exports can contain account and payroll data, so keep exported files private.

## Contributing

Bug reports and improvements are welcome. When opening an issue, include the Android version, steps to reproduce, and expected versus actual behavior. Run the unit tests before submitting a change.

## License

No license is currently included. Public visibility does not grant permission to reuse, modify, or redistribute this project. Add a license if you want to grant those permissions.
