# CollabD

CollabD is a real-time collaborative editor backend core implemented as an offline-runnable Java project. In this workspace the Spring WebFlux and Redis artifacts from the brief are not cached, so the delivered project focuses on the backend primitives that matter most:

- operation-based CRDT editing with out-of-order delivery support
- cross-instance pub/sub through an event-bus abstraction
- asynchronous snapshot persistence
- session fan-out to connected collaborators

The project is structured so a WebFlux/WebSocket transport or Redis-backed bus can be added later without changing the CRDT or session logic.

## Run tests

```bash
mvn -o test
```
