# Sistema de Reservas

A booking system for appointment-based professional services, built as six Spring Boot
microservices. Clients book time with professionals; the system takes payment, confirms
or rejects the booking, and notifies the client — all without any service calling another
by name.

This is a portfolio project. It was written to practise one thing in particular: keeping
business logic independent of the frameworks around it, and keeping services independent
of each other. The notes on **design decisions** and **known trade-offs** below are the
part worth reading.

---

## Architecture at a glance

```mermaid
flowchart TB
    client([Client])
    gw["api-gateway<br/>:8080"]

    client --> gw

    gw --> auth["auth-service<br/>:8081"]
    gw --> usr["usuarios-service<br/>:8082"]
    gw --> res["reservas-service<br/>:8083"]
    gw --> pag["pagos-service<br/>:8084"]
    gw --> notif["notificaciones-service<br/>:8085"]

    res -. "HTTP (OpenFeign)<br/>fetch professional + fee" .-> usr

    res -- publishes --> mq{{"RabbitMQ<br/>reservas.exchange"}}
    pag -- publishes --> mq
    mq -- consumes --> pag
    mq -- consumes --> res
    mq -- consumes --> notif

    auth --- authdb[(PostgreSQL)]
    usr --- usrdb[(PostgreSQL)]
    res --- resdb[(PostgreSQL)]
    pag --- pagdb[(PostgreSQL)]
    notif --- notifdb[(PostgreSQL)]
```

| Service | Port | Responsibility |
|---|---|---|
| `api-gateway` | 8080 | Single entry point. Routes by path and validates the JWT. |
| `auth-service` | 8081 | Registration, login, JWT issuing, roles. |
| `usuarios-service` | 8082 | Client and professional profiles, including the professional's fee. |
| `reservas-service` | 8083 | Bookings, overlap prevention, booking lifecycle. |
| `pagos-service` | 8084 | Charges a booking and records the outcome. Event-driven only. |
| `notificaciones-service` | 8085 | Builds and stores notifications from the events it observes. |

Every service owns its own PostgreSQL database. No service reads another's tables, and
no code is shared between services — not even the event classes.

---

## Hexagonal architecture

The four business services follow the same layout. Dependencies point inwards: the domain
knows nothing about Spring, JPA or RabbitMQ.

```
com.reservas.<service>
│
├── domain                 pure Java — no framework imports
│   ├── model              entities and value objects
│   ├── port
│   │   ├── in             what the application offers (use cases)
│   │   └── out            what the application needs (interfaces)
│   └── exception
│
├── application
│   └── service            business rules, implements the inbound ports
│
└── infrastructure
    ├── adapter
    │   ├── in             REST controllers, RabbitMQ listeners
    │   └── out            JPA, OpenFeign, RabbitMQ publishers, payment gateway
    └── config
```

A concrete example of what this buys: `PagoService` declares three outbound ports —
a repository, a payment gateway and an event publisher. It has no idea that the
repository talks to PostgreSQL, that the "payment gateway" is a simulator, or that
the events travel over RabbitMQ. Swapping the simulator for a real payment provider
means writing one new adapter class; the service itself does not change.

The same core is driven by two different inbound adapters: `notificaciones-service`
is entered both by a REST controller and by two RabbitMQ listeners, and the domain
cannot tell the difference.

---

## How the services communicate

Two styles, chosen per use case rather than by default.

### Synchronous — OpenFeign

`reservas-service` calls `usuarios-service` over HTTP to validate that the professional
exists and to read their fee. This has to be synchronous: the booking cannot be created
without knowing the price, and the client is waiting on the response.

The call carries the caller's JWT forward through a `RequestInterceptor`.

### Asynchronous — RabbitMQ, choreographed saga

Payment is a different matter. The client should not wait for it, and a booking must not
fail just because the payment service is down. So the flow is driven by events on a topic
exchange, with no orchestrator: each service reacts to facts and publishes its own.

