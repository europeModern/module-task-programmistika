# Отчёт: лабораторная 3 — сравнение типов кеширования

## Задание

Одна и та же система (чтение/запись ключ–значение) реализована в трёх вариантах:

1. **Cache-Aside** (Lazy Loading) — чтение через кеш, при промахе — из БД; запись сразу в БД, кеш инвалидируется.
2. **Write-Through** — чтение через кеш; запись одновременно в кеш и БД.
3. **Write-Back** — чтение через кеш; запись сначала в кеш, в БД — при flush в конце теста.

Стенд: `load-generator` + `application` + `cache` (Redis) + `БД` (PostgreSQL).

Единый тест: 10 000 запросов, одинаковый seed, три профиля нагрузки:

| Профиль | Чтение / запись |
|---------|-----------------|
| read-heavy | 80% / 20% |
| balanced | 50% / 50% |
| write-heavy | 20% / 80% |

## Стек

| Компонент | Технология |
|-----------|------------|
| Язык | Java 17 |
| Сборка | Maven (`lab03-cache-comparison`) |
| Кеш | Redis 7 |
| БД | PostgreSQL 16 |
| Контейнеризация | Docker Compose |

Код в папке `java/` (без `src/main/java`).

## Что сделано

| Класс | Роль |
|-------|------|
| `CacheAsideStrategy`, `WriteThroughStrategy`, `WriteBackStrategy` | три стратегии кеша |
| `ApplicationServer` | HTTP-приложение (`GET/PUT /items/{key}`), профиль `manual` |
| `LoadGenerator` | генератор нагрузки |
| `BenchmarkRunner` | 9 прогонов (3 стратегии × 3 профиля) |

Метрики: throughput, средняя задержка, обращения к БД (read/write), hit rate, для Write-Back — число записей до flush.

## Условия прогона

| Параметр | Значение |
|----------|----------|
| Дата | 16.05.2026 |
| Среда | Docker Compose |
| Запросов на тест | 10 000 |
| Ключей в БД | 1 000 |
| Seed | 42 |

Запуск: `docker compose up --build benchmark`

## Таблица результатов

| Strategy | Profile | Requests | Throughput | Avg ms | DB reads | DB writes | Hit rate | Pending before flush |
|----------|---------|--------:|-----------:|-------:|---------:|----------:|---------:|---------------------:|
| CACHE_ASIDE | read-heavy | 10000 | 9718 | 0.10 | 2236 | 2000 | 72.1% | 0 |
| CACHE_ASIDE | balanced | 10000 | 7199 | 0.14 | 2736 | 4999 | 45.3% | 0 |
| CACHE_ASIDE | write-heavy | 10000 | 6761 | 0.15 | 1625 | 8012 | 18.3% | 0 |
| WRITE_THROUGH | read-heavy | 10000 | 15106 | 0.07 | 810 | 2000 | 89.9% | 0 |
| WRITE_THROUGH | balanced | 10000 | 9662 | 0.10 | 505 | 4999 | 89.9% | 0 |
| WRITE_THROUGH | write-heavy | 10000 | 6305 | 0.16 | 208 | 8012 | 89.5% | 0 |
| WRITE_BACK | read-heavy | 10000 | 13774 | 0.06 | 810 | 856 | 89.9% | 856 |
| WRITE_BACK | balanced | 10000 | 15015 | 0.05 | 505 | 989 | 89.9% | 989 |
| WRITE_BACK | write-heavy | 10000 | 14577 | 0.06 | 208 | 1000 | 89.5% | 1000 |

### Write-Back: накопление записей

В логах перед flush:

```
Write-Back pending writes before flush: 856   (read-heavy, 20% write)
Write-Back pending writes before flush: 989   (balanced)
Write-Back pending writes before flush: 1000  (write-heavy)
Write-Back pending writes after flush: 0
```

При write-heavy в БД ушло только **1000** записей при flush (вместо **8012** синхронных записей у Cache-Aside / Write-Through) — отложенная запись снижает нагрузку на БД во время теста.

## Выводы

### Для чтения (read-heavy, 80/20)

| Метрика | Лучший вариант |
|---------|----------------|
| Throughput | **Write-Through** (15 106 req/s) |
| Hit rate | Write-Through / Write-Back (~90%) |
| Обращения к БД (read) | Write-Through / Write-Back (810) vs Cache-Aside (2236) |

**Cache-Aside** даёт hit rate **72%** — после записей кеш сбрасывается, больше промахов. **Write-Through** и **Write-Back** держат кеш актуальным при записи.

### Для записи (write-heavy, 20/80)

| Метрика | Лучший вариант |
|---------|----------------|
| Throughput | **Write-Back** (14 577 req/s) |
| Записей в БД за тест | **Write-Back** (1000 при flush) vs Cache-Aside / Write-Through (8012) |
| Hit rate | Write-Through / Write-Back (~89%) vs Cache-Aside (18%) |

**Cache-Aside** при частой записи сильно теряет hit rate (**18%**), потому что каждая запись инвалидирует кеш. **Write-Back** минимизирует обращения к БД на запись.

### Для смешанной нагрузки (balanced, 50/50)

| Метрика | Лучший вариант |
|---------|----------------|
| Throughput | **Write-Back** (15 015 req/s) |
| Hit rate | Write-Through / Write-Back (~90%) |
| DB writes | Write-Back (989 при flush) vs 4999 у остальных |

**Write-Back** — лучший компромисс по скорости и нагрузке на БД, но данные в БД временно отстают от кеша (видно по pending writes).

Кратко: для чтения — Write-Through; для записи и смешанной нагрузки — Write-Back (если допустима отложенная запись в БД); Cache-Aside проще, но при частых записях падает hit rate.

## Структура папки

```
lab03-cache-comparison/
├── REPORT.md
├── pom.xml
├── init.sql
├── Dockerfile
├── docker-compose.yml
├── run-benchmark.sh
└── java/org/example/lab03/
    ├── CacheAsideStrategy.java
    ├── WriteThroughStrategy.java
    ├── WriteBackStrategy.java
    ├── LoadGenerator.java
    ├── BenchmarkRunner.java
    ├── ApplicationServer.java
    └── ...
```

## Как проверить

```bash
mvn -pl lab03-cache-comparison package
cd lab03-cache-comparison
./run-benchmark.sh
```

HTTP-приложение отдельно:

```bash
docker compose --profile manual up --build application
# GET http://localhost:8080/items/key-1
```

## Скриншоты

Скрин вывода `docker compose up --build benchmark` с таблицей в конце.
