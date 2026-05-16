package org.example.lab04;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class PhantomReadDemo {

    public void run() throws Exception {
        Db.resetData();
        System.out.println("--- Phantom read ---");

        BigDecimal threshold = new BigDecimal("5000");
        CountDownLatch firstCountDone = new CountDownLatch(1);
        CountDownLatch allowSecondCount = new CountDownLatch(1);
        AtomicInteger firstCount = new AtomicInteger();
        AtomicInteger secondCount = new AtomicInteger();

        Thread tx1 = new Thread(() -> {
            try (Connection connection = Db.connect()) {
                connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
                connection.setAutoCommit(false);
                firstCount.set(Db.countHighSalary(connection, threshold));
                System.out.println("TX1: первый COUNT(*) salary>5000 = " + firstCount.get());
                firstCountDone.countDown();
                allowSecondCount.await(15, TimeUnit.SECONDS);
                secondCount.set(Db.countHighSalary(connection, threshold));
                System.out.println("TX1: второй COUNT(*) salary>5000 = " + secondCount.get());
                connection.commit();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        Thread tx2 = new Thread(() -> {
            try (Connection connection = Db.connect()) {
                connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
                connection.setAutoCommit(false);
                firstCountDone.await(15, TimeUnit.SECONDS);
                try (var ps = connection.prepareStatement(
                        "INSERT INTO employees (id, name, salary) VALUES (3, 'Petr', 5500.00)")) {
                    ps.executeUpdate();
                }
                connection.commit();
                System.out.println("TX2: INSERT Petr salary=5500, COMMIT");
                allowSecondCount.countDown();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        tx1.start();
        tx2.start();
        tx1.join();
        tx2.join();

        System.out.println("Итог: в одной транзакции COUNT изменился с "
                + firstCount.get() + " на " + secondCount.get());
        System.out.println();
    }
}