```mermaid
sequenceDiagram
    participant C as Client
    participant R as reservas-service
    participant X as RabbitMQ
    participant P as pagos-service
    participant N as notificaciones-service

    C->>R: POST /api/v1/reservas
    R->>R: save booking as PENDIENTE
    R-->>X: ReservaCreada
    R-->>C: 201 Created (PENDIENTE)

    X->>P: ReservaCreada
    X->>N: ReservaCreada
    P->>P: charge, store the payment
    P-->>X: PagoAprobado / PagoRechazado

    X->>R: PagoAprobado / PagoRechazado
    X->>N: PagoAprobado / PagoRechazado
    R->>R: CONFIRMADA / RECHAZADA
```

Each consumer binds its **own queue** to the shared exchange using the **same routing
key**, so every interested service gets its own full copy of the message. Adding
`notificaciones-service` as a third subscriber required no change to `reservas-service`
or `pagos-service`, and no redeployment of either.

---

## Design decisions

These are the choices the project exists to demonstrate, with the reasoning behind each.

### Preventing double bookings

Two clients booking the same slot at the same instant is a real race. The conflict is over
a row that does not exist yet, so `SELECT ... FOR UPDATE` is useless here — there is nothing
to lock.

The solution is a **PostgreSQL advisory lock** keyed on the professional's id
(`pg_advisory_xact_lock`), taken before the overlap check and released when the transaction
ends. It behaves like a key locker: the key exists whether or not any booking does.

Behind it, as defence in depth, sits an **exclusion constraint** that makes overlapping
time ranges for the same professional impossible at the database level:

```sql
EXCLUDE USING gist (
    profesional_id WITH =,
    tsrange(fecha_hora_inicio, fecha_hora_fin) WITH &&
) WHERE (estado NOT IN ('CANCELADA', 'RECHAZADA'))
```

The code prevents the conflict; the database guarantees it. Verified under real
concurrency: five parallel requests for the same slot produce exactly one `201` and
four `400`.

### No rollback across services — compensating transactions

There is no transaction spanning two databases. When a payment is rejected, the booking
has already been committed, so it cannot be undone. Instead the saga writes a
**compensating transaction**: a new operation that corrects the effect of the previous
one, moving the booking to `RECHAZADA`.

Nothing is erased. A line is added underneath saying the previous one no longer holds.

`RECHAZADA` is a distinct state rather than a reuse of `CANCELADA` because the two mean
different things — one is the system's decision, the other the client's — while both free
the slot for someone else.

### Idempotency

RabbitMQ can deliver the same message more than once; that is how the protocol works, not
a fault. `PagoService` therefore checks whether a payment already exists for the booking
before charging anything, and returns the existing one if so. A unique constraint on
`reserva_id` backs this up at the database level.

For the same reason, the listeners never throw when they find nothing to do. An exception
makes RabbitMQ redeliver, which fails again.

### Thin events and local projections

`PagoAprobado` carries only the booking id. When `notificaciones-service` needs to know
which client to notify, it does not ask anyone: it looks up the relation in its own tables,
which it built earlier from the `ReservaCreada` event it saw pass by.

The alternative — fattening the payment events with the client id — would make
`pagos-service` responsible for data its consumers happen to want. The thin-event choice keeps consumers independent, and is why a
third subscriber could be added without touching anything.

### No shared code between services

Each service keeps its own copy of the event classes and its own routing-key constants.
The duplication is deliberate. A shared library would mean that a change to it forces a
recompile and redeployment of every service that imports it — which is a distributed
monolith, not a set of microservices.

The price is that field names have to match exactly across copies, with nothing to verify
it at compile time. Consumers use `@JsonIgnoreProperties(ignoreUnknown = true)` so a
producer can add fields without breaking anyone.

### The payment gateway is an adapter

`PasarelaPagoPort` says only "charge this amount and tell me whether it worked". The
current implementation approves about 80% of charges at random, and always rejects a
reserved amount (`666`) so the rejection path can be tested deliberately — the same idea
as a payment provider's test card numbers.

No external provider is integrated, and none is needed to demonstrate the boundary.

---

## Tech stack

- Java 21, Spring Boot 4.1.1, Spring Cloud 2025.1.2
- Spring Cloud Gateway (WebFlux) for routing
- Spring Security with OAuth2 Resource Server, HMAC-signed JWTs
- Spring Data JPA, Hibernate, PostgreSQL 18
- RabbitMQ 4 for events, OpenFeign for synchronous calls
- Docker Compose, Maven (six independent builds, no parent POM)

