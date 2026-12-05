
# DEVTracker

A full-stack developer productivity and analytics platform.

## Overview

DEVTracker helps developers track their coding journey,
manage projects, monitor DSA progress and visualize
their development activity.

## Planned Features

- Secure registration and login
- JWT authentication
- Google OAuth
- GitHub analytics
- LeetCode analytics
- Developer dashboard
- DSA roadmap and progress tracking
- Project and task management
- Goals and milestones
- Historical analytics
- Personalized insights

## Technology Stack

### Frontend
- React
- TypeScript
- Vite
- Tailwind CSS
- Axios
- TanStack Query
- Recharts

### Backend
- Java 21
- Spring Boot 4.1.3
- Spring Security
- JWT
- Spring Data JPA
- Hibernate
- Flyway
- Maven

### Database
- MySQL (Development)
- TiDB (Production - Planned)

### Deployment
- Vercel (Planned)
- Render (Planned)

## Project Structure

    DEVTracker/
    ├── frontend/
    ├── backend/
    ├── .gitignore
    └── README.md

## Development Status

Currently under active development.

- Phase 1: Project Foundation - Completed
- Phase 2: Database Connectivity - Completed
- Phase 3: Backend Architecture - Completed
- Phase 4: Authentication - In Progress

## Local Development

Frontend:

    cd frontend
    npm install
    npm run dev

Backend:

    cd backend
    mvnw.cmd spring-boot:run

Configure the required environment variables before
starting the backend.

## Security

Database credentials, JWT secrets and other sensitive
configuration must never be committed to this repository.
