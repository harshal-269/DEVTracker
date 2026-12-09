
<div align="center">

  <img src="./frontend/public/devtracker-logo.png" width="130" height="130" alt="DEVTracker Logo"/>

  <h1>DEVTracker</h1>

  <h3>Track. Analyze. Evolve.</h3>

  <p>
    A unified developer analytics and productivity platform.<br/>
    Transform your coding activity into meaningful insights.
  </p>

  <br/>

  <img src="https://img.shields.io/badge/VERSION-3.0.2-22C55E?style=for-the-badge&labelColor=0D1117" alt="Version"/>
  <img src="https://img.shields.io/badge/STATUS-ACTIVE_DEVELOPMENT-22C55E?style=for-the-badge&labelColor=0D1117" alt="Status"/>

  <br/><br/>

  <a href="https://devtracker-hd.vercel.app/">
    <img src="https://img.shields.io/badge/LAUNCH_APPLICATION-16A34A?style=for-the-badge&logo=vercel&logoColor=white" alt="Live Application"/>
  </a>
  <a href="https://github.com/harshal-269/DEVTracker/issues">
    <img src="https://img.shields.io/badge/REPORT_ISSUE-161B22?style=for-the-badge&logo=github&logoColor=white" alt="Report Issue"/>
  </a>

  <br/><br/>

  <img src="https://img.shields.io/badge/Java_21-0D1117?style=flat-square&logo=openjdk&logoColor=white"/>
  <img src="https://img.shields.io/badge/Spring_Boot-0D1117?style=flat-square&logo=springboot&logoColor=6DB33F"/>
  <img src="https://img.shields.io/badge/React-0D1117?style=flat-square&logo=react&logoColor=61DAFB"/>
  <img src="https://img.shields.io/badge/TypeScript-0D1117?style=flat-square&logo=typescript&logoColor=3178C6"/>
  <img src="https://img.shields.io/badge/MySQL-0D1117?style=flat-square&logo=mysql&logoColor=4479A1"/>
  <img src="https://img.shields.io/badge/Docker-0D1117?style=flat-square&logo=docker&logoColor=2496ED"/>

  <br/><br/>

  <a href="#overview">Overview</a> •
  <a href="#key-features">Features</a> •
  <a href="#system-architecture">Architecture</a> •
  <a href="#local-development">Installation</a> •
  <a href="#development-roadmap">Roadmap</a>

</div>

---


---

## Overview

DEVTracker is a full-stack developer productivity platform that brings coding analytics, project management, personal goals, and development activity together in a single workspace.

Instead of switching between multiple platforms to monitor progress, developers can use DEVTracker to visualize their activity, understand coding patterns, organize projects, and track long-term improvement.

The application is built using a modern React frontend, a Java Spring Boot backend, and a persistent cloud database.

## Key Features

| Module | Capabilities |
| :--- | :--- |
| **Developer Dashboard** | Centralized overview of coding activity, progress and productivity |
| **GitHub Analytics** | Contribution activity, repository insights and coding statistics |
| **LeetCode Analytics** | Problem-solving statistics, progress and activity insights |
| **DSA Tracker** | Track data structures and algorithms preparation |
| **Project Management** | Organize development projects, tasks and milestones |
| **Goal Management** | Create, monitor and manage development goals |
| **Reports & Insights** | Visualize development activity and historical progress |
| **Authentication** | Email authentication, Google OAuth and GitHub OAuth |
| **Profile Management** | Personal information, profile photos and preferences |
| **Account Security** | Password management, OTP verification and session controls |
| **Appearance** | Responsive interface with light and dark themes |

---

## Technology Stack

<div align="center">

### Frontend

