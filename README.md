# PlaceTrack – Placement Management Portal

A full-stack web application designed to simplify and manage campus placement activities. PlaceTrack provides separate interfaces for students and administrators to manage student profiles, companies, job opportunities, placement announcements, and job applications.

Built using **Java 21, Spring Boot, React.js, MySQL, and Docker**.

---

## Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Technology Stack](#technology-stack)
- [Application Architecture](#application-architecture)
- [Database Overview](#database-overview)
- [Project Structure](#project-structure)
- [Screenshots](#screenshots)
- [Prerequisites](#prerequisites)
- [Environment Configuration](#environment-configuration)
- [Installation and Setup](#installation-and-setup)
- [Running with Docker](#running-with-docker)
- [API Endpoints](#api-endpoints)
- [Authentication and Security](#authentication-and-security)
- [Testing](#testing)
- [Troubleshooting](#troubleshooting)
- [Future Improvements](#future-improvements)
- [Author](#author)

---

## Overview

PlaceTrack is a campus placement management system that helps educational institutions organize and manage their recruitment activities through a centralized web application.

The application supports two primary roles:

**Student**
- Register and log in securely.
- View and update personal profiles.
- Browse companies and available job opportunities.
- Search, filter, and sort job listings.
- Apply for eligible job opportunities.
- Track application progress and selection status.
- View placement announcements.

**Administrator**
- Manage student records.
- Manage company information.
- Create and manage job postings.
- Publish and manage placement announcements.
- Review student applications.
- Update application statuses.
- Monitor placement statistics through a dashboard.

---

## Features

### 1. Authentication and Authorization
- Student registration and login.
- JWT-based authentication.
- Password hashing using BCrypt.
- Role-based access control (STUDENT and ADMIN).
- Protected backend endpoints.
- Automatic handling of expired authentication tokens.
- Password change functionality.

### 2. Student Management
- Create, view, update, and delete student records.
- Search students by name, email, and department.
- Filter students using academic information.
- Manage student profile information.

### 3. Company Management
- Add and manage company information.
- View company details.
- Search and filter companies.
- Prevent unsafe deletion when associated jobs exist.

### 4. Job Management
- Create and update job opportunities.
- Associate jobs with companies.
- Manage job descriptions and eligibility requirements.
- Configure required skills and application deadlines.
- Activate or deactivate job postings.
- Search and filter available opportunities.

### 5. Placement Management
- Create and manage placement announcements.
- Maintain placement drive information.
- Manage drive dates and registration deadlines.
- Configure eligibility requirements.
- Manage announcement visibility.
- Support UPCOMING, ONGOING, COMPLETED, and CANCELLED statuses.

### 6. Job Search and Applications
- Search jobs by title, company, and skills.
- Filter by location, job type, eligibility, and salary.
- Sort job listings.
- Prevent duplicate applications.
- Prevent applications to inactive or expired jobs.

### 7. Application Tracking
- View personal job applications.
- Track application status.
- Maintain chronological application status history.
- Support application statuses:
  - APPLIED
  - UNDER_REVIEW
  - SHORTLISTED
  - SELECTED
  - REJECTED
- Enforce valid application status transitions.

### 8. Admin Dashboard
- View student and company statistics.
- Monitor job and application information.
- Display application status statistics.
- Visualize company-wise application information using charts.

---

## Technology Stack

| Category | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 4.2.0 |
| Security | Spring Security, JWT, BCrypt |
| ORM | Spring Data JPA, Hibernate |
| Database | MySQL 8.0 |
| Frontend | React.js 19 |
| Build Tool | Vite 8 |
| HTTP Client | Axios |
| Data Visualization | Recharts 3 |
| Backend Build | Maven |
| Frontend Server | Nginx |
| Containerization | Docker, Docker Compose |
| Testing | JUnit 5, MockMvc, Vitest, React Testing Library |

---

## Application Architecture

The application follows a client-server architecture.

```text
             STUDENT / ADMIN
                    |
                    v
          React.js Frontend
              (Vite)
                    |
                    v
             Axios API Client
                    |
                    v
          Spring Boot Backend
                    |
          +---------+---------+
          |         |         |
          v         v         v
      Security  Controllers  Services
          |         |         |
          +---------+---------+
                    |
                    v
              Spring Data JPA
                    |
                    v
                MySQL 8.0
```

Docker Compose manages the frontend, backend, and MySQL services.

---

## Database Overview

The application uses **MySQL 8.0** with **Spring Data JPA / Hibernate** (`ddl-auto=update`). Non-destructive reference migration scripts are available in `src/main/resources/db/migration/`.

| Table | Purpose | Key Relationships / Constraints |
|---|---|---|
| `users` | Authentication accounts (`id`, `name`, `email`, BCrypt `password`, `role`) | `email` unique; `role` is `STUDENT` or `ADMIN` |
| `students` | Student profile records (`id`, `name`, `email`, `department`, `cgpa`) | `email` unique; kept in sync with `users` |
| `companies` | Recruiting companies (`id`, `name`, `location`, `website`, `description`) | One-to-many with `jobs` (`409` delete protection when jobs exist) |
| `jobs` | Job openings (`title`, `location`, `job_type`, `salary`, `eligibility`, `required_skills`, `application_deadline`, `active`) | `@ManyToOne` FK `company_id` → `companies.id` |
| `placements` | Standalone placement drives/announcements (`company_name`, `job_role`, `location`, `salary`, `eligibility`, `required_skills`, `drive_date`, `registration_deadline`, `status`, `active`) | Intentionally standalone (no FK to `companies`); inactive drives hidden from students |
| `applications` | Student job applications (`student_id`, `job_id`, `status`, `applied_at`) | Unique constraint `(student_id, job_id)` prevents duplicates |
| `application_status_history` | Chronological audit log of status changes (`application_id`, `status`, `changed_at`) | Ordered by `changed_at ASC, id ASC` |

---

## Project Structure

```text
Placement-Management-Portal/
│
├── src/
│   ├── main/
│   │   ├── java/com/aiswarya/placementportal/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── exception/
│   │   │   ├── repository/
│   │   │   └── service/
│   │   │
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── application-prod.properties
│   │       └── db/migration/
│   │
│   └── test/
│
├── frontend/
│   ├── src/
│   │   ├── admin/
│   │   ├── test/
│   │   ├── App.jsx
│   │   ├── Dashboard.jsx
│   │   └── AdminDashboard.jsx
│   │
│   ├── Dockerfile
│   ├── nginx.conf
│   └── vite.config.js
│
├── .dockerignore
├── .env.example
├── .gitignore
├── Dockerfile
├── docker-compose.yml
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

---

## Prerequisites

Install the following tools before running the application locally:

- Java Development Kit 21 or later.
- Node.js 20 or later.
- npm.
- MySQL 8.0 or later.
- Git.

For Docker-based execution:

- Docker Desktop.
- Docker Compose V2.

---

## Environment Configuration

Clone the repository:

```bash
git clone https://github.com/Aiswarya-05/Placement-Management-Portal.git
```

Navigate to the project directory:

```bash
cd Placement-Management-Portal
```

Create your environment configuration file.

**Windows PowerShell:**

```powershell
Copy-Item .env.example .env
```

Open `.env` and replace the placeholder values with your own credentials.

### Environment Variables

| Variable | Purpose |
|---|---|
| SPRING_PROFILES_ACTIVE | Spring Boot profile |
| SERVER_PORT | Backend port |
| DB_URL | MySQL JDBC connection |
| DB_USERNAME | MySQL username |
| DB_PASSWORD | MySQL password |
| MYSQL_ROOT_PASSWORD | MySQL root password |
| MYSQL_DATABASE | Database name |
| JWT_SECRET | JWT signing secret (32+ characters) |
| ADMIN_PASSWORD | Initial administrator password |
| FRONTEND_URL | Allowed frontend origin |
| DDL_AUTO | Hibernate schema configuration |
| VITE_API_BASE_URL | Frontend API base URL |
| FRONTEND_PORT | Frontend host port |

**Security Note:** Never upload your actual `.env` file or expose database passwords, JWT secrets, or administrator credentials in the repository.

---

## Installation and Setup

### Option 1: Run Locally

#### Step 1: Configure MySQL

Start your MySQL server and create the database:

```sql
CREATE DATABASE placement_portal;
```

Configure the database connection in the application environment.

#### Step 2: Start the Backend

Open a terminal in the project root:

```powershell
.\mvnw.cmd spring-boot:run
```

Backend URL:

```text
http://localhost:8080
```

#### Step 3: Start the Frontend

Open another terminal:

```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```

Frontend URL:

```text
http://localhost:5173
```

---

## Running with Docker

Docker Compose starts all three application services.

### Step 1: Configure Environment

Ensure that your `.env` file contains valid database credentials, a strong JWT secret, and an administrator password.

### Step 2: Build and Start Containers

From the project root:

```powershell
docker compose up --build -d
```

### Step 3: Verify Container Status

```powershell
docker compose ps
```

### Step 4: View Application Logs

Backend logs:

```powershell
docker compose logs -f backend
```

MySQL logs:

```powershell
docker compose logs -f mysql
```

### Step 5: Access the Application

| Service | URL |
|---|---|
| React Frontend | http://localhost:5173 |
| Spring Boot Backend | http://localhost:8080 |
| MySQL | localhost:3306 |

### Step 6: Stop Containers

```powershell
docker compose down
```

**Important:** This command preserves the MySQL data volume. Avoid `docker compose down -v` unless you intentionally want to delete the database volume.

---

## API Endpoints

The following table summarizes the main API routes.

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public |
| PUT | `/api/auth/change-password` | Authenticated |
| GET / PUT | `/api/students/profile` | Student |
| GET | `/api/students/dashboard` | Student |
| GET / POST / PUT / DELETE | `/api/admin/students` | Admin |
| GET | `/api/companies` | Student / Admin |
| POST / PUT / DELETE | `/api/companies` | Admin |
| GET | `/api/jobs` | Student / Admin |
| POST / PUT / DELETE | `/api/jobs` | Admin |
| GET | `/api/placements` | Student / Admin |
| POST / PUT / DELETE | `/api/placements` | Admin |
| POST | `/api/applications/{jobId}` | Student |
| GET | `/api/applications/my-applications` | Student |
| GET | `/api/applications/{id}` | Owner / Admin |
| GET | `/api/admin/dashboard` | Admin |
| GET | `/api/admin/applications` | Admin |
| PUT | `/api/admin/applications/{id}/status` | Admin |

---

## Authentication and Security

The application uses JWT-based authentication and role-based authorization.

Security mechanisms include:

- BCrypt password hashing.
- JWT token generation and validation.
- Stateless authentication.
- Role-based authorization.
- Protected administrative endpoints.
- Student data ownership checks.
- Duplicate application prevention.
- Validation of application status transitions.
- Expired-token handling.

### Authentication Flow

1. A user registers or logs in.
2. The backend validates the credentials.
3. A JWT token is generated.
4. The frontend uses the token for authenticated requests.
5. The backend validates the token and user role.
6. Access is granted according to the user's permissions.

Protected API requests use:

```http
Authorization: Bearer <your-jwt-token>
```

Public registration creates STUDENT accounts. Administrator access is provisioned separately.

---

## Screenshots

| Login / Portal Preview 1 | Portal Preview 2 | Portal Preview 3 |
|---|---|---|
| ![Screenshot 1](Screenshot%202026-12-26%20124116.png) | ![Screenshot 2](Screenshot%202026-12-26%20124130.png) | ![Screenshot 3](Screenshot%202026-12-26%20124147.png) |

---

## Testing

### Backend Tests

Run backend tests:

```powershell
.\mvnw.cmd clean test
```

Build the backend:

```powershell
.\mvnw.cmd package
```

### Frontend Tests

Navigate to the frontend directory:

```powershell
cd frontend
```

Run lint checks:

```powershell
npm.cmd run lint
```

Run frontend tests:

```powershell
npm.cmd run test
```

Build the frontend:

```powershell
npm.cmd run build
```

---

## Troubleshooting

| Problem | Suggested Solution |
|---|---|
| JWT secret validation error | Configure a random JWT secret with at least 32 characters. |
| Database connection failure | Check MySQL status and database credentials. |
| CORS error | Verify the FRONTEND_URL setting. |
| 401 Unauthorized | Log in again if the JWT has expired. |
| 403 Forbidden | Verify the authenticated user's role and endpoint permissions. |
| Port already in use | Change the corresponding port configuration. |
| npm execution policy error | Use `npm.cmd` in PowerShell. |
| Docker container failure | Inspect logs using `docker compose logs`. |

---

## Future Improvements

Potential improvements for future development:

- Cloud deployment and public application access.
- Automated CI/CD workflows.
- Additional automated integration and end-to-end tests.
- Improved reporting and analytics.
- Resume upload and document management.
- Email notifications for placement updates.

---

## Author

**Aiswarya S**

Computer Science and Engineering Student

GitHub: [Aiswarya-05](https://github.com/Aiswarya-05)

Project Repository: [Placement Management Portal](https://github.com/Aiswarya-05/Placement-Management-Portal)

---

*Developed as a full-stack learning project to explore Java backend development, React frontend development, database management, authentication, and containerization.*
