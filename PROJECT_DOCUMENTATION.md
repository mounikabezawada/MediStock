# MediStock — Comprehensive Project & DevOps Documentation

A complete architectural and operational guide to **MediStock**, a pharmacy inventory management system built with **Java 17/21, Spring Boot 3.3.4, Thymeleaf, Spring Security, H2 Database**, and fully automated using **Git/GitHub, Maven, Jenkins, and Docker**.

---

## 📑 Table of Contents
1. [Project Overview](#1-project-overview)
2. [Technology Stack](#2-technology-stack)
3. [Application Architecture & Core Features](#3-application-architecture--core-features)
4. [Security & Role-Based Access Control (RBAC)](#4-security--role-based-access-control-rbac)
5. [The DevOps Toolchain: Roles & Integration](#5-the-devops-toolchain-roles--integration)
   - [Git & GitHub (Source Code Management)](#51-git--github-source-code-management)
   - [Apache Maven (Build & Automated Testing)](#52-apache-maven-build--automated-testing)
   - [Jenkins (CI/CD Pipeline Automation)](#53-jenkins-cicd-pipeline-automation)
   - [Docker (Containerization & Deployment)](#54-docker-containerization--deployment)
6. [End-to-End DevOps Lifecycle (How Everything Connects)](#6-end-to-end-devops-lifecycle-how-everything-connects)
7. [Step-by-Step Execution Guide](#7-step-by-step-execution-guide)
8. [Troubleshooting & Common Operations](#8-troubleshooting--common-operations)

---

## 1. Project Overview

**MediStock** is an enterprise-grade pharmacy inventory management application designed to solve critical challenges faced by pharmacies, hospitals, and medical dispensaries:

* **Real-time Stock Tracking**: Prevents stock-outs by tracking physical quantities against minimum safety thresholds.
* **Proactive Expiration Management**: Automatically scans batch expiration dates and warns staff when medicines expire within **90 days**, while immediately isolating expired batches.
* **Role-Based Access Control**: Enforces strict privilege boundaries between Administrators and Pharmacists.
* **User Onboarding Workflow**: Provides self-service pharmacist registration backed by an administrative approval queue.
* **Data Persistence**: Uses a file-based H2 database that persists data locally and inside containerized Docker volumes.
* **Full DevOps Automation**: Every code change is verified, tested, packaged, and containerized automatically using Git, Maven, Jenkins, and Docker.

---

## 2. Technology Stack

| Layer | Technology | Version | Purpose in MediStock |
|---|---|---|---|
| **Programming Language** | Java (JDK) | 17 / 21 LTS | Core application language |
| **Backend Framework** | Spring Boot | 3.3.4 | Application configuration, dependency injection, and embedded web server |
| **Web MVC & Templating** | Spring MVC & Thymeleaf | 3.3.4 | Server-side HTML UI rendering with dynamic fragments and role-based tags |
| **Security & Auth** | Spring Security | 6.3.3 | BCrypt password hashing, session management, CSRF protection, and RBAC |
| **Persistence / ORM** | Spring Data JPA & Hibernate | 3.3.4 | Object-Relational Mapping and repository abstractions |
| **Database** | H2 Database Engine | 2.2.224 | Lightweight, file-based relational database ([`./data/medistockdb.mv.db`](data/)) with Web Console ([`DATABASE_GUIDE.md`](docs/DATABASE_GUIDE.md)) |
| **Observability** | Spring Boot Actuator | 3.3.4 | Health checks (`/actuator/health`), metrics, and container readiness probes |
| **Frontend Styling** | Bootstrap 5 & Bootstrap Icons | 5.3.3 | Responsive grid, interactive modals, alerts, and dashboards |
| **Source Control** | Git & GitHub | 2.x | Distributed version control and remote code repository |
| **Build Automation** | Apache Maven & Maven Wrapper | 3.9.16 | Compilation, dependency resolution, testing, and JAR packaging |
| **CI/CD Orchestration** | Jenkins | 2.x | Declarative 7-stage CI/CD pipeline automation |
| **Containerization** | Docker & Docker Compose | 27.x / 2.x | Lightweight, consistent Alpine Linux container runtime on port 8081 |

---

## 3. Application Architecture & Core Features

### 3.1 Layered Architecture
MediStock follows the clean **Model-View-Controller (MVC)** architectural pattern:

```
[Browser / Client]
       │
       ▼  (HTTP / Port 8081)
[Spring Security Filter Chain] ── (Authentication & Authorization)
       │
       ▼
[Controllers (Web Layer)]
  ├── MedicineController   (Inventory dashboard, search, create, update, delete)
  ├── AuthController       (Login & public pharmacist registration)
  └── UserController       (Admin-only approval queue & user status management)
       │
       ▼
[Service Layer (Business Logic)]
  ├── MedicineService      (Threshold logic, 90-day expiry calculation, CRUD operations)
  └── UserService          (BCrypt hashing, duplicate validation, approval status)
       │
       ▼
[Repository Layer (Spring Data JPA)]
  ├── MedicineRepository   (JPA queries for stock status, expiry dates, batch search)
  └── UserRepository       (Username/email uniqueness checks and role queries)
       │
       ▼
[H2 Relational Database]   (Persistent file: ./data/medistockdb.mv.db)
```

### 3.2 Inventory Business Rules
1. **Low Stock Alert**: Triggered when `quantity <= minStockThreshold` (and `quantity > 0`).
2. **Out of Stock**: Triggered when `quantity == 0`.
3. **Expiring Soon**: Triggered when `today <= expiryDate <= today + 90 days`.
4. **Expired**: Triggered when `expiryDate < today`.

---

## 4. Security & Role-Based Access Control (RBAC)

MediStock implements role-based security using Spring Security 6:

### 4.1 Roles & Permissions

| Feature / URL | ADMIN | PHARMACIST | Anonymous / Guest |
|---|:---:|:---:|:---:|
| View Dashboard (`/medicines`) | ✅ | ✅ | ❌ (Redirects to `/login`) |
| Edit Stock Quantities (`/medicines/{id}/edit`) | ✅ | ✅ | ❌ |
| Add New Medicines (`/medicines/new`) | ✅ | ❌ (403 Forbidden) | ❌ |
| Delete Medicines (`/medicines/{id}/delete`) | ✅ (Modal confirmed) | ❌ (403 Forbidden) | ❌ |
| User Approval Queue (`/users`) | ✅ | ❌ (403 Forbidden) | ❌ |
| Self-Registration (`/register`) | ✅ | ✅ | ✅ |
| Health Probes (`/actuator/health`) | ✅ | ✅ | ✅ |

### 4.2 Safe Pharmacist Registration Flow
1. A pharmacist navigates to `/register` and submits their details (Full Name, Username, Email, Password, Confirm Password).
2. The server verifies field constraints, ensures password confirmation matches, and checks username/email uniqueness.
3. Passwords are encrypted using **BCrypt** (`$2a$10$...`) before saving to the database. Plaintext passwords are never stored.
4. **Approval Policy**: Newly registered pharmacist accounts default to `PENDING` status. They cannot authenticate until an Administrator reviews and approves their account at `/users`.
5. Seed accounts created at first boot:
   * **Admin:** `admin` / `Admin@123` (`ADMIN` role, `ACTIVE`)
   * **Pharmacist:** `pharmacist` / `Pharm@123` (`PHARMACIST` role, `ACTIVE`)

---

## 5. The DevOps Toolchain: Roles & Integration

MediStock integrates four industry-standard DevOps tools:

```
┌──────────────────────────────────────────────────────────────────────────────────┐
│                             The MediStock Toolchain                              │
├──────────────┬───────────────────────────────────────────────────────────────────┤
│ 1. GitHub    │ Stores your source code, configuration files, and Jenkinsfile.    │
│ 2. Jenkins   │ Automates the build, test, and Docker container creation steps.   │
│ 3. Maven     │ Builds the Java application, executes tests, and packages JAR.    │
│ 4. Docker    │ Bundles the application and runtime into a portable container.    │
└──────────────┴───────────────────────────────────────────────────────────────────┘
```

---

### 5.1 Git & GitHub (Source Code Management)

* **Purpose**: Distributed version control and centralized repository hosting.
* **Repository**: `https://github.com/mounikabezawada/MediStock.git`
* **Default Branch**: `main`

#### What Git Manages in MediStock:
1. **Source Code**: Java classes (`src/main/java`), Thymeleaf templates (`src/main/resources/templates`), and application configurations.
2. **Pipeline Configuration**: [`Jenkinsfile`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/Jenkinsfile) defining declarative CI/CD steps.
3. **Container Definitions**: [`Dockerfile`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/Dockerfile), [`docker-compose.yml`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/docker-compose.yml), and [`.dockerignore`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/.dockerignore).
4. **Protection**: Database files (`./data/*.db`) and compiled binaries (`target/`) are excluded via `.gitignore` to prevent sensitive data leaks.

---

### 5.2 Apache Maven (Build & Automated Testing)

* **Purpose**: Dependency management, automated testing, code compilation, and executable packaging.
* **Tool Used**: Maven 3.9+ with the bundled Maven Wrapper (`mvnw` on Linux/macOS, `mvnw.cmd` on Windows) to guarantee deterministic builds without manual Maven installation.

#### Key Maven Commands in MediStock:

```powershell
# 1. Compile all Java classes and validate syntax
.\mvnw.cmd clean compile

# 2. Run the complete automated test suite (41 unit & integration tests)
.\mvnw.cmd test

# 3. Package the executable production JAR
.\mvnw.cmd package -DskipTests
```

#### Automated Test Suite (41 Tests):
* **`MediStockApplicationTests`**: Validates Spring ApplicationContext initialization.
* **`MedicineServiceTest` (5 tests)**: Tests medicine creation, stock updates, low-stock alerts, 90-day expiry calculations, and record deletion.
* **`MedicineControllerTest` (6 tests)**: Validates HTTP routing, search filters, model binding, and Admin-only deletion endpoints.
* **`SecurityAuthenticationTest` (29 tests)**: Verifies BCrypt password hashing, CSRF protection, privilege escalation prevention, `PENDING` account login rejection, and admin approval workflows.

---

### 5.3 Jenkins (CI/CD Pipeline Automation)

* **Purpose**: Orchestrates continuous integration and continuous delivery by pulling code from GitHub, invoking Maven to compile and test, packaging the artifact, and deploying to Docker.
* **Jenkins URL**: [http://localhost:8080](http://localhost:8080)
* **Configuration**: Defined in [`Jenkinsfile`](file:///c:/Users/3410/OneDrive/Desktop/MediStock/Jenkinsfile) as a Declarative Pipeline with 7 stages:

```
[1. Checkout] ➔ [2. Environment Validation] ➔ [3. Build] ➔ [4. Automated Testing] ➔ [5. Package] ➔ [6. Docker Validation & Build] ➔ [7. Final Status]
```

#### Pipeline Stages Explained:

1. **Stage 1: Checkout**
   * Connects to GitHub (`mounikabezawada/MediStock.git`) and fetches the latest commit on branch `main`.
2. **Stage 2: Environment Validation**
   * Verifies that Java 17/21 and `mvnw.cmd` are available and that `pom.xml` exists.
3. **Stage 3: Build**
   * Executes `mvnw.cmd clean compile` to compile all source files.
4. **Stage 4: Automated Testing**
   * Executes `mvnw.cmd test`.
   * Publishes test results using `junit 'target/surefire-reports/*.xml'` so test trends and failure graphs appear directly in the Jenkins dashboard.
5. **Stage 5: Package**
   * Executes `mvnw.cmd package -DskipTests`.
   * Archives `target/medistock-1.0.0.jar` as a permanent Jenkins build artifact for download.
6. **Stage 6: Docker Validation & Build**
   * Probes the Docker daemon (`docker info`). If Docker is running, it builds and tags `medistock:${BUILD_NUMBER}` and `medistock:latest`. If Docker is inactive, it logs diagnostic instructions and cleanly skips without failing the build.
7. **Stage 7: Final Status (`post`)**
   * Evaluates overall pipeline health, prints a formatted completion summary, and retains test reports.

---

### 5.4 Docker (Containerization & Deployment)

* **Purpose**: Packages MediStock and its runtime dependencies into a lightweight, isolated container image, ensuring the application runs identically on any operating system.
* **Runtime Base Image**: **Eclipse Temurin 17 JRE (Alpine Linux)** (~180MB total size).
* **Port**: Container port `8081` mapped to host port `8081`.

#### Docker Security & Production Hardening:
* **Non-Root Execution**: Runs under a dedicated, unprivileged system user `medistock:medistock` rather than root.
* **Persistent Storage**: Mounts host folder `./data` into container path `/app/data` (`./data:/app/data`). When the container is restarted or updated, all medicine inventory and user records remain intact.
* **Automated Health Probes**: Docker periodically polls `http://localhost:8081/actuator/health`. If the Spring Boot context or H2 database fails, Docker marks the container as unhealthy.

#### Key Docker Commands:

```powershell
# Build and start container in the background
docker compose up -d --build

# View real-time container logs
docker compose logs -f

# Verify container health and port mapping
docker ps

# Stop container
docker compose down
```

---

## 6. End-to-End DevOps Lifecycle (How Everything Connects)

Here is how code flows through the 4 tools from development to deployment:

```mermaid
flowchart TD
    A["Developer Commits Code\n(git commit & git push)"] --> B["GitHub Repository\n(mounikabezawada/MediStock.git)"]
    B --> C["Jenkins CI/CD Pipeline\n(Triggered via Webhook or 'Build Now')"]
    
    subgraph Jenkins Automation
        C --> D["Stage 1: Checkout Git Repo"]
        D --> E["Stage 2: Validate Java & Maven"]
        E --> F["Stage 3: Maven Compile (mvnw clean compile)"]
        F --> G["Stage 4: Maven Test (mvnw test)\nPublish JUnit XML Reports"]
        G --> H["Stage 5: Maven Package (mvnw package)\nArchive target/medistock-1.0.0.jar"]
        H --> I["Stage 6: Docker Build (docker build -t medistock:latest .)"]
    end
    
    I --> J["Docker Compose Runtime\n(medistock-app Container on Port 8081)"]
    J --> K["Persistent Volume\n(./data:/app/data)"]
    J --> L["Spring Boot Actuator\n(/actuator/health)"]
    J --> M["End Users / Web Browser\n(http://localhost:8081/login)"]
```

---

## 7. Step-by-Step Execution Guide

### Option A: Running Inside Docker (Recommended Production Mode)

1. Open PowerShell and navigate to the project directory:
   ```powershell
   cd C:\Users\3410\OneDrive\Desktop\MediStock
   ```
2. Build and launch the container:
   ```powershell
   docker compose up -d --build
   ```
3. Open your browser:
   * **Application**: [http://localhost:8081/login](http://localhost:8081/login)
   * **Health Check**: [http://localhost:8081/actuator/health](http://localhost:8081/actuator/health)

---

### Option B: Running Locally with Maven (Development Mode)

If you wish to run the application directly on your host machine without Docker:

1. Stop any running Docker container to free port `8081`:
   ```powershell
   docker compose down
   ```
2. Run with the Maven wrapper:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
3. Access the web interface at [http://localhost:8081/login](http://localhost:8081/login).

---

### Option C: Running the CI/CD Pipeline in Jenkins

1. Open **Jenkins**: [http://localhost:8080](http://localhost:8080).
2. Open the **`MediStock-Pipeline`** job.
3. Click **Build Now** in the left sidebar.
4. Monitor the build in the **Stage View**.
5. Once completed:
   * Click the build number (e.g. `#5`) ➔ **Test Result** to view the 41 passing tests.
   * Under **Build Artifacts**, download the compiled `medistock-1.0.0.jar`.

---

## 8. Troubleshooting & Common Operations

### 1. Port 8081 Conflict
* **Symptom**: `Web server failed to start. Port 8081 was already in use.`
* **Solution**: You have both the local Maven application and Docker trying to use port 8081 simultaneously. Either run `docker compose down` before running `mvnw.cmd spring-boot:run`, or stop the local Java process before running `docker compose up -d`.

### 2. Docker Desktop: "Virtual Machine Platform is not enabled"
* **Symptom**: Docker shows a red warning and fails to start the Linux container engine.
* **Solution**:
  1. Open PowerShell as Administrator.
  2. Run: `Enable-WindowsOptionalFeature -Online -FeatureName VirtualMachinePlatform`
  3. Restart your computer.

### 3. Jenkins Git Authentication Error (`status code 128`)
* **Symptom**: Jenkins fails during checkout with `Authentication failed for 'https://github.com/...'`.
* **Solution**:
  1. Generate a GitHub Personal Access Token at [GitHub Token Settings](https://github.com/settings/tokens) with `repo` scope.
  2. In Jenkins, go to **Manage Jenkins** ➔ **Credentials** ➔ Add a `Username with password` credential with your username and token.
  3. Select that credential in your pipeline configuration.

---

## 9. Summary

MediStock brings together modern enterprise Java with contemporary DevOps automation:
* **GitHub** ensures your code is versioned, auditable, and collaborative.
* **Maven** ensures high code quality through continuous compilation and 41 automated tests.
* **Jenkins** guarantees that testing and artifact packaging happen automatically on every build.
* **Docker** delivers predictable, reproducible deployment with zero dependency drift across environments.
