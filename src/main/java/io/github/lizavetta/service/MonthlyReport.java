package io.github.lizavetta.service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Map;

public record MonthlyReport (
    YearMonth month,
    BigDecimal income,
    BigDecimal expenses,
    Map<String, BigDecimal> expensesByCategory
) {
        public BigDecimal balance() {
            return income.subtract(expenses);
        }
}
