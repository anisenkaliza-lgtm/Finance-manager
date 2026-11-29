package io.github.lizavetta.ui.fx;

import io.github.lizavetta.csv.CsvFormatException;
import io.github.lizavetta.model.Transaction;
import io.github.lizavetta.model.TransactionType;
import io.github.lizavetta.service.FinanceService;
import io.github.lizavetta.service.MonthlyReport;
import javafx.application.Application;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Function;

public class FinanceApp extends Application {
    private static FinanceService service;

    public static void launchWith(FinanceService financeService) {
        service = financeService;
        launch();
    }

    private final TableView<Transaction> table = new TableView<>();
    private final Label balanceLabel = new Label();
    private final Label statusLabel = new Label();

    private final ComboBox<TransactionType> typeBox = new ComboBox<>();
    private final TextField amountField = new TextField();
    private final TextField categoryField = new TextField();
    private final TextField descriptionField = new TextField();
    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final Button saveButton = new Button("Add");
    private final Button cancelEditButton = new Button("Cancel");

    /** Id of the transaction being edited, or null when the form adds a new one. */
    private Long editingId = null;

    private final PieChart chart = new PieChart();
    private final Label monthLabel = new Label();
    private final Label monthTotalsLabel = new Label();
    private YearMonth selectedMonth = YearMonth.now();

    private Stage stage;

    @Override
    public void start(Stage stage) {
        this.stage = stage;

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(12));
        root.setTop(createHeader());
        root.setCenter(createTable());
        root.setRight(createChartPanel());
        root.setBottom(createForm());

        refresh();

