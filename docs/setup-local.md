# Local Setup

## 1. Install services

```bash
brew install mysql redis rabbitmq
brew services start mysql
brew services start redis
brew services start rabbitmq
```

RabbitMQ is required after the async seckill order flow is enabled.

## 2. Verify services

```bash
mysql --version
redis-server --version
redis-cli ping
rabbitmq-server --version
```

`redis-cli ping` should return `PONG`.

## 3. Initialize database

```bash
mysql -uroot < sql/01_init_seckill.sql
```

If your local root account has a password:

```bash
mysql -uroot -p < sql/01_init_seckill.sql
```

## 4. Optional environment variables

The app reads local dependencies from environment variables when provided.

```bash
export MYSQL_HOST=localhost
export MYSQL_PORT=3306
export MYSQL_DATABASE=seckill
export MYSQL_USERNAME=root
export MYSQL_PASSWORD=root

export REDIS_HOST=localhost
export REDIS_PORT=6379
export REDIS_DATABASE=0

export RABBITMQ_HOST=localhost
export RABBITMQ_PORT=5672
export RABBITMQ_USERNAME=guest
export RABBITMQ_PASSWORD=guest
```

## 5. Run the project

```bash
mvn spring-boot:run
```
