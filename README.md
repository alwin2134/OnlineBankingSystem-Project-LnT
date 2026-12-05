# Online Banking System

A modular, multi-layered **Online Banking System** built in Java featuring a responsive **Java Swing GUI**, **Jakarta Servlet** web endpoints, **JDBC (MySQL)** persistence via the DAO pattern, **OOP polymorphism**, and **thread-safe** concurrent transactions.

## Team Members
- **Yash Singh**
- **Ishita Rao**
- **Saumya Dixit**
- **Alwin Mathew**

---

## Project Structure

```text
OnlineBankingSystem/
├── src/
│   ├── model/        # User, Admin, Customer, Transactable, Account, SavingsAccount, CurrentAccount, Transaction, ServiceRequest, SystemSetting
│   ├── dao/          # UserDAO, AccountDAO, TransactionDAO, ServiceDAO, SettingsDAO (PreparedStatement + try-with-resources)
│   ├── service/      # BankingService (atomic commit/rollback + ExecutorService), AdminService (metrics & user management)
│   ├── servlet/      # AuthServlet, TransactionServlet, AdminServlet (Jakarta Servlet 6.0 / @WebServlet)
│   ├── exception/    # InsufficientFundsException, InvalidAccountException
│   ├── util/         # DBConnection (JDBC), PasswordUtil (SHA-256)
│   ├── ui/           # Theme, LoginFrame, AdminDashboardFrame, CustomerDashboardFrame, Main
│   └── test/         # TestSuite (unit, integration, and multithreaded concurrency tests)
├── database/
│   └── schema.sql    # 5-table MySQL schema (users, accounts, transactions, services, system_settings) + seed data
├── web/
│   ├── WEB-INF/web.xml
│   └── index.html
└── README.md
```

---

## Key Features

### Customer Portal
- **Account Management**: View Savings and Current account balances and filterable transaction history.
- **Atomic Transactions**: Deposit, withdraw, and transfer funds with confirmation dialogs and `commit()` / `rollback()` safety.
- **Polymorphic Account Rules**:
  - `SavingsAccount`: Enforces minimum balance (`500.00`).
  - `CurrentAccount`: Supports overdraft up to configured limit (`10000.00`).
- **Banking Services**: Apply for Loans and Investments and track approval status.
- **Profile Management**: Update full name, email, and SHA-256 hashed password.

### Admin Control Center
- **Operational Metrics**: KPI cards and a custom `Graphics2D` bar chart of transaction volume by type.
- **User Management**: Create and delete Admin/Customer accounts.
- **Transaction Monitoring & Approvals**: Search/filter all system transactions and approve pending Loan/Investment requests.
- **System Settings**: Configure `min_savings_balance`, `max_transfer_limit`, and `current_overdraft_limit`.

### Servlet Web Layer (`src/servlet/`)
- `AuthServlet` (`/auth`): JSON login, registration, and session logout.
- `TransactionServlet` (`/transactions`): Authenticated `GET` balances/history and `POST` deposit/withdraw/transfer.
- `AdminServlet` (`/admin`): Role-protected operational metrics and settings updates.

---

## Requirements
- **Java JDK 17+** (`javac` & `java`)
- **MySQL 8.0+** & `mysql-connector-j.jar` (optional for Demo Mode — the app automatically falls back to a pre-seeded in-memory store if MySQL is offline)
- **Apache Tomcat 10+** / `jakarta.servlet-api.jar` (only required to compile and deploy `src/servlet/` WAR)

---

## Setup & Execution

### 1. Database Setup (Optional for Live MySQL Mode)
```sql
SOURCE database/schema.sql;
```
Optionally set environment variables if your MySQL credentials differ from defaults (`root` / empty password):
```powershell
$env:OBS_DB_URL = "jdbc:mysql://localhost:3306/bankdb?useSSL=false&serverTimezone=UTC"
$env:OBS_DB_USER = "root"
$env:OBS_DB_PASSWORD = "your_password"
```

### 2. Compile & Run the Desktop GUI (Swing)
```powershell
mkdir out -Force
javac -d out (Get-ChildItem -Path src\exception,src\model,src\util,src\dao,src\service,src\ui,src\test -Filter *.java | ForEach-Object { $_.FullName })
java -cp "out;lib/*" ui.Main
```

### 3. Run the Automated Test Suite
```powershell
java -cp out test.TestSuite
```

### 4. Demo Credentials
- **Admin**: `admin` / `admin123`
- **Customer**: `yash` / `cust123` (or `ishita` / `cust123`)

### 5. Deploy Servlets (Tomcat 10+)
Compile `src/servlet/*.java` with `jakarta.servlet-api.jar` on the classpath into `WEB-INF/classes`, package `web/` as `OnlineBankingSystem.war`, and deploy to Tomcat's `webapps/` directory.
