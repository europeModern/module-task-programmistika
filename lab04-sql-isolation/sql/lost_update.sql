-- Lost update (READ COMMITTED, без блокировки строки)
-- Сессия 1:
START TRANSACTION;
SELECT balance FROM accounts WHERE id = 1;

-- Сессия 2:
START TRANSACTION;
SELECT balance FROM accounts WHERE id = 1;

-- обе сессии считают новый баланс как 1000 - 100 = 900
-- Сессия 1:
UPDATE accounts SET balance = 900.00 WHERE id = 1;
COMMIT;

-- Сессия 2:
UPDATE accounts SET balance = 900.00 WHERE id = 1;
COMMIT;

-- в таблице останется 900.00 вместо 800.00
