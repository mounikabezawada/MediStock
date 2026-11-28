# MediStock — Medicine Inventory Management System

A production-grade, beginner-friendly pharmacy inventory management application built with **Java 17, Spring Boot 3.x, Thymeleaf, Spring Data JPA, H2 Database, Docker, Jenkins, and Kubernetes (Minikube)**.

> 📑 **Documentation & Project Reports**:
> - 📘 **[MediStock DevOps Project Report (PDF)](docs/MediStock_DevOps_Report.pdf)**: Complete 26-page academic & technical project documentation.
> - 📗 **[MediStock Libraries & System Requirements (PDF)](docs/medistock_library.pdf)**: Comprehensive specification of installed libraries, runtime dependencies, and system requirements.
> - 🗄️ **[Database Architecture & H2 Console Guide](docs/DATABASE_GUIDE.md)**: Localhost database access, schema reference, and viva demonstration queries.
> - 📜 **[Database Schema & SQL Script](docs/database_schema.sql)**: Raw SQL DDL and verification queries.
> - 📖 **[Comprehensive Project & DevOps Guide (Markdown)](PROJECT_DOCUMENTATION.md)**: Deep dive into the architecture, CI/CD pipeline, and deployment guide.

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

## 🔄 DevOps Architecture & Tool Roles

| Tool | Purpose in MediStock | Example in MediStock |
|---|---|---|
| **Maven** | Builds the Java application and runs tests. | Checks whether the medicine management code works correctly. |
| **Docker** | Packages the application and its runtime into a container image. | Runs MediStock in a consistent environment. |
| **Jenkins** | Automates the build, test, and Docker image creation steps. | Automatically checks your code whenever you trigger a pipeline. |
| **GitHub** | Stores your source code and Jenkinsfile. | Jenkins retrieves your project from your repository. |

### How the Tools Work Together in MediStock

