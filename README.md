# SMARTLAB AI – Laboratory Management and Predictive Maintenance Platform

A full-stack microservices platform for academic laboratory governance, conflict-free equipment scheduling, server-side department isolation, fault & preventive maintenance tracking, rule-based operational analytics, asynchronous alerts, and a domain-guarded Google Gemini 1.5 Flash RAG assistant.

---

## Key Features

- **Role-Tailored Portals**: Dedicated dashboards for **Students**, **Faculty**, **Technicians**, and **Administrators**, plus public Landing, Features, About, Register, OTP Activation, and Forgot-Password views.
- **Conflict-Free Reservations**: Real-time occupied slot display, pessimistic row locking (`PESSIMISTIC_WRITE`), faculty review queue approval/rejection with mandatory reasons, QR gate pass verification, and audit logging.
- **Fault Triage & Preventive Maintenance**: Fault reporting immediately marks equipment `FAULTY`, blocks new bookings, notifies admins/faculty, dispatches technicians, tracks repair verification before `AVAILABLE` restoration, and sends overdue/upcoming preventive reminders.
- **Rule-Based Analytics Engine**: Computes Usage Rate, Monitored Assets, Hardware Health Index, Demand Forecast, Asset Utilization Load, Weekly Demand Distribution (`Recharts`), Fault Severity Triage, and a transparent Data-Density Confidence Score from live MySQL records.
- **Gemini 1.5 Flash RAG Assistant**: Server-side strict domain scope guard (`isInScope`), live department-scoped MySQL retrieval, and backend-controlled `GEMINI_API_KEY`.

---

## Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Frontend** | React 19, Vite, Tailwind CSS 3.4, React Router v6, Axios, Recharts, Lucide React, React Hot Toast |
| **API Gateway** | Spring Cloud Gateway 2023.0.1 (`:8090`), WebFlux, Edge JJWT Filter, Global CORS & JSON Error Handler |
| **Backend Services** | Java 17, Spring Boot 3.2.5 (`auth-service :8081`, `business-service :8082`), Spring Security, Spring Data JPA, Hibernate 6, Bean Validation |
| **Database** | MySQL 8.0 (`auth_db` & `smartlab`), Flyway Migrations |
| **AI & Messaging** | Google Gemini 1.5 Flash REST API (backend-only), JavaMailSender (`@Async` Gmail SMTP TLS 587), Twilio SMS Simulator |
| **CI/CD** | GitHub Actions (`backend-ci.yml`, `frontend-ci.yml`), Dockerfiles |

---

## Repository Structure

```text
SmartLab-AI/
├── .github/
│   └── workflows/
│       ├── backend-ci.yml            # CI for api-gateway, backend/auth-service & backend/business-service
│       └── frontend-ci.yml           # CI for React Vite build & secret hygiene scan
├── api-gateway/                      # Port 8090: Spring Cloud Gateway, CORS, JWT edge filter, Dockerfile
├── backend/
│   ├── auth-service/                 # Port 8081: Auth, BCrypt, OTP, JWT, refresh rotation, Flyway (auth_db)
│   └── business-service/             # Port 8082: Bookings, faults, maintenance, analytics, AI RAG, Flyway (smartlab)
├── frontend/                         # Port 5173: React 19 + Vite + Tailwind + Recharts SPA (+ vercel.json)
│   ├── public/                       # Static favicon.svg & public web assets
│   └── src/
│       ├── assets/                   # Application logo & static media
│       ├── components/               # Common UI widgets, NotificationBell, GeminiChatbotWidget
│       ├── pages/                    # Public, Auth, Student, Faculty, Technician, Admin views
│       ├── layouts/                  # PublicLayout, DashboardLayout
│       ├── services/                 # Axios API modules
│       ├── hooks/                    # useDebounce
│       ├── context/                  # AuthContext
│       ├── routes/                   # AppRoutes, ProtectedRoute
│       └── utils/                    # CSV & time formatters
├── tests/
│   ├── integration/                  # Live E2E full-stack workflow verification
│   ├── api/                          # Gateway health, CORS, 401/403 API contract checks
│   ├── frontend/                     # Vite build & source secret-hygiene verification
│   └── README.md                     # Test suite guide
├── .env.example                      # Placeholder environment template (never commit .env)
├── .gitignore
└── README.md
```

---

## Quick Start (Local Development)

### 1. Prerequisites
- **Java JDK 17+** & **Maven 3.9+**
- **Node.js 18+ LTS**
- **MySQL Server 8.0+** running on `localhost:3306`

### 2. MySQL Databases
Create the two schemas before booting the backend services:
```sql
CREATE DATABASE IF NOT EXISTS auth_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS smartlab CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
Flyway migrations inside `backend/auth-service/src/main/resources/db/migration/` and `backend/business-service/src/main/resources/db/migration/` execute automatically on startup.

### 3. Environment Setup
```bat
copy .env.example .env
copy frontend\.env.example frontend\.env
```
Set `SPRING_PROFILES_ACTIVE=default`, `GATEWAY_PORT=8090`, `DEV_SEED_USERS_ENABLED=true`, and your local `DB_USERNAME` / `DB_PASSWORD` in `.env`, and set `VITE_API_BASE_URL=http://localhost:8090` in `frontend\.env`.

### 4. Build & Run Services
```powershell
# Build & test all backend services
cd backend\auth-service; mvn clean test package
cd ..\business-service; mvn clean test package
cd ..\..\api-gateway; mvn clean test package

# Launch services independently
java -jar backend\auth-service\target\auth-service-1.0.0.jar
java -jar backend\business-service\target\business-service-1.0.0.jar
java -jar api-gateway\target\api-gateway-1.0.0.jar

# Frontend
cd frontend; npm install; npm run dev -- --port 5173
```

---

## Seeded Development Accounts (`DEV_SEED_USERS_ENABLED=true`)

| Role | Email | Password | Department |
| :--- | :--- | :--- | :--- |
| **ADMIN** | `admin@smartlab.com` | `admin123` | Global |
| **FACULTY** | `faculty@smartlab.com` | `faculty123` | `CSE` |
| **TECHNICIAN** | `tech.ramanathan@kce.ac.in` | `tech123` | `CSE` |
| **STUDENT** | `student@smartlab.com` | `student123` | `CSE` |

---

## API Routes & Testing

- All frontend requests route through **API Gateway (`http://localhost:8090`)**:
  - `http://localhost:8090/api/auth/**` → **Auth Service (`8081`)**
  - `http://localhost:8090/api/business/**` → **Business Service (`8082`)**
- Run automated contract & E2E verification against running local services:
  - `powershell -ExecutionPolicy Bypass -File .\tests\api\api_contract_checks.ps1`
  - `powershell -ExecutionPolicy Bypass -File .\tests\integration\e2e_live_verification.ps1`


##Collaborators 
@ktvishwa08
