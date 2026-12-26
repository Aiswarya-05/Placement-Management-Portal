# Placement Portal — Project Audit

Audit date: 19 December 2026. This report describes the codebase as it existed before the approved follow-up work. It does not treat a screen or endpoint as complete unless both sides were already wired to real data.

## Stack and layout

- Backend: Java 21, Spring Boot 4.2.0, Spring Security, JWT (jjwt 0.12.6), Spring Data JPA, MySQL. Package root: `com.aiswarya.placementportal`.
- Frontend: React 19, Vite, Axios on the student portal, `fetch` on the admin portal, Recharts. Screens live in `frontend/src` with no router. `App.jsx` chooses login, student dashboard, or admin dashboard from the JWT `role` claim.
- Tests: `PlacementportalApplicationTests.contextLoads` only. It starts the full application, so it needs MySQL and a JWT secret.

## Feature status

| Feature | Status | Evidence |
|---|---|---|
| Student registration and login | Implemented | `POST /api/auth/register` creates a `users` row with role `STUDENT` and a `students` row. Passwords are BCrypt hashed. `POST /api/auth/login` returns a 24-hour JWT. |
| Admin login | Implemented | `PlacementportalApplication` creates `admin@gmail.com` when that email is missing. |
| Student profile and overview | Implemented | `GET/PUT /api/students/profile`, `GET /api/students/dashboard`. The student UI loads and edits name, department, and CGPA. |
| Student job, company, and placement lists | Implemented | Read-only calls to `/api/jobs`, `/api/companies`, and `/api/placements`. |
| Apply for a job | Implemented | `POST /api/applications/{jobId}` rejects a duplicate student/job pair. |
| My applications | Partial | Current status and `appliedAt` only. No status history. |
| Admin dashboard and application review | Implemented | Stats, charts, and status updates use `/api/admin/dashboard` and `/api/admin/applications`. |
| Admin student management | Partial | `GET` and `DELETE /api/admin/students` exist. Add and edit exist only on `/api/students`, do not create a login user, and have no admin screen. |
| Admin company management | Partial | `/api/companies` create, read, update, and delete work and are validated. No admin screen. |
| Admin job management | Partial | `/api/jobs` create, read, update, and delete work and are validated. No admin screen. Listing throws if a job has no company. |
| Admin placement management | Partial | `/api/placements` create, read, update, and delete work. No validation and no admin screen. Records are drive announcements, not links to a student or application. |
| Student job search and filtering | Missing | `GET /api/jobs` returns every job. The student page has no filter controls. |
| Application status history | Missing | `applications.status` stores only the latest value. |

## Data relationships

```text
users.email          unique login identity (name, bcrypt password, role)
students.email       profile; not unique; unused password column
companies 1──* jobs  jobs.company_id foreign key
applications         student_id and job_id are plain columns, unique together
placements           standalone columns; no student, job, or application link
```

Deleting a student or job leaves application rows behind. The application list then fails because it requires both the student and the job to still exist. Deleting a company that still has jobs fails on the foreign key and is not turned into a clear API error. `deleteById` for a missing row is also an unhandled server error.

`Application.onCreate()` sets `APPLIED` and `appliedAt` for a new application.

## API map

| Method and path | Role | Notes |
|---|---|---|
| `POST /api/auth/register`, `POST /api/auth/login` | Public | Manual checks in `AuthService`. DTOs have no bean validation. |
| `GET/PUT /api/students/profile`, `GET /api/students/dashboard` | STUDENT | Profile update is validated. |
| `GET/POST /api/students`, `GET/PUT/DELETE /api/students/{id}` | ADMIN | Binds the `Student` entity. Create does not create `users`. |
| `GET/DELETE /api/admin/students`, `GET /api/admin/students/{id}` | ADMIN | No create or update. |
| `GET /api/admin/dashboard` | ADMIN | Counts from the database. |
| `GET /api/admin/applications`, `PUT /api/admin/applications/{id}/status` | ADMIN | JSON body `{ "status": "..." }`. This is what the admin UI calls. |
| `POST /api/applications/{jobId}`, `GET /api/applications/my-applications` | STUDENT | |
| `GET /api/applications/all`, `PUT /api/applications/{id}/status?status=` | ADMIN | Second status API. The query-parameter form is not used by the UI. |
| `GET /api/companies`, `/api/jobs`, `/api/placements` | ADMIN or STUDENT | |
| Other company, job, and placement methods | ADMIN | Company and job bodies are validated. Placement body is the entity. |

## Security findings

- JWT signature checks, Bearer parsing, BCrypt login, stateless sessions, and URL role rules are in place. `hasRole("ADMIN")` and `hasRole("STUDENT")` match the `ROLE_` authority added by the filter.
- The filter trusts the `role` claim. It does not reload the user, so a token keeps a role after that user is removed.
- Authentication failures return 401. A forbidden role gets Spring Security's default 403 response, not the JSON `{ "message" }` shape used by `ApiExceptionHandler`.
- `application.properties` contains MySQL user `root` and password `root`. `jwt.secret` is `${JWT_SECRET}` with no local default, so startup fails until that variable is set. The signing key must be at least 32 bytes.
- The bootstrap admin password is hardcoded in `PlacementportalApplication`.
- `students.password` can be stored from the admin student write path, separate from the hashed `users.password`.
- `@CrossOrigin` on the company and job controllers is unrestricted. The security CORS configuration allows `http://localhost:5173`.
- `server.error.include-message=always` and Spring Security debug logging are enabled.
- Company, job, and student-profile writes are validated. Student admin writes, placement writes, and auth requests are not.

## Frontend gaps

- Admin sidebar contains only Dashboard. Students, companies, jobs, and placements cannot be managed in the UI.
- Available Jobs renders the full list with no search or filters.
- My Applications and the admin table show the current status only.

## Bugs that block reliable use of the missing screens

1. Orphan applications make `GET /api/admin/applications` and `GET /api/applications/my-applications` fail after a student or job delete.
2. `JobController` assumes every job has a company.
3. Missing-id deletes and foreign-key failures surface as unhandled server errors.
4. An admin-created student on `/api/students` cannot log in, because no `users` row is created.
5. Changing a student email does not update `users.email`.
6. `GET /api/students/profile` prints a debug line and throws `RuntimeException` when the profile is missing, which bypasses the API error handler.

## Approved follow-up (not done at audit time)

Keep the current routes, entities, and dashboards. Externalize secrets, load the database role during JWT authentication, return JSON 401 and 403, validate admin student and placement writes, and make deletes consistent. Add admin create and edit on `/api/admin/students` through one shared student service that also maintains `users`. Add optional filters on `GET /api/jobs`. Record application status history and return it on the existing application responses. Add admin screens and student filter plus history UI. Then run the backend test and the frontend production build.
