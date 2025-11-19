// File: src/InventoryApp.java
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InventoryApp extends Application {
    // DAOs
    private final ProductDAO productDAO = new ProductDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final SalesDAO salesDAO = new SalesDAO();

    // Data lists
    private ObservableList<Product> productList = FXCollections.observableArrayList();
    private ObservableList<Sale> salesHistoryList = FXCollections.observableArrayList();

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        stage.setTitle("Kirana Store Management");
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        tabPane.getTabs().add(new Tab("Point of Sale", createSalesTab()));
        tabPane.getTabs().add(new Tab("Manage Products", createProductsTab()));
        tabPane.getTabs().add(new Tab("Sales History", createSalesHistoryTab()));

        refreshAllData();

        Scene scene = new Scene(tabPane, 1000, 700);
        stage.setScene(scene);
        stage.show();
    }

    // --- TAB CREATION METHODS ---
    private Node createProductsTab() {
        TableView<Product> table = new TableView<>(productList);
        setupProductTableColumnsForAdmin(table);

        TextField nameField = new TextField();
        ComboBox<Category> categoryCombo = new ComboBox<>();
        TextField quantityField = new TextField();
        TextField priceField = new TextField();

        categoryCombo.setItems(FXCollections.observableList(categoryDAO.getAllCategories()));

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("Name:"), nameField, new Label("Category:"), categoryCombo);
        form.addRow(1, new Label("Quantity:"), quantityField, new Label("Price:"), priceField);

        Button addButton = new Button("Add New");
        Button updateButton = new Button("Update Selected");
        Button deleteButton = new Button("Delete Selected");
        Button clearButton = new Button("Clear");

        HBox buttons = new HBox(10, addButton, updateButton, deleteButton, clearButton);

        VBox layout = new VBox(10, table, new Separator(), form, buttons);
        layout.setPadding(new Insets(10));

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, product) -> {
            if (product != null) {
                nameField.setText(product.getName());
                quantityField.setText(String.valueOf(product.getQuantity()));
                priceField.setText(String.valueOf(product.getPrice()));
                categoryCombo.getSelectionModel().select(
                    categoryCombo.getItems().stream().filter(c -> c.getId() == product.getCategoryId()).findFirst().orElse(null)
                );
            }
        });

        clearButton.setOnAction(e -> {
            table.getSelectionModel().clearSelection();
            nameField.clear();
            quantityField.clear();
            priceField.clear();
            categoryCombo.getSelectionModel().clearSelection();
        });

        addButton.setOnAction(e -> {
            try {
                productDAO.addProduct(nameField.getText(), categoryCombo.getValue().getId(), Integer.parseInt(quantityField.getText()), Double.parseDouble(priceField.getText()));
                refreshAllData();
                clearButton.fire();
            } catch (Exception ex) {
                showAlert(Alert.AlertType.ERROR, "Input Error", "Please fill all fields with valid data.");
            }
        });

        updateButton.setOnAction(e -> {
            Product selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                try {
                    productDAO.updateProduct(selected.getId(), nameField.getText(), categoryCombo.getValue().getId(), Integer.parseInt(quantityField.getText()), Double.parseDouble(priceField.getText()));
                    refreshAllData();
                    clearButton.fire();
                } catch (Exception ex) {
                    showAlert(Alert.AlertType.ERROR, "Input Error", "Please fill all fields with valid data.");
                }
            }
        });

        deleteButton.setOnAction(e -> {
            Product selected = table.getSelectionModel().getSelectedItem();
            if (selected != null && showConfirmation("Delete Product", "Really delete " + selected.getName() + "?")) {
                productDAO.deleteProduct(selected.getId());
                refreshAllData();
                clearButton.fire();
            }
        });

        return layout;
    }

    private Node createSalesTab() {
        TableView<Product> availableProductsTable = new TableView<>(productList);
        setupProductTableColumnsForSales(availableProductsTable);

        TableView<Map.Entry<Product, Integer>> cartTable = new TableView<>();
        TableColumn<Map.Entry<Product, Integer>, String> pNameCol = new TableColumn<>("Product");
        pNameCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getKey().getName()));
        TableColumn<Map.Entry<Product, Integer>, Integer> qtyCol = new TableColumn<>("Qty");
        qtyCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleIntegerProperty(cell.getValue().getValue()).asObject());
        TableColumn<Map.Entry<Product, Integer>, Double> priceCol = new TableColumn<>("Price");
        priceCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleDoubleProperty(cell.getValue().getKey().getPrice()).asObject());
        cartTable.getColumns().setAll(pNameCol, qtyCol, priceCol);

        Map<Product, Integer> cartMap = new HashMap<>();
        ObservableList<Map.Entry<Product, Integer>> cartList = FXCollections.observableArrayList(cartMap.entrySet());
        cartTable.setItems(cartList);

        Button addToCartButton = new Button(">> Add to Cart");
        TextField qtyField = new TextField("1");
        qtyField.setPrefWidth(50);
        VBox centerControls = new VBox(10, new Label("Qty:"), qtyField, addToCartButton);
        centerControls.setAlignment(Pos.CENTER);
        centerControls.setPadding(new Insets(0, 10, 0, 10));

        Label totalLabel = new Label("Total: ₹0.00");
        Button finalizeButton = new Button("Finalize Sale");
        HBox topControls = new HBox(20, totalLabel, finalizeButton);
        topControls.setAlignment(Pos.CENTER_RIGHT);

        BorderPane layout = new BorderPane();
        layout.setPadding(new Insets(10));
        layout.setTop(topControls);
        layout.setLeft(availableProductsTable);
        layout.setCenter(centerControls);
        layout.setRight(cartTable);
        BorderPane.setMargin(topControls, new Insets(0, 0, 10, 0));

        addToCartButton.setOnAction(e -> {
            Product selected = availableProductsTable.getSelectionModel().getSelectedItem();
            int qty;
            try {
                qty = Integer.parseInt(qtyField.getText());
            } catch (NumberFormatException ex) {
                showAlert(Alert.AlertType.ERROR, "Invalid Quantity", "Please enter a valid number.");
                return;
            }
            if (selected != null && qty > 0 && selected.getQuantity() >= cartMap.getOrDefault(selected, 0) + qty) {
                cartMap.put(selected, cartMap.getOrDefault(selected, 0) + qty);
                cartList.setAll(cartMap.entrySet());
                updateTotalLabel(totalLabel, cartMap);
            } else {
                showAlert(Alert.AlertType.WARNING, "Stock Error", "Selected quantity exceeds available stock.");
            }
        });

        finalizeButton.setOnAction(e -> {
            if (!cartMap.isEmpty()) {
                if (salesDAO.processSale(cartMap)) {
                    showAlert(Alert.AlertType.INFORMATION, "Success", "Sale processed successfully.");
                    cartMap.clear();
                    cartList.clear();
                    updateTotalLabel(totalLabel, cartMap);
                    refreshAllData();
                } else {
                    showAlert(Alert.AlertType.ERROR, "Failed", "Sale failed. Check database logs.");
                }
            } else {
                showAlert(Alert.AlertType.WARNING, "Incomplete", "Please add items to the cart.");
            }
        });

        return layout;
    }

    private Node createSalesHistoryTab() {
        TableView<Sale> table = new TableView<>(salesHistoryList);
        TableColumn<Sale, Integer> idCol = new TableColumn<>("Order ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        TableColumn<Sale, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(new PropertyValueFactory<>("saleDate"));
        TableColumn<Sale, Double> totalCol = new TableColumn<>("Total Amount");
        totalCol.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
        table.getColumns().setAll(idCol, dateCol, totalCol);

        Label totalIncomeLabel = new Label();
        totalIncomeLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 16px;");
        
        VBox layout = new VBox(10, table, totalIncomeLabel);
        layout.setPadding(new Insets(10));
        VBox.setVgrow(table, Priority.ALWAYS);

        salesHistoryList.addListener((javafx.collections.ListChangeListener.Change<? extends Sale> c) -> {
            double totalIncome = salesHistoryList.stream().mapToDouble(Sale::getTotalAmount).sum();
            totalIncomeLabel.setText(String.format("Total Income: ₹%.2f", totalIncome));
        });

        return layout;
    }

    // --- HELPER & UTILITY METHODS ---
    private void setupProductTableColumnsForAdmin(TableView<Product> table) {
        TableColumn<Product, Integer> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        TableColumn<Product, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        TableColumn<Product, Integer> categoryIdCol = new TableColumn<>("Category ID");
        categoryIdCol.setCellValueFactory(new PropertyValueFactory<>("categoryId"));
        TableColumn<Product, Integer> qtyCol = new TableColumn<>("Stock");
        qtyCol.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        TableColumn<Product, Double> priceCol = new TableColumn<>("Price");
        priceCol.setCellValueFactory(new PropertyValueFactory<>("price"));
        table.getColumns().setAll(idCol, nameCol, categoryIdCol, qtyCol, priceCol);
    }

    private void setupProductTableColumnsForSales(TableView<Product> table) {
        TableColumn<Product, Integer> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        TableColumn<Product, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        TableColumn<Product, Integer> qtyCol = new TableColumn<>("Stock");
        qtyCol.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        table.getColumns().setAll(idCol, nameCol, qtyCol);
    }

    private void updateTotalLabel(Label label, Map<Product, Integer> cart) {
        double total = cart.entrySet().stream()
                .mapToDouble(entry -> entry.getKey().getPrice() * entry.getValue())
                .sum();
        label.setText(String.format("Total: ₹%.2f", total));
    }

    private void refreshAllData() {
        productList.setAll(productDAO.getAllProducts());
        salesHistoryList.setAll(salesDAO.getSalesHistory());
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private boolean showConfirmation(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }
}