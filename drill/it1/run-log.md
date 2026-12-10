# IT1 run log – payload boundaries & validation
- Server: `libretranslate/libretranslate:v1.10.0 --load-only en,es,fr,de --char-limit 200 --batch-limit 3` on http://127.0.0.1:5001.
- JDK 21. The suite waits in `@BeforeSuite` until a real translation returns 200 (poll every 2 s, up to 300 s).

| Run | When | Command | Result |
|---|---|---|---|
| 1 | 2026-12-10 11:33 | `./mvnw test -Dgroups=it1,smoke` | 15 run, 14 pass, 1 fail (LIM-03) |
| 2 | 11:34 | `./mvnw test` (full suite) | 15 run, 14 pass, 1 fail (LIM-03, tagged open-question) |
| 3 | 11:34 | `./mvnw test -DexcludedGroups=known-bug,open-question` | 14 run, 14 pass, BUILD SUCCESS |
| 4 | 11:37 | `./mvnw test` after review fixes RV-1-01..04 | 15 run, 14 pass, 1 fail (LIM-03, open-question) |
| 5 | 11:37 | `./mvnw test -DexcludedGroups=known-bug,open-question` | 14 run, 14 pass, BUILD SUCCESS |
| 6 | 11:37 | `./mvnw test -Dgroups=p1` | 8 run, 8 pass |

15 = 9 cases, with VAL-01 expanding to 7 data-provider rows.

## Failures
| Test | Class | Root cause | Classification |
|---|---|---|---|
| LIM-03 `batchOverCharLimitInTotalIsRejected` | PayloadLimitTests | `--char-limit 200` is applied per batch item, not to the batch total: 3 × 100 chars returns 200 OK. A single 201-char text gets 400 `{"error":"Invalid request: request (201) exceeds text limit (200)"}` | Spec gap → Q-2, `open-question` |

Evidence (curl):
```
POST /translate {"q":["a"*100,"a"*100,"a"*100],"source":"en","target":"es"}  -> HTTP 200 {"translatedText":[...]}
POST /translate {"q":"a"*201,"source":"en","target":"es"}                     -> HTTP 400 {"error":"Invalid request: request (201) exceeds text limit (200)"}
```

## Open questions
- Q-2 Does `--char-limit` apply per text or per request? The docs say only "Set character limit", and the error text says "request (201) exceeds text limit". For a multi-tenant gateway, per-item counting lets one request carry `batchLimit × charLimit` characters (here 3 × 200 = 600). With `--batch-limit` at its default (no limit), a single request is unbounded. Recommendation: enforce the limit on the request total, or document it as per item.

## Test fixes
None.

## Environment issues
- Host port 5000 is taken by macOS AirPlay Receiver, so the SUT runs on 5001. Use `127.0.0.1`, not `localhost`.
- The first container on 5000 was `:latest`. It was replaced by `v1.10.0`.

## Final result
Green build: `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw test -DexcludedGroups=known-bug,open-question`:
    [INFO] Running TestSuite
    [INFO] Tests run: 14, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 2.763 s -- in TestSuite
    [INFO] Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
    [INFO] BUILD SUCCESS
    [INFO] Total time:  3.478 s
