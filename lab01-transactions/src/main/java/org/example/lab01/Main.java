package org.example.lab01;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;

public class Main {

    public static void main(String[] args) throws Exception {
        try (Connection conn = Database.getConnection()) {
            int orderId = Transactions.placeOrder(conn, 1, List.of(
                    new OrderItem(1, 2),
                    new OrderItem(2, 1)
            ));
            System.out.println("Scenario 1: order placed, OrderID=" + orderId);

            Transactions.updateCustomerEmail(conn, 1, "john.doe@example.com");
            System.out.println("Scenario 2: customer email updated");

            int productId = Transactions.addProduct(conn, "New Product", new BigDecimal("99.99"));
            System.out.println("Scenario 3: product added, ProductID=" + productId);
        }
    }
}
