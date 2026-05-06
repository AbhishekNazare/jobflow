# Flowcharts

## Job state machine

```mermaid
stateDiagram-v2
  [*] --> QUEUED
  QUEUED --> RUNNING
  RUNNING --> COMPLETED
  RUNNING --> FAILED
  FAILED --> RETRYING
  RETRYING --> RUNNING
  RUNNING --> CANCELED
```

## Worker execution (parallel steps)

```mermaid
flowchart TB
  A[Job message received] --> B[Mark RUNNING + append event]
  B --> C[Execute step pipeline]
  C --> D[Step 1: Load data]
  D --> E[Step 2: Compute]
  E --> F[Step 3: Format output]
  F --> G[Update progress + publish event]
  G --> H{Canceled?}
  H -->|Yes| I[Mark CANCELED]
  H -->|No| J{Failure?}
  J -->|Yes| K[Mark FAILED + publish event]
  J -->|No| L[Mark COMPLETED + publish event]
```
