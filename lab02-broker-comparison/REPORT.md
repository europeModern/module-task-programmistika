# Отчёт: лабораторная 2 — сравнение RabbitMQ и Redis

## Задание

Нужно сравнить `RabbitMQ` и `Redis` как брокеры сообщений в одинаковых условиях. Стенд из трёх частей:

- **producer** — отправляет сообщения;
- **broker** — очередь (`RabbitMQ` или `Redis`);
- **consumer** — читает и считает обработанные сообщения.

Обязательные эксперименты:

1. Базовое сравнение при одинаковой нагрузке.
2. Влияние размера сообщения: `128 B`, `1 KB`, `10 KB`, `100 KB`.
3. Влияние интенсивности: `1000`, `5000`, `10000` msg/sec.

Измеряются: throughput, средняя и p95 задержка, число обработанных и потерянных сообщений, ошибки, момент деградации single instance.

## Стек

| Компонент | Технология |
|-----------|------------|
| Язык | Java 17 |
| Сборка | Maven (модуль `lab02-broker-comparison`) |
| RabbitMQ | `amqp-client` 5.20 |
| Redis | `jedis` 5.1 (список + `BRPOP`) |
| Контейнеризация | Docker, Docker Compose |

Код лежит в папке `java/` (без `src/main/java`).

## Что сделано

### Единый формат сообщения (`BenchmarkMessage`)

Для обоих брокеров один и тот же бинарный формат: id, время отправки, payload нужного размера.

### Брокеры (`RabbitMqBroker`, `RedisBroker`)

- **RabbitMQ** — очередь `benchmark.queue`, публикация и чтение через AMQP.
- **Redis** — список `benchmark:queue`, `LPUSH` / `BRPOP`.

### Producer и Consumer

- **Producer** — шлёт сообщения с заданной скоростью и размером в течение заданного времени.
- **Consumer** — читает сообщения, считает задержку (от `sentAt` до получения), p95, backlog в конце.

### BenchmarkRunner

Автоматически прогоняет все три группы экспериментов для `RABBITMQ` и `REDIS`, выводит таблицу в консоль.

Деградация фиксируется, если есть ошибки, обработано меньше 90% отправленных, p95 > 1000 ms или backlog > 100.

### Docker

- `rabbitmq` и `redis` — single instance с одинаковыми лимитами CPU/RAM (1 CPU, 512 MB).
- `benchmark` — запускает полный набор тестов.
- `producer` и `consumer` — отдельные сервисы (профиль `manual`) для ручного прогона стенда.

## Структура папки

```
lab02-broker-comparison/
├── REPORT.md
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── run-benchmark.sh
└── java/org/example/lab02/
    ├── Main.java
    ├── BenchmarkRunner.java
    ├── Producer.java
    ├── Consumer.java
    ├── ProducerApp.java
    ├── ConsumerApp.java
    ├── RabbitMqBroker.java
    ├── RedisBroker.java
    └── ...
```

## Как запустить

Из корня репозитория:

```bash
mvn -pl lab02-broker-comparison package
```

Полный прогон в Docker:

```bash
cd lab02-broker-comparison
./run-benchmark.sh
```

или:

```bash
docker compose up --build benchmark
```

Ручной стенд (producer + consumer):

```bash
docker compose --profile manual up --build consumer producer
```

Переменные: `BROKER_TYPE` (`RABBITMQ` / `REDIS`), `MESSAGE_SIZE_BYTES`, `TARGET_RATE_PER_SEC`, `TEST_DURATION_SEC`.

## Условия прогона

| Параметр | Значение |
|----------|----------|
| Среда | Docker Compose (`rabbitmq:3.13`, `redis:7`, Java 17) |
| Длительность одного теста | 10 сек (`TEST_DURATION_SEC`) |
| Лимиты контейнеров | 1 CPU, 512 MB RAM (одинаково для всех сервисов) |
| Producers / consumers | 1 producer + 1 consumer на тест |
| Формат сообщения | одинаковый бинарный (`BenchmarkMessage`) |

Запуск: `docker compose up --build benchmark` (≈5 мин на полный прогон).

## Таблица результатов

