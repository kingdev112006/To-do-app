# Personal To-Do App (Flutter Android Frontend)

## Setup
1. Install Flutter SDK (3.22+) and verify with `flutter doctor`.
2. Install packages:
   ```bash
   flutter pub get
   ```
3. Run against local Node.js backend on Android Emulator (`10.0.2.2:5000`):
   ```bash
   flutter run
   ```
   Or point to a custom server:
   ```bash
   flutter run --dart-define=API_BASE_URL=https://your-api.example.com/api
   ```
4. Run unit tests:
   ```bash
   flutter test
   ```
