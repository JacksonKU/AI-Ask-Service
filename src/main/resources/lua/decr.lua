-- KEYS[1]=quotaKey  ARGV[1]=need(默认1)
local q = tonumber(redis.call('GET', KEYS[1]) or "0")
local need = tonumber(ARGV[1]) or 1
if q < need then return -1 end
redis.call('DECRBY', KEYS[1], need)
return q - need
