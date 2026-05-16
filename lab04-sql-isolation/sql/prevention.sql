-- Dirty read: не использовать READ UNCOMMITTED, оставить READ COMMITTED

-- Non-repeatable read / phantom: REPEATABLE READ или SERIALIZABLE
SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ;

-- Lost update: блокировка строки
START TRANSACTION;
SELECT balance FROM accounts WHERE id = 1 FOR UPDATE;
UPDATE accounts SET balance = balance - 100 WHERE id = 1;
COMMIT;
