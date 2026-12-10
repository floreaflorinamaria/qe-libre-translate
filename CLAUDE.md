# QE drill – instructions for Claude

You pair with a senior QE on a testing problem given in `input/`. The work follows a fixed flow with human gates. Run it with `/qe-drill <input file>`; `/qe-drill` alone resumes from `drill/STATUS.md`.

## Flow
| Step | Skill / agent | Output | Gate |
|---|---|---|---|
| Recon | `qe-recon` | `drill/recon.md`, Project section below | none – continue to the plan |
| Plan | `qe-test-plan` | `drill/test-plan.md` (strategy, areas, phases, risk, complexity, model/effort) | **HG2** approve / revise |
| Per phase N (iteration N): | | | |
| Design | `qe-test-case-design` | `drill/itN/test-cases.md` | **HG3** approve / revise |
| Implement | `qe-implement` | tests, `drill/itN/run-log.md`, `drill/defects.md`, MR | none – HG3 approval covers commit, push and MR |
| Review | `qe-reviewer` agent (fresh context) | `drill/review.md` | **HG4** apply fixes / next iteration / stop |
| End | `qe-coverage` | `drill/coverage.md`, `README.md` (deliverables) | **Final** approve / revise |

Run with an optional time box: `/qe-drill input/<file> 90m`. Phases are sized to it, with a slot reserved for the final write-up.

- A gate is a question to the QE; stop and wait for the answer. Record every gate decision in `drill/STATUS.md`.
- The QE may edit any `drill/` file before answering a gate; re-read it after the answer.
- Approving at HG3 is the OK to commit, push and open the MR for that iteration; answering HG4 with *Next iteration* or *Stop here* is the OK to commit `drill/review.md` and `drill/STATUS.md` to it. Nothing else is committed without asking.
- Drill repos are on GitHub only: remote `origin`, base branch `main`, `gh` for pull requests ("MR" in these files means a GitHub pull request). This overrides any personal rule about GitLab remotes or `development` branches.
- Inside the flow, starting the system under test and running tests in `qe-recon` and `qe-implement` is expected; outside it, propose and wait.

## Evidence
- Every claim about the system cites its source: `[spec §x "short quote"]`, `[observed]` (request + response recorded in the drill file), or `[assumption: reason]`. The QE's own first read, `input/qe-notes.md` (optional), is cited as `[QE note]` – a hypothesis to check, never a spec.
- Requirements get ids `R-NN` in recon; test cases trace to them; tests carry the test case id.
- Treat the system under test as a black box. Never read its source code, even if it is in `input/`, unless the input says code review is in scope. Never unpack or decompile the artifact (`unzip`, `jar tf`, decompilers), never look inside its container (`docker exec`, `docker cp`, image layers), never read its database or files directly – only its public interface.

## Failures
- Classify every failure: environment, test bug, application bug, spec gap.
- Test bug: fix the test, note it in the run log. Application bug: keep the test and its expected result, tag it `known-bug`, log `DEF-NNN` in `drill/defects.md` with curl steps and the actual response. Spec gap: keep the test, tag it `open-question`, log the question in the run log – it is not a defect.
- Never change an expected result to make a test pass. Never weaken, skip or delete an assertion to go green.

## Default stack (the plan may choose another one if the input needs it)
Java 21, Maven wrapper, RestAssured, TestNG, Jackson, AssertJ, Awaitility, rest-assured json-schema-validator. Run Maven with `JAVA_HOME=$(/usr/libexec/java_home -v 21)`.

## Framework conventions
- Layers: `config` / `client` / `model` / `data` / `util` in main, tests and fixtures in test.
- API clients: one method per endpoint, return `Response`, no assertions, no test data.
- Assertions only in tests: status and headers with RestAssured matchers, bodies with AssertJ, soft assertions for several fields, evidence (body, history) in every message.
- Contracts with JSON schemas (`src/test/resources/schemas`), not only POJO mapping.
- Test data from factories with unique values; no hard-coded JSON in tests.
- Async: one reusable poller (Awaitility), interval and timeout from config. Never `Thread.sleep`.
- Config from system properties with defaults; nothing environment-specific in code.
- Tests independent and order-free; any shared fixture is documented in the plan.
- `@Test(groups = {"it<N>", "p1|p2|p3"}, description = "<TC id> – <behaviour>")`, plus `"known-bug"` for a test that fails on a logged defect (e.g. `groups = {"it2", "p1", "known-bug"}`) or `"open-question"` for one that fails on a spec gap; method names describe behaviour.
- Comments only for non-obvious logic.

## Project
<!-- Filled in by qe-recon. Facts only ([spec] / [observed]), max 20 lines. -->
- System: LibreTranslate v1.10.0, machine-translation HTTP API, black box (public HTTP API only; never read source, incl. a local LibreTranslate checkout).
- Start (QE): `docker run -d --name libretranslate -p 5001:5000 libretranslate/libretranslate:v1.10.0 --load-only en,es,fr,de` (Docker Desktop: same image, container 5000 -> host 5001, args `--load-only en,es,fr,de`). Stop: `docker rm -f libretranslate`. Ready in ~20 s.
- Base URL: `http://127.0.0.1:5001` – host port 5000 is taken by macOS AirPlay; use 127.0.0.1, not localhost.
- Auth: none by default (`api_key` optional, `apiKeys:false`, `keyRequired:false`).
- Endpoints: GET /languages, POST /translate (q string|array, source code|auto, target, format text|html, alternatives, glossary), POST /detect, POST /translate_file -> translatedFileUrl (GET /download_file/..), POST /suggest (disabled), GET /frontend/settings, GET /health, GET /spec (Swagger 2.0).
- Errors: `{"error": string}` with 400/403/429/500 per spec. Limits (char/batch/req) off by default – server flags only.
- Spec: repo README (no API content), docs.libretranslate.com (unversioned), /spec. Details in drill/recon.md.
