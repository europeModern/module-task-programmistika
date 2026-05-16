-- Dirty read (нужен уровень READ UNCOMMITTED во второй сессии)
-- Сессия 1:
START TRANSACTION;
UPDATE accounts SET balance = 500.00 WHERE id = 1;
-- не делать COMMIT

-- Сессия 2:
SET SESSION TRANSACTION ISOLATION LEVEL READ UNCOMMITTED;
START TRANSACTION;
SELECT balance FROM accounts WHERE id = 1;
-- ожидается 500.00 (незакоммиченные данные)

-- Сессия 1:
ROLLBACK;

-- Сессия 2:
COMMIT;
