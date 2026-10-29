# MediStock — Medicine Inventory Management System

A production-grade, beginner-friendly pharmacy inventory management application built with **Java 17, Spring Boot 3.x, Thymeleaf, Spring Data JPA, H2 Database, Docker, Jenkins, and Kubernetes (Minikube)**.

---

## 📌 Project Overview

MediStock enables pharmacies and healthcare dispensaries to:
- Monitor inventory stock levels in real time.
- Identify low-stock medicines before stock-outs occur.
- Automatically track expiration dates and identify medicines expiring within the next 90 days.
- Flag and isolate expired medications.
- Provide a responsive dashboard with real-time KPI summary counters, keyword search, and filters.
- Deploy with high availability and health probes to Kubernetes using persistent volume storage.

---

## 🛠️ Technology Stack

| Component | Technology | Description |
|---|---|---|
| **Language** | Java 17 / 21 LTS | Core programming language |
| **Framework** | Spring Boot 3.3.x | Enterprise application framework |
| **Web MVC** | Spring MVC & Thymeleaf | Server-side web UI rendering |
| **Frontend** | HTML5, CSS3, Bootstrap 5, Bootstrap Icons | Responsive UI design |
| **ORM / Database** | Spring Data JPA / H2 Database | Persistent file-based database for dev, persistent volume for K8s |
| **Observability** | Spring Boot Actuator | Health probes (`/actuator/health/liveness`, `/actuator/health/readiness`) |
| **Build Tool** | Apache Maven 3.9+ & Maven Wrapper | Deterministic compilation & packaging |
| **Automated Testing** | JUnit 5, Mockito, Spring Boot Test, MockMvc | Full unit and integration coverage |
| **Containerization** | Docker (Multi-stage build) | Secure non-root lightweight image |
| **CI/CD Pipeline** | Jenkins (Declarative Pipeline) | Automated checkout, test, build, containerization & deployment |
| **Orchestration** | Kubernetes & Minikube | Namespace, Deployment, Service, and PVC |

---

## 🩺 Application Features & Business Rules

### 1. Dashboard Metrics
- **Total Inventory**: Count of all registered medicine batches.
- **Low Stock Alert**: Triggered when `quantity <= minStockThreshold` (and `quantity > 0`).
- **Out of Stock**: Triggered when `quantity == 0`.
- **Expiring Soon**: Triggered when expiry date is within **90 days** from the current date (`today <= expiryDate <= today + 90 days`).
- **Expired Items**: Triggered when `expiryDate < today`.

### 2. Inventory Operations (CRUD)
- **Add Medicine**: Form with input validation (blank names/batches prevented; negative quantities/prices rejected).
- **Edit Medicine**: Update stock levels, price, batch numbers, or expiration dates.
- **Delete Medicine**: Protected POST operation with interactive modal confirmation to prevent accidental data loss.
- **Search & Filters**: Instant table filtering by status (All, Low Stock, Expiring Soon, Expired, Out of Stock) or search query.

---

### 3. Security & Role-Based Access Control (RBAC)
- **Authentication**: Form-based database authentication using BCrypt password hashing.
- **Roles**:
  - `ADMIN`: Complete management of medicine inventory, batch registrations, deletions, user approvals, and staff accounts.
  - `PHARMACIST`: View medicines, manage and update stock quantities, view alert notifications. Restricted from deleting records and accessing user management.
- **Public Registration (`/register`)**: Allows pharmacists to sign up (full name, username, email, password, confirm password). No role selector is exposed; the server strictly assigns the `PHARMACIST` role.
- **Safe Approval Policy**: Newly registered pharmacist accounts default to `PENDING` status and cannot authenticate until reviewed and approved by an administrator.
- **User Management (`/users`)**: Admin-only portal to review pending approval requests, approve/reject registrations, and activate/deactivate accounts.
- **CSRF Protection**: Retained and enforced across all state-changing endpoints with secure POST logout.

### Initial Seed Accounts:
| Username | Password | Role | Status | Permissions |
|---|---|---|---|---|
| `admin` | `Admin@123` | `ADMIN` | `ACTIVE` | Full control (Inventory + Staff Management) |
| `pharmacist` | `Pharm@123` | `PHARMACIST` | `ACTIVE` | Inventory viewing and stock updates |

---

## 🚀 Stage 1: Local Development Quickstart

### Prerequisites
- JDK 17 or higher (`java -version`)
- Maven 3.8+ (or simply use the included `./mvnw` wrapper)

### Step 1: Run the Application
From the project root directory:

**Using Maven Wrapper (Windows):**
```powershell
.\mvnw.cmd spring-boot:run
```

**Using installed Maven:**
```bash
mvn spring-boot:run
```

