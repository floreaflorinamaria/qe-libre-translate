# LibreTranslate v1.10.0 – QE take-home (multi-tenant translation gateway)

## Overview
- Black-box HTTP API tests for LibreTranslate v1.10.0, run from Docker.
- The enterprise gap tested is **payload boundary validation**: char limit, batch limit and invalid input. Phase 2, at the QE's request, adds **API-key enforcement**, a file-translation integration flow and negative cases.
- Tests assert **status codes and JSON schemas only, never translated text**.
- The work ran in two risk-based phases, each with human gates, its own PR and an independent review.
- Result: 21 tests. 17 pass; 4 fail and are tagged (1 defect, 2 open questions).

## How this was built
- The tooling was Claude Code with a QE-drill flow. Each step was gated by the QE:
  1. recon (`drill/recon.md`)
  2. test plan, gate HG2 (`drill/test-plan.md`)
  3. test cases, gate HG3 (`drill/it*/test-cases.md`)
  4. implementation, run log and PR
  5. independent reviewer agent, gate HG4 (`drill/review.md`)
- QE decisions, logged in `drill/STATUS.md`:
  - The QE supplied the original assignment PDF before HG2, and the plan was rebuilt around it.
  - At HG2 the QE chose payload boundaries as the gap.
  - At HG4 for IT1 the QE had all 4 minor findings fixed (RV-1-01..04).
  - The QE then asked for a Phase 2 (auth, translations, integration, negative) with a 7-minute budget, so it was trimmed to 5 P1 cases.
- IT2 got no independent review (time box).

## Environment and how to run
Prerequisites: JDK 21, Docker Desktop. The default `java` on this machine is 1.8, so always set `JAVA_HOME`. Maven comes from the wrapper.

Start two instances. **A** carries the limits; **B** requires API keys:
```bash
docker run -d --name libretranslate -p 5001:5000 libretranslate/libretranslate:v1.10.0 --load-only en,es,fr,de --char-limit 200 --batch-limit 3
docker run -d --name libretranslate-keys -p 5002:5000 libretranslate/libretranslate:v1.10.0 --load-only en,es --api-keys --req-limit 0
```
- Host port 5000 is taken by macOS AirPlay Receiver, hence 5001 and 5002. Use `127.0.0.1`, not `localhost`.
- `--load-only` keeps the model download small.
- **Init time:** `@BeforeSuite` polls with Awaitility (every 2 s, up to 300 s) until a *real translation* returns 200, not just until the port is open. This covers the cold-model delay of several minutes. A local warm start took 21 s.

Run the tests:
```bash
JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw test                                              # full suite
JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw test -DexcludedGroups=known-bug,open-question     # green build
JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw test -Dgroups=it1                                 # one phase (it1 / it2), or p1
```
Config properties: `-Dbase.uri` (default `http://127.0.0.1:5001`), `-Dkeys.base.uri` (`http://127.0.0.1:5002`), `-Dchar.limit=200` and `-Dbatch.limit=3` (they must match the server flags; the smoke test checks `charLimit` via `/frontend/settings`), `-Dpoll.interval.ms`, `-Dpoll.timeout.s`.

### Run everything in Docker (no local JDK)
`docker-compose.yml` starts both LibreTranslate instances (limits and keys), waits for their health checks, then builds and runs the test container (`docker/tests.Dockerfile`, JDK 21 + Maven wrapper, dependencies cached in the image):
```bash
docker compose up --build --exit-code-from tests --abort-on-container-exit
```
- By default the container runs the green build (`-DexcludedGroups=known-bug,open-question`).
- To pass other Maven args, for example for the full suite or one phase:
  ```bash
  docker compose run --rm tests
  docker compose run --rm tests -Dgroups=it1 -Dtest.threads=2
  ```
  The base URIs come from `MAVEN_ARGS` in the compose file. The services talk over the compose network, with no host ports, so this does not clash with instances already running on 5001/5002.
- Surefire reports are written to `target/docker-reports/`.
- Clean up with `docker compose down`.
- Behind a corporate Maven mirror, the image build needs network access to Maven Central, or a `settings.xml` copied in.
- To test an instance that is already running on the host:
  ```bash
  docker build -f docker/tests.Dockerfile -t lt-tests .
  docker run --rm lt-tests -Dbase.uri=http://host.docker.internal:5001 -Dkeys.base.uri=http://host.docker.internal:5002
  ```

