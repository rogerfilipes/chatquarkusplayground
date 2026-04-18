# chats

A minimal chat application with multiple nodes, made with Quarkus.

## Modules


| Module          | Type             | Purpose                                                                                         |
|-----------------|------------------|-------------------------------------------------------------------------------------------------|
| `frontend`      |  Vue 3 UI  | Chat UI served by nginx (port 8088).                                                            |
| `chatservice`   | Quarkus app      | WebSocket connections, manages contacts/presence and persists the messages.                     |
| `messagerouter` | Quarkus app      | Routes the messages between `chatservice` nodes, so a client in one node can reach another one. |

## Compiling

You need **Java 25** and a **Docker**  running. The `@QuarkusTest` suite starts Postgres + Redis with Testcontainers.

```shell
./mvnw clean install                 # compile + test all the modules
./mvnw -pl chatservice test          # test only one module
./mvnw -pl chatservice test -Dtest=PresenceServiceTest   # only one test class
```

## Running

Choose the setup that you need. They go from the minimum for host dev until the complete
containerized cluster, the native binaries, or Kubernetes. All of them share **one Postgres +
one Redis** (this is required for the cross-node presence and the persistence).

Ports in resume (the container/native stacks expose all of them, host dev only the ones you run):

| Service               | URL / port                     | Notes                                         |
|-----------------------|--------------------------------|-----------------------------------------------|
| frontend              | http://localhost:8088          | only containers/native                        |
| chatservice `node-1`  | http://localhost:8080          | REST + WebSocket + `/q/metrics`               |
| chatservice `node-2`  | http://localhost:8082          | the second node                               |
| messagerouter         | `:8081` (`router-2` `:8083`)   | `/q/metrics`                                  |
| Postgres              | `:5432`                        | shared store                                  |
| Redis                 | `:6379`                        | shared store                                  |
| RedisInsight          | http://localhost:5540          | Redis GUI (Host `redis`, Port `6379`)         |
| Jaeger                | http://localhost:16686         | distributed traces                            |
| Prometheus            | http://localhost:9090          | `/targets` shows which nodes are up           |
| Grafana               | http://localhost:3000          | anonymous admin; "Chat cluster overview" dash |

 RedisInsight does not connect to Redis by itself. Open http://localhost:5540, "Add Redis database".
copy paste the connection URL `redis://default@redis:6379`. 

### 1. Only infra - Postgres + Redis (host dev)

The minimum to run the apps in the host. Start only the two stores that are required:

```shell
docker compose up -d postgres redis
```

Then run the services in the host (`chatservice` -> 8080, `messagerouter` -> 8081):

```shell
./mvnw quarkus:dev -pl messagerouter
./mvnw quarkus:dev -pl chatservice
```

For the cross-node delivery (a client in one node that reaches a client in another node), start a
second `chatservice` with a different port + node id, that shares the same infra:

```shell
./mvnw quarkus:dev -pl chatservice -Dquarkus.http.port=8082 -Dchat.node.id=node-2
```

> The dev mode still exports the traces to Jaeger in `:4317`, so if it is not running you will see
> some harmless OTLP "connection refused" warnings. Ignore them, or add `jaeger` to the `up`
> command (or use the step 2).

### 2. Infra + observability - add Jaeger, Prometheus, Grafana (host dev)

The same host-dev workflow, but now with the complete observability stack in Docker, so you can
watch the traces and the dashboards while you develop. This starts Postgres, Redis, RedisInsight,
Jaeger, Prometheus and Grafana:

```shell
docker compose --profile monitoring up -d
```

Then run the apps in the host (like in the step 1). To permit Prometheus to scrape the **host-run**
apps, uncomment the `chat-host` job in `monitoring/prometheus/prometheus.yml` and reload it:
`docker restart chats-prometheus-1`. Open the **Grafana** in http://localhost:3000 (the dashboard
is auto-provisioned) and **Jaeger** in http://localhost:16686. One message or one presence change
appears like a single trace that spans `chatservice -> messagerouter -> chatservice`.

### 3. Everything in containers - the full cluster

Build the app images and run all together, a real **2-node + 2-router** cluster plus all the
observability, with only one command:

```shell
docker compose --profile apps --profile monitoring up -d --build
```

Prometheus discovers automatically every app container (`node-1`/`node-2`, `router-1`/`router-2`)
through the Docker API, by the `prometheus.scrape` label. Copy a node block and it is scraped
without any config change. Open the UI in http://localhost:8088 and Grafana in
http://localhost:3000. To tear down, use `docker compose --profile apps --profile monitoring down`.

### 4. Everything native

The same  stack, but now the apps are GraalVM **native images**. 

```shell
# 1. build the native binaries (~5-15 min each; the first run pulls the builder image)
./mvnw package -Dnative -Dquarkus.native.container-build=true -DskipTests -pl messagerouter
./mvnw package -Dnative -Dquarkus.native.container-build=true -DskipTests -pl chatservice

# 2. build the micro images (they only copy the runners inside) and start everything
docker compose -f docker-compose.native.yml up -d --build
```

The same URLs of the step 3. To tear down, use `docker compose -f docker-compose.native.yml down`.

The native stack maps the same host ports than the JVM one, so run one or the other, not the two.
The events and the JPQL projection DTOs are serialized reflectively, so they are registered for
native with `@RegisterForReflection` (see `event/NativeReflection.java` and the projection DTOs).

### 5. Kubernetes

The `k8s/` folder deploys the same stack in a local cluster (minikube or Docker Desktop), made to
demonstrate the **scaling of the app pods**. The complete walkthrough, including how to build/load
the images and the scaling demo, is in [`k8s/README.md`](k8s/README.md). The essential:

