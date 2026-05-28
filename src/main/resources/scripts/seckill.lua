local stockKey = KEYS[1]
local userKey = KEYS[2]
local userId = ARGV[1]
local userKeyTtlSeconds = tonumber(ARGV[2])

local stock = tonumber(redis.call('get', stockKey))
if stock == nil then
    return 3
end

if stock <= 0 then
    return 1
end

if redis.call('sismember', userKey, userId) == 1 then
    return 2
end

redis.call('decr', stockKey)
redis.call('sadd', userKey, userId)
if userKeyTtlSeconds > 0 then
    redis.call('expire', userKey, userKeyTtlSeconds)
end

return 0

