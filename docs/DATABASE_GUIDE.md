# MediStock — Database Architecture & H2 Console Guide

This guide documents the database architecture of **MediStock**, how to access the live database console on `localhost:8081`, and how to demonstrate database operations for external evaluation and viva sessions.

---

## 📌 1. Database Overview & Technology

| Parameter | Configuration | Details |
|---|---|---|
| **Database Engine** | **H2 Database Engine** | Relational SQL database (v2.2.224) |
| **Storage Type** | **Persistent File-based** | Not in-memory; saved to disk file |
| **Disk Location** | `./data/medistockdb.mv.db` | Survives container and app restarts |
| **Driver Class** | `org.h2.Driver` | Standard JDBC driver |
| **JDBC Connection URL** | `jdbc:h2:file:./data/medistockdb` | Auto-server enabled for concurrent access |
| **Default User** | `sa` | System Administrator account |
| **Default Password** | *(empty / blank)* | No password configured for development |
| **Web Console URL** | `http://localhost:8081/h2-console` | Built-in browser GUI |

---

## 🚀 2. How to Open the Database Console on Localhost

When MediStock is running (either via Maven or inside Docker):

1. Open your web browser (Chrome, Edge, Firefox) and navigate to:
   👉 **[http://localhost:8081/h2-console](http://localhost:8081/h2-console)**

2. In the H2 Console login form, configure the fields as follows:

```
┌────────────────────────────────────────────────────────┐
│                      H2 Console Login                  │
├────────────────────────────────────────────────────────┤
│ Saved Settings:   Generic H2 (Embedded)                │
│ Driver Class:     org.h2.Driver                        │
│ JDBC URL:         jdbc:h2:file:./data/medistockdb      │  <-- Ensure exact URL
│ User Name:        sa                                   │
│ Password:         [ leave blank ]                      │
└────────────────────────────────────────────────────────┘
```

3. Click **Test Connection**: A green banner reading **"Test successful"** confirms connectivity.
4. Click **Connect**.

---

## 🗂️ 3. Database Schema & Tables

Once logged in, the left navigation tree displays two primary business tables created by Hibernate:

### A. `MEDICINES` Table
Stores all pharmacy inventory items:
- `ID` (BIGINT, Primary Key, Auto-increment)
- `NAME` (VARCHAR): Commercial brand name (e.g., *Paracetamol 500mg*, *Dolo 650*)
- `GENERIC_NAME` (VARCHAR): Active pharmaceutical ingredient (e.g., *Acetaminophen*)
- `BATCH_NUMBER` (VARCHAR, Unique): Manufacturing batch code (e.g., *BAT-2024-001*)
- `CATEGORY` (VARCHAR): Therapeutic classification (*Antibiotics, Analgesics, Antipyretics*)
- `QUANTITY` (INT): Current physical stock count
- `PRICE` (DECIMAL): Unit price in INR/USD
- `EXPIRY_DATE` (DATE): Expiration date
- `MIN_STOCK_THRESHOLD` (INT): Safety reorder level (defaults to 10-25)
- `CREATED_AT` / `UPDATED_AT` (TIMESTAMP): Audit timestamps

### B. `USERS` Table
Stores user accounts for Role-Based Access Control:
- `ID` (BIGINT, Primary Key)
- `USERNAME` (VARCHAR, Unique): Login identity (`admin`, `pharmacist`)
- `PASSWORD` (VARCHAR): One-way BCrypt hashed password (`$2a$10$...`)
- `EMAIL` (VARCHAR, Unique): Registered staff email
- `FULL_NAME` (VARCHAR): User's legal name
- `ROLE` (VARCHAR): Authorization role (`ROLE_ADMIN` or `ROLE_PHARMACIST`)
- `STATUS` (VARCHAR): Account lifecycle state (`ACTIVE`, `PENDING`, `DISABLED`)
- `CREATED_AT` (TIMESTAMP): Account registration timestamp

---

## 🔍 4. Verification SQL Queries for External Viva

Run these queries directly in the H2 Console SQL editor to demonstrate business features:

```sql
-- 1. View all active medicines
SELECT * FROM MEDICINES;

-- 2. View all users and verify BCrypt password hashing
SELECT ID, USERNAME, EMAIL, ROLE, STATUS FROM USERS;

-- 3. Show Low Stock items (Triggers Red Badge on Dashboard)
SELECT NAME, BATCH_NUMBER, QUANTITY, MIN_STOCK_THRESHOLD 
FROM MEDICINES 
WHERE QUANTITY <= MIN_STOCK_THRESHOLD AND QUANTITY > 0;

-- 4. Show Expired Medications (Requires Immediate Quarantine)
SELECT NAME, BATCH_NUMBER, EXPIRY_DATE, QUANTITY 
FROM MEDICINES 
WHERE EXPIRY_DATE < CURRENT_DATE;

-- 5. Show Items Expiring Within 90 Days (Warning Alert)
SELECT NAME, BATCH_NUMBER, EXPIRY_DATE, QUANTITY 
FROM MEDICINES 
WHERE EXPIRY_DATE BETWEEN CURRENT_DATE AND DATEADD('DAY', 90, CURRENT_DATE);
```

---

## 🐳 5. Docker Persistence Architecture

In Docker, data persistence is maintained using a host volume bind mount:

```bash
docker run -d \
  --name medistock-app \
  -p 8081:8081 \
  -e SPRING_H2_CONSOLE_SETTINGS_WEB_ALLOW_OTHERS=true \
  -v ${PWD}/data:/app/data \
  medistock:latest
```

* **Why `-v ${PWD}/data:/app/data` is critical**:
  The H2 database file created inside the container at `/app/data/medistockdb.mv.db` is mirrored to `./data/medistockdb.mv.db` on your local host machine. Even if the container is killed, upgraded, or rebuilt, zero data is lost.
* **Why `SPRING_H2_CONSOLE_SETTINGS_WEB_ALLOW_OTHERS=true` is used**:
  Allows the host browser to access the H2 console running inside the isolated Docker network bridge.
