# Test plan – LibreTranslate v1.10.0 as a multi-tenant gateway (time box 40 min)

## 1. Scope and objective
Black-box HTTP tests for one critical enterprise gap, plus the architectural brief from the assignment (`input/QE_Take_Home_Assignment_one_page.pdf`). The quality question: does the gateway enforce its payload limits and reject bad input with a stable status and error schema, never a 500? Tests assert status and schema only, never translated text [pdf].

## 2. Deliverables map
| Deliverable | Produced in | File |
|---|---|---|
| D-1 test script (enterprise gap) | Phase 1 | `src/test/java/...`, `src/test/resources/schemas` |
| D-2 environment, prerequisites, run steps, init time | Phase 1 (config + readiness wait), Final | `README.md` |
| D-3 – D-6 brief (prod deployment, testability, CI/CD, 500s troubleshooting) | Final | `README.md` |
| D-7 execution proof | Phase 1 run log → Final | `drill/it1/run-log.md`, `README.md` |
| D-8 ≥3 incremental commits | it1 branch commits (scaffold, tests, review) + final MR | git |
| D-9 public AI chat link | **QE**, after the drill | link in the email |
| D-10 README (approach, run, results, defects) | Final | `README.md` |

## 3. Strategy
- Types: negative/boundary and contract tests (JSON schema for success and error bodies), plus a smoke test with a readiness wait. No exact-text oracles [pdf "not exact translated text"].
- Stack: the CLAUDE.md default (Java 21, RestAssured, TestNG, AssertJ, json-schema-validator). The client layer has no assertions, which keeps the script "decoupled".
- Oracles: `/spec` codes and the `error-response` schema; docs flag semantics. Undocumented statuses are recon assumptions (400 `{"error"}`), and a 500 is always a defect.
- Decisions:
  - **D1 System start-up**:
    - **(rec) outside the tests.** The QE restarts the container on 5001 with the limit flags:
      `docker rm -f libretranslate && docker run -d --name libretranslate -p 5001:5000 libretranslate/libretranslate:v1.10.0 --load-only en,es,fr,de --char-limit 200 --batch-limit 3`
    - The base URL and the configured limits come from system properties (`baseUrl`, `charLimit`, `batchLimit`). The smoke test waits for readiness and checks that `/frontend/settings.charLimit` matches the config, so a wrongly started server fails fast.
    - Alternative: Testcontainers. Rejected for time.
  - **D2 Test isolation**: stateless independent tests with generated payloads. No shared fixture beyond the read-only server config.
  - **D3 Poller / init time** [pdf "first successful translation request may take several minutes"]: an Awaitility readiness poll in `@BeforeSuite` until `POST /translate` returns 200. Interval 2 s, timeout 300 s from config. The cold start observed here was 21 s, but the cold-model case in the pdf is minutes.
  - **D4 Enterprise gap**:
    - **(rec) payload boundary validation**: char-limit N / N+1, batch-limit N / N+1, the char limit applied across a batch, empty and missing `q`, unknown or not-loaded language, bad `format`. It is deterministic, runs on one instance and has the highest risk for a gateway (abuse, cost, 500s).
    - Rate limits (429): need a dedicated instance and are timing-sensitive.
    - Invalid API keys: need a `--api-keys --req-limit 0` instance; valid keys aren't black-box creatable.
    - Rate limits and API keys go to the brief as risks and next steps.
  - **D5 Auth**: none on the test instance (keys are off).

## 4. Test areas
| Area | R | Risk | Complexity | Types | Prio |
|---|---|---|---|---|---|
| A1 Smoke, readiness, settings reflect limits | R-16, R-17, R-25 | M | L | contract | p1 |
| A2 Char-limit boundary (single + batch total) | R-21 | H | L | boundary, schema | p1 |
| A3 Batch-limit boundary | R-22, R-05 | H | L | boundary, schema | p1 |
| A4 Input validation (missing or empty q, bad language, bad format) | R-07, R-10, R-11, R-15 | H | L | negative, schema | p1 |
| A5 Success contract for translate | R-03–R-06 | M | L | schema | p1 |
| A6 Rate limit 429, invalid API key | R-23, R-24 | H | M (2nd instance) | negative | cut |
| A7 Detect, files, alternatives (F-1), glossary | R-08, R-09, R-12–R-14 | M/L | L | functional | out (time) |

