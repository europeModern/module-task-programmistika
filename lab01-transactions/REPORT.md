# Отчёт: лабораторная 1 — Online Store Transactions

## Задание

Нужно было написать SQL-транзакции для интернет-магазина с четырьмя таблицами: клиенты, товары, заказы и позиции заказа. Три сценария:

1. Размещение заказа (заказ + позиции + пересчёт общей суммы).
2. Обновление email клиента.
3. Добавление нового товара.

Также требовались скрипт/сервис, Dockerfile и docker-compose с SQL-базой.

## Стек

| Компонент | Технология |
|-----------|------------|
| Язык | Java 17 |
| Сборка | Maven (модуль `lab01-transactions` в общем репозитории) |
| Работа с БД | JDBC (драйвер PostgreSQL), без ORM |
| База данных | PostgreSQL 16 |
| Контейнеризация | Docker, Docker Compose |

## Что сделано

### Схема базы (`init.sql`)

Созданы таблицы по условию: `Customers`, `Products`, `Orders`, `OrderItems`. Добавлены две тестовые строки (один клиент и два товара), чтобы сценарии 1 и 2 можно было запустить сразу после поднятия БД.

### Транзакции (`Transactions.java`)

Каждый сценарий выполняется в одной транзакции: отключается автокоммит, выполняются SQL-запросы, при успехе — `commit`, при ошибке — `rollback`.

- **Сценарий 1** — в таблицу `Orders` добавляется заказ, в `OrderItems` — позиции с количеством и суммой по строке (цена × количество), затем в `Orders` обновляется `TotalAmount` как сумма всех `Subtotal` по этому заказу.
- **Сценарий 2** — одним запросом обновляется `Email` у клиента.
- **Сценарий 3** — в `Products` добавляется новый товар.

### Запуск (`Main.java`)

При старте приложения по очереди вызываются все три сценария, в консоль выводится результат.

### Docker

- **Dockerfile** — собирает JAR через Maven и запускает его на JRE 17.
- **docker-compose.yml** — поднимает PostgreSQL и приложение; приложение ждёт, пока база станет доступна.

Подключение к БД идёт по переменной окружения `DATABASE_URL`.

## Структура папки

```
lab01-transactions/
├── REPORT.md
├── pom.xml
├── init.sql
├── Dockerfile
├── docker-compose.yml
└── src/main/java/org/example/lab01/
    ├── Database.java
    ├── Transactions.java
    ├── OrderItem.java
    └── Main.java
```

## Как проверить

Из корня репозитория:

```bash
mvn -pl lab01-transactions package
```

Через Docker (из папки лабораторной):

```bash
cd lab01-transactions
docker compose up --build
```

Ожидаемый вывод приложения:

```
Scenario 1: order placed, OrderID=1
Scenario 2: customer email updated
Scenario 3: product added, ProductID=3
```
