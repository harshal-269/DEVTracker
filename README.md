<div align="center">
  <img src="frontend/public/devtracker-logo.png" width="112" alt="DEVTracker logo" />
  <h1>DEVTracker</h1>
  <p><strong>Code with purpose. Track with clarity.</strong></p>
  <p>Your coding activity, learning progress and developer workspace — in one place.</p>
  <a href="https://devtracker-hd.vercel.app"><img alt="Live application" src="https://img.shields.io/badge/EXPLORE_LIVE_APP-18181B?style=for-the-badge&logo=vercel&logoColor=white" /></a>
  <a href="https://github.com/harshal-269/DEVTracker/issues"><img alt="Report an issue" src="https://img.shields.io/badge/REPORT_AN_ISSUE-334155?style=for-the-badge&logo=github&logoColor=white" /></a>
  <br/><br/>
  <img alt="React 19" src="https://img.shields.io/badge/React_19-20232A?style=flat-square&logo=react&logoColor=61DAFB" />
  <img alt="TypeScript" src="https://img.shields.io/badge/TypeScript-3178C6?style=flat-square&logo=typescript&logoColor=white" />
  <img alt="Java 21" src="https://img.shields.io/badge/Java-21-ED8B00?style=flat-square" />
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring_Boot-6DB33F?style=flat-square&logo=springboot&logoColor=white" />
  <img alt="TiDB" src="https://img.shields.io/badge/TiDB_Cloud-3454D1?style=flat-square" />
  <br/>
  <img alt="Version 2.3.7" src="https://img.shields.io/badge/Version-2.3.7-0F766E?style=flat-square" />
  <img alt="Docker" src="https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white" />
  <img alt="OAuth 2.0" src="https://img.shields.io/badge/OAuth-2.0-475569?style=flat-square" />
  <br/><br/>
  <a href="#features">Features</a> · <a href="#architecture">Architecture</a> · <a href="#local-development">Getting started</a> · <a href="#security-design">Security</a> · <a href="#deployment">Deployment</a>
</div>

---

## Overview

DEVTracker brings coding activity, learning progress and personal projects into one developer workspace. Instead of switching between GitHub, LeetCode and separate task trackers, developers can monitor their progress through a unified dashboard.

## Features

| Module | Capabilities |
| --- | --- |
| Dashboard | Developer overview, interactive charts and activity summaries |
| GitHub | Public profile, repositories, languages, stars, activity and contribution calendar |
| LeetCode | Problem-solving statistics, difficulty breakdown, activity calendar and streaks |
| DSA roadmap | Topic-based learning and persistent progress tracking |
| Projects | Personal projects and task management |
| Goals | Progress tracking and deadlines |
| Reports | Historical snapshots, date filters, rule-based insights and CSV export |
| Authentication | Email OTP registration, Google and GitHub OAuth, verified account linking, JWT sessions and password recovery |
| Personalization | Profile settings, onboarding and light/dark themes |

## Architecture

```mermaid
flowchart TD
    U[Browser] --> F[React / TypeScript - Vercel]
    F -->|HTTPS REST API| B[Spring Boot - Render]
    B --> D[(MySQL local / TiDB production)]
    B --> G[GitHub REST and GraphQL]
    B --> L[LeetCode GraphQL]
    B --> E[Email: SMTP or Brevo HTTPS]
    B --> O[Google and GitHub OAuth]
```

The frontend and backend are independently deployed. External analytics requests and credentials are handled by the backend. Flyway manages database schema migrations.

## Technology stack

| Layer | Technologies |
| --- | --- |
| Frontend | React, TypeScript, Vite, Tailwind CSS, React Router |
| Data and UI | Axios, TanStack Query, Recharts, Lucide, Sonner |
| Backend | Java 21, Spring Boot, Spring MVC, Spring Security, Spring Data JPA, Maven |
| Database | MySQL, TiDB Cloud, Hibernate, Flyway |
| Authentication | JWT, BCrypt, Google and GitHub OAuth, email OTP, HttpOnly refresh cookies |
| Deployment | Docker, Render, Vercel, GitHub |

## Repository structure

```text
DEVTracker/
├── backend/
│   ├── src/main/java/com/devtrack/backend/
│   │   ├── config/
│   │   ├── controller/
│   │   ├── dto/
│   │   ├── entity/
│   │   ├── repository/
│   │   ├── security/
│   │   └── service/
│   ├── src/main/resources/db/migration/
│   ├── pom.xml
│   └── Dockerfile
├── frontend/
│   ├── public/
│   ├── src/
│   ├── package.json
│   └── vercel.json
└── README.md
```

## Local development

### Prerequisites

- Java 21 and the Maven wrapper included in the backend
- Node.js compatible with the project's Vite version (Node 22.12+ recommended) and npm
- MySQL server, Git and optional IntelliJ IDEA / VS Code
- Google and GitHub OAuth credentials and email delivery credentials for authentication

### 1. Clone the repository

```bash
git clone https://github.com/harshal-269/DEVTracker.git
cd DEVTracker
```

### 2. Prepare MySQL

