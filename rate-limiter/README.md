# Distributed Rate Limiter (Redis + Token Bucket)

## Run Redis
docker compose up -d

## Run service
cd rate-limiter/rate-limiter-service
mvn spring-boot:run

## Test
curl "http://localhost:8085/api/ratelimit/check?clientId=ankit&api=offers&capacity=5&refillPerSecond=1"
