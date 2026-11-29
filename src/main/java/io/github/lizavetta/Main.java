package io.github.lizavetta;

import io.github.lizavetta.repository.InMemoryTransactionRepository;
import io.github.lizavetta.repository.TransactionRepository;
import io.github.lizavetta.service.FinanceService;
import io.github.lizavetta.ui.ConsoleMenu;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        TransactionRepository repository = new InMemoryTransactionRepository();
        FinanceService service = new FinanceService(repository);
        new ConsoleMenu(service, new Scanner(System.in)).run();
    }
}