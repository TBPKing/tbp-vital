# TBP Vital

**TBP Vital** is a full-stack nutrition and fitness tracking application. It helps users record meals, monitor calories and macronutrients, set personalized nutrition targets, plan meals, and follow body-weight progress over time.

The project consists of a Spring Boot REST API, a PostgreSQL database, and a cross-platform mobile application built with React Native and Expo.

## Features

### Account and profile

- User registration and JWT-based authentication.
- Email verification before a newly registered account can sign in.
- Resend verification email when needed.
- Unique display names and editable profile information.
- Profile photo upload, display, and removal.
- Account deletion protected by password confirmation; associated personal data is deleted through database relationships.

### Food and meal tracking

- Search and browse a food catalogue with nutritional information.
- Barcode-based food lookup.
- Daily food diary with meals and meal items.
- Favorites for frequently used foods.
- Saved meals that can be added to the diary.
- Meal planning for selected dates, with the ability to mark a planned meal as consumed.
- Optional food catalogue import from Open Food Facts data.

### Nutrition and progress

- Automatic nutrition-goal calculation based on the user's profile and activity settings.
- Manual nutrition-goal editing and reset to automatic targets.
- Daily calorie and macronutrient summaries.
- Nutrition history and statistics for supported date ranges.
- Body-weight entries, history, and progress chart.

### Security and data integrity

- JWT access tokens and protected user-specific API operations.
- Request validation and centralized error handling.
- User-scoped data access for personal resources.
- Versioned database schema managed by Flyway.
- Cascade deletion for account-owned data where appropriate.
- Integration tests for authentication, profile, food, meals, nutrition, meal planning, favorites, saved meals, and weight tracking.

## Technology stack

| Area | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 4.2.0, Spring MVC |
| Security | Spring Security, OAuth2 Resource Server, JWT |
| Persistence | Spring Data JPA, Hibernate |
| Database | PostgreSQL 16 |
| Database migrations | Flyway |
| Validation | Jakarta Bean Validation |
| Email delivery | Resend API |
| Food data | Open Food Facts import support |
| Mobile | React Native 0.88, Expo SDK 58, Expo Router |
| Language | TypeScript |
| Local infrastructure | Docker, Docker Compose |
| Backend tests | Maven Wrapper, Spring Boot Test, JUnit |
| Frontend checks | TypeScript compiler, Expo ESLint |

## Project structure

```text
TBP-Vital/
├── backend/
│   ├── src/main/java/com/tbpvital/
│   │   ├── config/       # Security and application configuration
│   │   ├── favorite/     # Favorite foods
│   │   ├── food/         # Food catalogue and import support
│   │   ├── meal/         # Diary meals and meal items
│   │   ├── mealplan/     # Meal planning
│   │   ├── nutrition/    # Goals, summaries, history, statistics
│   │   ├── profile/      # Profile data
│   │   ├── savedmeal/   # Saved meals
│   │   ├── user/         # Authentication, users, email verification
│   │   └── weight/       # Weight tracking
│   ├── src/main/resources/db/migration/
│   ├── src/test/
│   └── pom.xml
├── frontend/
│   ├── src/app/          # Expo Router screens and navigation
│   ├── src/components/   # Reusable UI components
│   └── package.json
├── docker-compose.yml
├── .env.example
└── README.md
```

## Prerequisites

Install the following tools:

- Git
- Java Development Kit (JDK) 21
- Docker Engine and Docker Compose
- Node.js (LTS) and npm
- Expo Go or an Android/iOS development environment for running the mobile app

Maven does not need to be installed separately because the backend includes the Maven Wrapper.

## Run locally

### 1. Clone the repository

```bash
git clone https://github.com/TBPKing/tbp-vital.git
cd tbp-vital
```

### 2. Configure environment variables

Create a local `.env` file from the example:

```bash
cp .env.example .env
```

Set at least a PostgreSQL password and a strong JWT secret in `.env`:

```env
POSTGRES_PASSWORD=choose_a_local_database_password
JWT_SECRET=replace_with_a_long_random_secret
RESEND_API_KEY=re_your_resend_api_key
RESEND_FROM_EMAIL="TBP Vital <your-verified-sender@example.com>"
APP_PUBLIC_URL=http://localhost:8080
```

A JWT secret can be generated with:

```bash
openssl rand -base64 48
```

Keep `.env` private. It is excluded from Git; never commit API keys, passwords, or other secrets.

### 3. Start PostgreSQL

From the repository root:

```bash
docker compose up -d
```

Docker Compose starts PostgreSQL 16 and creates the `tbp_vital` database with the `tbp_user` database user. The database data is persisted in a Docker volume.

To stop the database container:

```bash
docker compose down
```

To stop it and delete the local database volume as well (destructive):

```bash
docker compose down -v
```

### 4. Start the backend

From the repository root, load `.env` before starting Spring Boot. The application reads its environment variables from the process environment; sourcing `.env` is required when running locally from a shell.

```bash
set -a
source .env
set +a
cd backend
./mvnw spring-boot:run
```

The API is available at `http://localhost:8080`. Flyway applies pending database migrations automatically when the backend starts.

### 5. Configure and start the mobile app

In a second terminal:

```bash
cd frontend
```

Create `frontend/.env` and set the backend URL:

```env
EXPO_PUBLIC_API_URL=http://localhost:8080
```

For a physical phone, replace `localhost` with the LAN IP address of the machine or VM running the backend. The phone and backend host must be reachable on the same network, and port `8080` must be accessible.

Install dependencies and start Expo:

```bash
npm install
npx expo start --clear
```

