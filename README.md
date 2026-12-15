# SMARTLAB AI

### AI-Powered Laboratory Management and Predictive Maintenance Platform

SMARTLAB AI is a web-based platform designed to simplify laboratory operations, manage equipment bookings, monitor equipment faults, and support predictive maintenance through intelligent data analysis.

## Features

- **Authentication:** Secure login and role-based access.
- **Laboratory Management:** Manage laboratory equipment and departments.
- **Equipment Booking:** Request, approve, reject, and track bookings.
- **Fault Management:** Report equipment faults and track maintenance.
- **Predictive Maintenance:** Analyze equipment usage and maintenance indicators.
- **AI Assistant:** Gemini-powered assistant for SmartLab-related queries.
- **Notifications:** In-app notifications and email alerts.
- **Analytics Dashboard:** View equipment utilization, booking trends, and fault statistics.

## Technology Stack

| Component | Technologies |
|---|---|
| Frontend | React 19, Vite, Tailwind CSS |
| Backend | Java 17, Spring Boot |
| Architecture | Microservices |
| Security | Spring Security, JWT, BCrypt |
| Database | MySQL 8 |
| ORM | Spring Data JPA, Hibernate |
| AI Integration | Google Gemini API |
| Build Tool | Maven |

## System Architecture

- API Gateway
- Authentication Service
- Business Service
- React Frontend
- MySQL Databases
- Gemini AI Integration

## Project Structure

```text
SmartLab-AI/
├── .github/
│   └── workflows/
├── api-gateway/
├── auth-service/
├── business-service/
├── frontend/
├── database/
│   ├── auth_db/
│   ├── smartlab/
│   └── seed-data/
├── tests/
│   ├── integration/
│   ├── api/
│   └── frontend/
├── docs/
│   ├── architecture/
│   ├── screenshots/
│   └── project-report/
├── .gitignore
└── README.md
```

## Local Development Ports

| Service | Port |
|---|---:|
| API Gateway | 8090 |
| Authentication Service | 8081 |
| Business Service | 8082 |
| React Frontend | 5173 |
| MySQL | 3306 |

## Security

- JWT-based authentication
- Role-based authorization
- Password hashing using BCrypt
- Department-level data access restrictions
- Environment-based secret management

## Project Status

Development in progress.

## Contributors

SmartLab AI Project Team
