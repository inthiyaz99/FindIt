# FindIt – Lost and Found Management System

FindIt is a full-stack community Lost & Found web application built with **React + Vite**, **Java Spring Boot 4**, **Spring Security (JWT)**, **STOMP WebSockets**, and **MySQL 8**.

Users can report lost or found belongings, search and filter active listings, communicate privately without exposing personal contact details, submit and verify formal ownership claims, coordinate item returns, and manage reports through personalized dashboards and an administrator console.

---

## Architecture Overview

- **Frontend (`frontend/`)**: React 19, React Router 7, Vite 8, `lucide-react`, `@stomp/stompjs`. Organized into `styles/`, `services/`, `context/`, `layouts/`, `components/`, `pages/`, and `utils/`.
- **Backend (`backend/`)**: Java 21 (compatible with JDK 21/24), Spring Boot 4.2.0, Spring WebMVC, Spring Data JPA / Hibernate, Spring Security + JJWT (`0.12.6`), Bean Validation, Spring WebSocket (STOMP). Organized into `config/`, `security/`, `entity/`, `repository/`, `dto/`, `service/`, `controller/`, and `exception/`.
- **Database (`database/schema.sql`)**: Normalized MySQL 8 schema (`users`, `items`, `conversations`, `messages`, `claims`, `content_reports`, `audit_logs`).

---

## Prerequisites

- **Java**: JDK 21+ (tested with JDK 24)
- **Maven**: 3.9+ (or included `backend/mvnw` wrapper)
- **Node.js & npm**: Node 20+ / npm 10+
- **MySQL**: MySQL Server 8.0+

---

## 1. Database & Environment Setup

1. Create the MySQL database and (optionally) a dedicated user using [`database/schema.sql`](database/schema.sql):
   ```sql
   CREATE DATABASE IF NOT EXISTS findit CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER IF NOT EXISTS 'findit_user'@'localhost' IDENTIFIED BY 'your_strong_password';
   GRANT ALL PRIVILEGES ON findit.* TO 'findit_user'@'localhost';
   FLUSH PRIVILEGES;
   ```