![React](https://img.shields.io/badge/React-20232A?style=flat-square&logo=react&logoColor=61DAFB)
![TypeScript](https://img.shields.io/badge/TypeScript-3178C6?style=flat-square&logo=typescript&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-646CFF?style=flat-square&logo=vite&logoColor=white)
![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-06B6D4?style=flat-square&logo=tailwindcss&logoColor=white)
![React Router](https://img.shields.io/badge/React_Router-CA4245?style=flat-square&logo=reactrouter&logoColor=white)
![TanStack Query](https://img.shields.io/badge/TanStack_Query-FF4154?style=flat-square&logo=reactquery&logoColor=white)
![Axios](https://img.shields.io/badge/Axios-5A29E4?style=flat-square&logo=axios&logoColor=white)
![Recharts](https://img.shields.io/badge/Recharts-2563EB?style=flat-square)

### Backend

![Java](https://img.shields.io/badge/Java_21-E76F00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-6DB33F?style=flat-square&logo=springsecurity&logoColor=white)
![Hibernate](https://img.shields.io/badge/Hibernate-59666C?style=flat-square&logo=hibernate&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-C71A36?style=flat-square&logo=apachemaven&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-000000?style=flat-square&logo=jsonwebtokens&logoColor=white)

### Database & Infrastructure

![MySQL](https://img.shields.io/badge/MySQL-4479A1?style=flat-square&logo=mysql&logoColor=white)
![TiDB](https://img.shields.io/badge/TiDB-DC382D?style=flat-square)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?style=flat-square&logo=flyway&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white)
![Render](https://img.shields.io/badge/Render-000000?style=flat-square&logo=render&logoColor=white)
![Vercel](https://img.shields.io/badge/Vercel-000000?style=flat-square&logo=vercel&logoColor=white)
![GitHub](https://img.shields.io/badge/GitHub-181717?style=flat-square&logo=github&logoColor=white)

</div>

---

## System Architecture

```mermaid
flowchart TD
    U[Developer] --> F[React Frontend]
    F -->|REST API / HTTPS| B[Spring Boot Backend]

    B --> S[Authentication and Security]
    B --> A[Analytics Services]
    B --> W[Developer Workspace]

    S --> O[Google and GitHub OAuth]
    S --> E[Email and OTP Service]

    A --> G[GitHub API]
    A --> L[LeetCode Integration]

    S --> D[(Database)]
    A --> D
    W --> D

    D --> M[MySQL - Local]
    D --> T[TiDB - Production]
```

### Architectural Principles

- Separation of frontend and backend responsibilities.
- REST-based communication between application layers.
- Centralized authentication and authorization.
- Modular backend services and reusable frontend components.
- Persistent storage with version-controlled database migrations.
- Independent local and production configurations.

---

## Application Modules

### Developer Analytics

DEVTracker integrates development activity from external platforms and presents it through a centralized analytics interface.

- GitHub contribution activity.
- Repository and development statistics.
- LeetCode problem-solving progress.
- Coding activity visualization.
- Historical analytics and productivity insights.

### Developer Workspace

A dedicated workspace for organizing development activities and tracking personal progress.

- Development projects and tasks.
- DSA preparation tracking.
- Personal development goals.
- Progress monitoring.
- Reports and activity history.

### Authentication & Security

The authentication system supports multiple sign-in methods and account-management workflows.

- Email and password authentication.
- Google OAuth 2.0.
- GitHub OAuth 2.0.
- Email verification using OTP.
- JWT-based access tokens.
- Refresh token management.
- Password recovery.
- Protected frontend routes.
- Backend authorization.
- Account and session management.

### Profile & Personalization

- Editable developer profiles.
- Profile photo uploads.
- Account verification status.
- Authentication provider status.
- Password management.
- Light and dark themes.
- Responsive application layout.

---

## Project Structure

```text
DEVTracker/
│
├── frontend/
│   ├── public/
│   ├── src/
│   │   ├── api/
│   │   ├── components/
│   │   ├── pages/
│   │   └── App.tsx
│   ├── package.json
│   └── vite.config.ts
│
├── backend/
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── com/devtrack/backend/
│   │       │       ├── controller/
│   │       │       ├── service/
│   │       │       ├── repository/
│   │       │       ├── dto/
│   │       │       └── exception/
│   │       └── resources/
│   │           └── db/migration/
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
│
└── README.md
```

> Simplified representation of the application structure.

---

## Local Development

### Prerequisites

Ensure the following tools are installed:

- Java Development Kit 21
- Node.js and npm
- MySQL Server
- Git
- IntelliJ IDEA or another Java IDE
- Visual Studio Code or another frontend editor

### 1. Clone the Repository

```bash
git clone https://github.com/harshal-269/DEVTracker.git
cd DEVTracker
```

### 2. Configure the Database

Create a local MySQL database.

```sql
CREATE DATABASE devtracker;
```

Configure the backend database credentials and required authentication environment variables.

Flyway manages database schema migrations during application startup.

### 3. Start the Backend

```bash
cd backend
```

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux / macOS:

```bash
./mvnw spring-boot:run
```

Backend URL:

```text
http://localhost:8080
```

### 4. Start the Frontend

Open another terminal from the project root.

```bash
cd frontend
npm install
npm run dev
```

Frontend URL:

```text
http://localhost:5173
```

---

## Environment Configuration

### Backend

Configure the required environment variables through the IDE or hosting platform.

| Variable | Purpose |
| :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | Active application environment |
| `DB_URL` | Database connection URL |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET` | JWT signing secret |
| `OTP_SECRET` | OTP security secret |
| `GOOGLE_CLIENT_ID` | Google OAuth client ID |
| `GOOGLE_CLIENT_SECRET` | Google OAuth client secret |
| `GITHUB_CLIENT_ID` | GitHub OAuth client ID |
| `GITHUB_CLIENT_SECRET` | GitHub OAuth client secret |
| `GITHUB_TOKEN` | GitHub analytics API authentication |
| `FRONTEND_URL` | Authorized frontend URL |
| `MAIL_USERNAME` | Local email configuration |
| `MAIL_PASSWORD` | Local email credentials |
| `BREVO_API_KEY` | Production email service |
| `BREVO_SENDER_EMAIL` | Verified sender email |
| `BREVO_SENDER_NAME` | Application sender name |

### Frontend

```env
VITE_API_BASE_URL=http://localhost:8080/api
```

> Never commit actual credentials, API tokens, OAuth secrets, or production environment files to version control.

---

## Deployment

DEVTracker uses independently hosted frontend and backend services with a persistent cloud database.

| Service | Platform |
| :--- | :--- |
| Frontend | Vercel |
| Backend | Render |
| Production Database | TiDB Cloud |
| Local Database | MySQL |
| Production Email | Brevo |
| Version Control | GitHub |

### Live Services

- **Application:** https://devtracker-hd.vercel.app/
- **Backend:** https://devtracker-r8ws.onrender.com/
- **Repository:** https://github.com/harshal-269/DEVTracker

The backend uses free-tier hosting. Initial requests may take longer when the service resumes from inactivity.

---

## Development Workflow

The project follows a branch-based development workflow.

```mermaid
flowchart LR
    A[Local Development] --> B[Build and Test]
    B --> C[Development Branch]
    C --> D[Main Branch]
    D --> E[Production Deployment]
```

| Branch | Responsibility |
| :--- | :--- |
| `development` | Feature development, integration and testing |
| `main` | Deployment and release management |

### Build Verification

Backend:

```powershell
.\mvnw.cmd clean compile
```

Frontend:

```bash
npm run lint
npm run build
```

---

## Release History

| Version | Highlights |
| :--- | :--- |
| v1.0 | Core application and developer workspace |
| v2.0 | Analytics, dashboard and authentication improvements |
| v2.4 | Enhanced GitHub analytics |
| v2.6 | Profile management and analytics synchronization |
| v3.0 | Profile photo uploads and application improvements |
| v3.0.1 | Professional profile redesign |
| v3.0.2 | Account security and authentication management update |

### Latest Update — v3.0.2

- Independent email verification and password status.
- Improved password management controls.
- OTP-protected provider disconnection.
- Protection against removing the last login method.
- Refresh session revocation improvements.
- Existing profile photo functionality retained.

**Release status:** Partial account-management update. Full regression testing is pending.

---

## Development Roadmap

### Implemented

- [x] Full-stack application architecture
- [x] JWT authentication and refresh tokens
- [x] Google and GitHub OAuth
- [x] Email OTP verification
- [x] Password recovery
- [x] GitHub analytics integration
- [x] LeetCode analytics integration
- [x] Developer workspace
- [x] Project and goal management
- [x] Profile photo uploads
- [x] Responsive dashboard
- [x] Cloud database integration
- [x] Frontend and backend deployment

### In Progress

- [ ] Direct OAuth provider linking from profile
- [ ] Verified email change functionality
- [ ] Complete account-management regression testing
- [ ] Expanded automated test coverage
- [ ] Analytics performance optimization
- [ ] Final security review
- [ ] Stable v3.1 release

---

## Engineering Objectives

DEVTracker was developed to explore practical software engineering concepts through a real-world full-stack application.

The project focuses on:

- Building scalable REST API architectures.
- Implementing secure authentication workflows.
- Integrating external developer platforms.
- Managing relational database schemas.
- Designing maintainable frontend components.
- Deploying independently hosted application services.
- Following structured version-control practices.

---

## Feedback & Issues

Suggestions, bug reports and feature requests are welcome.

[Open an Issue](https://github.com/harshal-269/DEVTracker/issues)

---

## Developer

<div align="center">

### Harshal Darandale

Software Developer · Engineering Student

Java & Spring Boot · Full-Stack Development · Data Structures & Algorithms

[![GitHub](https://img.shields.io/badge/GitHub-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/harshal-269)
[![Portfolio](https://img.shields.io/badge/Portfolio-2563EB?style=for-the-badge&logo=vercel&logoColor=white)](https://harshal20-portfolio.vercel.app/)
[![Email](https://img.shields.io/badge/Email-EA4335?style=for-the-badge&logo=gmail&logoColor=white)](mailto:harshaldev20@gmail.com)

</div>

---

<div align="center">

**DEVTRACKER**

*Build consistently. Track intelligently. Improve continuously.*

Developed and maintained by Harshal Darandale.

</div>