### Step 2: Access the Application
Open your web browser and navigate to:
- **Login Portal**: [http://localhost:8081/login](http://localhost:8081/login)
- **Pharmacist Registration**: [http://localhost:8081/register](http://localhost:8081/register)
- **MediStock Dashboard**: [http://localhost:8081/medicines](http://localhost:8081/medicines)
- **User & Approval Management (Admin Only)**: [http://localhost:8081/users](http://localhost:8081/users)
- **Actuator Health Check**: [http://localhost:8081/actuator/health](http://localhost:8081/actuator/health)
- **H2 Local Console**: [http://localhost:8081/h2-console](http://localhost:8081/h2-console)
  - JDBC URL: `jdbc:h2:file:./data/medistockdb`
  - User: `sa`
  - Password: *(leave blank)*

---

## 🧪 Stage 2: Automated Testing

Run the automated test suite (41 comprehensive tests):

```bash
mvn test
# or using the wrapper:
.\mvnw.cmd test
```

### Tests Executed (41 Total):
1. `MediStockApplicationTests`: Verifies Spring Boot ApplicationContext boots cleanly.
2. `SecurityAuthenticationTest` (29 tests):
   - Loading `/login` and `/register` pages with brand styling.
   - Successful pharmacist registration (defaults to `PENDING` status).
   - Validation failure on duplicate username or duplicate email.
   - Validation failure on password confirmation mismatch and short password (<8 chars).
   - Password hashing verified with BCrypt (`$2a$` hash matching raw password).
   - Public registration privilege escalation prevention (strictly enforces `PHARMACIST` role).
   - `PENDING` and `DISABLED` accounts rejected at authentication.
   - Approved `ACTIVE` accounts authenticate successfully.
   - Unauthenticated redirection to `/login`.
   - Access restriction (403 Forbidden) for pharmacists on `/users` and medicine deletion.
   - Admin approval queue operations: approving, rejecting, and status toggles.
   - Self-deactivation and last-admin deactivation prevention safeguards.
   - Session termination and CSRF logout validation.
3. `MedicineServiceTest` (5 tests):
   - Medicine creation, ID retrieval, stock updates, and record deletion.
   - Accurate low-stock (`<= minStockThreshold`) and out-of-stock (`== 0`) calculations.
   - Expiration alert calculations (expired vs. expiring within 90 days).
4. `MedicineControllerTest` (6 tests):
   - Authenticated root redirect and dashboard metric rendering.
   - Form validation failure handling and creation workflows with CSRF tokens.
   - Safe POST record deletion for administrators.
   - Validation failure handling (reloads form with field-specific errors).
   - Safe POST record deletion.

---

## 🐳 Stage 3: Containerization with Docker

The project includes an optimized **multi-stage Dockerfile**:
- Compiles the application inside a Maven build container.
- Copies the resulting JAR into a minimal **Eclipse Temurin JRE 17 Alpine** runtime image.
- Runs under a dedicated **non-root user** (`medistock:medistock`) for security.
- Exposes port `8080` and includes an internal health check against `/actuator/health`.

### 1. Build Docker Image
```bash
docker build -t medistock:1.0.0 -t medistock:latest .
```

### 2. Run Container Locally
```bash
docker run -d \
  -p 8080:8080 \
  -v medistock-data:/app/data \
  -e "SPRING_PROFILES_ACTIVE=prod" \
  --name medistock-app \
  medistock:latest
```

### 3. Verify Container Health
```bash
docker ps
curl http://localhost:8080/actuator/health
```

---

## ☸️ Stage 4: Kubernetes Deployment (Minikube)

All Kubernetes resource manifests reside in the [`k8s/`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/k8s/) folder:
- [`namespace.yaml`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/k8s/namespace.yaml): Creates isolated `medistock` namespace.
- [`pvc.yaml`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/k8s/pvc.yaml): Requests 1Gi PersistentVolumeClaim mounted at `/app/data` to ensure medicine inventory data survives pod restarts.
- [`deployment.yaml`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/k8s/deployment.yaml): Deploys the application with resource limits, liveness & readiness probes.
- [`service.yaml`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/k8s/service.yaml): Exposes the application externally via NodePort `30080`.

### Step-by-Step Deployment Instructions

#### 1. Start Minikube
```bash
minikube start
```

#### 2. Load the Local Docker Image into Minikube
Because the image is built locally, load it directly into Minikube's Docker daemon without needing a public registry:
```bash
minikube image load medistock:latest
```

#### 3. Apply Kubernetes Manifests
```bash
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/pvc.yaml -n medistock
kubectl apply -f k8s/deployment.yaml -n medistock
kubectl apply -f k8s/service.yaml -n medistock
```

#### 4. Monitor Pods and Rollout Status
```bash
kubectl get pods -n medistock -w
kubectl rollout status deployment/medistock-deployment -n medistock
```

#### 5. Open the Application from Minikube
```bash
minikube service medistock-service -n medistock
```
*(Alternatively, access directly via `http://<minikube-ip>:30080/`)*.

---

## ⚙️ Stage 5: CI/CD Pipeline with Jenkins

The [`Jenkinsfile`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/Jenkinsfile) defines an automated Declarative Pipeline with the following stages:

```
[Checkout] ➔ [Test & Verify] ➔ [Package Application] ➔ [Build Docker Image] ➔ [Health Check] ➔ [Deploy to K8s]
```

1. **Checkout**: Pulls the latest commit from the Git repository.
2. **Test & Verify**: Executes `./mvnw clean test` and publishes JUnit surefire test reports.
3. **Package Application**: Builds the production-ready fat jar.
4. **Build Docker Image**: Builds and tags `medistock:${BUILD_NUMBER}`.
5. **Container Health Check**: Starts an ephemeral container and queries `http://localhost:8081/actuator/health` to verify that the application boots and reports status UP.
6. **Deploy to Kubernetes**: Applies manifests and issues `kubectl set image` to update the running deployment.

---

## 🔒 Security & Best Practices

1. **Local Database Protection**: Local database storage (`data/`, `*.mv.db`) is strictly excluded in [`.gitignore`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/.gitignore) to prevent committing sensitive pharmacy data.
2. **H2 Console Disabled in Production**: `application-prod.properties` disables the H2 web console (`spring.h2.console.enabled=false`) to prevent arbitrary SQL execution.
3. **Non-Root Container Execution**: The Docker container runs under an unprivileged user `medistock:medistock` rather than root.
4. **Probes & Graceful Failures**: Kubernetes liveness and readiness probes query Spring Boot Actuator endpoints to automatically detect and restart unresponsive pods.
5. **Persistent Storage**: Kubernetes deployment mounts a `PersistentVolumeClaim` at `/app/data` so inventory changes persist across container updates and restarts.
