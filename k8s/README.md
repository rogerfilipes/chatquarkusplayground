# Running chats on Kubernetes

## The big idea: scale the stateless tiers, share the data stores

```
  browser --> chatservice (N pods)     <- scale these
              messagerouter (N pods)   <- and these
                        |
                        v
              Postgres (1) + Redis (1)   one shared store of each, not scaled
```

`chatservice` and `messagerouter` pods keep **no durable state** - messages, receipts,
and presence all live in the shared **Postgres** and **Redis**. That's what makes them
safe to scale: any pod can handle any request because the truth is in the shared stores.
Postgres and Redis stay at **one replica each** (they're the shared source of truth; you
don't scale them like this).

Three reasons scaling "just works" here (all already wired in the manifests):

1. **Unique node id per pod.** Each `chatservice` pod needs its own id (the router
   addresses events to `node:{id}`). We set `CHAT_NODE_ID` to the pod's name via the
   *Downward API*, so every pod is automatically unique - no manual numbering. Same trick
   gives each `messagerouter` pod a unique consumer id.
2. **Presence is TTL-based.** When a pod is removed, the Redis keys for its connections
   simply stop being renewed and expire; surviving pods purge them and recompute presence.
   So scaling **down** can't strand a user "stuck online."
3. **Routers are competing consumers.** Every `messagerouter` pod reads the same Redis
   stream group, so they share the load, and a removed pod's un-acked work is reclaimed by
   the others (`XAUTOCLAIM`). Scaling routers is safe in both directions.

No sticky sessions required: a browser's WebSocket pins to one pod for its lifetime, and
if the other party is on a different pod, `messagerouter` delivers across nodes.

---

## Prerequisites

- A local cluster. You already have **minikube** installed; **Docker Desktop's** built-in
  Kubernetes also works. Pick one.
- `kubectl` (installed).

---

## Step 1 - start a cluster

**minikube** (uses your Docker):
```shell
minikube start
```

**or Docker Desktop:** Settings -> Kubernetes -> *Enable Kubernetes* -> Apply.

Confirm `kubectl` is pointing at it:
```shell
kubectl get nodes        # should list one Ready node
```

## Step 2 - build the images

Reuse the same Dockerfiles the compose setup uses:
```shell
# from the repo root
docker build -t chats/chatservice:latest   ./chatservice
docker build -t chats/messagerouter:latest ./messagerouter
docker build -t chats/frontend:latest      ./frontend
```

## Step 3 - make the images visible to the cluster

The cluster runs its own image store, separate from your Docker. Load the images in:

**minikube:** pipe each image straight into minikube's own Docker daemon:
```shell
docker save chats/chatservice:latest   | (eval $(minikube docker-env) && docker load)
docker save chats/messagerouter:latest | (eval $(minikube docker-env) && docker load)
docker save chats/frontend:latest      | (eval $(minikube docker-env) && docker load)
```
> Why not `minikube image load`? On some minikube/Docker versions it fails on
> BuildKit-built images with `unable to calculate manifest: blob ... not found`.
> The `docker save | docker load` route above sidesteps that. (Alternatively, build
> the images *inside* minikube's daemon: `eval $(minikube docker-env)` first, then the
> `docker build` commands - but that only works if BuildKit is enabled there.)

**Docker Desktop Kubernetes:** it shares your Docker images already - nothing to do.
(The manifests use `imagePullPolicy: IfNotPresent`, so the cluster uses the local image
and never tries a registry.)

## Step 4 - deploy

```shell
kubectl apply -f k8s/00-namespace.yaml     # create the namespace first
kubectl apply -f k8s/                       # then everything else
```

Watch it come up (Ctrl-C to stop watching):
```shell
kubectl get pods -n chats -w
```
Wait until every pod is `Running` and `READY 1/1`. chatservice/messagerouter pods stay
"not ready" until Postgres and Redis are reachable - that's the readiness probe doing its job.

## Step 5 - open the app

**Docker Desktop:** the LoadBalancer Services are on localhost already:
- UI: http://localhost:8088
- chatservice API/WS: http://localhost:8080 (the UI's *Server* field defaults to this)
- RedisInsight (Redis GUI): http://localhost:5540

**minikube:** LoadBalancer Services need a tunnel. In a **separate terminal**, run and
leave open:
```shell
minikube tunnel
```
Then the same URLs (http://localhost:8088, :8080, :5540) work.

**Quick alternative - port-forward (no tunnel needed).** Pins each Service to a single pod
(so less useful for the scaling demo), but it's the fastest way in. Run each in its own
terminal (or append `&`) and leave it open:

```shell
kubectl port-forward -n chats svc/frontend 8088:8088       # UI
kubectl port-forward -n chats svc/chatservice 8080:8080    # API/WS
kubectl port-forward -n chats svc/redisinsight 5540:5540   # RedisInsight
kubectl port-forward -n chats svc/jaeger 16686:16686       # Jaeger traces
```

Sign in as one user in one browser tab, another user in a second tab, add each other as
friends, and chat - same as the compose demo, now served by the cluster.

**RedisInsight:** open it (http://localhost:5540), then add a database with
**Host = `redis`**, **Port = `6379`** (the in-cluster Service name) to browse the presence
keys and the `router:inbound` stream.

**Jaeger (traces):** open http://localhost:16686 (already forwarded by the block above, or
reachable via `minikube tunnel`), pick a service
(`chatservice` or `messagerouter`) and **Find Traces**. A real message/presence event
produces one distributed trace spanning both services:
`router.publish -> router.route -> node.deliver`. The apps send spans to `jaeger:4317`
(configured in `10-config.yaml` / `31-messagerouter.yaml`).

---

## Step 6 - scale the pods (the whole point)

**Manual scaling** - change the replica count live:
```shell
kubectl scale deployment/chatservice -n chats --replicas=5
kubectl get pods -n chats -w                 # watch 3 new pods appear
kubectl scale deployment/messagerouter -n chats --replicas=3
```
Scale back down the same way (`--replicas=2`). Chatting keeps working throughout; new
connections spread across the new pods, and removed pods' presence expires cleanly.

**Automatic scaling (HPA)** - let k8s decide based on CPU:
```shell
minikube addons enable metrics-server        # (Docker Desktop: install metrics-server, see 40-hpa.yaml)
kubectl apply -f k8s/40-hpa.yaml
kubectl get hpa -n chats -w                  # watch REPLICAS track CPU load
```
The HPA holds each tier near its target CPU, adding pods under load and removing them when
idle, between the min/max in `40-hpa.yaml`.

> Heads-up: once the HPA manages a Deployment it owns the replica count, so `kubectl scale`
> won't stick. For manual demos, `kubectl delete -f k8s/40-hpa.yaml` first.

Useful while poking around:
```shell
kubectl get pods -n chats -o wide            # which pods exist, on which node
kubectl logs -n chats deploy/chatservice -f  # tail one tier's logs
kubectl top pods -n chats                     # live CPU/memory (needs metrics-server)
```

---

## Teardown

```shell
kubectl delete namespace chats                # removes everything in one shot
# then, optionally:
minikube stop        # or: minikube delete   (to remove the cluster entirely)
```

---

## What's simplified vs. production

This is a demo. For real use you'd typically:
- Run Postgres via a managed service or operator (not a single pod), and use HA Redis.
- Put real secrets in a secret manager, not a plaintext `Secret`.
- Expose the app through a proper Ingress/Gateway with TLS (see `50-ingress.yaml` for a
  starting point) instead of `LoadBalancer` Services, and tighten CORS.
- Deploy a trace collector and flip `QUARKUS_OTEL_SDK_DISABLED=false` in `10-config.yaml`.
- Add PodDisruptionBudgets, resource tuning, and a graceful WebSocket drain on shutdown.
