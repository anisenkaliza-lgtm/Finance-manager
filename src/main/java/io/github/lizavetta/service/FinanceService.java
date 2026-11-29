package io.github.lizavetta.service;

import io.github.lizavetta.model.*;
import io.github.lizavetta.repository.TransactionRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class FinanceService {
    private final TransactionRepository repository;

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
        BigDecimal income = sumByType(TransactionType.INCOME);
        BigDecimal expenses = sumByType(TransactionType.EXPENSE);
        return income.subtract(expenses);
    }

    public boolean deleteTransaction(long id) {
        return repository.deleteById(id);
    }

    private BigDecimal sumByType(TransactionType type) {
        return repository.findAll().stream()
                .filter(t -> t.getType() == type)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