2. Copy `.env.example` to `.env` (never commit `.env` to Git; Spring Boot and Vite both load `c:\FindIt\.env` automatically) and set your real values:
   - `DB_URL` (default: `jdbc:mysql://localhost:3306/findit?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
   - `DB_USERNAME`
   - `DB_PASSWORD`
   - `JWT_SECRET` (at least 32 characters)
   - `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_PASSWORD`, `ADMIN_BOOTSTRAP_NAME` (optional; seeds an initial `ADMIN` account on startup when password is set)
   - `MODERATION_REQUIRE_APPROVAL` (`false` by default so new listings are immediately active; set `true` to hold new listings in `PENDING_REVIEW` until admin approval)

---

## 2. Running Locally

### Backend (`c:\FindIt\backend`)

Set environment variables in `.env` (recommended) or in your shell (PowerShell example):
```powershell
$env:DB_USERNAME="findit_user"
$env:DB_PASSWORD="your_strong_password"
$env:JWT_SECRET="replace-with-a-random-64-char-secret-key-for-local-development"
$env:ADMIN_BOOTSTRAP_EMAIL="admin@example.com"
$env:ADMIN_BOOTSTRAP_PASSWORD="your_strong_admin_password"
mvn spring-boot:run
```
Backend starts on `http://localhost:8080`.

### Frontend (`c:\FindIt\frontend`)

```powershell
npm install
npm run dev
```
Frontend starts on `http://localhost:5173` and proxies `/api`, `/uploads`, and `/ws` to `http://localhost:8080`.

---

## 3. Automated Testing & Verification

### Backend Integration Tests (H2 in MySQL mode)
```powershell
cd backend
mvn test
```
`FinditIntegrationTests` verifies end-to-end registration, login, duplicate email prevention, profile & image magic-byte validation, item creation & public privacy filtering, private messaging & participant authorization, ownership claim verification/handover -> `RETURNED` state transitions, and admin moderation/RBAC.

### Frontend Lint & Production Build
```powershell
cd frontend
npm run lint
npm run build
```

---

## 4. Key API Endpoints

| Group | Endpoints | Access |
| :--- | :--- | :--- |
| **Auth** | `POST /api/auth/register`, `POST /api/auth/login` | Public (rate-limited) |
| **Profile** | `GET /api/users/me`, `PUT /api/users/me`, `POST /api/users/me/avatar`, `PUT /api/users/me/password`, `GET /api/users/me/dashboard` | Authenticated |
| **Items** | `GET /api/items`, `GET /api/items/recent`, `GET /api/items/{id}` | Public |
| **Items (Owner)** | `GET /api/items/my`, `POST /api/items`, `PUT /api/items/{id}`, `POST /api/items/{id}/image`, `PATCH /api/items/{id}/status`, `DELETE /api/items/{id}` | Authenticated (Owner) |
| **Messaging** | `POST /api/conversations`, `GET /api/conversations`, `GET /api/conversations/unread-count`, `GET /api/conversations/{id}/messages`, `POST /api/conversations/{id}/messages`, STOMP `/ws` | Authenticated (Participants only) |
| **Claims** | `POST /api/claims`, `GET /api/claims/submitted`, `GET /api/claims/received`, `PATCH /api/claims/{id}/respond`, `PATCH /api/claims/{id}/review`, `PATCH /api/claims/{id}/complete` | Authenticated (Claimant / Finder) |
| **Reports** | `POST /api/reports` | Authenticated |
| **Campus Vibes** | `GET /api/vibes`, `GET/PUT /api/vibes/me`, `POST /api/vibes/me/photo`, `POST/GET /api/vibes/matches`, `PATCH /api/vibes/matches/{id}/respond` | Public browse / Authenticated match |
| **Canteen Dates** | `GET /api/canteen/spots`, `GET/POST /api/canteen/bookings`, `PATCH /api/canteen/bookings/{id}/status` | Public venues / Authenticated bookings |
| **Admin** | `GET /api/admin/stats`, `/users`, `/items`, `/claims`, `/reports`, `/audit-logs` & moderation actions | `ROLE_ADMIN` only |

---

## 5. Production Deployment (Render Docker + Railway MySQL)

### Backend Web Service on Render (Docker)
Render does not offer a native Java runtime, so deploy the backend using [`backend/Dockerfile`](backend/Dockerfile) (multi-stage Maven + Java 21 JRE):

- **Language / Runtime**: `Docker`
- **Root Directory**: `backend`
- **Dockerfile Path**: `./Dockerfile` (relative to `backend`)
- **Health Check Path**: `/api/health`
- **Important (Railway External TCP Proxy)**: Render cannot connect to Railway's internal `mysql.railway.internal` host. In your Railway MySQL service, copy the **Public Network / TCP Proxy** host and port (e.g., `switchyard.proxy.rlwy.net` and port `12345`) for `MYSQLHOST` and `MYSQLPORT` (or pass a full `DB_URL`).
- **Required Environment Variables on Render**:
  - `SPRING_PROFILES_ACTIVE=prod` *(already defaulted in Dockerfile)*
  - **For TiDB Cloud Starter (TLS `VERIFY_IDENTITY`)**:
    - `TIDB_TRUSTSTORE_BASE64`: Base64-encoded `tidb-truststore.p12` (decoded at startup to `/etc/secrets/tidb-truststore.p12`)
    - `DB_URL`: `jdbc:mysql://<TIDB_HOST>:4000/<TIDB_DATABASE>?sslMode=VERIFY_IDENTITY&trustCertificateKeyStoreUrl=file:///etc/secrets/tidb-truststore.p12&trustCertificateKeyStoreType=PKCS12&trustCertificateKeyStorePassword=<TRUSTSTORE_PASSWORD>&serverTimezone=UTC`
    - `DB_USERNAME`, `DB_PASSWORD`
  - **Or for Railway / Standard MySQL**: `MYSQLHOST`, `MYSQLPORT`, `MYSQLDATABASE`, `MYSQLUSER`, `MYSQLPASSWORD` (overridden if `DB_URL`/`DB_USERNAME`/`DB_PASSWORD` are set)
  - `JWT_SECRET` *(random string ≥ 32 chars)*
  - `CORS_ALLOWED_ORIGINS` *(exact frontend HTTPS URL, e.g. `https://findit-web.onrender.com`, no trailing slash)*
  - `UPLOAD_DIR` *(defaults to `/app/uploads`; set `/var/data/uploads` if attaching a Render Persistent Disk mounted at `/var/data/uploads`)*
  - *(Optional initial admin)*: `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_PASSWORD`, `ADMIN_BOOTSTRAP_NAME`
- **Fresh Cloud Database Tables**: Hibernate creates/updates all 11 tables automatically on first boot (`JPA_DDL_AUTO=update`), or you can run [`backend/schema.sql`](backend/schema.sql) directly inside Railway's target database (`MYSQLDATABASE`) and then set `JPA_DDL_AUTO=validate`.

### Frontend on Render (Static Site) or Vercel/Netlify
- **Root Directory**: `frontend`
- **Build Command**: `npm ci && npm run build`
- **Publish Directory**: `dist`
- **Environment Variable**: `VITE_API_BASE_URL=https://<your-backend-service>.onrender.com`
- Add a rewrite rule `/* -> /index.html` for React Router SPA routes.
