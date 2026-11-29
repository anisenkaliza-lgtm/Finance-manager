# Finance Manager

A desktop application for tracking personal income and expenses, written in Java.
It has two interfaces — a JavaFX window and a console menu — built on top of the same business logic.

![Finance Manager screenshot](docs/screenshot.png)

## Features

- Add, edit and delete income and expense transactions with a category, date and description
- View all transactions and the current balance
- Pie chart of expenses by category for any month (JavaFX)
- Monthly reports: total spending, top categories, comparison with the previous month
- Persistent storage in a local SQLite database
- Import and export to CSV (opens in Excel)

## Console mode

Run with `--console` to use the app without a window:

```
=== Finance Manager ===

Balance: 1000
1. Add expense
2. Add income
3. Show all transactions
4. Delete transaction
5. Monthly report
6. Export to CSV
7. Import from CSV
8. Edit transaction
0. Exit
> 1
Amount: 12,50
Category: Food
Description (optional): Lunch
Date (YYYY-MM-DD, Enter for today):
Expense added.
```

## Tech stack

| Purpose      | Technology        |
|--------------|-------------------|
| Language     | Java 21           |
| Build tool   | Maven             |
| GUI          | JavaFX 21         |
| Database     | SQLite (via JDBC) |
| Testing      | JUnit 5           |

## Project structure

```
src/main/java/io/github/lizavetta
├── model        # domain classes: Transaction, TransactionType
├── repository   # data storage (in-memory and SQLite implementations)
├── csv          # CSV reading and writing
├── service      # business logic: balance, reports, import/export
└── ui           # console menu; ui/fx — JavaFX window
```

The user interface depends only on the service layer, and the service depends only on the
`TransactionRepository` interface. This makes it possible to switch storage (in-memory → SQLite)
or add another interface without changing the business logic — which is exactly how the
JavaFX window was added next to the console menu.

## Design decisions

- **`BigDecimal` for money.** `double` cannot represent decimal fractions exactly
  (`0.1 + 0.2 = 0.30000000000000004`), which is unacceptable for financial data.
- **Validation in constructors.** A `Transaction` cannot be created with a non-positive amount,
  an empty category or a missing date, so invalid objects never exist in the system.
- **Amounts are always positive.** Whether a transaction is income or expense is defined by its
  `TransactionType`, which keeps calculations simple and avoids sign errors.
- **All-or-nothing CSV import.** The whole file is validated before anything is saved;
  an error message points to the exact line.
- **`PreparedStatement` only.** SQL queries are never built by string concatenation,
  which protects against SQL injection.

## Getting started

Requirements: **JDK 21** and **Maven**.

```bash
git clone https://github.com/anisenkaliza-lgtm/Finance-manager.git
cd Finance-manager

# run tests
mvn test

# build
mvn package

# run the JavaFX window
java -jar target/finance-manager-1.0-SNAPSHOT.jar

# or run in the console
java -jar target/finance-manager-1.0-SNAPSHOT.jar --console
```

## Roadmap

- [x] Domain model with validation and unit tests
- [x] Repository interface and in-memory implementation
- [x] Service layer: adding transactions, balance calculation
- [x] Console menu
- [x] SQLite storage via JDBC
- [x] Monthly reports with Stream API
- [x] CSV import / export
- [x] JavaFX interface with a pie chart of expenses by category
- [x] Editing transactions (console and GUI)