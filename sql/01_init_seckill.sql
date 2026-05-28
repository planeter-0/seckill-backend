CREATE DATABASE IF NOT EXISTS seckill
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE seckill;

CREATE TABLE IF NOT EXISTS tb_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  phone VARCHAR(20) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  nickname VARCHAR(64) NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS tb_product (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(128) NOT NULL,
  title VARCHAR(255) NOT NULL,
  price DECIMAL(10, 2) NOT NULL,
  stock INT NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS tb_seckill_activity (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  product_id BIGINT NOT NULL,
  seckill_price DECIMAL(10, 2) NOT NULL,
  stock INT NOT NULL DEFAULT 0,
  begin_time DATETIME NOT NULL,
  end_time DATETIME NOT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_seckill_product FOREIGN KEY (product_id) REFERENCES tb_product(id)
);

CREATE TABLE IF NOT EXISTS tb_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  activity_id BIGINT NULL,
  order_no VARCHAR(64) NOT NULL UNIQUE,
  amount DECIMAL(10, 2) NOT NULL,
  status TINYINT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uk_user_activity UNIQUE (user_id, activity_id),
  CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES tb_user(id),
  CONSTRAINT fk_order_product FOREIGN KEY (product_id) REFERENCES tb_product(id),
  CONSTRAINT fk_order_activity FOREIGN KEY (activity_id) REFERENCES tb_seckill_activity(id)
);

INSERT INTO tb_user (phone, password, nickname)
VALUES ('13800000001', '123456', 'demo_user')
ON DUPLICATE KEY UPDATE
  password = VALUES(password),
  nickname = VALUES(nickname);


INSERT INTO tb_product (name, title, price, stock, status)
SELECT 'Mechanical Keyboard', '87-key hot-swappable keyboard', 299.00, 100, 1
WHERE NOT EXISTS (
  SELECT 1 FROM tb_product WHERE name = 'Mechanical Keyboard' AND title = '87-key hot-swappable keyboard'
);

INSERT INTO tb_product (name, title, price, stock, status)
SELECT 'Gaming Mouse', 'Lightweight wired gaming mouse', 149.00, 80, 1
WHERE NOT EXISTS (
  SELECT 1 FROM tb_product WHERE name = 'Gaming Mouse' AND title = 'Lightweight wired gaming mouse'
);

INSERT INTO tb_seckill_activity (product_id, seckill_price, stock, begin_time, end_time, status)
SELECT 1, 199.00, 20, DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_ADD(NOW(), INTERVAL 30 DAY), 1
WHERE NOT EXISTS (
  SELECT 1 FROM tb_seckill_activity
  WHERE product_id = 1
    AND seckill_price = 199.00
);

UPDATE tb_seckill_activity
SET begin_time = DATE_SUB(NOW(), INTERVAL 1 HOUR),
    end_time = DATE_ADD(NOW(), INTERVAL 30 DAY),
    status = 1
WHERE product_id = 1
  AND seckill_price = 199.00;
