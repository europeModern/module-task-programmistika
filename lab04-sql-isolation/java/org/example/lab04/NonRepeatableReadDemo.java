package org.example.lab04;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public final class NonRepeatableReadDemo {

    public void run() throws Exception {
        Db.resetData();
        System.out.println("--- Non-repeatable read ---");

        CountDownLatch firstReadDone = new CountDownLatch(1);
        CountDownLatch allowSecondRead = new CountDownLatch(1);
        AtomicReference<BigDecimal> firstRead = new AtomicReference<>();
        AtomicReference<BigDecimal> secondRead = new AtomicReference<>();

        Thread tx1 = new Thread(() -> {
            try (Connection connection = Db.connect()) {
                connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
                connection.setAutoCommit(false);
                firstRead.set(Db.readBalance(connection, 1));
                System.out.println("TX1: первый SELECT balance=" + firstRead.get());
                firstReadDone.countDown();
                allowSecondRead.await(15, TimeUnit.SECONDS);
                secondRead.set(Db.readBalance(connection, 1));
                System.out.println("TX1: второй SELECT balance=" + secondRead.get());
                connection.commit();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        Thread tx2 = new Thread(() -> {
            try (Connection connection = Db.connect()) {
                connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
                connection.setAutoCommit(false);
                firstReadDone.await(15, TimeUnit.SECONDS);
                try (var ps = connection.prepareStatement(
                        "UPDATE accounts SET balance = 700.00 WHERE id = 1")) {
                    ps.executeUpdate();
                }
                connection.commit();
                System.out.println("TX2: UPDATE balance=700, COMMIT");
                allowSecondRead.countDown();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        tx1.start();
        tx2.start();
        tx1.join();
        tx2.join();

        System.out.println("Итог: в одной транзакции два чтения дали "
                + firstRead.get() + " и " + secondRead.get());
        System.out.println();
    }
}
