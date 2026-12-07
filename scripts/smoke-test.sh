#!/usr/bin/env bash
# End-to-end check through the API gateway:
#  1. run a strategy comparison and wait until statistics-service has received every event
#     that simulation-service sent (they travel asynchronously through RabbitMQ);
#  2. check the comparison report;
#  3. start an interactive run and check that the live stream (Server-Sent Events) sends snapshots.
set -euo pipefail

GATEWAY="${GATEWAY:-http://localhost:8080}"

wait_for() {
  local name="$1" url="$2"
  echo "Waiting for $name..."
  for _ in $(seq 1 90); do
    if curl -fs "$url" > /dev/null; then
      echo "$name is up."
      return 0
    fi
    sleep 2
  done
  echo "$name did not start in time." >&2
  exit 1
}

json() {
  # Usage: echo "$JSON" | json 'python expression using d'
  python3 -c "import json,sys; d=json.load(sys.stdin); print($1)"
}

wait_for "api-gateway" "$GATEWAY/actuator/health"
wait_for "simulation-service" "http://localhost:8081/actuator/health"
wait_for "order-service" "http://localhost:8082/actuator/health"
wait_for "statistics-service" "http://localhost:8083/actuator/health"

echo "Running comparison (20 orders, 5 couriers, seed 42, three strategies)..."
RESPONSE=$(curl -fs -X POST "$GATEWAY/api/simulations/comparisons" \
  -H 'Content-Type: application/json' \
  -d '{"config": {"orderCount": 20, "courierCount": 5, "durationMinutes": 240, "seed": 42}}')
COMPARISON_ID=$(echo "$RESPONSE" | json 'd["comparisonId"]')
EXPECTED=$(echo "$RESPONSE" | json 'sum(r["orderEventsSent"] for r in d["runs"])')
echo "Comparison $COMPARISON_ID: simulation-service sent $EXPECTED order events."

echo "Waiting until statistics-service has received all of them..."
RECEIVED=0
for _ in $(seq 1 30); do
  PROGRESS=$(curl -fs "$GATEWAY/api/statistics/comparisons/$COMPARISON_ID/progress" || echo '[]')
  RECEIVED=$(echo "$PROGRESS" | json 'sum(r["eventsReceived"] for r in d)')
  echo "  received $RECEIVED / $EXPECTED"
  if [ "$RECEIVED" -eq "$EXPECTED" ]; then
    break
  fi
  sleep 2
done
if [ "$RECEIVED" -ne "$EXPECTED" ]; then
  echo "Statistics did not receive every event." >&2
  exit 1
fi

REPORT=$(curl -fs "$GATEWAY/api/statistics/comparisons/$COMPARISON_ID/text")
echo "$REPORT"
if [ "$(echo "$REPORT" | grep -c "Completed: 20")" -ne 3 ]; then
  echo "Expected 20 completed deliveries for each of the three strategies." >&2
  exit 1
fi

echo "Checking the live stream of an interactive run..."
RUN_ID=$(curl -fs -X POST "$GATEWAY/api/simulations" -H 'Content-Type: application/json' \
  -d '{"orderCount": 10, "courierCount": 3, "seed": 7}' | json 'd["id"]')
curl -fs -X POST "$GATEWAY/api/simulations/$RUN_ID/commands" -H 'Content-Type: application/json' \
  -d '{"type": "START"}' > /dev/null
SNAPSHOTS=$(timeout 3 curl -sN "$GATEWAY/api/simulations/$RUN_ID/stream" | grep -c "^event:snapshot" || true)
echo "  received $SNAPSHOTS snapshots in 3 seconds"
if [ "$SNAPSHOTS" -lt 3 ]; then
  echo "The live stream did not send enough snapshots." >&2
  exit 1
fi
curl -fs -X POST "$GATEWAY/api/simulations/$RUN_ID/commands" -H 'Content-Type: application/json' \
  -d '{"type": "STOP"}' > /dev/null

echo "Smoke test passed: comparison complete, statistics consistent, live stream working."