| Experiment | Broker | Size (B) | Rate | Sent | Processed | Lost | Throughput | Avg ms | P95 ms | Backlog | Degraded |
|------------|--------|---------:|-----:|-----:|----------:|-----:|-----------:|-------:|-------:|--------:|----------|
| basic | RABBITMQ | 1024 | 5000 | 50000 | 50000 | 0 | 5000 | 133.6 | 418.7 | 0 | no |
| basic | REDIS | 1024 | 5000 | 50000 | 50000 | 0 | 5000 | 0.1 | 0.1 | 0 | no |
| message-size | RABBITMQ | 128 | 5000 | 50000 | 50000 | 0 | 5000 | 89.3 | 340.4 | 0 | no |
| message-size | REDIS | 128 | 5000 | 50000 | 50000 | 0 | 5000 | 0.1 | 0.1 | 0 | no |
| message-size | RABBITMQ | 1024 | 5000 | 50001 | 50001 | 0 | 5000 | 48.9 | 145.5 | 0 | no |
| message-size | REDIS | 1024 | 5000 | 50000 | 50000 | 0 | 5000 | 0.1 | 0.1 | 0 | no |
| message-size | RABBITMQ | 10240 | 5000 | 47148 | 47148 | 0 | 4490 | 1342.8 | 2180.9 | 0 | **yes** |
| message-size | REDIS | 10240 | 5000 | 49999 | 49999 | 0 | 5000 | 0.1 | 0.1 | 0 | no |
| message-size | RABBITMQ | 102400 | 5000 | 16647 | 14301 | 2346 | 1321 | 4991.1 | 8640.5 | 2346 | **yes** |
| message-size | REDIS | 102400 | 5000 | 49998 | 49998 | 0 | 5000 | 0.3 | 1.1 | 0 | no |
| flow-intensity | RABBITMQ | 1024 | 1000 | 10000 | 10000 | 0 | 1000 | 26.5 | 50.2 | 0 | no |
| flow-intensity | REDIS | 1024 | 1000 | 10000 | 10000 | 0 | 1000 | 0.1 | 0.1 | 0 | no |
| flow-intensity | RABBITMQ | 1024 | 5000 | 49987 | 49987 | 0 | 4994 | 205.2 | 576.2 | 0 | no |
| flow-intensity | REDIS | 1024 | 5000 | 50000 | 50000 | 0 | 5000 | 0.1 | 0.1 | 0 | no |
| flow-intensity | RABBITMQ | 1024 | 10000 | 100000 | 77580 | 22420 | 7758 | 3717.0 | 5681.2 | 22420 | **yes** |
| flow-intensity | REDIS | 1024 | 10000 | 100000 | 100000 | 0 | 10000 | 1.5 | 9.4 | 0 | no |

Ошибок публикации/чтения (`producerErrors`, `consumerErrors`) во всех прогонах: **0**.

## Выводы

### Пропускная способность

При базовом тесте (1 KB, 5000 msg/sec, 10 сек) оба брокера отправили и обработали по **50 000** сообщений без потерь. Фактический throughput — **5000 msg/sec** у обоих. По задержке Redis заметно быстрее (p95 **0.1 ms** против **418.7 ms** у RabbitMQ).

### Размер сообщения

- **Малые сообщения (128 B–1 KB):** оба брокера справились на 5000 msg/sec без деградации. Redis — с минимальной задержкой.
- **10 KB:** RabbitMQ начал деградировать (p95 **2181 ms**, throughput упал до **4490 msg/sec**). Redis — без деградации (**5000 msg/sec**).
- **100 KB:** RabbitMQ сильно деградировал — обработано только **14 301** из **16 647** отправленных, потеряно **2346**, backlog **2346**, p95 **8640 ms**. Redis обработал **49 998** сообщений без потерь.

**Итог:** с малыми сообщениями оба пригодны; на больших payload Redis в этом стенде работает стабильнее. RabbitMQ быстрее теряет производительность при росте размера.

### Интенсивность потока

| Скорость | RabbitMQ | Redis |
|----------|----------|-------|
| 1000 msg/sec | без деградации | без деградации |
| 5000 msg/sec | без деградации | без деградации |
| 10000 msg/sec | **деградация** — обработано 77 580 из 100 000, потеряно 22 420, p95 5681 ms | без деградации — 100 000 / 100 000 |

Точка деградации **single instance RabbitMQ** в нашем прогоне — между **5000** и **10000** msg/sec (при 1 KB). **Redis** на том же железе до **10000** msg/sec не показал деградации.

### Инструмент

Свой Java producer/consumer: один код для обоих брокеров, одинаковый формат сообщений.