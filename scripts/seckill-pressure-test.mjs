import { execFileSync } from "node:child_process";
import { performance } from "node:perf_hooks";

const config = {
  baseUrl: process.env.BASE_URL ?? "http://127.0.0.1:8080",
  mysqlUser: process.env.MYSQL_USERNAME ?? "root",
  mysqlPassword: process.env.MYSQL_PASSWORD ?? "",
  mysqlDatabase: process.env.MYSQL_DATABASE ?? "seckill",
  userCount: Number(process.env.USER_COUNT ?? 120),
  concurrency: Number(process.env.CONCURRENCY ?? 30),
  productId: Number(process.env.PRODUCT_ID ?? 1),
  password: process.env.PRESSURE_PASSWORD ?? "123456",
  phonePrefix: process.env.PHONE_PREFIX ?? "1398",
};

function mysqlArgs(sql) {
  const args = [`-u${config.mysqlUser}`];
  if (config.mysqlPassword) {
    args.push(`-p${config.mysqlPassword}`);
  }
  args.push("-D", config.mysqlDatabase, "-N", "-e", sql);
  return args;
}

function mysql(sql) {
  return execFileSync("mysql", mysqlArgs(sql), { encoding: "utf8" }).trim();
}

function redis(args) {
  return execFileSync("redis-cli", args, { encoding: "utf8" }).trim();
}

async function httpJson(path, options = {}) {
  const response = await fetch(`${config.baseUrl}${path}`, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...(options.headers ?? {}),
    },
  });
  const text = await response.text();
  try {
    return JSON.parse(text);
  } catch {
    throw new Error(`Invalid JSON response: ${text}`);
  }
}

function phoneAt(index) {
  return `${config.phonePrefix}${String(index).padStart(7, "0")}`;
}

function percentile(values, p) {
  const sorted = [...values].sort((a, b) => a - b);
  const index = Math.ceil((p / 100) * sorted.length) - 1;
  return sorted[Math.max(0, Math.min(index, sorted.length - 1))];
}

function toLocalDateTime(value) {
  const date = new Date(value);
  const pad = (number) => String(number).padStart(2, "0");
  return [
    date.getFullYear(),
    pad(date.getMonth() + 1),
    pad(date.getDate()),
  ].join("-")
    + "T"
    + [
      pad(date.getHours()),
      pad(date.getMinutes()),
      pad(date.getSeconds()),
    ].join(":");
}

async function runPool(items, concurrency, worker) {
  let cursor = 0;
  const results = [];
  const runners = Array.from({ length: concurrency }, async () => {
    while (cursor < items.length) {
      const current = items[cursor++];
      results[current.index] = await worker(current);
    }
  });
  await Promise.all(runners);
  return results;
}

function seedUsers() {
  const values = Array.from({ length: config.userCount }, (_, index) => {
    const phone = phoneAt(index + 1);
    return `('${phone}', '${config.password}', 'pressure_${index + 1}')`;
  }).join(",");

  mysql(`
    INSERT INTO tb_user (phone, password, nickname)
    VALUES ${values}
    ON DUPLICATE KEY UPDATE
      password = VALUES(password),
      nickname = VALUES(nickname)
  `);
}

async function loginUsers() {
  const users = Array.from({ length: config.userCount }, (_, index) => ({
    index,
    phone: phoneAt(index + 1),
  }));

  return runPool(users, config.concurrency, async (user) => {
    const result = await httpJson("/api/users/login", {
      method: "POST",
      body: JSON.stringify({ phone: user.phone, password: config.password }),
    });
    if (result.code !== 200) {
      throw new Error(`Login failed for ${user.phone}: ${JSON.stringify(result)}`);
    }
    return { phone: user.phone, token: result.data.token };
  });
}

async function createActivity(token) {
  const now = Date.now();
  const beginTime = toLocalDateTime(now - 60_000);
  const endTime = toLocalDateTime(now + 3_600_000);
  const result = await httpJson("/api/seckill/activities", {
    method: "POST",
    headers: { Authorization: `Bearer ${token}` },
    body: JSON.stringify({
      productId: config.productId,
      seckillPrice: 99.0,
      stock: config.userCount,
      beginTime,
      endTime,
      status: 1,
    }),
  });
  if (result.code !== 200) {
    throw new Error(`Create activity failed: ${JSON.stringify(result)}`);
  }
  return result.data;
}

async function preheatActivity(activityId, token) {
  const result = await httpJson(`/api/seckill/activities/${activityId}/preheat`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}` },
  });
  if (result.code !== 200) {
    throw new Error(`Preheat failed: ${JSON.stringify(result)}`);
  }
}

async function requestSeckill(activityId, users) {
  const requests = users.map((user, index) => ({ ...user, index }));
  const start = performance.now();
  const results = await runPool(requests, config.concurrency, async (user) => {
    const requestStart = performance.now();
    const result = await httpJson(`/api/seckill/activities/${activityId}/orders`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user.token}` },
    });
    return {
      code: result.code,
      message: result.message,
      latencyMs: performance.now() - requestStart,
    };
  });
  return { totalMs: performance.now() - start, results };
}

async function waitForOrders(activityId, expectedCount) {
  const deadline = Date.now() + 15_000;
  let count = 0;
  while (Date.now() < deadline) {
    count = Number(mysql(`SELECT COUNT(*) FROM tb_order WHERE activity_id = ${activityId}`));
    if (count >= expectedCount) {
      break;
    }
    await new Promise((resolve) => setTimeout(resolve, 200));
  }
  return count;
}

async function main() {
  console.log(`Preparing ${config.userCount} users...`);
  seedUsers();
  const users = await loginUsers();
  const activityId = await createActivity(users[0].token);
  await preheatActivity(activityId, users[0].token);

  console.log(`Running seckill pressure test. activityId=${activityId}, users=${config.userCount}, concurrency=${config.concurrency}`);
  const { totalMs, results } = await requestSeckill(activityId, users);
  const successQueued = results.filter((result) => result.code === 200).length;
  const failed = results.length - successQueued;
  const latencies = results.map((result) => result.latencyMs);
  const orderCount = await waitForOrders(activityId, successQueued);
  const dbStock = Number(mysql(`SELECT stock FROM tb_seckill_activity WHERE id = ${activityId}`));
  const redisStock = Number(redis(["get", `seckill:stock:${activityId}`]));
  const redisUsers = Number(redis(["scard", `seckill:users:${activityId}`]));

  const summary = {
    activityId,
    users: config.userCount,
    concurrency: config.concurrency,
    totalMs: Number(totalMs.toFixed(2)),
    requestsPerSecond: Number((results.length / (totalMs / 1000)).toFixed(2)),
    successQueued,
    failed,
    orderCount,
    dbStock,
    redisStock,
    redisUsers,
    avgLatencyMs: Number((latencies.reduce((sum, value) => sum + value, 0) / latencies.length).toFixed(2)),
    p50LatencyMs: Number(percentile(latencies, 50).toFixed(2)),
    p95LatencyMs: Number(percentile(latencies, 95).toFixed(2)),
    p99LatencyMs: Number(percentile(latencies, 99).toFixed(2)),
  };

  console.log(JSON.stringify(summary, null, 2));
}

main().catch((error) => {
  console.error(error);
  process.exit(1);
});
