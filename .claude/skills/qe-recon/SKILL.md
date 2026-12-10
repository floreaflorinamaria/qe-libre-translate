---
name: qe-recon
description: Reconnaissance of a testing problem - read the requirement, assignment or spec, inventory the system (endpoints, flows, states, data, special rules, environment), assign requirement ids, find contradictions, ambiguities, invalid examples and hidden state, probe the running system once if it is available, and write drill/recon.md plus the Project section of CLAUDE.md. Use at the start of the QE drill or when asked to analyse, review or break down a requirement before planning tests.
---

# QE recon

Turn the input into a structured, cited inventory that the test plan can be built on. Facts and assumptions stay apart.

## Inputs
- The input file (PDF, markdown, ticket text) and anything else in `input/` (app JAR, API docs, examples).
- `input/qe-notes.md`, if present: the QE's own first read (risky areas, what the task probes, priorities, suspicions, constraints). It is not a spec: cite its points as `[QE note]`, never as `[spec]`. Optional – without it recon works as usual.
- Black box (see `CLAUDE.md`): never read source code, unpack or decompile the artifact, or look inside the container. Ports and options come from the input, `--help`, the startup log, or the image metadata (`docker image inspect`: exposed ports, env).

Time: with a time box, recon takes about 10% of it (9 min of 90). Inventory and flag; deep analysis of one area belongs to the iteration that tests it.

