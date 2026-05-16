-- Phantom read (READ COMMITTED)
-- Сессия 1:
START TRANSACTION;
SELECT COUNT(*) FROM employees WHERE salary > 5000;

-- Сессия 2:
START TRANSACTION;
INSERT INTO employees (id, name, salary) VALUES (3, 'Petr', 5500.00);
COMMIT;

-- Сессия 1:
SELECT COUNT(*) FROM employees WHERE salary > 5000;
-- число строк вырастет
COMMIT;