```sql
CREATE DATABASE devtracker CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Flyway applies the migrations on backend startup. Do not edit previously applied migrations.

### 3. Configure the backend

Set the following environment variables in your IDE run configuration or shell. Values below are examples or placeholders, not real credentials.

| Variable | Local value / purpose |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `local` |
| `DB_USERNAME` | Local MySQL username |
| `DB_PASSWORD` | Local MySQL password |
| `JWT_SECRET` | Base64-encoded random secret of at least 32 bytes |
| `OTP_SECRET` | Separate Base64-encoded random secret of at least 32 bytes |
| `GOOGLE_CLIENT_ID` | Google OAuth web client ID |
| `GOOGLE_CLIENT_SECRET` | Google OAuth client secret |
| `GITHUB_CLIENT_ID` | GitHub OAuth application client ID |
| `GITHUB_CLIENT_SECRET` | GitHub OAuth application client secret |
| `MAIL_USERNAME` | SMTP sender account |
| `MAIL_PASSWORD` | SMTP app password |
| `GITHUB_TOKEN` | Optional server-side GitHub token for higher API limits and contribution data |

Google OAuth local origin: `http://localhost:5173`.

Google OAuth local redirect URI: `http://localhost:8080/login/oauth2/code/google`.

GitHub OAuth local redirect URI: `http://localhost:8080/login/oauth2/code/github`. Use a separate OAuth app for local development.

From the backend directory on Windows:

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd spring-boot:run
```

Alternatively, run `BackendApplication` using the configured IntelliJ run configuration. On Linux/macOS use `./mvnw` instead.

### 4. Start the frontend

Create `frontend/.env.local` with:

```dotenv
VITE_API_BASE_URL=http://localhost:8080/api
```

From the frontend directory:

```bash
npm ci
npm run dev
```

Open `http://localhost:5173`. The backend listens on port 8080 by default.

## API overview

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | `/api/health` | Application health |
| GET | `/actuator/health` | Service health |
| GET | `/api/auth/csrf` | CSRF token |
| POST | `/api/auth/register` | Start registration |
| POST | `/api/auth/verify-email` | Verify registration OTP |
| POST | `/api/auth/login` | Sign in |
| POST | `/api/auth/refresh` | Refresh session |
| POST | `/api/auth/logout` | End refresh session |
| POST | `/api/auth/verify-account-link` | Verify ownership and connect a social identity |
| GET | `/api/auth/me` | Current user |
| POST | `/api/auth/forgot-password` | Start password recovery |
| POST | `/api/auth/reset-password` | Complete password reset |
| GET | `/api/analytics/github` | GitHub statistics |
| GET | `/api/analytics/leetcode` | LeetCode statistics |

Protected endpoints require a Bearer access token. State-changing authentication requests require the configured CSRF header and cookie. This table is a selected overview, not a complete API specification.

## One account, multiple sign-in methods

```mermaid
flowchart LR
    E[Email and password] --> U[DEVTracker user]
    G[Google OAuth] --> V[Verified identity linking]
    H[GitHub OAuth] --> V
    V --> U
    U --> D[(Shared workspace data)]
```

Existing accounts with matching verified emails require a separate email OTP before a new social identity is linked. Subsequent sign-ins use the linked identity. Different email addresses are not automatically merged. Social users can set a password through the recovery flow.

Migration V8 introduces `auth_identities` and `auth_link_challenges`, backfills existing social identities and retains existing user IDs. Connected-account management and unlinking are not yet included. These flows are implemented; end-to-end regression and security verification remain necessary.

## Security design

- BCrypt password hashing and short-lived JWT access tokens.
- HttpOnly refresh cookies with server-side hashed refresh tokens and rotation.
- Email verification, OTP expiration, resend cooldowns and attempt limits.
- CSRF protection, restricted CORS and authentication rate limiting.
- Backend-only storage of external API credentials.

Never commit real credentials, tokens or local environment files. These controls are not a claim of an independent security audit.

## Deployment

| Component | Platform |
| --- | --- |
| Frontend | Vercel |
| Backend | Render (Docker) |
| Production database | TiDB Cloud |
| Production email | Brevo HTTPS API |

Production backend configuration additionally uses `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `FRONTEND_URL`, `BREVO_API_KEY`, `BREVO_SENDER_EMAIL`, `BREVO_SENDER_NAME` and `MANAGEMENT_HEALTH_MAIL_ENABLED=false`. Configure the other required backend variables as well. Use the TiDB TLS connection URL and keep credentials private.

Set the Vercel frontend environment variable `VITE_API_BASE_URL` to the deployed backend URL ending in `/api`. Configure the deployed frontend origin and backend OAuth callback in Google Cloud, and the production callback in the GitHub OAuth app.

- Google: `https://devtracker-r8ws.onrender.com/login/oauth2/code/google`
- GitHub: `https://devtracker-r8ws.onrender.com/login/oauth2/code/github`
- Health: `https://devtracker-r8ws.onrender.com/actuator/health`

## Build and verification

```bash
# Frontend
npm run lint
npm run build
```

```powershell
# Backend (Windows, with test database configuration)
.\mvnw.cmd clean compile
.\mvnw.cmd test
```

Manual regression checks should cover registration and OTP resend, Google and GitHub sign-in, account linking (including invalid, expired and reused OTPs), password recovery, session refresh/logout, analytics, workspace CRUD, mobile layouts and production deployment.

## Current limitations and roadmap

- Free backend hosting can introduce cold starts and monthly resource limits; continuous availability is not guaranteed.
- GitHub API quotas are shared across requests using the backend token. Repository and activity results may be bounded.
- LeetCode integration relies on unofficial endpoints and can be affected by upstream changes.
- Historical data depends on successful synchronization; it is not a complete reconstruction of all past activity.
- Further integration testing, security review, performance tuning and hosting improvements are planned.

## Author

Developed by [Harshal](https://github.com/harshal-269).

---

<div align="center"><strong>DEVTracker</strong> · A developer workspace for continuous learning and progress.</div>
