# TBP Vital

**TBP Vital** is a nutrition and fitness tracking application designed to help users manage their nutrition, monitor their daily food intake, and track body weight over time.

The project is being developed as a full-stack application, with a Java Spring Boot REST API and a React Native mobile frontend.

## Features

### Backend

- User registration and authentication using JWT.
- User account management.
- Personal profile management.
- Personalized nutrition goals.
- Food catalogue with nutritional information.
- Food search and barcode lookup.
- Daily meal logging and meal item management.
- Daily calorie and macronutrient summaries.
- Body weight tracking.
- Input validation and centralized exception handling.
- Database versioning with Flyway.
- Integration tests for core application functionality.

## Technology Stack

| Component | Technologies |
|---|---|
| Backend | Java 21, Spring Boot |
| Security | Spring Security, OAuth2 Resource Server, JWT |
| Database | PostgreSQL 16 |
| Persistence | Spring Data JPA, Hibernate |
| Database migrations | Flyway |
| Validation | Jakarta Bean Validation |
| Testing | Spring Boot Test |
| Mobile frontend (planned) | React Native, Expo, TypeScript |
| Infrastructure | Docker, Docker Compose |
| Version control | Git |

## Project Structure

```text
TBP-Vital/
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/tbpvital/
│   │   │   └── resources/
│   │   │       └── db/migration/
│   │   └── test/
│   └── pom.xml
├── frontend/
├── docs/
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

## Prerequisites

Make sure the following tools are installed:

- Java 21
- Docker
- Docker Compose
- Git

The project includes the Maven Wrapper, so a separate Maven installation is not required.

## Getting Started

### 1. Clone the repository

```bash
git clone <repository-url>
cd TBP-Vital
```

### 2. Configure environment variables

Create your local environment file:

```bash
cp .env.example .env
```

Edit `.env` and configure the database password and a strong JWT secret.

You can generate a JWT secret with:

```bash
openssl rand -base64 48
```

Never commit your `.env` file or expose its secrets.

### 3. Start PostgreSQL

From the project root:

```bash
docker compose up -d
```

This starts a PostgreSQL 16 container using the configuration in `docker-compose.yml`.

### 4. Run the backend

Load the environment variables and start the Spring Boot application:

```bash
cd backend

set -a
source ../.env
set +a

./mvnw spring-boot:run
```

The REST API will be available at:

```text
http://localhost:8080
```

Flyway automatically manages database migrations when the application starts.

## Running Tests

From the `backend/` directory:

```bash
set -a
source ../.env
set +a

./mvnw clean test
```

The backend currently has **14 passing tests**, covering authentication, user profiles, nutrition, meals, and weight management.

## API Endpoints

All endpoints are exposed under `/api`.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/auth/register` | Register a new user |
| POST | `/auth/login` | Authenticate a user |
| GET | `/users/me` | Get current user |
| GET | `/users/me/profile` | Get user profile |
| PUT | `/users/me/profile` | Update user profile |
| GET | `/nutrition/goals` | Get nutrition goals |
| POST | `/nutrition/goals/calculate` | Calculate nutrition goals |
| POST | `/nutrition/goals/reset` | Reset nutrition goals |
| PUT | `/nutrition/goals` | Update nutrition goals |
| GET | `/nutrition/summary` | Get daily nutrition summary |
| GET | `/foods` | List/search foods |
| GET | `/foods/{id}` | Get food details |
| GET | `/foods/barcode/{barcode}` | Find food by barcode |
| POST | `/foods` | Create a food |
| PUT | `/foods/{id}` | Update a food |
| DELETE | `/foods/{id}` | Delete a food |
| POST | `/meals` | Create a meal |
| GET | `/meals` | List meals |
| POST | `/meals/{mealId}/items` | Add an item to a meal |
| DELETE | `/meals/{mealId}/items/{itemId}` | Remove a meal item |
| DELETE | `/meals/{mealId}` | Delete a meal |
| POST | `/weight` | Record body weight |
| GET | `/weight` | List weight records |
| GET | `/weight/{id}` | Get a weight record |
| PUT | `/weight/{id}` | Update a weight record |
| DELETE | `/weight/{id}` | Delete a weight record |

Authenticated endpoints require a valid JWT access token.

## Development Status

The backend REST API is implemented, with database migrations, security configuration, and integration tests.

The React Native frontend and additional project documentation are planned development stages.

This project is actively under development.
