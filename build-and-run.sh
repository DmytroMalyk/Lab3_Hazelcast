#!/usr/bin/env bash
# Build all JARs then start the full Docker Compose stack
set -e

echo "=== Building all services ==="
mvn clean package -DskipTests

echo ""
echo "=== Starting Docker Compose stack ==="
docker compose up --build -d

echo ""
echo "=== Waiting for services to start (30s) ==="
sleep 30

echo ""
echo "=== Stack is up! ==="
echo "facade-service:   http://localhost:8000/messages"
echo "logging-1 (HTTP): http://localhost:8001"
echo "logging-2 (HTTP): http://localhost:8011"
echo "logging-3 (HTTP): http://localhost:8021"
echo "counter-service:  http://localhost:8003/counter"
echo "messages-service: http://localhost:8002/messages"
echo ""
echo "To send 10 messages:"
echo '  for i in $(seq 1 10); do curl -s -X POST http://localhost:8000/messages -H "Content-Type: application/json" -d "{\"msg\":\"msg$i\"}" | jq .; done'
echo ""
echo "To read all messages:"
echo '  curl -s http://localhost:8000/messages | jq .'
