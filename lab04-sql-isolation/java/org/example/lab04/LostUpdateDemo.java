package org.example.lab04;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class LostUpdateDemo {

    public void run() throws Exception {
        Db.resetData();
        System.out.println("--- Lost update ---");

        CountDownLatch bothRead = new CountDownLatch(2);
        CountDownLatch allowWrites = new CountDownLatch(1);

        Thread tx1 = new Thread(() -> {
            try (Connection connection = Db.connect()) {
                connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
                connection.setAutoCommit(false);
                BigDecimal balance = Db.readBalance(connection, 1);
                System.out.println("TX1: SELECT balance=" + balance);
                bothRead.countDown();
                allowWrites.await(15, TimeUnit.SECONDS);
                try (var ps = connection.prepareStatement(
                        "UPDATE accounts SET balance = 900.00 WHERE id = 1")) {
                    ps.executeUpdate();
                }
                connection.commit();
                System.out.println("TX1: UPDATE balance=900, COMMIT");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        Thread tx2 = new Thread(() -> {
            try (Connection connection = Db.connect()) {
                connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
                connection.setAutoCommit(false);
                BigDecimal balance = Db.readBalance(connection, 1);
                System.out.println("TX2: SELECT balance=" + balance);
                bothRead.countDown();
                bothRead.await(15, TimeUnit.SECONDS);
                allowWrites.countDown();
                try (var ps = connection.prepareStatement(
                        "UPDATE accounts SET balance = 900.00 WHERE id = 1")) {
                    ps.executeUpdate();
                }
                connection.commit();
                System.out.println("TX2: UPDATE balance=900, COMMIT");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        tx1.start();
        tx2.start();
        tx1.join();
        tx2.join();

        try (Connection connection = Db.connect()) {
            BigDecimal finalBalance = Db.readBalance(connection, 1);
            System.out.println("Итог: в таблице balance=" + finalBalance
                    + " (ожидалось 800.00 после двух списаний по 100)");
        }
        System.out.println();
    }
}
