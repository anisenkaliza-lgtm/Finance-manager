package io.github.lizavetta.service;

import io.github.lizavetta.model.Transaction;
import io.github.lizavetta.model.TransactionType;
import io.github.lizavetta.repository.InMemoryTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.List;

import java.math.BigDecimal;
import java.time.LocalDate;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;
import io.github.lizavetta.csv.CsvFormatException;

import static org.junit.jupiter.api.Assertions.*;

public class FinanceServiceTest {
    private FinanceService service;

    @BeforeEach
    void setUp() {
        service = new FinanceService(new InMemoryTransactionRepository());
    }

    @Test
    void balanceIsZeroWhenNoTransactions() {
        assertEquals(0, service.getBalance().compareTo(BigDecimal.ZERO));
    }

    @Test
    void balanceIsIncomeMinusExpenses() {
        LocalDate today = LocalDate.now();
        service.addIncome(new BigDecimal("100"), "Income", "", today);
        service.addExpense(new BigDecimal("30.50"), "Food", "", today);

        assertEquals(0, service.getBalance().compareTo(new BigDecimal("69.50")));
    }

    @Test
    void transactionsAreSortedNewestFirst() {
        service.addExpense(BigDecimal.ONE, "Food", "old", LocalDate.of(2026, 1, 1));
        service.addExpense(BigDecimal.ONE, "Food", "new", LocalDate.of(2026, 6, 1));

        assertEquals("new", service.getAllTransactions().get(0).getDescription());
    }

    @Test
    void monthlyReportIncludesOnlyThatMonth() {
        service.addIncome(new BigDecimal("1000"), "Salary", "", LocalDate.of(2026, 11, 5));
        service.addExpense(new BigDecimal("50"), "Food", "", LocalDate.of(2026, 11, 10));
        service.addExpense(new BigDecimal("100"), "Food", "", LocalDate.of(2026, 10, 3));

        MonthlyReport report = service.getMonthlyReport(YearMonth.of(2026, 11));

        assertEquals(0, report.income().compareTo(new BigDecimal("1000")));
        assertEquals(0, report.expenses().compareTo(new BigDecimal("50")));
        assertEquals(0, report.balance().compareTo(new BigDecimal("950")));
    }

    @Test
    void categoriesAreSortedByAmountDescending() {
        LocalDate date = LocalDate.of(2026, 11, 1);
        service.addExpense(new BigDecimal("30"), "Food", "", date);
        service.addExpense(new BigDecimal("120"), "Rent", "", date);
        service.addExpense(new BigDecimal("50"), "Food", "", date);

        MonthlyReport report = service.getMonthlyReport(YearMonth.of(2026, 11));

        assertEquals(List.of("Rent", "Food"), List.copyOf(report.expensesByCategory().keySet()));
        assertEquals(0, report.expensesByCategory().get("Food").compareTo(new BigDecimal("80")));
    }

    @Test
    void emptyMonthHasZeroTotals() {
        MonthlyReport report = service.getMonthlyReport(YearMonth.of(2026, 1));

        assertEquals(0, report.expenses().compareTo(BigDecimal.ZERO));
        assertTrue(report.expensesByCategory().isEmpty());
    }

    @Test
    void importSavesNothingIfAnyLineIsInvalid(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("bad.csv");
        Files.writeString(file, """
            date,type,category,amount,description
            2026-11-01,EXPENSE,Food,10,ok
            2026-11-02,EXPENSE,Food,-5,negative amount
            """);

        assertThrows(CsvFormatException.class, () -> service.importFromCsv(file));
        assertTrue(service.getAllTransactions().isEmpty());
    }

    @Test
    void updateChangesFieldsAndKeepsId() {
        Transaction t = service.addExpense(new BigDecimal("10"), "Food", "Lunch",
                LocalDate.of(2026, 11, 1));

        service.updateTransaction(t.getId(), TransactionType.INCOME, new BigDecimal("25"),
                "Salary", "Bonus", LocalDate.of(2026, 11, 5));

        Transaction updated = service.findTransaction(t.getId()).orElseThrow();
        assertEquals(TransactionType.INCOME, updated.getType());
        assertEquals(0, updated.getAmount().compareTo(new BigDecimal("25")));
        assertEquals("Salary", updated.getCategory());
        assertEquals("Bonus", updated.getDescription());
        assertEquals(LocalDate.of(2026, 11, 5), updated.getDate());
        assertEquals(1, service.getAllTransactions().size());
    }

    @Test
    void updateOfUnknownTransactionThrows() {
        assertThrows(IllegalArgumentException.class, () ->
                service.updateTransaction(999, TransactionType.EXPENSE, BigDecimal.ONE,
                        "Food", "", LocalDate.now()));
    }
}
