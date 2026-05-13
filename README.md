# Task 3 — Microservices with Hazelcast Distributed Map

Branch: `micro_hazelcast`

## Architecture

```
Client
  │
  ▼ HTTP (REST)
facade-service :8000
  │                 \
  ▼ gRPC (random)    ▼ HTTP
logging-1 :9090   messages-service :8002
logging-2 :9091       (static stub)
logging-3 :9092
  │  │  │
  └──┴──┘
     │ Hazelcast Client
     ▼
Hazelcast Cluster
  hazelcast-1 :5701
  hazelcast-2 :5701
  hazelcast-3 :5701
  (Distributed Map "messages")

counter-service :8003
  │ JPA / JDBC
  ▼
PostgreSQL :5432
```

## What changed from Task 1

| Component        | Task 1                     | Task 3                                 |
|------------------|----------------------------|----------------------------------------|
| logging-service  | 1 instance, in-memory map  | 3 instances, Hazelcast Distributed Map |
| facade-service   | 1 gRPC stub                | Random selection across 3 stubs        |
| counter-service  | —                          | New service, PostgreSQL storage        |
| Infrastructure   | —                          | Hazelcast cluster + PostgreSQL         |

## Quick Start

```bash
# 1. Build all JARs
mvn clean package -DskipTests

# 2. Start everything
docker compose up --build -d

# 3. Wait ~30 seconds for startup, then test
./test-commands.sh
```

## POST 10 messages

```bash
for i in $(seq 1 10); do
  curl -s -X POST http://localhost:8000/messages \
    -H "Content-Type: application/json" \
    -d "{\"msg\":\"msg$i\"}" | jq .
done
```

## GET all messages

```bash
curl -s http://localhost:8000/messages | jq .
```

## Fault tolerance testing

```bash
# Stop one logging instance — POST/GET still work via the other two
docker stop logging-1

# Stop two logging instances — one instance remains, still works
docker stop logging-2

# Restart them
docker start logging-1 logging-2

# Stop one Hazelcast node — data survives on remaining nodes
docker stop hazelcast-1

# Stop two Hazelcast nodes — minimum cluster for data integrity reached
docker stop hazelcast-2
```

## Viewing per-instance logs

```bash
docker logs -f logging-1
docker logs -f logging-2
docker logs -f logging-3
```

## Performance testing

```bash
# Send 100 messages with timing
time for i in $(seq 1 100); do
  curl -s -X POST http://localhost:8000/messages \
    -H "Content-Type: application/json" \
    -d "{\"msg\":\"msg$i\"}" > /dev/null
done
```
