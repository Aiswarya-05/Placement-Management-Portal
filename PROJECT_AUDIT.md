# Placement Portal — Project Audit

Last updated: 28 December 2026. This report reflects the verified state of the codebase after completing Modules 1–10 and the security cleanup pass.

## Stack and layout

- **Backend**: Java 21, Spring Boot 4.2.0, Spring Security, JWT (`jjwt 0.12.6`), Spring Data JPA, MySQL 8.0 (H2 MySQL compatibility mode for automated tests). Package root: `com.aiswarya.placementportal`.
- **Frontend**: React 19, Vite 8, Axios (student portal), `fetch` helper (`frontend/src/admin/api.js`), Recharts 3. Lazy-loaded role dashboards (`Dashboard.jsx` and `AdminDashboard.jsx`) with a Student / Admin login toggle in `App.jsx`.
- **Deployment**: Multi-stage Dockerfiles (`Dockerfile`, `frontend/Dockerfile`), Nginx (`frontend/nginx.conf`), `docker-compose.yml` (`mysql` with persistent `mysql_data` volume & healthcheck, `backend`, `frontend`), `application-prod.properties`, and `.env.example`.

## Module status

| Module | Status | Notes |
|---|---|---|
| 1. Admin Student Management | Completed | Full CRUD, search/filter (`keyword`, `department`, `minCgpa`), case-insensitive email normalization, `users` + `students` sync, cascade delete with inline confirm. |
| 2. Admin Company Management | Completed | Full CRUD, search/filter (`keyword`, `location`), details panel, `409 Conflict` when jobs reference the company. |
| 3. Admin Job Management | Completed | Full CRUD, `eligibility`, `requiredSkills`, `applicationDeadline`, `active` status, search/filter, `409 Conflict` delete protection when applications exist. |
| 4. Admin Placement Management | Completed | Standalone drive/announcement module (no FK to `Company`), status (`UPCOMING`, `ONGOING`, `COMPLETED`, `CANCELLED`), drive date, deadline validation, active toggle; inactive drives hidden from students. |
| 5. Student Job Search & Filtering | Completed | Search by title/company/skills; filter by location, job type, eligibility, salary range, deadline, status; sorting (`newest`, `deadline`, `salary_desc`); View Details modal; already-applied & inactive/expired guards. |
| 6. Application Tracking | Completed | Enforced status transitions (`APPLIED` → `UNDER_REVIEW` → `SHORTLISTED` → `SELECTED` / `REJECTED`), chronological `statusHistory`, visual progress timeline, search/filter, ownership check (`403`). |
| 7. Authentication & Authorization | Completed | BCrypt passwords, plain-string JWT preserved on `POST /api/auth/login`, single-pass JWT parsing with DB user/role reload, `PUT /api/auth/change-password`, configurable CORS, Student/Admin login toggle, expired JWT & `401` auto-logout. |
| 8. Backend & Frontend Testing | Completed | 18 JUnit 5 + MockMvc backend tests across 9 classes; 12 Vitest + React Testing Library frontend tests across 3 files. |
| 9. UI Improvements | Completed | Consistent design tokens in `index.css`, proper title/meta in `index.html`, `:focus-visible` & `aria-current="page"`, 0 ESLint errors/warnings. |
| 10. Deployment Preparation | Completed | `application-prod.properties`, `.env.example`, Dockerfiles, `nginx.conf`, `docker-compose.yml`, `README.md`, lazy-loaded bundles (~65% smaller initial JS). |

## Security configuration status

- **No hardcoded fallback secrets** remain in `src/main/resources/application.properties` or `src/main/resources/application-prod.properties` (`DB_PASSWORD`, `JWT_SECRET`, and `ADMIN_PASSWORD` must be provided via environment variables).
- **`.env` is gitignored** and was never committed in git history.
- **Public registration** (`POST /api/auth/register`) always creates `STUDENT` accounts and cannot self-assign `ADMIN`.
- **Passwords** are BCrypt hashed and excluded from JSON responses via `@JsonIgnore`.
- **Error responses** suppress stack traces, exception names, and default server error messages.
- **Frontend safety**: Only `VITE_API_BASE_URL` (and legacy `VITE_API_URL`) is passed to the Vite build; no backend secrets are exposed.

## Automated verification summary

- Backend (`.\mvnw.cmd test`): **18/18 passed** (`BUILD SUCCESS`)
- Frontend lint (`npm run lint`): **0 errors, 0 warnings**
- Frontend tests (`npm test`): **12/12 passed**
- Frontend build (`npm run build`): **passed** (`index` chunk ~`285 kB`, lazy-loaded `Dashboard` ~`28 kB`, `AdminDashboard` ~`505 kB`)
