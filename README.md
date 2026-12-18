# Personal To-Do Mobile Application (GETFLY TECHNOLOGIES Internship Project)

## 1. Project Title
**Personal To-Do App** — Secure Multi-User Task Management System

## 2. Project Overview
Personal To-Do App is a full-stack, multi-user Android productivity application designed for private personal task management. Each user registers and signs in to an isolated account backed by JWT authentication, bcrypt password hashing, and MongoDB ownership enforcement.

This repository delivers:
- **`backend/`**: Complete Node.js + Express.js + MongoDB (Mongoose) REST API with JWT security and automated multi-user privacy tests.
- **`flutter_app/`**: Complete Flutter (Dart) Android client using Provider, Dio, and `flutter_secure_storage` across all 14 screens.
- **`app/`**: Native Android (Kotlin + Jetpack Compose) companion app wired to the same REST API (with an optional On-Device Sandbox mode for instant preview in the AI Studio Streaming Android Emulator).

## 3. Project Objectives
- Provide secure multi-user registration, login, session persistence, and logout.
- Enforce strict backend-level user privacy so each user accesses **only** their own tasks.
- Support complete task CRUD, completion/reopening, priority levels, and due date/time scheduling.
- Deliver a live productivity dashboard with category counts (All, Pending, Completed, Overdue, Upcoming).
- Enable real-time search, filtering, and sorting against database records.

## 4. Key Features
- **Authentication**: Register, Login, Logout, Protected Routes, JWT Bearer tokens, bcrypt hashing.
- **Task Management**: Create, View, Edit, Delete (with confirmation dialog), Complete & Reopen tasks.
- **Dashboard**: Personalized welcome banner, real-time counts for Total, Pending, Completed, Overdue, and Upcoming tasks, plus quick category drill-down.
- **Search, Filter & Sort**: Search by title/description; filter by status, priority, due date, overdue, or upcoming; sort by due date, priority, newest, or oldest; one-tap Clear Filters.
- **Profile Management**: View/edit full name, phone, and bio; change password after verifying current password; logout.

## 5. Technology Stack
- **Mobile Frontend (Flutter)**: Flutter, Dart, Provider, Dio, `flutter_secure_storage`, `intl`
- **Native Android Preview**: Kotlin, Jetpack Compose, Material 3, Retrofit, OkHttp, Moshi, Room, DataStore
- **Backend**: Node.js, Express.js, Helmet, CORS, `dotenv`, `jsonwebtoken`, `bcryptjs`
- **Database**: MongoDB with Mongoose ODM

## 6. System Architecture
```text
+--------------------------+        HTTPS / REST (JSON + JWT)        +-----------------------------+
|  Mobile Client           |  ------------------------------------>  |  Node.js + Express.js API   |
|  (Flutter / Compose)     |  Authorization: Bearer <token>          |  - authMiddleware (JWT)     |
|  - Secure Token Storage  |  <------------------------------------  |  - Ownership Guards         |
+--------------------------+                                         +--------------+--------------+
                                                                                    |
                                                                                    | Mongoose ODM
                                                                                    v
                                                                     +-----------------------------+
                                                                     |  MongoDB Database           |
                                                                     |  - users (unique email)     |
                                                                     |  - tasks (indexed userId)   |
                                                                     +-----------------------------+
```

## 7. Project Folder Structure
```text
.
├── backend/
│   ├── config/db.js
│   ├── controllers/
│   │   ├── authController.js
│   │   ├── taskController.js
│   │   └── userController.js
│   ├── middleware/
│   │   ├── authMiddleware.js
│   │   └── errorMiddleware.js
│   ├── models/
│   │   ├── User.js
│   │   └── Task.js
│   ├── routes/
│   │   ├── authRoutes.js
│   │   ├── taskRoutes.js
│   │   └── userRoutes.js
│   ├── utils/
│   │   ├── dateHelper.js
│   │   ├── jwt.js
│   │   └── validators.js
│   ├── tests/api.test.js
│   ├── .env.example
│   ├── package.json
│   └── server.js
├── flutter_app/
│   ├── lib/
│   │   ├── config/app_config.dart
│   │   ├── models/
│   │   ├── providers/
│   │   ├── screens/
│   │   ├── services/
│   │   ├── theme/app_theme.dart
│   │   ├── utils/
│   │   ├── widgets/
│   │   └── main.dart
│   ├── test/app_test.dart
│   └── pubspec.yaml
├── app/                     # Native Kotlin/Compose Android build target
└── README.md
```

## 8. Database Structure (MongoDB)
### `users` Collection
| Field | Type | Constraints |
|---|---|---|
| `_id` | ObjectId | Primary key |
| `fullName` | String | Required, 2–80 chars |
| `email` | String | Required, unique index, lowercase |
| `password` | String | Required, bcrypt-hashed (`select: false`) |
| `phone` | String | Optional, max 20 chars |
| `bio` | String | Optional, max 240 chars |
| `createdAt` / `updatedAt` | Date | Auto timestamps |

