package io.github.lizavetta.repository;

import io.github.lizavetta.model.Transaction;

import java.util.List;
import java.util.Optional;

public interface TransactionRepository {
    Transaction save(Transaction transaction);

    List<Transaction> findAll();

    Optional<Transaction> findById(long id);

    boolean deleteById(long id);
}
