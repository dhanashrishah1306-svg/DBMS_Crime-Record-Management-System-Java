# CRMS — Crime Record Management System
## Java Backend (Replaces Node.js server.js)

---

## 📁 Project Structure

```
CRMS_Java/
│
├── src/
│   └── com/crms/
│       ├── CrmsServer.java              ← Main server (replaces server.js)
│       ├── db/
│       │   └── DBConnection.java        ← ★ JDBC connection (DBMS demo)
│       ├── util/
│       │   └── JsonUtil.java            ← JSON helpers
│       └── handlers/
│           ├── BaseHandler.java         ← Shared base class
│           ├── StatsHandler.java        ← GET /api/stats
│           ├── DashboardRecentHandler.java
│           ├── StatsByTypeHandler.java
│           ├── CrimesHandler.java       ← Full CRUD /api/crimes
│           ├── FirHandler.java          ← /api/fir
│           ├── CriminalsHandler.java    ← /api/criminals
│           ├── OfficersHandler.java     ← /api/officers
│           ├── EvidenceHandler.java     ← /api/evidence
│           ├── WarrantsHandler.java     ← /api/warrants
│           ├── PredictHandler.java      ← /api/predict
│           ├── HeatmapHandler.java      ← /api/heatmap
│           └── LogsHandler.java         ← /api/logs
│
├── frontend/                            ← All HTML/CSS/JS (unchanged)
│   ├── index.html
│   ├── crimes.html
│   ├── criminals.html
│   ├── evidence.html
│   ├── fir.html
│   ├── officers.html
│   ├── predict.html
│   ├── style.css
│   └── shared.js
│
├── lib/                                 ← Put MySQL JDBC JAR here
│   └── mysql-connector-j-9.x.x.jar     ← Download this (see Step 3)
│
├── out/                                 ← Compiled .class files (auto-created)
│
├── compile_and_run.bat                  ← Windows: double-click to build+run
├── compile_and_run.sh                   ← Linux/Mac: bash compile_and_run.sh
└── README.md
```

---

## ✅ Step-by-Step Setup in VS Code

### Step 1 — Install JDK 17+

Download from: https://adoptium.net/  
Choose **JDK 17** (Temurin) for Windows.

After installing, verify in terminal:
```
java -version
javac -version
```
Both should show version 17 or higher.

---

### Step 2 — Install VS Code Extensions

Open VS Code → Extensions (Ctrl+Shift+X) → Install:
- **Extension Pack for Java** (by Microsoft) — includes compiler + debugger
- **Language Support for Java** (by Red Hat)

---

### Step 3 — Download MySQL JDBC Connector JAR

1. Go to: https://dev.mysql.com/downloads/connector/j/
2. Select **Platform Independent** → Download ZIP
3. Extract the ZIP — find the file: `mysql-connector-j-X.X.X.jar`
4. Copy that JAR into the `lib/` folder of this project

---

### Step 4 — Set Up MySQL Database

Open MySQL Workbench or MySQL command line:
```sql
SOURCE schema.sql;
```
This creates the `crms_db` database with all tables.

---

### Step 5 — Configure JDBC Password

Open `src/com/crms/db/DBConnection.java`

Find and change this line:
```java
private static final String DB_PASSWORD = "your_password_here";  // ← CHANGE THIS
```
Replace `your_password_here` with your actual MySQL root password.

Also update `DB_USER` if you use a different MySQL user.

---

### Step 6 — Compile and Run

**Windows (easiest):** Double-click `compile_and_run.bat`

**Or from VS Code Terminal:**
```cmd
# Windows
javac -cp "lib/*" -d out src\com\crms\db\DBConnection.java src\com\crms\util\JsonUtil.java src\com\crms\handlers\*.java src\com\crms\CrmsServer.java
java -cp "out;lib/*" com.crms.CrmsServer
```

```bash
# Linux / Mac
bash compile_and_run.sh
```

---

