package org.example.lab04;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public final class DirtyReadDemo {

    public void run() throws Exception {
        Db.resetData();
        System.out.println("--- Dirty read ---");

        CountDownLatch updated = new CountDownLatch(1);
        CountDownLatch allowCommit = new CountDownLatch(1);
        AtomicReference<BigDecimal> secondRead = new AtomicReference<>();

        Thread tx1 = new Thread(() -> {
            try (Connection connection = Db.connect()) {
                connection.setAutoCommit(false);
                try (var ps = connection.prepareStatement(
                        "UPDATE accounts SET balance = 500.00 WHERE id = 1")) {
                    ps.executeUpdate();
                }
                System.out.println("TX1: UPDATE balance=500, commit еще не сделан");
                updated.countDown();
                allowCommit.await(15, TimeUnit.SECONDS);
                connection.commit();
                System.out.println("TX1: COMMIT");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        Thread tx2 = new Thread(() -> {
            try (Connection connection = Db.connect()) {
                connection.setTransactionIsolation(Connection.TRANSACTION_READ_UNCOMMITTED);
                connection.setAutoCommit(false);
                updated.await(15, TimeUnit.SECONDS);
                BigDecimal value = Db.readBalance(connection, 1);
                secondRead.set(value);
                System.out.println("TX2: SELECT balance=" + value + " (READ UNCOMMITTED)");
                allowCommit.countDown();
                connection.commit();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        tx1.start();
        tx2.start();
        tx1.join();
        tx2.join();

        System.out.println("Итог: TX2 увидела незакоммиченное значение 500.00 -> "
                + (secondRead.get().compareTo(new BigDecimal("500.00")) == 0));
        System.out.println();
    }
}