## Step 0 – Environment preflight (2 minutes, before the detailed read)
Environment problems are the biggest time sink; find them first. Check and record under **Environment** (`ok` / `problem` + fix):
- Tool versions: `java -version`, `/usr/libexec/java_home -V`, Maven wrapper or `mvn -v`, `git`, `gh auth status`.
- JDK for the build: is JDK 21 (or the plan's version) installed; does the default `java` differ (then always set `JAVA_HOME`).
- Dependency resolution: does `~/.m2/settings.xml` use a mirror? Then, first thing, start the real download as a background Bash command (`run_in_background`) and go on reading while it runs: `JAVA_HOME=$(/usr/libexec/java_home -v 21) .claude/skills/qe-implement/starter/mvnw -q -f .claude/skills/qe-implement/starter/pom.xml dependency:go-offline` (fills `~/.m2` only, changes nothing in the repo). Record the result and duration under Environment; a failure is a blocker (VPN, mirror credentials, or work offline from the local repository).
- System under test: the runnable artifact exists (JAR, Docker image, `docker-compose.yml`, or a URL of a running instance); the host port is free (`lsof -i :<port>`); it starts and answers (done in Step 2).
  - JAR: which Java it needs.
  - Docker: Docker Desktop is running (`docker info`), `docker compose version`; the image is local or can be pulled (registry login?); its architecture vs the Mac (`uname -m`, `docker image inspect --format '{{.Architecture}}' <image>`) – an `amd64` image on Apple Silicon runs emulated: slower, may need `--platform linux/amd64`, so allow longer startup and poll timeouts.

**Blocker rule:** if nothing can be built, or the system under test doesn't start or doesn't answer, stop recon at once and show the QE: the error (startup output, `docker logs` / `docker compose logs`), what was tried, and the options (fix, workaround, continue without the system). Wait for their decision.

## Step 1 – Read and extract
Read the whole input. Then fill these sections, every line tagged `[spec §x "short quote"]`, `[observed]` or `[assumption: reason]`:

1. **Summary** – what the system does, in 3 lines.
2. **Deliverables** – table of everything the task asks to hand in (code, tests, README, explanations, "issues faced", improvements, answers to questions): id (`D-1` … or the task's own letters), what exactly, form (code / document / answer), source quote. Easy to miss: written questions at the end of the task, required file names or formats, "how to run" instructions.
3. **System inventory** – depends on the type:
   - API: endpoint table (method, path, request fields + types, response fields + types, status codes stated, auth required yes/no/unstated).
   - Auth (whenever any endpoint is protected or the spec mentions users, roles, login or keys): mechanism (bearer token from a login endpoint, basic, API key header, cookie), how to get credentials (seeded users or keys in the spec, a sign-up endpoint), roles and what each may do, what a user may see of other users' data, token lifetime and logout, the status codes stated for missing or wrong credentials. What the spec leaves out goes to Ambiguities.
   - UI/E2E: pages, flows, roles, key elements.
   - Async/stateful: states, transitions, triggers, terminal states.
   - Other: inputs, outputs, side effects.
4. **Requirements** – numbered `R-01 …`, one testable statement each (behaviour, rule, special case, constraint). Include special data/ids, limits, ordering, timing.
5. **Environment** – how to run the system, ports, versions, prerequisites, state that persists or resets.
6. **Findings**
   - Contradictions (two statements that cannot both be true; examples that disagree with the text, e.g. a JSON type or path that differs).
   - Ambiguities and silent areas (validation, errors, auth/ownership, limits, concurrency, idempotency, what happens for unknown ids).
   - Hidden state and test-order risks (global counters, special ids, shared data).
7. **Invalid and edge cases** – table: input/area, case, expected result, source (`[spec]` or `[assumption]`).
8. **Questions for the PO** – ranked by impact on testing, each with the assumption used until answered.
9. **Risks** – top 5, each with impact and likelihood (H/M/L) and the requirement ids involved.
10. **Testability notes** – what is hard to test (timing, non-determinism, setup cost) and what the framework needs because of it.
11. **QE notes check** (only with `input/qe-notes.md`) – table: QE note, verdict (`confirmed` / `contradicted` / `not verifiable yet`), evidence (`[spec …]` or `[observed]`, after Step 2). Fold confirmed risks and suspicions into sections 6 and 9 with their R ids; say plainly where the input or the system disagrees with a note.

## Step 2 – Probe (only if a runnable system is in `input/` or a URL is given)
- **The QE starts it.** From the input, give short start instructions – Docker Desktop (image, container port -> host port, env vars) and the terminal equivalent (`docker compose up -d`, `docker run -d -p …`, `java -jar …`) – and say what you need back: the base URL / host port, and credentials if any. Wait until the QE says it is running, then poll a known endpoint until it answers (up to about 60 s, longer for an emulated image). If it doesn't start or answer: blocker rule (Step 0), with `docker ps` and `docker logs <container>` to help find the cause.
- Auth: get credentials once the documented way (log in with the spec's test user, or sign up a unique one) and record the token's form and where it is in the response (field, header, cookie), without copying the token into the drill files. Use it for the valid calls below; calls without it belong to the iterations.
- Make one valid call per endpoint (or walk the main flow once) with `curl -i`. Record request, status, headers (content type, location) and body under **Observed**, and add `[observed]` findings where they contradict the spec (types, paths, codes, error format).
- Async or stateful flows: measure how long a state change takes (timestamps around the polling calls). The poller's interval and timeout in the framework config come from this, not from a guess.
- Persistence: restart it once (`docker restart <container>`, name from `docker ps`; for a JAR ask the QE) and fetch what the probe created. Record whether data survives a restart, judged through the API only – it decides whether tests can count on a clean state.
- No negative testing here – that belongs to the iterations. Leave the system running: the QE owns it and the tests use it.

## Step 3 – Write
- `drill/recon.md` with the sections above (plus **Observed**).
- Fill the `## Project` section of `CLAUDE.md`: system, how the QE starts and stops it (the instructions given, Docker Desktop and terminal), base URL, auth mechanism and where the test credentials come from (spec section or sign-up, never real secrets), inventory in short, special rules, black-box rule. Facts only, max 20 lines.
- Self-check: every requirement has a source tag; every quote exists in the input; nothing tagged `[spec]` is an inference.

## Report in chat
4 lines: environment status, number of requirements and deliverables, top 3 risks, top 3 questions; a 5th with QE notes: how many confirmed / contradicted / open, naming the contradicted ones. No gate – the flow continues to the test plan.