### Step 7 — Open in Browser

```
http://localhost:3000/index.html
```

All pages work exactly the same as the Node.js version!

---

## 🔌 JDBC — What It Is (for DBMS Demo)

JDBC (Java Database Connectivity) is Java's standard API for connecting to databases.

**The JDBC Flow used in this project:**

```
1. Load Driver     → mysql-connector-j.jar (in lib/)
                     Class.forName("com.mysql.cj.jdbc.Driver") — auto-loaded

2. Get Connection  → DBConnection.getConnection()
                     DriverManager.getConnection(url, user, password)

3. Prepare SQL     → conn.prepareStatement("SELECT * FROM crimes WHERE crime_id=?")
                     ? = placeholder to prevent SQL injection

4. Bind Parameters → ps.setString(1, value)
                     ps.setInt(1, id)

5. Execute         → ps.executeQuery()   ← for SELECT
                     ps.executeUpdate()  ← for INSERT/UPDATE/DELETE

6. Read Results    → while (rs.next()) { rs.getString("column"); }

7. Close Resources → try-with-resources auto-closes conn, ps, rs
```

**Key JDBC classes:**
| Class | Purpose |
|-------|---------|
| `DriverManager` | Creates connections |
| `Connection` | Represents DB connection |
| `PreparedStatement` | SQL with `?` parameters |
| `ResultSet` | Table of query results |
| `Statement.RETURN_GENERATED_KEYS` | Gets auto-increment ID after INSERT |

---

## 🌐 API Endpoints (identical to Node.js)

| Method | URL | Description |
|--------|-----|-------------|
| GET | `/api/stats` | Dashboard counts |
| GET | `/api/dashboard/recent` | Last 6 crimes |
| GET | `/api/stats/by-type` | Crime type breakdown |
| GET/POST/PUT/DELETE | `/api/crimes` | Crimes CRUD |
| GET/POST/DELETE | `/api/fir` | FIR management |
| GET/POST/DELETE | `/api/criminals` | Criminals CRUD |
| GET | `/api/officers` | Officers list |
| GET/POST/DELETE | `/api/evidence` | Evidence CRUD |
| GET/POST | `/api/warrants` | Warrants management |
| PUT | `/api/warrants/{id}/revoke` | Revoke warrant |
| GET | `/api/predict` | Predictive analysis |
| GET | `/api/heatmap` | Officer heatmap |
| GET/POST | `/api/logs` | Audit logs |

---

## 🐛 Troubleshooting

**"Class not found: com.mysql.cj.jdbc.Driver"**
→ The JAR is missing from `lib/`. Download it and place it in `lib/`.

**"Access denied for user 'root'"**
→ Wrong password in `DBConnection.java`. Update `DB_PASSWORD`.

**"Unknown database crms_db"**
→ Run `schema.sql` in MySQL first: `SOURCE schema.sql;`

**"Address already in use: 3000"**
→ Stop Node.js first: `Ctrl+C` in its terminal. Or kill: `npx kill-port 3000`

**Frontend shows blank or 404**
→ Make sure you run the server from the `CRMS_Java` folder (not inside `src`).
→ The `frontend/` folder must be next to where you run `java ...`.

**Compilation error "package com.sun.net.httpserver does not exist"**
→ You're using JDK 8. Upgrade to JDK 11 or 17. `com.sun.net.httpserver` is bundled in JDK 11+.

---

## 📝 How to Run for Your DBMS Presentation

1. Start MySQL server
2. Run `compile_and_run.bat`
3. Open `http://localhost:3000`
4. Show `DBConnection.java` to explain the JDBC code
5. Demo: Add a crime → Java handler runs JDBC INSERT → page updates

Key talking points:
- `DBConnection.java` = JDBC connection setup
- `PreparedStatement` = parameterized queries (SQL injection prevention)
- `ResultSet` = how Java reads query results
- `try-with-resources` = automatic resource cleanup
