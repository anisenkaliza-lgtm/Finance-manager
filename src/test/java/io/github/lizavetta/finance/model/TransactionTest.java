package io.github.lizavetta.finance.model;

import io.github.lizavetta.model.Transaction;
import io.github.lizavetta.model.TransactionType;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

public class TransactionTest {
    @Test
    void createsValidTransaction() {
        Transaction t = new Transaction(new BigDecimal("12.50"), LocalDate.now(),
                "Food", TransactionType.EXPENSE, "Lunch");
        assertEquals(new BigDecimal("12.50"), t.getAmount());
        assertEquals("Food", t.getCategory());
    }

    @Test
    void rejectsNegativeAmount() {
        assertThrows(IllegalArgumentException.class, () ->
                new Transaction(new BigDecimal("-5"), LocalDate.now(),
                        "Food", TransactionType.EXPENSE, ""));
    }

    @Test
    void rejectsEmptyCategory() {
        assertThrows(IllegalArgumentException.class, () ->
                new Transaction(BigDecimal.TEN, LocalDate.now(),
                        "  ", TransactionType.EXPENSE, ""));
    }
}
