package io.github.lizavetta.csv;

import io.github.lizavetta.model.Transaction;
import io.github.lizavetta.model.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TransactionCsvTest {

    @TempDir
    Path tempDir;

    private final TransactionCsv csv = new TransactionCsv();

    @Test
    void writeThenReadKeepsAllFields() throws IOException {
        Transaction original = new Transaction(new BigDecimal("12.50"), LocalDate.of(2026, 11, 10),
                "Food", TransactionType.EXPENSE, "Lunch, with \"friends\"");
        Path file = tempDir.resolve("data.csv");

        csv.write(List.of(original), file);
        List<Transaction> loaded = csv.read(file);

        assertEquals(1, loaded.size());
        Transaction t = loaded.get(0);
        assertEquals(new BigDecimal("12.50"), t.getAmount());
        assertEquals(LocalDate.of(2026, 11, 10), t.getDate());
        assertEquals("Food", t.getCategory());
        assertEquals(TransactionType.EXPENSE, t.getType());
        assertEquals("Lunch, with \"friends\"", t.getDescription());
    }

    @Test
    void escapeQuotesValuesWithCommasAndQuotes() {
        assertEquals("Lunch", TransactionCsv.escape("Lunch"));
        assertEquals("\"a,b\"", TransactionCsv.escape("a,b"));
        assertEquals("\"say \"\"hi\"\"\"", TransactionCsv.escape("say \"hi\""));
    }

    @Test
    void splitLineRespectsQuotedCommas() {
        List<String> fields = TransactionCsv.splitLine("a,\"b,c\",d", 1);
        assertEquals(List.of("a", "b,c", "d"), fields);
    }

    @Test
    void invalidLineReportsLineNumber() throws IOException {
        Path file = tempDir.resolve("bad.csv");
        Files.writeString(file, """
                date,type,category,amount,description
                2026-11-01,EXPENSE,Food,10,ok
                2026-11-02,EXPNSE,Food,5,typo in type
                """);

        CsvFormatException e = assertThrows(CsvFormatException.class, () -> csv.read(file));
        assertTrue(e.getMessage().startsWith("Line 3"), e.getMessage());
    }

    @Test
    void wrongHeaderIsRejected() throws IOException {
        Path file = tempDir.resolve("no-header.csv");
        Files.writeString(file, "2026-11-01,EXPENSE,Food,10,ok\n");

        assertThrows(CsvFormatException.class, () -> csv.read(file));
    }
}