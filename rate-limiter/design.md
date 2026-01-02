# Distributed Rate Limiter (Token Bucket) — Redis-backed

## Goal
Provide a low-latency, horizontally scalable rate limiter that works across multiple application instances.

## Why Token Bucket
- Allows bursts while enforcing average rate.
- Common in API gateways and high-throughput systems.

## Approach
- Store per-key token bucket state in Redis.
- Each request:
  1. Reads current token count and last refill timestamp.
  2. Refills tokens based on elapsed time.
  3. Consumes one token if available.
- Use a Redis Lua script to ensure atomicity (no race conditions).

## Key Concepts
- Key: `rl:{clientId}:{api}` (or userId/ip)
- State:
  - tokens (number)
  - lastRefillTs (epoch millis)

## Atomicity
Lua script ensures the read-refill-consume-write happens atomically.

## Failure Modes
- Redis down:
  - Fail-open (allow) for non-critical endpoints OR
  - Fail-closed (block) for sensitive endpoints
- Redis latency spike:
  - short timeouts + fallback
- Hot keys:
  - key partitioning strategy and local caching (optional)

## Observability
- Metrics: allowed/blocked, redis latency, error rate
- Logs: correlationId, clientId, decision
