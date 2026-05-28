# 高并发秒杀系统

基于 Spring Boot、MySQL、Redis、RabbitMQ 实现的 Java 后端秒杀项目，覆盖用户登录、商品管理、普通下单、秒杀活动、Redis 原子扣库存、RabbitMQ 异步下单、压测验证等核心能力。

## 项目功能

- 用户登录：基于 JWT 实现登录认证，并使用 Redis 维护登录态。
- 商品模块：支持商品创建、商品列表查询、商品详情查询。
- 普通下单：支持普通商品下单，使用事务和条件扣库存 SQL 保证基础一致性。
- 秒杀活动：支持秒杀活动创建、活动详情查询、库存预热和秒杀下单。
- Redis 缓存：缓存热点商品详情和秒杀活动详情，降低数据库查询压力。
- Lua 原子扣减：使用 Redis Lua 脚本完成库存校验、重复下单校验、库存预扣减和用户购买记录写入。
- RabbitMQ 异步下单：将秒杀资格校验和订单落库解耦，削减高并发下数据库瞬时写入压力。
- 幂等与补偿：通过数据库唯一索引、MQ 消费幂等校验、Redis 补偿机制保障库存和订单一致性。
- 压测验证：提供本地压测脚本，模拟多用户并发秒杀请求并输出吞吐、延迟和一致性结果。

## 技术栈

- Java 25
- Spring Boot 3.5.6
- MyBatis Plus
- MySQL
- Redis
- RabbitMQ
- Maven
- Knife4j
- Lombok

## 核心架构

```text
客户端请求
-> Spring Boot Controller
-> JWT 登录拦截器
-> Redis Lua 秒杀资格判断
-> RabbitMQ 秒杀订单队列
-> MQ 消费者异步落库
-> MySQL 订单与库存持久化
```

## 秒杀流程

```text
1. 用户登录并获取 JWT。
2. 创建秒杀活动，并将活动库存预热到 Redis。
3. 用户发起秒杀请求。
4. Redis Lua 脚本原子判断库存、重复下单并预扣库存。
5. 请求线程发送订单消息到 RabbitMQ 后快速返回。
6. MQ 消费者异步创建订单并扣减数据库库存。
7. 如果落库失败，系统补偿 Redis 库存和用户购买标记。
```

## 本地启动

安装并启动依赖服务：

```bash
brew install mysql redis rabbitmq
brew services start mysql
brew services start redis
brew services start rabbitmq
```

初始化数据库：

```bash
mysql -uroot < sql/01_init_seckill.sql
```

运行测试：

```bash
mvn test
```

启动项目：

```bash
mvn spring-boot:run
```

RabbitMQ 管理控制台：

```text
http://localhost:15672
guest / guest
```

## 主要接口

```text
POST /api/users/login                 用户登录
GET  /api/users/me                    当前登录用户

POST /api/products                    创建商品
GET  /api/products                    商品列表
GET  /api/products/{id}               商品详情

POST /api/orders                      普通下单
GET  /api/orders/my                   我的订单

POST /api/seckill/activities          创建秒杀活动
GET  /api/seckill/activities          秒杀活动列表
GET  /api/seckill/activities/{id}     秒杀活动详情
POST /api/seckill/activities/{id}/preheat  秒杀库存预热
POST /api/seckill/activities/{id}/orders   秒杀下单
```

## 压测

运行压测脚本：

```bash
USER_COUNT=120 CONCURRENCY=30 node scripts/seckill-pressure-test.mjs
```

本地压测结果：

```text
请求数：120
并发数：30
成功排队：120
订单落库：120
失败请求：0
吞吐量：1532.06 req/s
平均延迟：18.73 ms
P95 延迟：46.67 ms
Redis 库存：0
MySQL 库存：0
```

更多压测细节见 [压测报告](docs/pressure-test.md)。

## 项目亮点

- 使用 Redis Lua 脚本实现秒杀资格校验和库存预扣减，保证高并发场景下库存判断的原子性。
- 引入 RabbitMQ 异步处理秒杀订单，削峰填谷，降低数据库瞬时写入压力。
- 结合数据库唯一索引、条件扣库存 SQL、MQ 消费幂等校验和 Redis 补偿机制，提升订单与库存一致性。
- 编写多用户并发压测脚本，验证秒杀接口吞吐、延迟、订单落库数和 Redis/MySQL 库存一致性。
