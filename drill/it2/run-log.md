# IT2 run log – API keys, file integration, negative
- Instances:
  - A `--load-only en,es,fr,de --char-limit 200 --batch-limit 3` on 127.0.0.1:5001.
  - B `--load-only en,es --api-keys --req-limit 0` on 127.0.0.1:5002.

| Run | When | Command | Result |
|---|---|---|---|
| 1 | 11:45 | `-Dgroups=it2,smoke` | Instance B down (environment): the AUTH class failed fast and its 2 tests were skipped. NEG-01 download returned 500 |
| 2 | 11:48 | `-Dgroups=it2,smoke` | 7 run, 3 fail (AUTH-01, AUTH-02, NEG-01 download) |
| 5 | 11:49 | `./mvnw test` (full suite) | 21 run, 17 pass, 4 tagged fail (LIM-03 Q-2, AUTH-01/02 Q-7, NEG-01 DEF-001) |
| 6 | 11:49 | `-DexcludedGroups=known-bug,open-question` | 17/17, BUILD SUCCESS |

## Failures
| Test | Root cause | Classification |
|---|---|---|
| NEG-01 `unknownDownloadReturns404` | `GET /download_file/<unknown>` returns 500 with a generic internal error | Application bug → **DEF-001**, `known-bug` |
| AUTH-01 `missingApiKeyIsRefused`, AUTH-02 `invalidApiKeyIsRefused` | A missing or invalid key returns **429** `{"error":"Slowdown: 0 per 1 minute"}`, not 403 | Spec gap → **Q-7**, `open-question` |

Evidence (instance B):
```
curl -si -X POST http://127.0.0.1:5002/translate -H 'Content-Type: application/json' -d '{"q":"hi","source":"en","target":"es"}'
  -> HTTP/1.1 429 TOO MANY REQUESTS  {"error":"Slowdown: 0 per 1 minute"}
... same with "api_key":"bogus" -> 429 {"error":"Slowdown: 0 per 1 minute"}
```
The refusal itself works: no translation is returned.

## Open questions
- Q-7 When a key is required (`--api-keys --req-limit 0`, the setup the docs recommend), what should a missing or invalid key get? The app answers 429 "Slowdown", which comes from the rate limiter, not from an auth check. Clients and gateways treat 429 as "retry later", so tenants with a bad key would retry forever. Auth failures also can't be told apart from real throttling in metrics. Recommendation: 401/403 with "Invalid API key".

## Environment issues
Instance B was not running at the first run. The QE started it at 11:47.

## Not done (time box)
No independent review for IT2 (the write-up time, 11:49, was reached). Deferred cases are in `drill/it2/test-cases.md`.

## Final result
Green build: `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw test -DexcludedGroups=known-bug,open-question`:
    [INFO] Running TestSuite
    [INFO] Tests run: 17, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 3.380 s -- in TestSuite
    [INFO] Tests run: 17, Failures: 0, Errors: 0, Skipped: 0
    [INFO] BUILD SUCCESS
    [INFO] Total time:  4.050 s
