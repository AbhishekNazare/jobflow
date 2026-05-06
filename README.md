# JobFlow

JobFlow is a small production-style async job processing system. It shows how a web UI can submit long-running work, return immediately, process the work in background workers, persist job history, and stream live progress back to the browser.

The project is intentionally compact, but it includes the core pieces used in larger job systems:

- A **Next.js** dashboard for creating jobs, watching progress, retrying failures, and requesting cancellation.
- A **Spring Boot API** that owns the REST API, job records, WebSocket endpoint, and Redis event subscription.
- A **Spring Boot worker** that consumes Redis Stream messages and executes jobs concurrently.
- **Redis Streams** for queueing job work.
- **Redis Pub/Sub** for live status and log events.
- **PostgreSQL** for durable job metadata and timeline events.
- **Docker Compose** for local infrastructure.

## What You Get

```text
jobflow/
  docker-compose.yml
  backend/jobflow/         Spring Boot API service
  worker/                  Spring Boot worker service
  frontend/                Next.js + Tailwind dashboard
  docs/flowcharts.md       Extra state and worker diagrams
```

## System Architecture

```mermaid
flowchart LR
  Browser[Browser Dashboard<br/>Next.js] -->|REST: create/list/detail/retry/cancel| API[Spring Boot API]
  Browser <-->|WebSocket /ws| WS[API WebSocket Handler]

  API -->|insert/update jobs<br/>append events| Postgres[(PostgreSQL)]
  API -->|XADD jobflow:jobs| Stream[(Redis Stream)]
  API -->|set cancel flag<br/>status/progress keys| Redis[(Redis)]

  Worker[Spring Boot Worker] -->|XREADGROUP| Stream
  Worker -->|update status/progress<br/>append events| Postgres
  Worker -->|read cancel flag<br/>set progress/status| Redis
  Worker -->|PUBLISH jobflow:events| PubSub[(Redis Pub/Sub)]

  PubSub -->|message listener| API
  API -->|broadcast JSON events| WS
```

The important design choice is separation of responsibilities. The API accepts work quickly and puts a job message on Redis Streams. Workers own slow execution. PostgreSQL keeps durable state. Redis provides fast queueing, cancellation flags, progress keys, and live event fan-out.

## User Flow

```mermaid
sequenceDiagram
  autonumber
  actor User
  participant UI as Next.js UI
  participant API as Spring Boot API
  participant DB as PostgreSQL
  participant Queue as Redis Stream
  participant Worker as Worker Service
  participant Redis as Redis Keys + Pub/Sub
  participant WS as WebSocket

  User->>UI: Submit a job
  UI->>API: POST /api/jobs
  API->>DB: Create job with status QUEUED
  API->>DB: Append QUEUED timeline event
  API->>Redis: Set job status/progress keys
  API->>Queue: XADD jobflow:jobs { jobId }
  API-->>UI: Return created job

  Worker->>Queue: XREADGROUP as consumer
  Worker->>Queue: ACK message after handoff
  Worker->>DB: Mark job RUNNING
  Worker->>Redis: Publish STATUS event
  Redis->>API: Deliver pub/sub event
  API->>WS: Broadcast event
  WS-->>UI: Update status and progress

  loop Job steps
    Worker->>Redis: Check job:{id}:cancel flag
    Worker->>Redis: Publish LOG event
    Worker->>DB: Update progress
    Worker->>Redis: Publish STATUS event
    WS-->>UI: Stream live update
  end

  Worker->>DB: Mark COMPLETED, FAILED, or CANCELED
  Worker->>Redis: Publish final STATUS event
  WS-->>UI: Show final state
```

## Job State Flow

```mermaid
stateDiagram-v2
  [*] --> QUEUED: job created
  QUEUED --> RUNNING: worker starts
  RUNNING --> COMPLETED: all steps finish
  RUNNING --> FAILED: step throws error
  RUNNING --> CANCELED: cancel flag observed
  FAILED --> QUEUED: retry endpoint
  COMPLETED --> [*]
  CANCELED --> [*]
```

## Component Responsibilities

| Component | Path | Responsibility |
| --- | --- | --- |
| Frontend | `frontend/` | Dashboard, job creation form, KPI counts, job table, detail view, live logs, retry/cancel buttons |
| API | `backend/jobflow/` | REST endpoints, WebSocket endpoint, CORS, Redis pub/sub listener, job persistence, queue publishing |
| Worker | `worker/` | Redis Stream consumer group, bounded thread pool, job step execution, cooperative cancellation, progress events |
| PostgreSQL | Docker service | Durable `jobs` and `job_events` tables via Spring Data JPA |
| Redis | Docker service | Stream queue, pub/sub event channel, progress/status keys, cancel flags |

## Data and Event Flow

```mermaid
flowchart TB
  Create[POST /api/jobs] --> Idem{Idempotency key exists?}
  Idem -->|yes| Existing[Return existing job]
  Idem -->|no| Persist[Save job as QUEUED]
  Persist --> Event[Save QUEUED event]
  Event --> Cache[Set Redis status/progress]
  Cache --> Enqueue[XADD Redis Stream]
  Enqueue --> Return[Return job response]

  Return --> WorkerPoll[Worker reads stream]
  WorkerPoll --> Guard{Already running/done/canceled?}
  Guard -->|yes| Ignore[Publish duplicate ignored log]
  Guard -->|no| Run[Mark RUNNING]
  Run --> Steps[Execute demo steps]
  Steps --> Cancel{Cancel flag set?}
  Cancel -->|yes| Canceled[Mark CANCELED]
  Cancel -->|no| Failure{simulateFailure?}
  Failure -->|yes| Failed[Mark FAILED]
  Failure -->|no| Done[Mark COMPLETED]

  Canceled --> Publish[Publish final event]
  Failed --> Publish
  Done --> Publish
```

