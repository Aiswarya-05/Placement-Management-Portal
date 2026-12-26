# PlaceTrack — Placement Management Portal

A full-stack campus placement management portal built with **Java 21 + Spring Boot 4.2 + Spring Security (JWT)** on the backend, **React 19 + Vite + Axios + Recharts** on the frontend, and **MySQL** for persistence.

## Main Features

- **Authentication & Authorization**: BCrypt password hashing, stateless JWT authentication (plain-string token response on login), case-insensitive email normalization, password change endpoint (`PUT /api/auth/change-password`), automatic expired-token logout on the frontend, and strict `STUDENT` / `ADMIN` role separation.
- **Admin Student Management**: Create (with login sync), view, search/filter by name, email, department, and minimum CGPA, edit, and cascade-delete students with inline confirmation.
- **Admin Company Management**: Create, view details, search/filter by keyword and location, edit, and safely delete companies (`409 Conflict` when jobs exist).
- **Admin Job Management**: Create, view details, search/filter by title/company/location/type/status, edit, manage eligibility, required skills, application deadline, and active/inactive status. Jobs with existing applications cannot be deleted (`409 Conflict`) — mark them inactive instead.
- **Admin Placement Management**: Standalone placement drive/announcement module with drive status (`UPCOMING`, `ONGOING`, `COMPLETED`, `CANCELLED`), drive date, registration deadline validation, eligibility, skills, and visibility toggle (inactive announcements are hidden from students).
- **Student Job Search & Filtering**: Search by title, company, and required skills; filter by location, job type, eligibility, salary range, deadline, and status; sort by newest, deadline, or salary; View Details modal; already-applied and inactive/expired guards.
- **Application Tracking**: Prevent duplicate/inactive/expired applies, enforced status transition rules (`APPLIED` → `UNDER_REVIEW` → `SHORTLISTED` → `SELECTED` / `REJECTED`), full chronological `statusHistory`, visual progress timeline, search/filter, and student ownership enforcement.
- **Admin Dashboard Analytics**: Real-time statistics cards and Recharts visualizations (application status pie chart and company-wise bar chart).

## Technology Stack

- **Backend**: Java 21, Spring Boot 4.2.0, Spring Security, JJWT 0.12.6, Spring Data JPA, Hibernate, MySQL, Maven
- **Frontend**: React 19, Vite 8, Axios, Recharts 3, ESLint, Vitest + React Testing Library
- **Deployment**: Docker, Docker Compose, Nginx, MySQL 8

## Project Structure

```text
placementportal/
├── src/main/java/com/aiswarya/placementportal/
│   ├── config/          # SecurityConfig, JwtAuthenticationFilter
│   ├── controller/      # Auth, Admin, AdminStudent, Student, Company, Job, Placement, Application
│   ├── dto/             # Request/response DTOs with Bean Validation
│   ├── entity/          # User, Student, Company, Job, Placement, Application, ApplicationStatusHistory
│   ├── exception/       # ApiExceptionHandler
│   ├── repository/      # Spring Data JPA repositories
│   └── service/         # Auth, Jwt, StudentAccount, Application, AdminDashboard, StudentDashboard
├── src/main/resources/
│   ├── application.properties        # Local development configuration
│   ├── application-prod.properties   # Production profile (env vars required)
│   └── db/migration/                 # Non-destructive SQL migrations (V1, V2)
├── src/test/                         # JUnit 5 + MockMvc integration tests (H2 MySQL mode)
├── frontend/
│   ├── src/
│   │   ├── admin/       # api.js (central API_URL + 401 handler), AdminPages.jsx
│   │   ├── test/        # Vitest + React Testing Library tests
│   │   ├── App.jsx      # Auth screen & lazy-loaded role dashboards
│   │   ├── Dashboard.jsx
│   │   └── AdminDashboard.jsx
│   ├── Dockerfile
│   ├── nginx.conf
│   └── vite.config.js
├── Dockerfile
├── docker-compose.yml
└── .env.example
```

## Prerequisites

- **Local development**: Java 21+, Node.js 20+ (LTS), npm, MySQL 8.0+
- **Docker deployment**: Docker Engine and Docker Compose v2+

## Environment Configuration

Copy `.env.example` to `.env` and replace placeholder values with strong secrets (`.env` is gitignored — never commit it):

```bash
cp .env.example .env
```

### Backend variables
| Variable | Description |
|---|---|
| `SPRING_PROFILES_ACTIVE` | Set to `prod` in production |
| `SERVER_PORT` | Backend HTTP port (default `8080`) |
| `DB_URL` | JDBC MySQL URL (use host `mysql` inside Docker Compose) |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET` | Random secret string (minimum 32 bytes) |
| `ADMIN_PASSWORD` | Initial password for `admin@gmail.com` if not yet present |
| `FRONTEND_URL` | Allowed CORS origin(s), comma-separated |
| `DDL_AUTO` | Hibernate schema mode (`update` preserves existing data) |

### Frontend variables
| Variable | Description |
|---|---|
| `VITE_API_BASE_URL` | Backend base URL baked into the React build (e.g. `http://localhost:8080`) |
| `FRONTEND_PORT` | Host port mapped to Nginx container (default `5173`) |

