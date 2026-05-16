-- Non-repeatable read (READ COMMITTED)
-- Сессия 1:
START TRANSACTION;
SELECT balance FROM accounts WHERE id = 1;

-- Сессия 2:
START TRANSACTION;
UPDATE accounts SET balance = 700.00 WHERE id = 1;
COMMIT;

-- Сессия 1:
SELECT balance FROM accounts WHERE id = 1;
-- второе чтение даст 700.00
COMMIT;
