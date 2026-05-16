package org.example.lab01;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public final class Transactions {

    private Transactions() {
    }

    public static int placeOrder(Connection conn, int customerId, List<OrderItem> items) throws SQLException {
        conn.setAutoCommit(false);
        try {
            int orderId;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO Orders (CustomerID, OrderDate, TotalAmount) VALUES (?, NOW(), 0) RETURNING OrderID")) {
                ps.setInt(1, customerId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    orderId = rs.getInt(1);
                }
            }

            for (OrderItem item : items) {
                BigDecimal price;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT Price FROM Products WHERE ProductID = ?")) {
                    ps.setInt(1, item.productId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Product " + item.productId() + " not found");
                        }
                        price = rs.getBigDecimal(1);
                    }
                }

                BigDecimal subtotal = price.multiply(BigDecimal.valueOf(item.quantity()));
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO OrderItems (OrderID, ProductID, Quantity, Subtotal) VALUES (?, ?, ?, ?)")) {
                    ps.setInt(1, orderId);
                    ps.setInt(2, item.productId());
                    ps.setInt(3, item.quantity());
                    ps.setBigDecimal(4, subtotal);
                    ps.executeUpdate();
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    """
                    UPDATE Orders
                    SET TotalAmount = (
                        SELECT COALESCE(SUM(Subtotal), 0)
                        FROM OrderItems
                        WHERE OrderID = ?
                    )
                    WHERE OrderID = ?
                    """)) {
                ps.setInt(1, orderId);
                ps.setInt(2, orderId);
                ps.executeUpdate();
            }

            conn.commit();
            return orderId;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    public static void updateCustomerEmail(Connection conn, int customerId, String newEmail) throws SQLException {
        conn.setAutoCommit(false);
        try {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE Customers SET Email = ? WHERE CustomerID = ?")) {
                ps.setString(1, newEmail);
                ps.setInt(2, customerId);
                int updated = ps.executeUpdate();
                if (updated == 0) {
                    throw new SQLException("Customer " + customerId + " not found");
                }
            }
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    public static int addProduct(Connection conn, String productName, BigDecimal price) throws SQLException {
        conn.setAutoCommit(false);
        try {
            int productId;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO Products (ProductName, Price) VALUES (?, ?) RETURNING ProductID")) {
                ps.setString(1, productName);
                ps.setBigDecimal(2, price);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    productId = rs.getInt(1);
                }
            }
            conn.commit();
            return productId;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }
}
