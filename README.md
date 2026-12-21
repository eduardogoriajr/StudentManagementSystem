# Student Management System

A foundational full-stack Student Management System built with **Spring Boot**, **MySQL**, and **Bootstrap 5**, ready to run with Docker Compose.

## Docker Quickstart

```bash
cp .env.example .env
# Edit .env with your preferred passwords
docker compose up --build
```

Once running, open:
- **App**: http://localhost:8080
- **Health**: http://localhost:8080/actuator/health

To stop and clean up containers (keep database volume):
```bash
docker compose down
```

## Features
- Full CRUD for students (student number, name, email, contact, date of birth, address, course, year level, status, timestamps)
- Case-insensitive duplicate checks and inline field validation (`409` / `422`)
- Dynamic search, filtering (course, year level, status), sorting, and pagination
- Dashboard summary stats and distinct course listing
- Safe CSV export (reflects active filters)
- Health & readiness probes via Spring Boot Actuator

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/students` | List/search students (`q`, `course`, `yearLevel`, `status`, `page`, `size`, `sortBy`, `sortDir`) |
| `GET` | `/api/students/{id}` | Get a student by ID |
| `POST` | `/api/students` | Create a student |
| `PUT` | `/api/students/{id}` | Update a student |
| `PATCH` | `/api/students/{id}/status` | Update a student's status |
| `DELETE` | `/api/students/{id}` | Delete a student |
| `GET` | `/api/students/stats` | Summary counts by status and course |
| `GET` | `/api/students/courses` | List distinct courses |
| `GET` | `/api/students/export` | Download filtered students as CSV |
| `GET` | `/actuator/health` | Application health check |

## Local Development (Tests)

Tests run against an in-memory H2 database (no external MySQL required):

```bash
./mvnw test
```
