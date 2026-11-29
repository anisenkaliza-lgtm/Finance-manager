package io.github.lizavetta.repository;

import io.github.lizavetta.model.Transaction;
import io.github.lizavetta.model.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class JdbcTransactionRepositoryTest {
    @TempDir
    Path tempDir;

    private String url;
    private JdbcTransactionRepository repository;

    @BeforeEach
    void setUp() {
        url = "jdbc:sqlite:" + tempDir.resolve("test.db");
        repository = new JdbcTransactionRepository(url);
    }

    private Transaction sample(String amount) {
        return new Transaction(new BigDecimal(amount), LocalDate.of(2026, 11, 29),
                "Food", TransactionType.EXPENSE, "Lunch");
    }

    @Test
    void saveAssignsId() {
        Transaction saved = repository.save(sample("10"));
        assertNotNull(saved.getId());
    }

    @Test
    void dataSurvivesNewRepositoryInstance() {
        repository.save(sample("10"));

        // как будто программу закрыли и открыли снова
        JdbcTransactionRepository reopened = new JdbcTransactionRepository(url);

        assertEquals(1, reopened.findAll().size());
    }

    @Test
    void preservesAllFieldsAndExactAmount() {
        Transaction saved = repository.save(sample("0.10"));

        Transaction loaded = repository.findById(saved.getId()).orElseThrow();

        assertEquals(new BigDecimal("0.10"), loaded.getAmount());
        assertEquals(LocalDate.of(2026, 11, 29), loaded.getDate());
        assertEquals("Food", loaded.getCategory());
        assertEquals(TransactionType.EXPENSE, loaded.getType());
        assertEquals("Lunch", loaded.getDescription());
    }

    @Test
    void deleteRemovesTransaction() {
        Transaction saved = repository.save(sample("10"));

        assertTrue(repository.deleteById(saved.getId()));
        assertTrue(repository.findById(saved.getId()).isEmpty());
        assertFalse(repository.deleteById(saved.getId()));
    }

    @Test
    void saveWithExistingIdUpdatesRow() {
        Transaction saved = repository.save(sample("10"));

        Transaction changed = new Transaction(new BigDecimal("25"), LocalDate.of(2026, 12, 1),
                "Rent", TransactionType.EXPENSE, "Updated");
        changed.setId(saved.getId());
        repository.save(changed);

        Transaction loaded = repository.findById(saved.getId()).orElseThrow();
        assertEquals(new BigDecimal("25"), loaded.getAmount());
        assertEquals("Rent", loaded.getCategory());
        assertEquals("Updated", loaded.getDescription());
        assertEquals(1, repository.findAll().size());
    }
}