## Framework
- Java 21, RestAssured, TestNG, AssertJ, json-schema-validator, Awaitility.
- Layers:
  - `config` – system properties
  - `client` – one method per endpoint, no assertions
  - `data` – generated texts, batches and files of exact lengths
  - `util` – poller
  - tests and JSON schemas in `src/test`
- Schemas (`src/test/resources/schemas`) are the oracle. They cover the success, error (`{"error": string}`), settings, detect and file responses.
- Limits come from config, so the same suite runs against any configured instance.
- **Parallel execution** (TestNG through Surefire) is on by default: `parallel=methods`, 4 threads, and data-provider rows run in parallel too. Tune it with `-Dtest.threads=N`, or switch it off with `-Dtest.parallel=none -Dtest.threads=1`.
  - It is safe because the tests are stateless: clients hold no state, every text, batch and temp file is generated per call (`ThreadLocalRandom`, UUID names), RestAssured's static config is set once in `@BeforeSuite`, and no test depends on another.
  - Measured on the green build: 17 tests ran in 2.5 s in parallel and 2.9 s serially. The gain grows with real models and network latency.
  - Rate-limit tests, when added, must run in their own non-parallel group (`singleThreaded`), because they count requests per client.

## Results
Final run, 2026-12-10 11:49, `./mvnw test`:

| Phase | Tests | Pass | Known-bug | Open question |
|---|---|---|---|---|
| IT1 payload boundaries & validation (+ smoke) | 15 | 14 | 0 | 1 (LIM-03, Q-2) |
| IT2 API keys, files, negative | 6 | 3 | 1 (NEG-01, DEF-001) | 2 (AUTH-01/02, Q-7) |
| **Total** | **21** | **17** | **1** | **2** |

Details are in [drill/coverage.md](drill/coverage.md).

## Defects found
| Id | Title | Severity |
|---|---|---|
| [DEF-001](drill/defects.md) | `GET /download_file/<unknown>` returns 500 instead of 404 | Medium |

## Open questions (for PO / dev)
- **Q-2 – `--char-limit` is counted per batch item, not per request** (LIM-03).
  - 3 × 100 chars returns 200 under a 200-char limit, while one text of 201 chars gets 400.
  - One request can therefore carry `batchLimit × charLimit` characters, with no bound at all if `--batch-limit` is unset. For a multi-tenant gateway, that is a cost and abuse bypass.
- **Q-7 – a missing or invalid API key returns 429 `"Slowdown: 0 per 1 minute"`, not 401/403** (AUTH-01/02).
  - The refusal works.
  - Clients treat 429 as "retry later", and metrics can't tell auth failures from throttling.
- Assumptions used:
  - Undocumented error codes are 400 `{"error"}`, and a 5xx is always a defect.
  - "Limit N" means N is allowed.
  - Docs + `/spec` are the spec: the repo README has no API content.

## Execution proof
Full suite (`target/final-run.log`), with the 4 failures all tagged:
```
[ERROR] Tests run: 21, Failures: 4, Errors: 0, Skipped: 0
  ApiKeyTests.invalidApiKeyIsRefused       (open-question Q-7)
  ApiKeyTests.missingApiKeyIsRefused       (open-question Q-7)
  DetectAndFileTests.unknownDownloadReturns404  (known-bug DEF-001)
  PayloadLimitTests.batchOverCharLimitInTotalIsRejected (open-question Q-2)
```
Green build (`-DexcludedGroups=known-bug,open-question`, `target/final-green.log`):
```
[INFO] Running TestSuite
[INFO] Tests run: 17, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 2.656 s -- in TestSuite
[INFO] Tests run: 17, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

## Architectural brief

### Production deployment (Kubernetes, several replicas behind a load balancer)
Risks to investigate, with a safeguard for each:
- **Rate limits and API keys are per pod by default.**
  - Rate-limit storage defaults to `memory://` (`--req-limit-storage`, `--shared-storage`), and the API-key DB is a local SQLite file (`db/api_keys.db`).
  - With N replicas, a tenant gets N × its limit, and a key created on one pod is unknown to the others.
  - Safeguards: shared Redis for limits and storage, `--api-keys-remote` or a shared DB, and a test that sends requests through the load balancer and expects 429 at exactly limit+1.
- **Files are local to the pod that produced them.**
  - `translate_file` returns a URL on the producing pod. Downloads routed to another pod fail, and they fail with a **500** (DEF-001).
  - Safeguards: sticky sessions or shared object storage, and fix 404 vs 500.
