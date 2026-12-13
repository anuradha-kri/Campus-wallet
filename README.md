# Campus Wallet — Student Personal Finance Manager

Campus Wallet is an offline-first, single-user Java Swing desktop application for college students to track income and expenses, set monthly category budgets, review monthly spending reports, and export transactions to CSV.

## Technology Stack

- **Language:** Java 17
- **UI:** Java Swing
- **Database:** SQLite (`student_finance.db` in the launch working directory)
- **Database Access:** JDBC (`org.xerial:sqlite-jdbc`)
- **Build & Test:** Maven + JUnit 5

## Features

- **Transaction Management:** Add transactions with `YYYY-MM-DD` date, type (`income` / `expense`), category, description, and positive amount. View a sortable table, filter by `All`, `Income`, or `Expense`, and delete selected records with confirmation.
- **Current-Month Dashboard:** Displays current-month Total Income, Total Expenses, and Net Balance (`total income - total expenses`).
- **Category Budgets:** Set or update a monthly spending limit per category (`month + category` upserts automatically) and track spent vs. remaining budget with progress bars.
- **Monthly Reports:** Select any month (`YYYY-MM`) to inspect total income, total expenses, net amount, and expenses grouped by category.
- **CSV Export:** Export all, filtered, or single-month transactions to RFC-4180 CSV.

## Build and Run

Prerequisites: **JDK 17+** and **Apache Maven 3.8+**.

```bash
# Run unit and database tests
mvn test

# Run the desktop application directly
mvn compile exec:java

# Or build a standalone executable JAR and run it
mvn package
java -jar target/campus-wallet-1.0.0.jar
```

## Database & Privacy Note

On launch, the application connects to `student_finance.db` in the working directory from which it is started and automatically creates the `transactions` and `budgets` tables if they do not exist. Keep `student_finance.db` private if it contains personal financial records.
