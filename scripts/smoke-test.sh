#!/usr/bin/env bash
# End-to-end check through the API gateway:
# run a strategy comparison, then wait until statistics-service has received all events
# from order-service (via RabbitMQ) and produced the comparison report.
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

wait_for "api-gateway" "$GATEWAY/actuator/health"
wait_for "simulation-service" "http://localhost:8081/actuator/health"
wait_for "order-service" "http://localhost:8082/actuator/health"
wait_for "statistics-service" "http://localhost:8083/actuator/health"

echo "Running comparison (20 orders, 5 couriers, seed 42, three strategies)..."
RESPONSE=$(curl -fs -X POST "$GATEWAY/api/simulations/comparisons" \
  -H 'Content-Type: application/json' \
  -d '{"config": {"orderCount": 20, "courierCount": 5, "durationMinutes": 240, "seed": 42}}')
echo "$RESPONSE"

COMPARISON_ID=$(echo "$RESPONSE" | sed -n 's/.*"comparisonId":"\([^"]*\)".*/\1/p')
if [ -z "$COMPARISON_ID" ]; then
  echo "No comparisonId in the response." >&2
  exit 1
fi

echo "Waiting for statistics for comparison $COMPARISON_ID..."
for _ in $(seq 1 30); do
  REPORT=$(curl -fs "$GATEWAY/api/statistics/comparisons/$COMPARISON_ID/text" || true)
  COMPLETED=$(echo "$REPORT" | grep -c "Completed: 20" || true)
  if [ "$COMPLETED" -eq 3 ]; then
    echo "$REPORT"
    echo "Smoke test passed: all three strategies delivered 20 orders and the report is complete."
    exit 0
  fi
  sleep 2
done

echo "Statistics report did not complete in time. Last report:" >&2
echo "${REPORT:-<empty>}" >&2
exit 1
