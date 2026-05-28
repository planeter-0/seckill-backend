# 高并发秒杀系统

一个用于展示 Java 后端高并发设计能力的秒杀系统。项目基于 Spring Boot、MySQL、Redis 和 RabbitMQ 实现，覆盖用户登录、商品管理、普通下单、秒杀活动、库存预热、Redis 原子预扣减、RabbitMQ 异步下单、消费幂等与一致性补偿等核心场景。

项目重点不只是“能下单”，而是围绕秒杀业务中最常见的几个问题进行设计：高并发读写、库存超卖、重复下单、数据库瞬时写入压力、MQ 消费幂等，以及 Redis 与 MySQL 库存一致性。

## 在线演示

| 入口 | 地址 |
| --- | --- |
| 接口测试页 | http://152.136.231.179/seckill-test/ |
| Knife4j 文档 | http://152.136.231.179/seckill/doc.html |
| 登录接口 | http://152.136.231.179/seckill/api/users/login |

演示账号：

```text
13800000001 / 123456
```

## 技术栈

| 类型 | 技术 |
| --- | --- |
| 后端框架 | Java 25, Spring Boot 3.5.6 |
| 数据访问 | MyBatis Plus, MySQL |
| 缓存与原子操作 | Redis, Lua |
| 异步削峰 | RabbitMQ |
| 认证 | JWT |
| 接口文档 | Knife4j / OpenAPI |
| 工程工具 | Maven, Lombok, JUnit5 |
| 压测验证 | Node.js pressure test script |

## 核心能力

- 用户登录：基于 JWT 实现登录认证，并通过 Redis 维护登录态。
- 商品管理：支持商品创建、商品列表查询和商品详情查询。
- 普通下单：使用事务、条件扣库存 SQL 和订单唯一约束保证基础下单一致性。
- 秒杀活动：支持活动创建、活动列表、活动详情、库存预热和秒杀下单。
- Redis 缓存：缓存热点商品详情和秒杀活动信息，降低数据库读压力。
- Lua 原子预扣减：在 Redis 中一次性完成库存校验、重复下单校验、库存扣减和用户购买记录写入。
- RabbitMQ 异步落库：将秒杀资格校验与订单创建解耦，削减数据库瞬时写入压力。
- 幂等与补偿：通过数据库唯一索引、消费者幂等校验和 Redis 补偿机制保障最终一致性。
- 压测脚本：提供本地并发压测脚本，输出吞吐量、延迟、订单落库数和库存一致性结果。

## 架构设计

```mermaid
flowchart LR
  A[Client] --> B[Spring Boot Controller]
  B --> C[JWT Auth Interceptor]
  C --> D[Redis Lua Check]
  D -->|库存充足且未重复下单| E[RabbitMQ Producer]
  E --> F[Seckill Order Queue]
  F --> G[RabbitMQ Consumer]
  G --> H[MySQL Transaction]
  H --> I[(Order / Stock)]
  D --> J[(Redis Stock / User Mark)]
  G -->|落库失败| K[Redis Compensation]
  K --> J
```

秒杀请求链路：

```text
1. 用户登录获取 JWT。
2. 创建秒杀活动，并将活动库存预热到 Redis。
3. 用户发起秒杀请求。
4. Redis Lua 脚本原子判断库存和重复下单，并完成库存预扣减。
5. 请求线程发送订单消息到 RabbitMQ 后快速返回。
6. MQ 消费者异步创建订单并扣减 MySQL 库存。
7. 如果落库失败，系统回补 Redis 库存和用户购买标记。
```

## 数据一致性设计

| 问题 | 解决方案 |
| --- | --- |
| 库存超卖 | Redis Lua 原子预扣减 + MySQL 条件扣库存 SQL |
| 重复下单 | Redis 用户购买标记 + 数据库唯一约束 |
| MQ 重复消费 | 消费者落库前进行订单幂等校验 |
| 数据库写入压力 | 秒杀资格判断前置到 Redis，请求通过 RabbitMQ 异步削峰 |
| Redis 与 MySQL 不一致 | 消费失败时回补 Redis 库存和用户购买标记 |

## 本地启动

### 1. 启动依赖服务

```bash
brew install mysql redis rabbitmq
brew services start mysql
brew services start redis
brew services start rabbitmq
```

RabbitMQ 管理控制台：

```text
http://localhost:15672
guest / guest
```

### 2. 初始化数据库

```bash
mysql -uroot < sql/01_init_seckill.sql
```

如果本地 root 用户有密码：

```bash
mysql -uroot -p < sql/01_init_seckill.sql
```

### 3. 启动应用

```bash
mvn spring-boot:run
```

默认服务地址：

```text
http://localhost:8080
```

可选环境变量：

```bash
export MYSQL_HOST=localhost
export MYSQL_PORT=3306
export MYSQL_DATABASE=seckill
export MYSQL_USERNAME=root
export MYSQL_PASSWORD=

export REDIS_HOST=localhost
export REDIS_PORT=6379
export REDIS_DATABASE=0

export RABBITMQ_HOST=localhost
export RABBITMQ_PORT=5672
export RABBITMQ_USERNAME=guest
export RABBITMQ_PASSWORD=guest
```

## 主要接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/users/login` | 用户登录 |
| GET | `/api/users/me` | 查询当前用户 |
| POST | `/api/products` | 创建商品 |
| GET | `/api/products` | 商品列表 |
| GET | `/api/products/{id}` | 商品详情 |
| POST | `/api/orders` | 普通下单 |
| GET | `/api/orders/my` | 我的订单 |
| POST | `/api/seckill/activities` | 创建秒杀活动 |
| GET | `/api/seckill/activities` | 秒杀活动列表 |
| GET | `/api/seckill/activities/{id}` | 秒杀活动详情 |
| POST | `/api/seckill/activities/{id}/preheat` | 秒杀库存预热 |
| POST | `/api/seckill/activities/{id}/orders` | 秒杀下单 |

## 测试与压测

运行单元测试：

```bash
mvn test
```

运行本地秒杀压测：

```bash
USER_COUNT=120 CONCURRENCY=30 node scripts/seckill-pressure-test.mjs
```

最近一次本地压测结果：

```text
请求数：120
并发数：30
成功排队：120
订单落库：120
失败请求：0
吞吐量：1532.06 req/s
平均延迟：18.73 ms
P95 延迟：46.67 ms
P99 延迟：62.39 ms
Redis 库存：0
MySQL 库存：0
```

压测说明见 [docs/pressure-test.md](docs/pressure-test.md)。

## 项目结构

```text
seckill-backend
├── docs
│   ├── pressure-test.md
│   └── setup-local.md
├── scripts
│   └── seckill-pressure-test.mjs
├── sql
│   └── 01_init_seckill.sql
└── src/main/java/com/dane/seckill
    ├── common
    ├── config
    ├── controller
    ├── dto
    ├── mapper
    ├── mq
    ├── service
    ├── utils
    └── vo
```

## 项目亮点

- 使用 Redis Lua 脚本把库存判断、重复下单判断和预扣减合并为一次原子操作，避免高并发下的竞态问题。
- 使用 RabbitMQ 将同步秒杀请求和数据库落库解耦，降低数据库瞬时写入压力。
- 通过 Redis 标记、数据库唯一索引、条件扣库存 SQL 和消费者幂等校验形成多层一致性保护。
- 提供可复现的本地压测脚本，用订单数、库存数、吞吐量和延迟验证秒杀链路是否正确。
