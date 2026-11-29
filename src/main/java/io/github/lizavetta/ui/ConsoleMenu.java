package io.github.lizavetta.ui;

import io.github.lizavetta.model.Transaction;
import io.github.lizavetta.model.TransactionType;
import io.github.lizavetta.service.FinanceService;
import io.github.lizavetta.service.MonthlyReport;
import io.github.lizavetta.csv.CsvFormatException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import java.math.RoundingMode;
import java.time.YearMonth;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class ConsoleMenu {
    private final FinanceService service;
    private final Scanner scanner;

    public ConsoleMenu(FinanceService service, Scanner scanner) {
        this.service = service;
        this.scanner = scanner;
    }

    public void run() {
        System.out.println("=== Finance Manager ===");
        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1" -> addTransaction(TransactionType.EXPENSE);
                case "2" -> addTransaction(TransactionType.INCOME);
                case "3" -> showAll();
                case "4" -> deleteTransaction();
                case "5" -> showMonthlyReport();
                case "6" -> exportToCsv();
                case "7" -> importFromCsv();
                case "8" -> editTransaction();
                case "0" -> running = false;
                default -> System.out.println("Unknown option, try again.");
            }
        }
        System.out.println("Bye!");
    }

    private void printMenu() {
        System.out.println();
        System.out.println("Balance: " + service.getBalance());
        System.out.println("1. Add expense");
        System.out.println("2. Add income");
        System.out.println("3. Show all transactions");
        System.out.println("4. Delete transaction");
        System.out.println("5. Monthly report");
        System.out.println("6. Export to CSV");
        System.out.println("7. Import from CSV");
        System.out.println("8. Edit transaction");
        System.out.println("0. Exit");
        System.out.print("> ");
    }

    private void addTransaction(TransactionType type) {
        BigDecimal amount = readAmount();
        String category = readNonBlank("Category: ");
        System.out.print("Description (optional): ");
        String description = scanner.nextLine().trim();
        LocalDate date = readDate();

        try {
            if (type == TransactionType.EXPENSE) {
                service.addExpense(amount, category, description, date);
                System.out.println("Expense added.");
            } else {
                service.addIncome(amount, category, description, date);
                System.out.println("Income added.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void showAll() {
        List<Transaction> transactions = service.getAllTransactions();
        if (transactions.isEmpty()) {
            System.out.println("No transactions yet.");
            return;
        }
        transactions.forEach(System.out::println);
    }

    private void deleteTransaction() {
        System.out.print("Transaction id: ");
        String input = scanner.nextLine().trim();
        try {
            long id = Long.parseLong(input);
            if (service.deleteTransaction(id)) {
                System.out.println("Deleted.");
            } else {
                System.out.println("Transaction #" + id + " not found.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Id must be a number.");
        }
    }

    private void showMonthlyReport() {
        YearMonth month = readMonth();
        MonthlyReport current = service.getMonthlyReport(month);
        MonthlyReport previous = service.getMonthlyReport(month.minusMonths(1));

        System.out.println();
        System.out.println("=== Report for " + month + " ===");
        System.out.println("Income:   " + current.income());
        System.out.println("Expenses: " + current.expenses());
        System.out.println("Balance:  " + current.balance());

        if (current.expensesByCategory().isEmpty()) {
            System.out.println("No expenses this month.");
        } else {
            System.out.println();
            System.out.println("Expenses by category:");
            current.expensesByCategory().forEach((category, amount) ->
                    System.out.println("  " + category + ": " + amount));
        }

        System.out.println();
        System.out.println(compareExpenses(current.expenses(), previous.expenses()));
    }

    private String compareExpenses(BigDecimal current, BigDecimal previous) {
        if (previous.signum() == 0) {
            return "No expenses in the previous month to compare with.";
        }
        BigDecimal diff = current.subtract(previous);
        BigDecimal percent = diff.multiply(BigDecimal.valueOf(100))
                .divide(previous, 1, RoundingMode.HALF_UP);
        String direction = diff.signum() >= 0 ? "more" : "less";
        return "Compared to previous month: " + diff.abs() + " " + direction
                + " (" + percent.abs() + "%)";
    }

    private void exportToCsv() {
        Path file = readPath("File to export to (Enter for transactions.csv): ");
        try {
            int count = service.exportToCsv(file);
            System.out.println("Exported " + count + " transactions to " + file.toAbsolutePath());
        } catch (IOException e) {
            System.out.println("Could not write file: " + e.getMessage());
        }
    }

    private void importFromCsv() {
        Path file = readPath("File to import from (Enter for transactions.csv): ");
        if (!Files.exists(file)) {
            System.out.println("File not found: " + file.toAbsolutePath());
            return;
        }
        try {
            int count = service.importFromCsv(file);
            System.out.println("Imported " + count + " transactions.");
        } catch (CsvFormatException e) {
            System.out.println("Import cancelled, nothing was saved. " + e.getMessage());
        } catch (IOException e) {
            System.out.println("Could not read file: " + e.getMessage());
        }
    }

    private void editTransaction() {
        System.out.print("Transaction id: ");
        long id;
        try {
            id = Long.parseLong(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("Id must be a number.");
            return;
        }

        Optional<Transaction> found = service.findTransaction(id);
        if (found.isEmpty()) {
            System.out.println("Transaction #" + id + " not found.");
            return;
        }
        Transaction old = found.get();
        System.out.println("Editing: " + old);
        System.out.println("Press Enter to keep the current value.");

        TransactionType type = readTypeOrKeep(old.getType());
        BigDecimal amount = readAmountOrKeep(old.getAmount());
        String category = readTextOrKeep("Category", old.getCategory());
        String description = readTextOrKeep("Description", old.getDescription());
        LocalDate date = readDateOrKeep(old.getDate());

        try {
            service.updateTransaction(id, type, amount, category, description, date);
            System.out.println("Transaction updated.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ---------- helpers for safe input ----------

    private Path readPath(String prompt) {
        System.out.print(prompt);
        String input = scanner.nextLine().trim();
        return Path.of(input.isEmpty() ? "transactions.csv" : input);
    }

    private BigDecimal readAmount() {
        while (true) {
            System.out.print("Amount: ");
            String input = scanner.nextLine().trim().replace(',', '.');
            try {
                BigDecimal amount = new BigDecimal(input);
                if (amount.signum() > 0) {
                    return amount;
                }
                System.out.println("Amount must be positive.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number, e.g. 12.50");
            }
        }
    }

    private String readNonBlank(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("This field cannot be empty.");
        }
    }

    private LocalDate readDate() {
        while (true) {
            System.out.print("Date (YYYY-MM-DD, Enter for today): ");
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                return LocalDate.now();
            }
            try {
                return LocalDate.parse(input);
            } catch (DateTimeParseException e) {
                System.out.println("Wrong date format, example: 2026-11-29");
            }
        }
    }

    private YearMonth readMonth() {
        while (true) {
            System.out.print("Month (YYYY-MM, Enter for current): ");
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                return YearMonth.now();
            }
            try {
                return YearMonth.parse(input);
            } catch (DateTimeParseException e) {
                System.out.println("Wrong month format, example: 2026-11");
            }
        }
    }

    // ---------- helpers for editing: Enter keeps the old value ----------

    private TransactionType readTypeOrKeep(TransactionType current) {
        while (true) {
            System.out.print("Type (INCOME/EXPENSE) [" + current + "]: ");
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                return current;
            }
            try {
                return TransactionType.valueOf(input.toUpperCase());
            } catch (IllegalArgumentException e) {
                System.out.println("Type must be INCOME or EXPENSE.");
            }
        }
    }

    private BigDecimal readAmountOrKeep(BigDecimal current) {
        while (true) {
            System.out.print("Amount [" + current + "]: ");
            String input = scanner.nextLine().trim().replace(',', '.');
            if (input.isEmpty()) {
                return current;
            }
            try {
                BigDecimal amount = new BigDecimal(input);
                if (amount.signum() > 0) {
                    return amount;
                }
                System.out.println("Amount must be positive.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number, e.g. 12.50");
            }
        }
    }

    private String readTextOrKeep(String name, String current) {
        System.out.print(name + " [" + current + "]: ");
        String input = scanner.nextLine().trim();
        return input.isEmpty() ? current : input;
    }

    private LocalDate readDateOrKeep(LocalDate current) {
        while (true) {
            System.out.print("Date (YYYY-MM-DD) [" + current + "]: ");
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                return current;
            }
            try {
                return LocalDate.parse(input);
            } catch (DateTimeParseException e) {
                System.out.println("Wrong date format, example: 2026-11-29");
            }
        }
    }
}