> Never put `DB_PASSWORD`, `JWT_SECRET`, or `ADMIN_PASSWORD` into `VITE_*` variables.

## Local Development Setup

### 1. Database (MySQL)
Create the database:
```sql
CREATE DATABASE placement_portal;
```
Hibernate `ddl-auto=update` creates/updates tables safely on startup. Optional SQL migration reference scripts are in `src/main/resources/db/migration/` (`V1__add_job_management_fields.sql`, `V2__add_placement_drive_fields.sql`).

### 2. Backend (Spring Boot)
```powershell
# Optional: override dev defaults with environment variables
$env:JWT_SECRET="your-random-secret-key-at-least-32-chars"
.\mvnw.cmd spring-boot:run
```
Backend runs at `http://localhost:8080`.

### 3. Frontend (React + Vite)
```powershell
cd frontend
npm install
npm run dev
```
Frontend runs at `http://localhost:5173`.

## Docker Deployment

1. Create `.env` from `.env.example` and set strong passwords and `JWT_SECRET`.
2. Build and start all services:
   ```bash
   docker compose up --build -d
   ```
3. Check status:
   ```bash
   docker compose ps
   docker compose logs -f backend
   ```
4. Access the app:
   - Frontend: `http://localhost:5173` (or `FRONTEND_PORT`)
   - Backend API: `http://localhost:8080` (or `SERVER_PORT`)
5. Stop services (preserving database volume):
   ```bash
   docker compose down
   ```

> Do **not** run `docker compose down -v` in production unless you intentionally want to wipe the `mysql_data` volume.

## API Overview

| Method & Path | Access | Purpose |
|---|---|---|
| `POST /api/auth/register` | Public | Register a new `STUDENT` account |
| `POST /api/auth/login` | Public | Login; returns plain-string JWT token |
| `PUT /api/auth/change-password` | Authenticated | Change current user password |
| `GET/PUT /api/students/profile` | STUDENT | View/update own profile |
| `GET /api/students/dashboard` | STUDENT | Student overview metrics |
| `GET/POST/PUT/DELETE /api/admin/students` | ADMIN | Student CRUD + search/filter |
| `GET /api/companies`, `GET /api/companies/{id}` | ADMIN, STUDENT | List/search/view companies |
| `POST/PUT/DELETE /api/companies` | ADMIN | Manage companies (`409` if jobs exist) |
| `GET /api/jobs`, `GET /api/jobs/{id}` | ADMIN, STUDENT | Search/filter/sort/view jobs |
| `POST/PUT/DELETE /api/jobs` | ADMIN | Manage jobs (`409` if applications exist) |
| `GET /api/placements`, `GET /api/placements/{id}` | ADMIN, STUDENT | View drives (students see active only) |
| `POST/PUT/DELETE /api/placements` | ADMIN | Manage placement announcements |
| `POST /api/applications/{jobId}` | STUDENT | Apply for active open job |
| `GET /api/applications/my-applications` | STUDENT | Own applications + search/filter |
| `GET /api/applications/{id}` | ADMIN, owner STUDENT | Single application + status history |
| `GET /api/admin/dashboard` | ADMIN | Admin summary statistics |
| `GET /api/admin/applications` | ADMIN | All applications + search/filter |
| `PUT /api/admin/applications/{id}/status` | ADMIN | Update status with transition rules |

### Authentication Usage
Include the JWT returned by `POST /api/auth/login` on protected requests:
```http
Authorization: Bearer <your-jwt-token>
```

### Default Admin Bootstrap
On first startup, if `admin@gmail.com` does not exist in `users`, it is created with the value of `ADMIN_PASSWORD` (set this via environment variable in production). Public registration can only create `STUDENT` accounts.

## Running Tests

### Backend (JUnit 5 + MockMvc + H2 MySQL mode)
```powershell
.\mvnw.cmd clean test
.\mvnw.cmd package
```

### Frontend (Vitest + React Testing Library + ESLint)
```powershell
cd frontend
npm run lint
npm run test
npm run build
```

## Troubleshooting

- **Backend fails with `jwt.secret must be at least 32 bytes long`**: Set `JWT_SECRET` to a random string of 32+ characters.
- **CORS error in browser**: Ensure `FRONTEND_URL` matches the exact origin serving the frontend (e.g. `http://localhost:5173`, no trailing slash).
- **401 Unauthorized on frontend**: Your JWT may have expired; log in again.
- **PowerShell blocks `npm`**: Use `npm.cmd` and `npx.cmd` on Windows PowerShell when execution policies restrict `.ps1` scripts.
- **Cannot delete company/job (`409 Conflict`)**: Delete child jobs before deleting a company, or deactivate jobs that already have student applications.
