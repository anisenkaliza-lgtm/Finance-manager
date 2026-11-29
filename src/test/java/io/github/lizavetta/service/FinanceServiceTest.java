package io.github.lizavetta.service;

import io.github.lizavetta.repository.InMemoryTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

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
}