        stage.setTitle("Finance Manager");
        stage.setScene(new Scene(root, 1100, 650));
        stage.show();
    }

    // ---------- layout ----------

    private HBox createHeader() {
        balanceLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        Button exportButton = new Button("Export CSV");
        exportButton.setOnAction(e -> exportCsv());
        Button importButton = new Button("Import CSV");
        importButton.setOnAction(e -> importCsv());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(10, balanceLabel, spacer, exportButton, importButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(0, 0, 12, 0));
        return header;
    }

    private VBox createTable() {
        TableColumn<Transaction, Object> idCol = column("#", Transaction::getId, 50);
        TableColumn<Transaction, Object> dateCol = column("Date", Transaction::getDate, 100);
        TableColumn<Transaction, Object> typeCol = column("Type", Transaction::getType, 90);
        TableColumn<Transaction, Object> categoryCol = column("Category", Transaction::getCategory, 120);
        TableColumn<Transaction, Object> amountCol = column("Amount", Transaction::getAmount, 90);
        TableColumn<Transaction, Object> descriptionCol =
                column("Description", Transaction::getDescription, 200);

        table.getColumns().addAll(List.of(idCol, dateCol, typeCol, categoryCol, amountCol, descriptionCol));
        table.setPlaceholder(new Label("No transactions yet"));
        table.setRowFactory(tv -> new TableRow<>() {
            {
                // double click on a row opens it for editing
                setOnMouseClicked(e -> {
                    if (e.getClickCount() == 2 && !isEmpty()) {
                        startEditing(getItem());
                    }
                });
            }

            @Override
            protected void updateItem(Transaction t, boolean empty) {
                super.updateItem(t, empty);
                if (empty || t == null) {
                    setStyle("");
                } else if (t.getType() == TransactionType.INCOME) {
                    setStyle("-fx-background-color: #e8f5e9;");
                } else {
                    setStyle("-fx-background-color: #ffebee;");
                }
            }
        });

        Button editButton = new Button("Edit selected");
        editButton.setOnAction(e -> {
            Transaction selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showError("Select a transaction first.");
            } else {
                startEditing(selected);
            }
        });
        Button deleteButton = new Button("Delete selected");
        deleteButton.setOnAction(e -> deleteSelected());

        VBox box = new VBox(8, table, new HBox(8, editButton, deleteButton));
        VBox.setVgrow(table, Priority.ALWAYS);
        return box;
    }

    private <T> TableColumn<Transaction, Object> column(
            String title, Function<Transaction, T> getter, double width) {
        TableColumn<Transaction, Object> col = new TableColumn<>(title);
        col.setCellValueFactory(cell -> new SimpleObjectProperty<>(getter.apply(cell.getValue())));
        col.setPrefWidth(width);
        return col;
    }

    private VBox createChartPanel() {
        Button prev = new Button("<");
        prev.setOnAction(e -> changeMonth(-1));
        Button next = new Button(">");
        next.setOnAction(e -> changeMonth(1));
        monthLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        HBox monthSwitcher = new HBox(10, prev, monthLabel, next);
        monthSwitcher.setAlignment(Pos.CENTER);

        chart.setLegendVisible(true);
        chart.setLabelsVisible(false);
        chart.setPrefWidth(380);

        VBox panel = new VBox(8, monthSwitcher, monthTotalsLabel, chart);
        panel.setAlignment(Pos.TOP_CENTER);
        panel.setPadding(new Insets(0, 0, 0, 12));
        VBox.setVgrow(chart, Priority.ALWAYS);
        return panel;
    }

    private VBox createForm() {
        typeBox.getItems().setAll(TransactionType.values());
        typeBox.setValue(TransactionType.EXPENSE);
        amountField.setPromptText("Amount, e.g. 12.50");
        categoryField.setPromptText("Category");
        descriptionField.setPromptText("Description (optional)");

        saveButton.setDefaultButton(true);   // Enter key presses it
        saveButton.setOnAction(e -> saveForm());
        cancelEditButton.setOnAction(e -> finishEditing());
        cancelEditButton.setVisible(false);
        cancelEditButton.managedProperty().bind(cancelEditButton.visibleProperty());

        HBox fields = new HBox(8, typeBox, amountField, categoryField,
                descriptionField, datePicker, saveButton, cancelEditButton);
        fields.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(descriptionField, Priority.ALWAYS);

        VBox form = new VBox(6, new Separator(), fields, statusLabel);
        form.setPadding(new Insets(12, 0, 0, 0));
        return form;
    }

    // ---------- actions ----------

    /** Adds a new transaction, or saves changes if we are in editing mode. */
    private void saveForm() {
        try {
            BigDecimal amount = new BigDecimal(amountField.getText().trim().replace(',', '.'));
            LocalDate date = datePicker.getValue();
            TransactionType type = typeBox.getValue();
            String category = categoryField.getText();
            String description = descriptionField.getText();

            if (editingId != null) {
                service.updateTransaction(editingId, type, amount, category, description, date);
                showInfo("Transaction #" + editingId + " updated.");
                finishEditing();
            } else {
                if (type == TransactionType.INCOME) {
                    service.addIncome(amount, category, description, date);
                } else {
                    service.addExpense(amount, category, description, date);
                }
                amountField.clear();
                descriptionField.clear();
                amountField.requestFocus();
                showInfo("Transaction added.");
            }
            selectedMonth = YearMonth.from(date);
            refresh();
        } catch (NumberFormatException e) {
            showError("Amount must be a number, e.g. 12.50");
        } catch (IllegalArgumentException | NullPointerException e) {
            showError(e.getMessage());
        }
    }

    private void startEditing(Transaction t) {
        editingId = t.getId();
        typeBox.setValue(t.getType());
        amountField.setText(t.getAmount().toPlainString());
        categoryField.setText(t.getCategory());
        descriptionField.setText(t.getDescription());
        datePicker.setValue(t.getDate());

        saveButton.setText("Save");
        cancelEditButton.setVisible(true);
        showInfo("Editing transaction #" + editingId + ". Change the fields and press Save.");
        amountField.requestFocus();
    }

    private void finishEditing() {
        editingId = null;
        amountField.clear();
        categoryField.clear();
        descriptionField.clear();
        datePicker.setValue(LocalDate.now());
        saveButton.setText("Add");
        cancelEditButton.setVisible(false);
    }

    private void deleteSelected() {
        Transaction selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Select a transaction first.");
            return;
        }
        if (selected.getId().equals(editingId)) {
            finishEditing();   // the transaction being edited no longer exists
        }
        service.deleteTransaction(selected.getId());
        showInfo("Transaction #" + selected.getId() + " deleted.");
        refresh();
    }

    private void changeMonth(int delta) {
        selectedMonth = selectedMonth.plusMonths(delta);
        refreshChart();
    }

    private void exportCsv() {
        FileChooser chooser = csvChooser();
        chooser.setInitialFileName("transactions.csv");
        File file = chooser.showSaveDialog(stage);
        if (file == null) {
            return;   // user pressed Cancel
        }
        try {
            int count = service.exportToCsv(file.toPath());
            showInfo("Exported " + count + " transactions to " + file.getName());
        } catch (IOException e) {
            showError("Could not write file: " + e.getMessage());
        }
    }

    private void importCsv() {
        File file = csvChooser().showOpenDialog(stage);
        if (file == null) {
            return;
        }
        try {
            int count = service.importFromCsv(file.toPath());
            showInfo("Imported " + count + " transactions.");
            refresh();
        } catch (CsvFormatException e) {
            showError("Import cancelled, nothing was saved. " + e.getMessage());
        } catch (IOException e) {
            showError("Could not read file: " + e.getMessage());
        }
    }

    private FileChooser csvChooser() {
        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        return chooser;
    }

    // ---------- refreshing the screen ----------

    private void refresh() {
        table.setItems(FXCollections.observableArrayList(service.getAllTransactions()));
        balanceLabel.setText("Balance: " + service.getBalance());
        refreshChart();
    }

    private void refreshChart() {
        MonthlyReport report = service.getMonthlyReport(selectedMonth);
        monthLabel.setText(selectedMonth.toString());
        monthTotalsLabel.setText("Income: " + report.income() + "   Expenses: " + report.expenses());

        chart.getData().clear();
        report.expensesByCategory().forEach((category, amount) ->
                chart.getData().add(new PieChart.Data(category + " (" + amount + ")",
                        amount.doubleValue())));
        chart.setTitle(report.expensesByCategory().isEmpty()
                ? "No expenses this month" : "Expenses by category");
    }

    private void showInfo(String message) {
        statusLabel.setStyle("-fx-text-fill: #2e7d32;");
        statusLabel.setText(message);
    }

    private void showError(String message) {
        statusLabel.setStyle("-fx-text-fill: #c62828;");
        statusLabel.setText(message);
    }
}
