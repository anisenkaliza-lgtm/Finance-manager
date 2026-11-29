package io.github.lizavetta;

import io.github.lizavetta.repository.JdbcTransactionRepository;
import io.github.lizavetta.repository.TransactionRepository;
import io.github.lizavetta.service.FinanceService;
import io.github.lizavetta.ui.ConsoleMenu;
import io.github.lizavetta.ui.fx.FinanceApp;

import java.util.Arrays;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        TransactionRepository repository = new JdbcTransactionRepository("jdbc:sqlite:finance.db");
        FinanceService service = new FinanceService(repository);

        if (Arrays.asList(args).contains("--console")) {
            new ConsoleMenu(service, new Scanner(System.in)).run();
        } else {
            FinanceApp.launchWith(service);
        }
    }
}