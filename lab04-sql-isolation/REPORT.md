# Отчёт: лабораторная 4 — аномалии изоляции SQL

## Выбранные аномалии

1. Dirty read  
2. Non-repeatable read  
3. Phantom read  
4. Lost update  

База: **MySQL 8** (для dirty read нужен `READ UNCOMMITTED`, в PostgreSQL его нет).

## Таблицы и данные

Скрипты: `sql/00_schema.sql`, `sql/01_data.sql`, `init.sql`.

- `accounts`: id=1, balance=1000.00  
- `employees`: Ivan 4000, Anna 6000  

## 1. Dirty read

**Транзакции**

| TX1 | TX2 |
|-----|-----|
| `UPDATE balance=500` | |
| (без COMMIT) | `READ UNCOMMITTED`, `SELECT balance` |
| `COMMIT` | |

**Лог прогона**

```
TX1: UPDATE balance=500, commit еще не сделан
TX2: SELECT balance=500.00 (READ UNCOMMITTED)
TX1: COMMIT
Итог: TX2 увидела незакоммиченное значение 500.00 -> true
```

**Как избежать:** не использовать `READ UNCOMMITTED`, оставить `READ COMMITTED` (см. `sql/prevention.sql`).

Ручной прогон: `sql/dirty_read.sql`.

---

## 2. Non-repeatable read

**Транзакции**

| TX1 (`READ COMMITTED`) | TX2 |
|------------------------|-----|
| `SELECT balance` → 1000 | |
| | `UPDATE balance=700`, `COMMIT` |
| `SELECT balance` → 700 | |

**Лог**

```
TX1: первый SELECT balance=1000.00
TX2: UPDATE balance=700, COMMIT
TX1: второй SELECT balance=700.00
Итог: в одной транзакции два чтения дали 1000.00 и 700.00
```

**Как избежать:** `REPEATABLE READ` или `SERIALIZABLE`.

Ручной прогон: `sql/non_repeatable_read.sql`.

---

## 3. Phantom read

**Транзакции**

| TX1 (`READ COMMITTED`) | TX2 |
|------------------------|-----|
| `COUNT(*) WHERE salary>5000` → 1 | |
| | `INSERT` Petr 5500, `COMMIT` |
| `COUNT(*)` → 2 | |

**Лог**

```
TX1: первый COUNT(*) salary>5000 = 1
TX2: INSERT Petr salary=5500, COMMIT
TX1: второй COUNT(*) salary>5000 = 2
Итог: в одной транзакции COUNT изменился с 1 на 2
```

**Как избежать:** `REPEATABLE READ` / `SERIALIZABLE` для стабильного набора строк в транзакции.

Ручной прогон: `sql/phantom_read.sql`.

---

## 4. Lost update

**Транзакции**

| TX1 | TX2 |
|-----|-----|
| `SELECT` → 1000 | `SELECT` → 1000 |
| `UPDATE` → 900, `COMMIT` | `UPDATE` → 900, `COMMIT` |

**Лог**

```
TX1: SELECT balance=1000.00
TX2: SELECT balance=1000.00
TX2: UPDATE balance=900, COMMIT
TX1: UPDATE balance=900, COMMIT
Итог: в таблице balance=900.00 (ожидалось 800.00 после двух списаний по 100)
```

Одно списание потерялось: обе транзакции записали 900 вместо 800.

**Как избежать:** `SELECT ... FOR UPDATE` или оптимистичная блокировка по версии строки.

Ручной прогон: `sql/lost_update.sql`.

---

## Запуск

Автоматический прогон (две параллельные транзакции в Java):

```bash
cd lab04-sql-isolation
./run-demo.sh
```

Сборка локально:

```bash
mvn -pl lab04-sql-isolation package
```

## Скриншоты

К отчёту приложить скрин вывода `docker compose up --build demo` с логами четырёх блоков.

## Структура

```
lab04-sql-isolation/
├── REPORT.md
├── init.sql
├── sql/
├── java/org/example/lab04/
├── docker-compose.yml
├── Dockerfile
└── run-demo.sh
```