---

## Running it locally

### Prerequisites

Java 21, Docker and Docker Desktop running.

### 1. Environment variables

Each service reads its own `.env`, which is not committed. Copy the template in every
service that has one:

```bash
cp auth-service/.env.example auth-service/.env
# and the same for usuarios, reservas, notificaciones and api-gateway
```

Generate a signing key and use **the same value** in every service — a mismatch means
every token is rejected:

```bash
openssl rand -base64 48
```

### 2. Start the message broker

RabbitMQ is shared by all services and lives in the root compose file:

```bash
docker compose up -d
```

The management console is at <http://localhost:15672>.

Each service's own PostgreSQL container is started automatically by
`spring-boot-docker-compose` when the service boots.

### 3. Start the services

One terminal each, in this order — `pagos-service` before `reservas-service`, so that its
queue exists before the first event is published, and the gateway last:

```bash
cd auth-service          && ./mvnw spring-boot:run   # :8081
cd usuarios-service      && ./mvnw spring-boot:run   # :8082
cd pagos-service         && ./mvnw spring-boot:run   # :8084
cd notificaciones-service && ./mvnw spring-boot:run  # :8085
cd reservas-service      && ./mvnw spring-boot:run   # :8083
cd api-gateway           && ./mvnw spring-boot:run   # :8080
```

### 4. Try it

Everything goes through the gateway on port 8080.

```bash
# register and log in
curl -X POST http://localhost:8080/api/v1/auth/registro \
  -H 'Content-Type: application/json' \
  -d '{"email":"cliente@test.com","password":"clave123","nombre":"Cliente"}'
```

Then create a client profile, a professional profile with a fee, and a booking. A few
seconds later the booking will have moved from `PENDIENTE` to `CONFIRMADA` or `RECHAZADA`
on its own, and the client will have two notifications waiting.

---

## API

All paths are versioned under `/api/v1` and served through the gateway.

### auth-service

| Method | Path | Notes |
|---|---|---|
| `POST` | `/api/v1/auth/registro` | Public. Returns a token. |
| `POST` | `/api/v1/auth/login` | Public. Returns a token. |
| `POST` | `/api/v1/auth/admin/registrar` | Admin only. Creates a user with a given role. |

### usuarios-service

| Method | Path | Notes |
|---|---|---|
| `POST` | `/api/v1/clientes` | Creates the caller's client profile. |
| `GET` `PUT` | `/api/v1/clientes/me` | Read and update own profile. |
| `POST` | `/api/v1/profesionales` | Creates the caller's professional profile. |
| `GET` `PUT` | `/api/v1/profesionales/me` | Read and update own profile. |
| `GET` | `/api/v1/profesionales/{usuarioId}` | Used by `reservas-service`. |

### reservas-service

| Method | Path | Notes |
|---|---|---|
| `POST` | `/api/v1/reservas` | Creates a booking as `PENDIENTE`. |
| `GET` | `/api/v1/reservas/mis-reservas` | The caller's bookings. |
| `GET` | `/api/v1/reservas/mi-agenda` | The professional's schedule. |
| `GET` | `/api/v1/reservas/{id}` | Participants only. |
| `PATCH` | `/api/v1/reservas/{id}/confirmar` | |
| `PATCH` | `/api/v1/reservas/{id}/cancelar` | Frees the slot. |
| `PATCH` | `/api/v1/reservas/{id}/completar` | |

### notificaciones-service

| Method | Path | Notes |
|---|---|---|
| `GET` | `/api/v1/notificaciones/mis-notificaciones` | The caller's notification history. |

Error responses are consistent across services: `400` for invalid input, `401` without a
valid token, `403` for a resource that is not yours, `404` when it does not exist, `409`
when it conflicts with the current state, `503` when a dependency is unavailable.

---

## Author

**Juan Felipe González** — [github.com/JuanfeGonzalez22](https://github.com/JuanfeGonzalez22)

Software Engineering student, Institución Universitaria EAM, Armenia, Colombia.