## API Reference

Base URL: `http://localhost:8080`

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/health` | Health check |
| `POST` | `/api/jobs` | Create and enqueue a job |
| `GET` | `/api/jobs` | List jobs newest first |
| `GET` | `/api/jobs/{id}` | Fetch a job plus durable timeline events |
| `POST` | `/api/jobs/{id}/retry` | Requeue a failed job |
| `POST` | `/api/jobs/{id}/cancel` | Request cooperative cancellation |
| `WS` | `/ws` | Stream live job status and log JSON messages |

Create job request:

```json
{
  "type": "Monthly Report",
  "simulateFailure": false,
  "idempotencyKey": "optional-client-key"
}
```

WebSocket event shape:

```json
{
  "type": "STATUS",
  "jobId": "job-id",
  "status": "RUNNING",
  "progress": 60,
  "message": "Compute metrics (parallelizable in real systems)",
  "ts": "2026-05-06T12:00:00Z"
}
```

`type` can be `STATUS` or `LOG`.

## Running Locally

### Prerequisites

- Docker and Docker Compose
- Java 21, if running Spring services outside Docker
- Node.js 20, if running the frontend outside Docker

### Docker Compose

The intended one-command startup is:

```bash
docker compose up --build
```

Then open:

- UI: `http://localhost:3000`
- API health: `http://localhost:8080/api/health`

Worker replicas can be scaled:

```bash
docker compose up -d --scale worker=2
```

### Run Services Manually

Start PostgreSQL and Redis first, then run each app in a separate terminal.

API:

```bash
cd backend/jobflow
mvn spring-boot:run
```

Worker:

```bash
cd worker
mvn spring-boot:run
```

Frontend:

```bash
cd frontend
npm install
npm run dev
```

## Configuration

The services are configured through environment variables with sensible local defaults.

| Variable | Used By | Default / Compose Value |
| --- | --- | --- |
| `SPRING_DATASOURCE_URL` | API, worker | `jdbc:postgresql://postgres:5432/jobflow` |
| `SPRING_DATASOURCE_USERNAME` | API, worker | `jobflow` |
| `SPRING_DATASOURCE_PASSWORD` | API, worker | `jobflow` |
| `SPRING_DATA_REDIS_HOST` | API, worker | `redis` |
| `SPRING_DATA_REDIS_PORT` | API, worker | `6379` |
| `JOBFLOW_STREAM_KEY` | API, worker | `jobflow:jobs` |
| `JOBFLOW_EVENTS_CHANNEL` | API, worker | `jobflow:events` |
| `JOBFLOW_CONSUMER_GROUP` | API, worker | `jobflow` |
| `NEXT_PUBLIC_API_BASE` | frontend | `http://localhost:8080` |
| `NEXT_PUBLIC_WS_URL` | frontend | `ws://localhost:8080/ws` |

## Persistence Model

```mermaid
erDiagram
  jobs {
    string id PK
    string type
    string status
    int progress
    int retryCount
    boolean simulateFailure
    instant createdAt
    instant updatedAt
    string idempotencyKey UK
  }

  job_events {
    long id PK
    string jobId
    string eventType
    string message
    instant createdAt
  }

  jobs ||--o{ job_events : "has timeline"
```

`jobs` stores current state. `job_events` stores the durable timeline used by the job detail page. Live logs are delivered through Redis Pub/Sub and WebSockets; durable state is stored in PostgreSQL.

## Worker Execution

The worker creates a Redis consumer group, polls `jobflow:jobs`, and dispatches messages into a bounded `ThreadPoolTaskExecutor`. Each job runs through demo steps:

1. Load data
2. Compute metrics
3. Format output
4. Finalize

During execution the worker:

- Checks `job:{id}:cancel` before each step.
- Publishes `LOG` events for live detail-page logs.
- Updates PostgreSQL progress so the list view remains accurate.
- Stores Redis progress/status keys for fast state reads.
- Publishes `STATUS` events so connected browsers update immediately.

## Reliability Notes

- **Decoupling:** REST requests do not perform heavy work directly; they enqueue jobs and return.
- **Backpressure:** Redis Streams buffers work while worker concurrency stays bounded.
- **Horizontal scaling:** More worker containers can join the same Redis consumer group.
- **Idempotency:** `idempotencyKey` prevents duplicate job creation, and the worker skips jobs already running or terminal.
- **Retry:** Failed jobs can be reset to `QUEUED` and re-enqueued through the retry endpoint.
- **Cancellation:** Cancellation is cooperative. The API sets a Redis flag, and the worker observes it between steps.
- **Observability:** Job status, progress, durable timeline events, and live logs are visible from the UI.

## UI Flow

```mermaid
flowchart LR
  Home[Dashboard<br/>/]
  Home --> Create[Create Job Form]
  Create --> Table[Jobs Table + KPI Counts]
  Table --> Detail[Job Detail<br/>/jobs/:id]
  Detail --> Logs[Live Logs]
  Detail --> Timeline[Durable Timeline]
  Detail --> Retry[Retry Failed Job]
  Detail --> Cancel[Cancel Running Job]
```
