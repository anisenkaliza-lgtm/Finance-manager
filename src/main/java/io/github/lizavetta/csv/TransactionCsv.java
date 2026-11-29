package io.github.lizavetta.csv;

import io.github.lizavetta.model.Transaction;
import io.github.lizavetta.model.TransactionType;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class TransactionCsv {
    static final String HEADER = "date,type,category,amount,description";

    public void write(List<Transaction> transactions, Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Transaction t : transactions) {
            lines.add(String.join(",",
                    t.getDate().toString(),
                    t.getType().name(),
                    escape(t.getCategory()),
                    t.getAmount().toPlainString(),
                    escape(t.getDescription())));
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    public List<Transaction> read(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !lines.get(0).trim().equals(HEADER)) {
            throw new CsvFormatException("First line must be: " + HEADER);
        }

        List<Transaction> result = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            int lineNumber = i + 1;
            result.add(parseLine(line, lineNumber));
        }
        return result;
    }

    private Transaction parseLine(String line, int lineNumber) {
        List<String> fields = splitLine(line, lineNumber);
        if (fields.size() != 5) {
            throw error(lineNumber, "expected 5 fields, found " + fields.size());
        }

        LocalDate date;
        try {
            date = LocalDate.parse(fields.get(0));
        } catch (DateTimeParseException e) {
            throw error(lineNumber, "wrong date '" + fields.get(0) + "', expected YYYY-MM-DD");
        }

        TransactionType type;
        try {
            type = TransactionType.valueOf(fields.get(1));
        } catch (IllegalArgumentException e) {
            throw error(lineNumber, "unknown type '" + fields.get(1) + "', expected INCOME or EXPENSE");
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(fields.get(3));
        } catch (NumberFormatException e) {
            throw error(lineNumber, "wrong amount '" + fields.get(3) + "'");
        }

        try {
            return new Transaction(amount, date, fields.get(2), type, fields.get(4));
        } catch (IllegalArgumentException e) {
            throw error(lineNumber, e.getMessage());   // e.g. "Amount must be positive"
        }
    }

    private static CsvFormatException error(int lineNumber, String message) {
        return new CsvFormatException("Line " + lineNumber + ": " + message);
    }

    /** Wraps a value in quotes if it contains a comma, a quote or a line break. */
    static String escape(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /** Splits a CSV line into fields, respecting quoted values. */
    static List<String> splitLine(String line, int lineNumber) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');      // "" inside quotes is one quote
                    i++;
                } else if (c == '"') {
                    inQuotes = false;
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (inQuotes) {
            throw error(lineNumber, "unclosed quote");
        }
        fields.add(current.toString());
        return fields;
    }
}
