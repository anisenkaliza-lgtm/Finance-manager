package io.github.lizavetta.service;

import io.github.lizavetta.csv.TransactionCsv;
import io.github.lizavetta.model.Transaction;
import io.github.lizavetta.model.TransactionType;
import io.github.lizavetta.repository.TransactionRepository;

import java.io.IOException;
import java.nio.file.Path;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class FinanceService {
    private final TransactionRepository repository;
    private final TransactionCsv csv = new TransactionCsv();

    public FinanceService(TransactionRepository repository) {
        this.repository = repository;
    }

    public Transaction addIncome(BigDecimal amount, String category,
                                 String description, LocalDate date) {
        return repository.save(new Transaction(amount, date, category,
                TransactionType.INCOME, description));
    }

    public Transaction addExpense(BigDecimal amount, String category,
                                  String description, LocalDate date) {
        return repository.save(new Transaction(amount, date, category,
                TransactionType.EXPENSE, description));
    }

    public List<Transaction> getAllTransactions() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(Transaction::getDate).reversed())
                .toList();
    }

    public BigDecimal getBalance() {
        List<Transaction> all = repository.findAll();
        return sum(all, TransactionType.INCOME).subtract(sum(all, TransactionType.EXPENSE));
    }

    public boolean deleteTransaction(long id) {
        return repository.deleteById(id);
    }

    public Optional<Transaction> findTransaction(long id) {
        return repository.findById(id);
    }

    /** Replaces all fields of an existing transaction. The id stays the same. */
    public Transaction updateTransaction(long id, TransactionType type, BigDecimal amount,
                                         String category, String description, LocalDate date) {
        if (repository.findById(id).isEmpty()) {
            throw new IllegalArgumentException("Transaction #" + id + " not found");
        }
        Transaction updated = new Transaction(amount, date, category, type, description);
        updated.setId(id);
        return repository.save(updated);
    }

    public MonthlyReport getMonthlyReport(YearMonth month) {
        // 1. Оставляем только операции нужного месяца
        List<Transaction> monthTransactions = repository.findAll().stream()
                .filter(t -> YearMonth.from(t.getDate()).equals(month))
                .toList();

        BigDecimal income = sum(monthTransactions, TransactionType.INCOME);
        BigDecimal expenses = sum(monthTransactions, TransactionType.EXPENSE);

        // 2. Группируем расходы по категориям и сортируем по убыванию суммы
        Map<String, BigDecimal> byCategory = monthTransactions.stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .collect(Collectors.groupingBy(
                        Transaction::getCategory,
                        Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)))
                .entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (a, b) -> a,
                        LinkedHashMap::new));

        return new MonthlyReport(month, income, expenses, byCategory);
    }

    public int exportToCsv(Path file) throws IOException {
        List<Transaction> transactions = repository.findAll().stream()
                .sorted(Comparator.comparing(Transaction::getDate))
                .toList();
        csv.write(transactions, file);
        return transactions.size();
    }

    public int importFromCsv(Path file) throws IOException {
        List<Transaction> transactions = csv.read(file);
        transactions.forEach(repository::save);
        return transactions.size();
    }

    private BigDecimal sum(List<Transaction> transactions, TransactionType type) {
        return transactions.stream()
                .filter(t -> t.getType() == type)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
