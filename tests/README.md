# SmartLab AI Test Suite Overview

Tests are organized by scope:

## 1. Automated CI & Microservice Unit/MockMvc Suites
- **`api-gateway/src/test`**: Edge JWT validation, public path bypass, `401`/`503` structured JSON handling (`ApiGatewayApplicationTests`, `GatewaySecurityTests`).
- **`auth-service/src/test`**: BCrypt hashing, OTP generation/expiry/rate limits, JWT claims, refresh rotation (`AuthSecurityTests`, `AuthServiceIntegrationTest`).
- **`business-service/src/test`**: Mockito unit tests (`BookingServiceMockitoTest`, `FaultMaintenanceServiceMockitoTest`), pessimistic locking concurrency (`BookingWorkflowConcurrencyTest`), RBAC/department isolation (`SmartLabSecurityTests`), equipment & CSV (`EquipmentLabManagementIntegrationTest`), fault-to-repair (`FaultMaintenanceLifecycleTest`), analytics (`PredictiveAnalyticsIntegrationTest`), notifications & Twilio simulator (`NotificationAndEmailIntegrationTest`), RAG chatbot & scope guard (`AiChatbotRagIntegrationTest`), and full workflow integration (`CompleteWorkflowE2EIntegrationTest`).

## 2. Repository Test Scripts (`tests/`)
- **`tests/api/api_contract_checks.ps1`**: Health checks, CORS headers, `401` missing/tampered JWT rejection, and `403` RBAC checks via Gateway (`:8090`).
- **`tests/integration/e2e_live_verification.ps1`**: Full Student → Booking → Pending Notification → Faculty Approve/Issue/Complete → Fault → Technician Assign → Repair → Verify → Admin Analytics → RAG Chatbot live MySQL verification.
- **`tests/frontend/frontend_build_check.ps1`**: Verifies `npm.cmd run build`, `dist/index.html`, and zero exposed secrets in `frontend/src/`.

Run locally with all services active:
```powershell
powershell -ExecutionPolicy Bypass -File .\tests\api\api_contract_checks.ps1
powershell -ExecutionPolicy Bypass -File .\tests\integration\e2e_live_verification.ps1
powershell -ExecutionPolicy Bypass -File .\tests\frontend\frontend_build_check.ps1
```