Open the project using the available Expo workflow for your Android or iOS device/simulator.

## Email verification

New accounts must verify their email address before logging in. Verification links are single-use and expire after 24 hours. The verification token is stored in the database as a hash rather than as the original token. Existing accounts are kept verified by the database migration that introduced email verification.

Email delivery is handled by [Resend](https://resend.com/). Configure these variables in the root `.env` file:

| Variable | Purpose |
|---|---|
| `RESEND_API_KEY` | Resend API key |
| `RESEND_FROM_EMAIL` | Sender identity configured in Resend |
| `APP_PUBLIC_URL` | Base URL used to construct email verification links |

For local testing, `APP_PUBLIC_URL` can point to the local backend. For a deployed application, it must be the publicly reachable backend URL. A production sender requires a domain verified in Resend.

**Resend testing-mode limitation:** a Resend account that has not verified a sending domain may restrict test emails to the account owner's verified address. This is a Resend account restriction, not an application restriction. Verify a domain in Resend before enabling email delivery to arbitrary users in production.

## Running tests and code checks

### Backend tests

From the repository root:

```bash
set -a
source .env
set +a
cd backend
./mvnw clean test
```

The integration-test configuration uses a separate PostgreSQL database named `tbp_vital_test`, so test data is isolated from the normal `tbp_vital` database. Make sure the test database exists and is configured before running the suite.

The project was verified with **55 passing backend tests** during the final feature-validation cycle.

### Frontend checks

From `frontend/`:

```bash
npx tsc --noEmit
npx expo lint
```

Both checks completed successfully during final validation.

## Main REST API

All API routes are under `/api`. Most user-specific routes require a valid JWT access token in the `Authorization: Bearer <token>` header.

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/auth/register` | Register an account |
| `POST` | `/auth/login` | Authenticate and obtain an access token |
| `GET` | `/auth/verify-email?token=...` | Verify an email address |
| `POST` | `/auth/resend-verification` | Request another verification email |
| `GET` | `/auth/username-availability?username=...` | Check display-name availability during registration |
| `GET` | `/users/me` | Get the authenticated user |
| `PUT` | `/users/me` | Update the display name |
| `DELETE` | `/users/me` | Delete the account after password confirmation |
| `POST` | `/users/me/photo` | Upload a profile photo |
| `GET` | `/users/me/photo` | Retrieve the profile photo |
| `DELETE` | `/users/me/photo` | Delete the profile photo |
| `GET`, `PUT` | `/users/me/profile` | Read or update profile details |
| `GET`, `POST`, `PUT`, `DELETE` | `/foods` and `/foods/{id}` | Browse and manage food records |
| `GET` | `/foods/barcode/{barcode}` | Look up a food by barcode |
| `GET`, `POST`, `DELETE` | `/favorites` and `/favorites/{foodId}` | Manage favorite foods |
| `GET`, `POST`, `DELETE` | `/saved-meals` and `/saved-meals/{id}` | Manage saved meals |
| `POST` | `/saved-meals/{id}/add-to-diary` | Add a saved meal to the food diary |
| `GET`, `POST`, `DELETE` | `/meals` and `/meals/{mealId}` | Read, create, and delete diary meals |
| `POST` | `/meals/{mealId}/items` | Add an item to a diary meal |
| `DELETE` | `/meals/{mealId}/items/{itemId}` | Remove an item from a diary meal |
| `GET`, `POST`, `PUT` | `/nutrition/goals` | Read, calculate, or update nutrition goals |
| `POST` | `/nutrition/goals/reset` | Reset goals to automatic values |
| `GET` | `/nutrition/summary` | Get a daily nutrition summary |
| `GET` | `/nutrition/history?startDate=...&endDate=...` | Get nutrition history (up to 90 days) |
| `GET` | `/nutrition/statistics?days=7` | Get nutrition statistics for 7 or 30 days |
| `GET`, `POST`, `DELETE` | `/meal-plans` and `/meal-plans/{id}` | Read, create, and delete meal plans |
| `POST` | `/meal-plans/{id}/consume` | Add a planned meal to the diary |
| `GET`, `POST`, `PUT`, `DELETE` | `/weight` and `/weight/{id}` | Track and manage weight entries |

The table summarizes the main routes; request and response schemas are defined by the backend DTOs.

## Database migrations

Flyway manages the database schema through ordered SQL migrations in `backend/src/main/resources/db/migration/`:

- `V1` – initial application schema
- `V2` – nutrition goal history
- `V3` – favorite foods and saved meals
- `V4` – meal plans
- `V5` – account display name and profile photo
- `V6` – unique display names
- `V7` – email verification
- `V8` – cascade behavior for account deletion

Do not edit an already-applied migration. Add a new versioned migration for subsequent schema changes so that existing databases can validate their migration history.

## Food catalogue import

The backend includes optional import support for Open Food Facts data. The importer is not automatically enabled in the normal local configuration. To run it, configure the import properties for the selected source file and enable `app.food-import.enabled=true` for that run. Use a compatible Open Food Facts export and ensure there is enough disk space and database capacity for the dataset.

## Current project status

The core mobile application and backend features are implemented. The final feature-validation cycle covered account registration and email verification, profile management, food and meal tracking, nutrition goals and history, meal planning, weight tracking, and account deletion.

The repository is suitable for further portfolio presentation and deployment preparation. A production deployment still requires production infrastructure, a publicly reachable backend URL, secure environment-variable configuration, and a verified email sender domain.

## License

No project-wide license has been specified yet. Contact the repository owner before reusing or redistributing the project unless a license is added to the repository.
