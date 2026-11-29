package io.github.lizavetta.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public class Transaction {
    private Long id;
    private final BigDecimal amount;
    private final LocalDate date;
    private final String category;
    private final TransactionType type;
    private final String description;

    public Transaction(BigDecimal amount, LocalDate date, String category,
                       TransactionType type, String description) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Sum should be greater than null");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Categories shouldn't be null");
        }
        this.amount = amount;
        this.date = Objects.requireNonNull(date, "Data is required");
        this.category = category.trim();
        this.type = Objects.requireNonNull(type, "Type is required");
        this.description = description == null ? "" : description;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getCategory() {
        return category;
    }

    public TransactionType getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        String sign = type == TransactionType.INCOME ? "+" : "-";
        return String.format("#%d | %s | %s%s | %s | %s",
                id, date, sign, amount, category, description);
    }
}