- **Model initialisation.**
  - The first request can take minutes, and pods download models at start.
  - Safeguards: bake models into the image or a read-only PVC. Add a readiness probe that does a real translation, not just `/health`. Add a `startupProbe` with a long budget so pods aren't killed or put in rotation early.
- **Payload limits are not bounded per request** (Q-2).
  - Safeguards: always set `--char-limit` *and* `--batch-limit`, and add a request-body size limit at the ingress.
- **Resource contention.**
  - CTranslate2 is CPU- and memory-heavy, and threads × workers per pod can oversubscribe CPU.
  - Safeguards: CPU/memory requests = limits, tuned `--threads`, an HPA on CPU or latency, and load tests for p95 latency and OOM kills.
- **Auth semantics** (Q-7).
  - Auth failures appear as 429, so alerts and retry policies misfire.
  - Safeguard: tell auth refusals apart from throttling in the gateway.

### Testability – one application change
**Add a configuration and diagnostics endpoint** (or extend `/frontend/settings`) that reports every effective limit and its scope: `charLimit` (per item or per request), `batchLimit`, `reqLimit`, the storage backend, the loaded models with a "ready" flag, the version and the replica id.
- Tests could then assert they run against the intended config. Today only `charLimit` is exposed, so a server started without `--batch-limit` looks the same as one started with it.
- Tests could wait for real readiness instead of polling translations.
- Through the load balancer, tests could detect which replica answered, which makes multi-replica tests (shared rate limits, file routing) deterministic instead of statistical.

### CI/CD – removing the 5-minute model download
- Build a **test image with the models baked in**:
  - `FROM libretranslate/libretranslate:v1.10.0`
  - run the model install for exactly the languages the tests use, `--load-only en,es,fr,de`
  - push it as `…:v1.10.0-models-<hash>`
- Rebuild it only when the LibreTranslate version or the language list changes (nightly or on a version bump). PR builds pull the cached image.
- Alternatives: cache the models directory with the CI cache keyed on version + languages, or mount it as a volume.
- Then run it as a **service container**. The suite waits for readiness with the poller, which takes seconds when models are warm.
- Run the fast suite with `-DexcludedGroups=known-bug,open-question` on every PR, and the full multi-instance suite (limits, keys, rate limits) nightly.

### Production troubleshooting – intermittent 500s, CI green
Check first:
1. **Which endpoint and which pod**: 5xx rate by route and by replica in ingress/LB logs. If it's concentrated on `/download_file`, that is cross-pod file routing (DEF-001). If it's concentrated on one pod, that pod is unhealthy.
2. **Application logs and stack traces** for the 500s, correlated by request id. The API's generic 500 body hides the cause.
3. **Pod health**: OOMKilled or restarts, CPU throttling, and model-loading state after a restart (a cold pod in rotation).
4. **Request shape**: payload size, batch size and source=`auto` on failing requests. CI uses small, fixed payloads, while production sees unbounded batches (Q-2).
5. **Dependency and storage**: Redis or the shared DB for keys and limits, and the disk where translated files are written.

CI is green because it runs one warm replica with small inputs. The failures are in multi-replica routing, resource pressure and real payloads.

## Issues faced
- **Port 5000:** macOS AirPlay answered `Server: AirTunes` 403. Moved to host port 5001 and `127.0.0.1`.
- **Wrong image:** the first container was `:latest` without args. It was replaced with `v1.10.0 --load-only`.
- **Inputs:** the task file named the repo README as the spec, but it has no API content. The original PDF came in mid-flow, and the plan was rebuilt around it.
- **PR #1** was merged before the review fixes were pushed. Those commits were carried into PR #2.
- **API-key instance:** the second instance was started late. The first IT2 run failed fast with a clear message.

## Improvements / next steps
- **Rate limits (429)** on a dedicated instance, and through a 2-replica setup behind a proxy to prove limits are shared. Cut for time.
- **Valid API key path:** needs keys created via the API, or a seeded keys DB. Not black-box creatable today.
- **Deferred cases:**
  - html markup preservation
  - alternatives distinct and trimmed: during recon, `["Allô ","Allô"]` was observed
  - malformed JSON, wrong types, wrong method
  - multi-byte chars at the limit boundary
  - char limit on `/detect` and `/translate_file`
- **Framework:** Testcontainers to start both instances from the suite, Allure reporting, a GitHub Actions workflow with the baked-model image, and test sharding across CI jobs by group.
- An independent review of IT2.
- The public AI-chat link (assignment item 2) is provided by the candidate.
