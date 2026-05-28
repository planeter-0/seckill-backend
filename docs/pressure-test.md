# 压测报告

本文记录秒杀链路的本地压测方法、测试范围和最近一次压测结果，用于验证高并发请求下的吞吐、延迟、订单落库数以及 Redis/MySQL 库存一致性。

## 测试范围

压测脚本覆盖优化后的秒杀核心链路：

```text
HTTP 请求
-> JWT 登录鉴权
-> Redis Lua 库存校验与重复下单校验
-> RabbitMQ 秒杀订单消息
-> MQ 消费者异步创建订单并扣减数据库库存
```

## 前置条件

启动本地依赖服务：

```bash
brew services start mysql
brew services start redis
brew services start rabbitmq
```

启动后端应用：

```bash
mvn spring-boot:run
```

## 运行方式

使用默认参数运行：

```bash
node scripts/seckill-pressure-test.mjs
```

自定义用户数和并发数运行：

```bash
USER_COUNT=300 CONCURRENCY=60 node scripts/seckill-pressure-test.mjs
```

脚本会自动完成以下步骤：

- 向 `tb_user` 写入压测用户。
- 为每个压测用户调用登录接口并获取 JWT。
- 创建一场新的秒杀活动。
- 将秒杀库存预热到 Redis。
- 使用不同用户并发发送秒杀请求。
- 等待 RabbitMQ 消费者异步创建订单。
- 输出请求延迟、吞吐量、订单数量和库存一致性指标。

## 最近一次本地压测结果

测试环境：

- 机器：本地 macOS 开发环境
- JDK：25
- Spring Boot：3.5.6
- MySQL、Redis、RabbitMQ：Homebrew 本地服务
- 日志：开发环境 SQL 日志开启

结果数据：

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

## 结果说明

本次压测共模拟 120 个用户并发参与秒杀，所有请求均成功进入异步下单队列，最终生成 120 条订单。压测结束后 Redis 库存和 MySQL 库存均为 0，Redis 用户购买标记数量为 120，说明在本轮并发请求下没有出现超卖、少卖或重复下单问题。

吞吐量约为 1532.06 req/s，平均延迟约为 18.73 ms，P95 延迟约为 46.67 ms。该结果主要用于展示优化方向和验证链路正确性，不代表生产环境基准性能。

## 注意事项

这是本地开发环境压测，不是生产环境性能评测。为了获得更稳定的基准结果，可以关闭 SQL 日志，使用固定数据集，多轮运行后取中位数，并在独立服务器或容器环境中统一 MySQL、Redis、RabbitMQ 的资源配置。