## 5. Phases
| Phase | Areas | R | Est. cases | Est. time | Risk | Rationale |
|---|---|---|---|---|---|---|
| 1 – boundary & validation gateway tests | A1–A5 | R-03–R-07, R-10, R-11, R-15–R-17, R-21, R-22, R-25 | 8 | 17 min | H | The whole D-1 deliverable in one MR (done, PR #1) |
| 2 – auth, translation features, file integration, negative | A6 (keys only), A7 (detect, html, alternatives, files) | R-06, R-08, R-12–R-14, R-20, R-24 | 9 | 15 min | H | QE request at HG4. API keys are the multi-tenant control; translate_file → download is the only multi-step flow |

**Time budget:**
- Recon: 7 min (11:19–11:26).
- PDF revision + HG2: 3 min.
- Phase 1: 17 min, split as design + HG3 3, implement 10, review + HG4 4.
- Write-up slot: 12 min (four brief answers + proof).
- Total: 39 of 40 min.

**Cut list:**
- Cut first: A6 (already out), then A5, then the batch-total char case, then bad-format/language cases beyond one each.
- Never cut: the smoke test with readiness, char-limit N/N+1, batch-limit N/N+1, one missing-param case, defects with curl evidence, all brief answers, the execution proof.

## 6. Model and effort
**Opus 5.5 at medium effort** for the whole drill (the current session). Small deterministic cases and clear oracles; the brief needs reasoning, not more effort.

## 7. Entry / exit criteria
- Entry: the server was started with the flags in D1, and `/frontend/settings.charLimit` = 200.
- Exit: every approved case is automated, the run is green apart from `known-bug`/`open-question` tests, and HG4 is answered.

## 8. Defect handling
- Defects go to `drill/defects.md` as `DEF-NNN`, with curl + actual response and severity and priority set separately.
- A test that fails on a defect is tagged `known-bug`; one that fails on a spec gap is tagged `open-question`.
- Green build: `-DexcludedGroups=known-bug,open-question`.

## 9. Risks to the testing
| Risk | Mitigation |
|---|---|
| 40-min box, 10 already used | One phase, strict cut list, fixed write-up time |
| Server started without the flags | The smoke test asserts `charLimit` from settings matches config |
| Cold model load (minutes) | Readiness poll, 300 s timeout |
| `localhost:5000` hits macOS AirPlay | `127.0.0.1:5001` from config |
| Undocumented error codes | Assume 400; other 4xx tagged `open-question`; 500 → defect |

## 10. Out of scope and open questions
- Out of scope:
  - Rate limits and API keys (D4: brief + next steps).
  - Detect, files, alternatives, glossary, suggest, web UI and performance: no time.
  - Source code: black box (a local checkout exists but is not read).
- Open questions, with the recommended answer:
  - Q-1 Status for over-limit or invalid input → 400 `{"error"}`.
  - Q-2 Does `--char-limit` apply to the batch total or per item? → test the total. If it isn't enforced, the test is tagged `open-question`.
  - Q-3 Are limit flags in scope? → yes now (the pdf); char and batch limits are in phase 1, req-limit and keys are cut.
  - Q-4 Docs + `/spec` count as the spec (the README has no API content).
  - Q-5 D-9, the chat link → the QE exports and links it.

## Revisions
- 11:38 – Phase 2 added at the QE's request (HG4). D4 changes: invalid and missing API keys move from cut to Phase 2, on a 2nd instance:
  `docker run -d --name libretranslate-keys -p 5002:5000 libretranslate/libretranslate:v1.10.0 --load-only en,es --api-keys --req-limit 0`
  (config `keys.base.uri`, default `http://127.0.0.1:5002`). Valid-key tests stay out: creating a key needs `ltmanage` inside the container, which is not black box. Rate limit (429) stays cut.
  - Phase 2 cases:
    - AUTH-01 missing key → 403 + error schema
    - AUTH-02 invalid key → 403 + error schema
    - AUTH-03 settings report `apiKeys`/`keyRequired` true
    - TRN-01 /detect contract
    - TRN-02 html keeps tags and attributes
    - TRN-03 alternatives distinct and trimmed (F-1, Q-6)
    - INT-01 translate_file → download serves a translated file
    - NEG-01 unsupported file type / missing file → 400, unknown download → 404, malformed JSON / wrong type → 400, GET /translate → 405
  - Time: the 40 m box doesn't fit Phase 2 plus the 12 min write-up (11:38 now). Extending the box to 60 m moves write-up to 12:07.
- 11:28 – rebuilt from the assignment PDF supplied by the QE. The gap is now payload boundaries, limits are in scope, there are no exact-text oracles, and the brief (D-3 – D-7) is added to the write-up.
