package io.github.lizavetta.repository;

import io.github.lizavetta.model.Transaction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryTransactionRepository implements TransactionRepository {
    private final Map<Long, Transaction> storage = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public Transaction save(Transaction transaction) {
        if (transaction.getId() == null) {
            transaction.setId(nextId++);
        }
        storage.put(transaction.getId(), transaction);
        return transaction;
    }

    @Override
    public List<Transaction> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public Optional<Transaction> findById(long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public boolean deleteById(long id) {
        return storage.remove(id) != null;
    }
}