### `tasks` Collection
| Field | Type | Constraints |
|---|---|---|
| `_id` | ObjectId | Primary key |
| `userId` | ObjectId | Ref `User`, required, indexed |
| `title` | String | Required, max 120 chars |
| `description` | String | Optional, max 1000 chars |
| `priority` | String | Enum: `High`, `Medium`, `Low` |
| `dueDate` | String | Required (`YYYY-MM-DD`) |
| `dueTime` | String | Required (`HH:mm` 24-hour) |
| `status` | String | Enum: `Pending`, `Completed` |
| `createdAt` / `updatedAt` | Date | Auto timestamps |

Indexes: `{ userId: 1, status: 1, dueDate: 1 }`, `{ userId: 1, priority: 1 }`, `{ userId: 1, createdAt: -1 }`.

## 9. API Endpoints
### Authentication
- `POST /api/auth/register` — Register user and return JWT + user profile
- `POST /api/auth/login` — Authenticate user and return JWT + user profile
- `GET /api/auth/me` — Return currently authenticated user (Protected)

### Tasks (All Protected + Owner-Verified)
- `POST /api/tasks` — Create task bound to `req.authUserId`
- `GET /api/tasks` — List user tasks (`search`, `status`, `priority`, `dueDate`, `category`, `sortBy`) + dashboard `stats`
- `GET /api/tasks/stats` — Fetch dashboard counts (`total`, `pending`, `completed`, `overdue`, `upcoming`)
- `GET /api/tasks/:id` — Fetch single owned task
- `PUT /api/tasks/:id` — Update owned task
- `PATCH /api/tasks/:id/status` — Mark task Completed or reopen Pending
- `DELETE /api/tasks/:id` — Permanently delete owned task

### User Profile (All Protected)
- `GET /api/users/profile` — Get authenticated user's profile
- `PUT /api/users/profile` — Update full name, phone, and bio
- `PUT /api/users/change-password` — Verify current password and update password

## 10. Authentication Workflow
1. Client submits registration or login credentials.
2. Backend validates input and hashes/verifies password with `bcryptjs` (salt rounds: 12).
3. Server signs a JWT containing `{ userId }` and returns it to the client.
4. Client stores the token securely (`FlutterSecureStorage` / DataStore) and attaches `Authorization: Bearer <token>` on subsequent requests.
5. `authMiddleware` verifies the token, loads the user, and attaches `req.authUserId` to the request.

## 11. User Privacy and Security Implementation
- **JWT Identity Extraction**: User identity is read exclusively from the verified JWT (`req.authUserId`); any `userId` supplied in request bodies or query strings is ignored.
- **Ownership Queries**: Every single-task endpoint queries `Task.findOne({ _id: id, userId: req.authUserId })`. Cross-user access attempts return `403 Forbidden`, missing records return `404 Not Found`, and unauthenticated requests return `401 Unauthorized`.
- **Zero Admin / Zero Sharing**: No admin endpoints, no task-sharing endpoints, and no public task lists exist.
- **Injection & Transport Safety**: Strict type checks prevent NoSQL operator injection (`$gt`, `$ne`), regex input is escaped, and Helmet + scoped CORS protect HTTP headers.

## 12. Installation Instructions
Prerequisites: Node.js 20+, MongoDB 6+ (or MongoDB Atlas), Flutter SDK 3.22+, Android Studio / JDK 17.

## 13. Backend Setup
```bash
cd backend
npm install
cp .env.example .env
# Edit .env with your MONGODB_URI and a strong JWT_SECRET
```

## 14. Flutter Setup
```bash
cd flutter_app
flutter pub get
```

## 15. MongoDB Configuration
- Local MongoDB: `mongodb://127.0.0.1:27017/personal_todo_db`
- MongoDB Atlas: `mongodb+srv://<username>:<password>@<cluster>.mongodb.net/personal_todo_db`

## 16. Environment Variables (`backend/.env.example`)
- `PORT=5000`
- `NODE_ENV=development`
- `MONGODB_URI=` (your MongoDB connection string)
- `JWT_SECRET=` (strong random secret key)
- `JWT_EXPIRES_IN=7d`
- `ALLOWED_ORIGINS=` (comma-separated allowed browser origins)

Never commit `.env` or real credentials to GitHub.

## 17. How to Run the Project
**Start Backend:**
```bash
cd backend
npm run dev
```
**Run Flutter App (Android Emulator connects to host via `10.0.2.2`):**
```bash
cd flutter_app
flutter run --dart-define=API_BASE_URL=http://10.0.2.2:5000/api
```

## 18. Screenshots Section
Add captured emulator screenshots after running locally:
- `docs/screenshots/splash_login.png`
- `docs/screenshots/dashboard.png`
- `docs/screenshots/tasks_filter.png`
- `docs/screenshots/task_detail_profile.png`

## 19. Testing Instructions
**Backend API & Multi-User Privacy Suite:**
```bash
cd backend
npm test
```
Tests cover registration, duplicate email rejection, login, protected 401 routes, task CRUD, search/filter/sort, profile & password changes, and strict User A vs User B isolation (403/404).

**Android Unit & Privacy Tests:**
```bash
./gradlew :app:testDebugUnitTest
```

**Flutter Unit Tests:**
```bash
cd flutter_app
flutter test
```

## 20. Future Improvements
- Local push notification reminders for upcoming due times.
- Recurring daily/weekly task schedules.
- Subtasks/checklists within individual tasks.
- Dark mode toggle persisted in user preferences.