```
[1. GitHub]
   └── Stores source code and Jenkinsfile in https://github.com/mounikabezawada/MediStock.git
         │
         ▼
[2. Jenkins]
   └── Triggers pipeline and pulls code from GitHub (SCM)
         │
         ▼
[3. Maven]
   └── Compiles code (mvn clean compile)
   └── Runs 41 automated unit & integration tests (mvn test)
   └── Packages production executable JAR (target/medistock-1.0.0.jar)
         │
         ▼
[4. Docker]
   └── Packages runtime into container image (medistock:latest)
   └── Deploys medistock-app container on port 8081
   └── Mounts ./data:/app/data for persistent H2 medicine inventory
   └── Verifies health status via /actuator/health
```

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
- **H2 Local Database Console**: [http://localhost:8081/h2-console](http://localhost:8081/h2-console)
  - Driver Class: `org.h2.Driver`
  - JDBC URL: `jdbc:h2:file:./data/medistockdb`
  - User: `sa`
  - Password: *(leave blank / empty)*

---

## 🗄️ Database Management & Localhost H2 Console

MediStock includes a built-in browser-based **H2 Database Console** for live inspection of database tables, records, schema structure, and SQL testing:

- **Web Console URL**: [http://localhost:8081/h2-console](http://localhost:8081/h2-console)
- **Driver Class**: `org.h2.Driver`
- **JDBC Connection URL**: `jdbc:h2:file:./data/medistockdb`
- **User Name**: `sa`
- **Password**: *(leave blank / empty)*
- **Physical Storage Location**: [`./data/medistockdb.mv.db`](data/) (persistent file-based disk storage)

### Live Database Tables:
1. **`MEDICINES`**: Stores batch number, chemical category, unit price, stock count, safety reorder thresholds, and expiration dates.
2. **`USERS`**: Stores staff accounts with BCrypt-hashed passwords and RBAC roles (`ROLE_ADMIN`, `ROLE_PHARMACIST`).

### Common Verification SQL Queries:
```sql
-- View all inventory records
SELECT * FROM MEDICINES;

-- View user accounts and verify BCrypt encryption
SELECT ID, USERNAME, EMAIL, ROLE, STATUS FROM USERS;

-- Query low-stock medicines (triggers red dashboard alert)
SELECT NAME, BATCH_NUMBER, QUANTITY, MIN_STOCK_THRESHOLD 
FROM MEDICINES 
WHERE QUANTITY <= MIN_STOCK_THRESHOLD;

-- Query expired medicines
SELECT NAME, BATCH_NUMBER, EXPIRY_DATE 
FROM MEDICINES 
WHERE EXPIRY_DATE < CURRENT_DATE;
```

> 📖 **Full Database Reference**: For the complete guide on schema DDL, Docker volume persistence, and viva questions, see the **[Database Guide](docs/DATABASE_GUIDE.md)** and **[database_schema.sql](docs/database_schema.sql)**.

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

MediStock includes a production-grade, declarative Jenkins CI/CD pipeline defined in [`Jenkinsfile`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/Jenkinsfile). It is optimized to run on Windows 11 as well as Linux agents.

```
[Checkout] ➔ [Environment Validation] ➔ [Build] ➔ [Automated Testing] ➔ [Package] ➔ [Docker Validation & Build] ➔ [Final Status]
```

### 1. Pipeline Stages Overview

| Stage | Action & Command | Artifacts & Outputs |
|---|---|---|
| **1. Checkout** | Clones code from GitHub (`main` branch) | Workspace repository code |
| **2. Environment Validation** | Validates Java 17/21 runtime, Maven wrapper, and `pom.xml` | Environment diagnostics logged |
| **3. Build** | Compiles application code (`mvnw.cmd clean compile`) | Compiled classes in `target/classes` |
| **4. Automated Testing** | Runs 41 unit and integration tests (`mvnw.cmd test`) | Publishes JUnit XML (`target/surefire-reports/*.xml`) |
| **5. Package** | Packages production fat JAR (`mvnw.cmd package -DskipTests`) | Archives `target/medistock-1.0.0.jar` |
| **6. Docker Validation & Build** | Safely detects Docker daemon (`docker info`). Builds `medistock:${BUILD_NUMBER}` and `medistock:latest` | Tagged container images (gracefully skipped if daemon is inactive) |
| **7. Final Status (`post`)** | Evaluates build outcome, displays summary, and archives outputs | Success/Failure status & reports |

---

### 2. Step-by-Step Jenkins Configuration Guide

Follow these steps to set up the MediStock pipeline in your Jenkins Web UI (`http://localhost:8080`):

#### Method A: Pipeline from Git SCM (Recommended for CI/CD)

1. Open **Jenkins Dashboard** at [http://localhost:8080](http://localhost:8080).
2. Click **New Item** in the left sidebar menu.
3. Enter Item Name: `MediStock-CI` (or `MediStock-Pipeline`).
4. Select **Pipeline** as the project type and click **OK**.
5. Scroll down to the **Pipeline** configuration section:
   - **Definition**: Select `Pipeline script from SCM`.
   - **SCM**: Select `Git`.
   - **Repository URL**: Enter `https://github.com/mounikabezawada/MediStock.git`.
   - **Credentials**: Leave as `- none -` (public GitHub repository).
   - **Branch Specifier**: Set to `*/main`.
   - **Script Path**: Set to `Jenkinsfile`.
   - Ensure **Lightweight checkout** is checked.
6. Click **Save**.

#### Method B: Direct Pipeline Script (Fast Local Setup)

If you prefer pasting the pipeline script directly into Jenkins:
1. Under **Pipeline** -> **Definition**, select `Pipeline script`.
2. In the **Script** text area, paste the complete contents of [`Jenkinsfile`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/Jenkinsfile).
3. Click **Save**.

---

### 3. Running Builds and Viewing Results

1. On the job page (`MediStock-CI`), click **Build Now** in the left sidebar.
2. Monitor progress in the **Stage View** matrix:
   - Green boxes indicate passed stages.
   - Blue striped boxes indicate stages currently running.
   - Red boxes indicate failed stages.
3. Click on the build number (e.g. `#1`, `#2`) to open the build dashboard:
   - **Console Output**: Click to view the full, real-time command logs.
   - **Test Result**: Click to view the JUnit 5 test report showing 41 passed tests, execution duration, and pass rate (100%).
   - **Build Artifacts**: Download `medistock-1.0.0.jar` directly from the build summary page.

---

### 4. Troubleshooting Common Jenkins Issues

#### Issue 1: "No flow definition, cannot run" (Build #1 Failure)
* **Root Cause**: The job was triggered when the Pipeline script text area was empty or before saving the script.
* **Solution**: Ensure either Method A (SCM Git pointing to `Jenkinsfile`) or Method B (script pasted into text area) is saved before clicking **Build Now**.

#### Issue 2: Docker Stage Skipped: "Docker engine is not currently running"
* **Behavior**: The pipeline automatically detects when Docker Desktop is closed or when virtualization is disabled, and safely skips image creation without failing your Java build or tests.
* **To Enable Docker Builds**:
  1. Ensure Virtualization (VT-x or AMD-V) is enabled in your PC's BIOS/UEFI.
  2. Open PowerShell as Administrator and run:
     ```powershell
     wsl --update
     ```
  3. Start **Docker Desktop** from the Windows Start menu.
  4. Verify the engine is ready in PowerShell:
     ```powershell
     docker ps
     ```
  5. Trigger **Build Now** in Jenkins. Stage 6 will now automatically build and tag `medistock:${BUILD_NUMBER}`.

---

---

## 🔒 Security & Best Practices

1. **Local Database Protection**: Local database storage (`data/`, `*.mv.db`) is strictly excluded in [`.gitignore`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/.gitignore) to prevent committing sensitive pharmacy data.
2. **H2 Console Disabled in Production**: `application-prod.properties` disables the H2 web console (`spring.h2.console.enabled=false`) to prevent arbitrary SQL execution.
3. **Non-Root Container Execution**: The Docker container runs under an unprivileged user `medistock:medistock` rather than root.
4. **Probes & Graceful Failures**: Kubernetes liveness and readiness probes query Spring Boot Actuator endpoints to automatically detect and restart unresponsive pods.
5. **Persistent Storage**: Kubernetes deployment mounts a `PersistentVolumeClaim` at `/app/data` so inventory changes persist across container updates and restarts.
