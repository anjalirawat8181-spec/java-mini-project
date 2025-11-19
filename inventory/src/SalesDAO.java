// File: src/SalesDAO.java
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SalesDAO {

    public boolean processSale(Map<Product, Integer> cart) {
        Connection conn = DBConnection.getConnection();
        if (conn == null || cart.isEmpty()) return false;

        String insertSaleSQL = "INSERT INTO sales(sale_date, total_amount) VALUES(CURDATE(), ?)";
        String insertSaleItemSQL = "INSERT INTO sale_item(sale_id, product_id, quantity_sold, subtotal) VALUES(?,?,?,?)";
        String updateStockSQL = "UPDATE product SET quantity_in_stock = quantity_in_stock - ? WHERE product_id = ?";

        try {
            conn.setAutoCommit(false); // Start transaction

            double totalAmount = cart.entrySet().stream()
                .mapToDouble(entry -> entry.getKey().getPrice() * entry.getValue())
                .sum();

            // 1. Insert into sales table and get the new sale ID
            int saleId;
            try (PreparedStatement salePstmt = conn.prepareStatement(insertSaleSQL, Statement.RETURN_GENERATED_KEYS)) {
                salePstmt.setDouble(1, totalAmount);
                salePstmt.executeUpdate();
                try (ResultSet rs = salePstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        saleId = rs.getInt(1);
                    } else {
                        throw new SQLException("Creating sale failed, no ID obtained.");
                    }
                }
            }

            // 2. Insert sale items and update stock for each product in the cart
            try (PreparedStatement itemPstmt = conn.prepareStatement(insertSaleItemSQL);
                 PreparedStatement stockPstmt = conn.prepareStatement(updateStockSQL)) {
                for (Map.Entry<Product, Integer> entry : cart.entrySet()) {
                    Product product = entry.getKey();
                    Integer quantity = entry.getValue();
                    double subtotal = product.getPrice() * quantity;

                    itemPstmt.setInt(1, saleId);
                    itemPstmt.setInt(2, product.getId());
                    itemPstmt.setInt(3, quantity);
                    itemPstmt.setDouble(4, subtotal);
                    itemPstmt.addBatch();

                    stockPstmt.setInt(1, quantity);
                    stockPstmt.setInt(2, product.getId());
                    stockPstmt.addBatch();
                }
                itemPstmt.executeBatch();
                stockPstmt.executeBatch();
            }

            conn.commit(); // If everything is successful, commit the transaction
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            try {
                conn.rollback(); // If any error occurs, undo all changes
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            return false;
        } finally {
            try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
    
    public List<Sale> getSalesHistory() {
        List<Sale> sales = new ArrayList<>();
        String sql = "SELECT sale_id, sale_date, total_amount FROM sales ORDER BY sale_date DESC, sale_id DESC";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                sales.add(new Sale(
                    rs.getInt("sale_id"),
                    rs.getDate("sale_date"),
                    rs.getDouble("total_amount")
                ));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return sales;
    }
}