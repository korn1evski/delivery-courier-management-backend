# Delivery and Courier Management Simulator: backend

[![CI](https://github.com/korn1evski/delivery-courier-management-backend/actions/workflows/ci.yml/badge.svg)](https://github.com/korn1evski/delivery-courier-management-backend/actions/workflows/ci.yml)

*Simulator pentru gestionarea livrărilor și a curierilor*

University project for **Arhitectura sistemelor software (ASS)** and **Tehnici de proiectare a sistemelor software (TPSS)**.

- **Architectural pattern (ASS):** Microservices. Each service is internally organised in layers (API → application → domain ← infrastructure).
- **Design patterns (TPSS):** 12 GoF patterns: 3 creational, 4 structural, 5 behavioral.

The frontend lives in a separate repository: `delivery-courier-management-frontend`.

---

## Architecture

```mermaid
flowchart LR
    FE[Frontend<br/>React] -->|REST| GW[api-gateway<br/>:8080]
    GW --> SIM[simulation-service<br/>:8081]
    GW --> ORD[order-service<br/>:8082]
    GW --> STA[statistics-service<br/>:8083]
    SIM -->|sync REST<br/>create order / apply action| ORD
    ORD -->|OrderStatusChanged events| MQ[(RabbitMQ<br/>delivery.events)]
    MQ --> STA
    ORD --> ODB[(PostgreSQL<br/>orders)]
    STA --> SDB[(PostgreSQL<br/>statistics)]
```

| Service | Responsibility | Data |
|---|---|---|
| **api-gateway** | Single entry point for the frontend, routing and CORS | none |
| **simulation-service** | Scenario generation, virtual clock, courier movement, routing, dispatch strategies, run controls | In memory (runs are short-lived and change every tick) |
| **order-service** | Order types, pricing, lifecycle rules, cancellation, audit history | PostgreSQL `orders` |
| **statistics-service** | Event log, delivery/time/cost/workload metrics, strategy comparisons | PostgreSQL `statistics` |

### Why these boundaries

- **Dispatch and routing stay inside simulation-service.** They run hundreds of times per simulated minute. Over the network they would be slow, and asynchronous timing would make runs non-reproducible, which would break the main demo (same seed, same result).
- **simulation → order is synchronous REST.** The simulation waits for order-service to accept or reject each transition (HTTP 409 = rejected by the State pattern), so the order of events is fixed.
- **If order-service is down, the run pauses.** Calls have a 2 s connect and 5 s read timeout. A failed minute pauses only that run and writes the reason to its event log; no order is lost, and Resume continues once the service is back.
- **order → statistics is asynchronous (RabbitMQ).** Statistics are not on the critical path; if statistics-service is down, the simulation keeps working and events wait in the queue.
- **Database per service.** Services never read each other's tables.
- **Eventual consistency is made visible.** Every run reports `orderEventsSent`; statistics-service reports `eventsReceived`. A report is complete when the two match, and the frontend shows the progress until then.
- **Duplicate events are ignored.** RabbitMQ delivers at least once; an order reaches each status only once, so statistics-service skips an event whose (order, status) pair it has already recorded.
- **Live updates use Server-Sent Events.** The dashboard subscribes to a run and receives a snapshot after every virtual minute, instead of polling.

### Layers inside each service

```
api/             REST controllers and DTOs (presentation)
application/     use cases, facade, ports (interfaces) for persistence and other services
domain/          business rules and design patterns, plain Java with no Spring
infrastructure/  Spring config, JPA, RabbitMQ, REST clients (implements the ports)
```

The domain and application layers do not import Spring, which is why they can be unit-tested on their own.

---

## Design patterns (12)

| # | Category | Pattern | Where | Problem it solves |
|---|---|---|---|---|
| 1 | Creational | **Factory Method** | order-service `domain/factory/OrderCreator`, `OrderCreators`; products `FoodOrder`, `GroceryOrder`, `ParcelOrder` | Each order type has its own weight limit, insurance rule, time limit and base price; creation code needs no switch over types |
| 2 | Creational | **Builder** | simulation-service `domain/model/ScenarioBuilder` | A scenario has many optional settings plus a seeded generation step; avoids a 7-argument constructor |
| 3 | Creational | **Prototype** | simulation-service `domain/model/Scenario.copy()`, `Courier.copy()` | Every strategy run gets an independent deep copy of the same starting scenario, so only the strategy differs |
| 4 | Structural | **Adapter** | simulation-service `domain/routing/GridRoutingAdapter`, `MapApiRoutingAdapter` | Two calculators with incompatible APIs (blocks/arrays vs metres/lat-lng) are used through one `RoutingService` interface |
| 5 | Structural | **Decorator** | order-service `domain/pricing/*` | Express, insurance and heavy-item charges combine freely on top of the base price, with an itemised breakdown |
| 6 | Structural | **Facade** | simulation-service `application/SimulationFacade` | One entry point coordinates builder, prototype, routing, eligibility chain, strategy, gateway and commands |
| 7 | Structural | **Composite** | statistics-service `domain/report/ReportComponent`, `MetricLeaf`, `MetricGroup` | Reports are trees (comparison → run → cost → metric) rendered and exported uniformly |
| 8 | Behavioral | **Strategy** | simulation-service `domain/dispatch/*Strategy` | Courier-selection algorithms are swappable and compared on the same scenario |
| 9 | Behavioral | **State** | order-service `domain/state/*` | Valid actions depend on the order status (e.g. cancel only before pickup) without switch statements |
| 10 | Behavioral | **Observer** | order-service `domain/event/OrderEventPublisher` + listeners in `infrastructure/listeners` | Audit history, RabbitMQ forwarding and late-delivery warnings react to status changes independently |
| 11 | Behavioral | **Command** | simulation-service `domain/command/*` | Start / pause / resume / step / stop / speed are objects, executed uniformly and recorded in a command history |
| 12 | Behavioral | **Chain of Responsibility** | simulation-service `domain/dispatch/eligibility/*` | Availability → capacity → range checks filter couriers before the strategy chooses; rules can be added or reordered |

Each pattern class has a Javadoc comment with the problem and the solution, which can be reused in the written report.

### Following one order (demo script)

1. `ScenarioBuilder` generates order `O7` (Builder). Each run receives `scenario.copy()` (Prototype).
2. When the virtual clock reaches its creation minute, `SimulationRun` calls order-service; `FoodOrderCreator` builds a `FoodOrder` (Factory Method) and `PricingService` wraps the price in decorators (Decorator).
3. The eligibility chain removes busy couriers and vehicles that cannot carry the weight or cover the distance (Chain of Responsibility); the configured strategy picks one (Strategy). Distances come through `RoutingService` (Adapter).
4. order-service applies `ASSIGN`, `PICK_UP`, `START_TRANSIT`, `DELIVER` through the current state object (State). Cancelling after pickup returns HTTP 409.
5. Every transition is published to the listeners (Observer); one forwards it to RabbitMQ; statistics-service stores it and builds the report tree (Composite).
6. The UI's start/pause/step buttons are Command objects; everything is coordinated by `SimulationFacade` (Facade).

---

## Running

Requirements: **Docker** (with Docker Compose). For local development without Docker: Java 21 and Maven 3.9+.

```bash
docker compose up --build
```

- API gateway: http://localhost:8080
- RabbitMQ management UI: http://localhost:15672 (guest / guest)

### Run the unit tests

```bash
mvn test
```

### Run the end-to-end smoke test

With the services running (`docker compose up --build -d`):

```bash
./scripts/smoke-test.sh
```

GitHub Actions runs both on every push and pull request.

### Running services from an IDE

Start only the infrastructure, then run each `*Application` class:

```bash
docker compose up orders-db statistics-db rabbitmq
```

---

## API (through the gateway on :8080)

### simulation-service

| Method | Path | Description |
|---|---|---|
| POST | `/api/simulations` | Create a run. Body: `{ "orderCount": 20, "courierCount": 5, "durationMinutes": 240, "seed": 42, "strategy": "NEAREST", "routingMode": "GRID" }` (all optional) |
| GET | `/api/simulations` | List runs with live summaries |
| GET | `/api/simulations/{runId}` | Snapshot: grid, couriers, orders, metrics, event log, command history. Each assigned order includes its `dispatch` decision: what each eligibility rule kept and the strategy's score per courier |
| GET | `/api/simulations/{runId}/stream` | Live updates (Server-Sent Events): a `snapshot` event after every virtual minute and every command |
| POST | `/api/simulations/{runId}/commands` | `{ "type": "START" \| "PAUSE" \| "RESUME" \| "STEP" \| "STOP" \| "SPEED", "minutes": 5, "speed": 4 }` (speed: 1, 2, 4 or 8 virtual minutes per tick) |
| POST | `/api/simulations/{runId}/couriers` | Hire a courier during a run: `{ "vehicle": "CAR", "position": {"x": 10, "y": 4} }` |
| POST | `/api/simulations/{runId}/orders` | Place an order during a run: `{ "type": "FOOD", "weightKg": 2, "pickup": {"x": 3, "y": 4}, "dropoff": {"x": 10, "y": 12}, "express": true }`. order-service validates it (400 with the reason if invalid) |
| POST | `/api/simulations/{runId}/orders/{orderId}/cancel` | Cancel an order (order-service decides if allowed) |
| POST | `/api/simulations/comparisons` | `{ "config": { "orderCount": 20, "courierCount": 5, "seed": 42 }, "strategies": ["NEAREST", "LOWEST_COST", "LEAST_LOADED"] }` |

Strategies: `NEAREST`, `LOWEST_COST`, `LEAST_LOADED`. Routing modes: `GRID`, `MAP_API`.

### order-service

| Method | Path | Description |
|---|---|---|
| GET | `/api/orders?runId=...` | Orders of a run, with status, price and breakdown |
| GET | `/api/orders/{id}` | One order |
| GET | `/api/orders/{id}/history` | Status history (audit trail written by an Observer) |

### statistics-service

| Method | Path | Description |
|---|---|---|
| GET | `/api/statistics/comparisons/{comparisonId}` | Composite comparison report (JSON tree) |
| GET | `/api/statistics/comparisons/{comparisonId}/text` | Same report as indented text |
| GET | `/api/statistics/runs/{runId}` | Report for one run |
| GET | `/api/statistics/runs/{runId}/events` | Event log |
| GET | `/api/statistics/runs/{runId}/progress` | Number of events received for a run |
| GET | `/api/statistics/comparisons/{comparisonId}/progress` | Events received per run of a comparison |

### Example comparison (20 orders, 5 couriers, seed 42)

| Strategy | Delivered | Avg. delivery time | Courier cost | Deliveries per courier |
|---|---|---|---|---|
| Nearest | 20 | **16.9 min** | 1336.0 MDL | 2 / 5 / 5 / 3 / 5 |
| Lowest cost | 20 | 21.9 min | **1184.5 MDL** | 4 / 5 / 1 / 4 / 6 |
| Least loaded | 20 | 19.1 min | 1275.5 MDL | **4 / 4 / 5 / 3 / 4** |

Each strategy wins the metric it optimises, and the same seed always produces the same table.

---

## Simulation model

- Grid of 20 × 20 cells, 0.25 km per cell (a 5 km × 5 km city). Couriers move along streets (x first, then y).
- One tick = one virtual minute. Running simulations tick every 300 ms (`TICK_INTERVAL_MS`).
- Vehicles (simulated values):

| Vehicle | Speed | MDL/km | Fixed fee | Max weight | Max route |
|---|---|---|---|---|---|
| Bicycle | 15 km/h | 4 | 15 MDL | 8 kg | 8 km |
| Scooter | 25 km/h | 6 | 20 MDL | 20 kg | 15 km |
| Car | 35 km/h | 10 | 30 MDL | 50 kg | 100 km |

- Order types: food (≤ 5 kg, 45 min target, 45 MDL base), grocery (≤ 15 kg, 90 min, 55 MDL), parcel (≤ 30 kg, 240 min, 40 MDL, can be insured). Customer price adds 5 MDL/km plus optional charges.
