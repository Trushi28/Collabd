# CollabD – Real-Time Collaborative Editing Backend

CollabD is a production-ready backend core for real-time collaborative document editing. It demonstrates how to build the essential infrastructure for multi-user simultaneous editing, with a clean architecture that separates the CRDT (Conflict-free Replicated Data Type) logic from transport and persistence layers.

Built on Spring Boot and Java 25, CollabD lets you add WebFlux, WebSocket, or Redis transport layers on top without changing the core editing algorithms.

## What Problems Does It Solve?

When multiple users edit the same document simultaneously, you face two big challenges:

1. **Concurrent Edits**: How do you merge conflicting changes without explicit locking or consensus?
2. **Scale**: How do you distribute changes across multiple server instances without a single point of failure?

CollabD addresses both through:
- **Operation-Based CRDT**: Uses conflict-free replicated data types that converge automatically—no merge conflicts
- **Out-of-Order Delivery**: Operations can arrive in any order, and the document state is always consistent
- **Event Bus Abstraction**: Changes propagate across all connected clients and server instances
- **Async Snapshots**: Periodically persists document state without blocking live editing

## Key Features

- **CRDT-Driven Architecture**: Insert and delete operations automatically resolve conflicts mathematically
- **Distributed Session Management**: Each client maintains a replica clock; conflicts never occur
- **Pluggable Transport**: The core doesn't depend on WebFlux or Redis—add them later as needed
- **Snapshot Persistence**: Async background snapshots enable recovery without replaying all operations
- **Lightweight Core**: Focused on the hard problems (CRDTs), leaving deployment details to you

## Getting Started

### Prerequisites
- Java 25
- Maven 3.8+

### Run Tests
```bash
mvn clean test
```

### Build the Project
```bash
mvn clean compile
```

## Architecture

```
┌─────────────────────────────────┐
│   Collaborative Client (N)      │
└──────────────┬──────────────────┘
               │ Edit Operations
               v
        ┌──────────────┐
        │  Event Bus   │  (Cross-instance pub/sub)
        └──────────────┘
               │
       ┌───────┴────────┐
       v                v
  ┌─────────┐    ┌──────────────┐
  │ CRDT    │    │ Snapshot     │
  │ Document│    │ Persistence  │
  └─────────┘    └──────────────┘
```

## How It Works

1. **Client submits an edit**: "Insert 'hello' at position 5"
2. **CRDT assigns metadata**: Position is translated to a unique (replica, sequence) pair
3. **Operation queues**: Goes into the local MemTable
4. **Event broadcast**: Sent to all other replicas via the event bus
5. **Automatic convergence**: All replicas apply the operation and end up with identical documents

## Technology Stack

- **Java 25**
- **Spring Boot 4.0.3**
- **Spring WebFlux** (for reactive, non-blocking I/O)
- **Spring Data Redis** (optional reactive pub/sub)
- **Project Reactor** (async/await patterns)

## Project Structure

```
src/main/java/io/collabd/
├── crdt/               # CRDT algorithms
│   ├── CrdtDocument
│   ├── InsertOperation
│   ├── DeleteOperation
│   ├── ReplicaClock    # Distributed timestamp
│   └── CharacterId     # Unique position identifiers
├── transport/          # HTTP/WebSocket layer
│   ├── CollabController
│   ├── OperationRequest
│   └── ...
└── Main.java
```

## Next Steps

To extend CollabD for production:
1. **Add WebSocket transport** with Spring WebFlux
2. **Enable Redis pub/sub** for multi-node deployments  
3. **Implement snapshot recovery** with persistent storage (PostgreSQL, etc.)
4. **Add user authentication** and presence awareness

## Notes

- This project demonstrates the core algorithms without external runtime dependencies (offline-runnable)
- Spring WebFlux and Redis are configured in `pom.xml` but not required for understanding the CRDT logic
- The event bus is an abstraction—implement with Redis, Kafka, or an in-memory queue

## License

Educational and demonstration purposes.