```shell
# build the images (and, in minikube, load them in the cluster, see k8s/README.md)
docker build -t chats/chatservice:latest   ./chatservice
docker build -t chats/messagerouter:latest ./messagerouter
docker build -t chats/frontend:latest      ./frontend

# deploy
kubectl apply -f k8s/00-namespace.yaml      # the namespace first
kubectl apply -f k8s/                        # then all the rest
kubectl get pods -n chats -w                 # wait until every pod is Running / READY 1/1

# reach the services with port-forward (run each one in its own terminal, leave it open)
kubectl port-forward -n chats svc/frontend     8088:8088    # UI
kubectl port-forward -n chats svc/chatservice  8080:8080    # API + WebSocket
kubectl port-forward -n chats svc/redisinsight 5540:5540    # Redis GUI
kubectl port-forward -n chats svc/jaeger       16686:16686  # traces

# scale live the stateless app tier
kubectl scale deployment/chatservice   -n chats --replicas=5
kubectl scale deployment/messagerouter -n chats --replicas=3
```

To tear down, use `kubectl delete namespace chats`.

> The k8s manifests do not bring Prometheus/Grafana. The app pods already expose `/q/metrics`,
> so the metrics there would use a `ServiceMonitor` or pod scrape annotations. The compose stacks
> (steps 2-4) are the metrics demo.

## Metrics (Prometheus + Grafana)

The two services expose Micrometer metrics in Prometheus format in **`/q/metrics`**
(`http://localhost:8080/q/metrics`, `:8081/q/metrics`). Every meter has the tag `node`
(`chat.node.id` / `router.consumer.id`), so Prometheus **sums the per-node series into cluster
totals**. There is no separate aggregator service, and except one `XLEN`/`XPENDING` per scrape for
the router backlog, there is no extra Redis load. The Grafana datasource and the "Chat cluster
overview" dashboard are provisioned automatically (steps 2-4 above).

Main metrics (all with the prefix `chat_`):

| Metric | Meaning |
| --- | --- |
| `chat_connections_active{node}` | live WebSocket connections in a node; `sum(...)` = the total of connections in all the cluster (a user with N tabs counts N) |
| `chat_commands_seconds_count{command,node}` | commands handled; `rate(...{command="SendMessage"})` = messages/sec that a node handled |
| `chat_messages_sent_total` / `chat_messages_refused_total` | messages accepted (sent) against refused |
| `chat_router_published_total{event,node}` | events that a node published to the router |
| `chat_router_processed_total` / `chat_router_malformed_total` | events that the message router processed |
| `chat_router_deliveries_total` | recipient fan-out deliveries that the router made |
| `chat_router_recipients_offline_total` | not delivered, the recipient had no live node (**offline**) |
| `chat_delivery_failures_total{event,node}` | not delivered, socket send error (**failure**) |
| `chat_router_stream_length` / `chat_router_stream_pending` | router `router:inbound` backlog / unacked entries |


REST (chatservice, port 8080):

| Method & path                                   | Purpose                                  |
|-------------------------------------------------|------------------------------------------|
| `POST /users` `{id, displayName}`               | register / upsert a user                 |
| `POST /users/{userId}/contacts` `{contactId}`   | add a friend, **reciprocal & idempotent** (the two become mutual friends) |
| `DELETE /users/{userId}/contacts/{contactId}`   | remove a friend, mutual, idempotent      |
| `GET /users/{userId}/contacts?search=`          | list / search contacts + presence        |
| `GET /presence/{userId}`                        | the `{visibleStatus}` of a user          |
| `POST /conversations` `{type, name, memberIds}` | create direct (idempotent) / group       |
| `GET /users/{userId}/conversations`             | list the conversations of a user         |
| `GET /conversations/{id}/messages`              | history + per-message receipt aggregates |

### WebSocket protocol - `ws://<node>/chat/{userId}`

Every frame is a typed JSON envelope `{"type": ..., ...}`; untyped/raw text is ignored.

Commands (client -> server):

| type            | payload                                | meaning                       |
|-----------------|----------------------------------------|-------------------------------|
| `message.send`  | `conversationId, content, clientMsgId` | send a text message           |
| `message.read`  | `conversationId, messageId`            | mark a received message like read |
| `typing`        | `conversationId, state`                | typing indicator (ephemeral)  |
| `sync`          | `after` (messageId cursor)             | put this device up to date since its cursor |
| `status.change` | `status` (online/away/busy/invisible)  | set my selected status        |

Events (server -> client):

| type                       | payload                                                  |
|----------------------------|----------------------------------------------------------|
| `message.new`              | `messageId, conversationId, senderId, content, sentAt`   |
| `message.ack`              | `clientMsgId, messageId, conversationId, sentAt` (sender)|
| `message.delivered`        | `messageId, conversationId, userId, deliveredAt`         |
| `message.read`             | `messageId, conversationId, userId, readAt`              |
| `typing`                   | `conversationId, userId, state`                          |
| `presence.snapshot`        | `self{...}, friends[{userId, visibleStatus}]` (on connect) |
| `friend.presence.changed`  | `userId, visibleStatus`                                  |
| `self.presence.changed`    | `userId, selectedStatus, visibleStatus`                  |
| `contact.added`            | `userId, displayName`, someone added you (now you are mutual friends) |
| `contact.removed`          | `userId`, someone removed you from the friends           |
| `error`                    | `error, clientMsgId` (rejected command)                  |

