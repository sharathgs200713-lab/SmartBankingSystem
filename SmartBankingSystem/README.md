# Smart Banking & Account Management System

A Core Java (JDK 17+) mini project demonstrating all 10 fundamental Object-Oriented Programming (OOP) concepts using in-memory collections (`ArrayList`, `HashMap`), now upgraded with an embedded `HttpServer` (`com.sun.net.httpserver.HttpServer`) and a dependency-free web dashboard alongside the interactive console menu.

## Project Structure

- `src/exceptions/` — Custom checked exceptions (`AccountNotFoundException`, `InsufficientFundsException`, `InvalidAmountException`, `InvalidPinException`)
- `src/interfaces/` — Interfaces (`LoanEligible`, `TransactionLogger`)
- `src/models/` — Domain models (`Customer`, `Transaction`, `BankAccount`, `SavingsAccount`, `CurrentAccount`)
- `src/service/` — Business logic & polymorphic account management (`BankService`)
- `src/web/` — Embedded HTTP server (`WebServer.java`) & JSON utility (`JsonUtil.java`)
- `src/Main.java` — Starts both the web server at `http://localhost:8080` and the interactive console menu
- `web/` — Static frontend assets (`index.html`, `style.css`, `app.js`)

## How to Compile and Run

From `C:\Users\Meghana\Desktop\SmartBankingSystem`:

```powershell
javac -d out src\exceptions\*.java src\interfaces\*.java src\models\*.java src\service\*.java src\web\*.java src\Main.java
java -cp out Main
```

Once started:
1. Open **http://localhost:8080** in your browser to use the interactive Smart Banking web dashboard.
2. You can also continue using the interactive console menu in your terminal (both share the live `BankService` instance).
3. To run only the web server without the interactive console menu (headless mode), run:
   ```powershell
   java -cp out Main --web
   ```

## REST API Endpoints

- `GET /api/accounts` — List all accounts with balances, rules, and `LoanEligible` status
- `POST /api/accounts` — Create a new Savings or Current account
- `POST /api/deposit` — Deposit money (with optional remark)
- `POST /api/withdraw` — Withdraw money with PIN validation (returns HTTP 400 JSON on `InvalidPinException`, `InsufficientFundsException`, or `InvalidAmountException`)
- `POST /api/transfer` — Transfer funds (with optional remark)
- `GET /api/statement?accountNumber=...` — Fetch `TransactionLogger` mini statement
- `POST /api/interest` — Apply annual interest across all accounts (polymorphism demo)

## Pre-loaded Sample Accounts

- `ACC1001` — `SavingsAccount` (`Aarav Sharma`, PIN: `1234`, Balance: `$15,000.00`)
- `ACC1002` — `CurrentAccount` (`Priya Nair`, PIN: `5678`, Balance: `$25,000.00`)
