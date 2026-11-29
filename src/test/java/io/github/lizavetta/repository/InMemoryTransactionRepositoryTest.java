package io.github.lizavetta.repository;

import io.github.lizavetta.model.Transaction;
import io.github.lizavetta.model.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class InMemoryTransactionRepositoryTest {
    private InMemoryTransactionRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTransactionRepository();
    }

    private Transaction sample() {
        return new Transaction(BigDecimal.TEN, LocalDate.now(),
                "Food", TransactionType.EXPENSE, "");
    }

    @Test
    void saveAssignsUniqueIds() {
        Transaction first = repository.save(sample());
        Transaction second = repository.save(sample());

        assertNotNull(first.getId());
        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void findAllReturnsSavedTransactions() {
        repository.save(sample());
        repository.save(sample());

        assertEquals(2, repository.findAll().size());
    }

    @Test
    void deleteRemovesTransaction() {
        Transaction saved = repository.save(sample());

        assertTrue(repository.deleteById(saved.getId()));
        assertTrue(repository.findById(saved.getId()).isEmpty());
    }

    @Test
    void deleteReturnsFalseForUnknownId() {
        assertFalse(repository.deleteById(999));
    }
}
