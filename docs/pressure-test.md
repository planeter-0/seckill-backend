# Pressure Test

This document records the local pressure test method for the seckill flow.

## Scope

The script tests the optimized seckill path:

```text
HTTP request
-> JWT auth
-> Redis Lua stock and duplicate-order check
-> RabbitMQ order message
-> async consumer creates order and deducts database stock
```

## Prerequisites

Start local dependencies:

```bash
brew services start mysql
brew services start redis
brew services start rabbitmq
```

Start the application:

```bash
mvn spring-boot:run
```

## Run

Default run:

```bash
node scripts/seckill-pressure-test.mjs
```

Custom run:

```bash
USER_COUNT=300 CONCURRENCY=60 node scripts/seckill-pressure-test.mjs
```

The script will:

- Seed test users into `tb_user`.
- Log in as each test user.
- Create a fresh seckill activity.
- Preheat Redis stock.
- Send concurrent seckill requests with unique users.
- Wait for RabbitMQ consumers to write orders.
- Print request latency and consistency metrics.

## Latest Local Result

Environment:

- Machine: local macOS development machine
- JDK: 25
- Spring Boot: 3.5.6
- MySQL, Redis, RabbitMQ: Homebrew local services
- Logging: development SQL logging enabled

Result:

```json
{
  "activityId": 6,
  "users": 120,
  "concurrency": 30,
  "totalMs": 78.33,
  "requestsPerSecond": 1532.06,
  "successQueued": 120,
  "failed": 0,
  "orderCount": 120,
  "dbStock": 0,
  "redisStock": 0,
  "redisUsers": 120,
  "avgLatencyMs": 18.73,
  "p50LatencyMs": 12.03,
  "p95LatencyMs": 46.67,
  "p99LatencyMs": 62.39
}
```

## Notes

This is a local development pressure test, not a production benchmark. Results are useful for showing the optimization direction and verifying correctness under concurrent requests. For a cleaner benchmark, disable SQL logging, use a fixed dataset, run several rounds, and report median values.
