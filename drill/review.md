# Reviews

## IT1 review – 2026-12-10 – Approve with comments
Scope: `qe/it1-payload-boundaries` vs `main`, PR #1; reviewed `src/test/java/com/qa/api/tests/*` (4 classes), `BaseApiTest`, `TranslateRequests`, `LibreTranslateClient`, `ApiActions`, `TestConfig`, schemas, `drill/it1/*`, `drill/defects.md`, `drill/recon.md`, `input/task.md`, `/spec` · Verified by running: partial – Maven suite not run (time box); SUT answers on 127.0.0.1:5001; Q-2 reproduced with curl (3 × 100-char batch → HTTP 200); `/spec` confirmed 400 "Invalid request" and `format` enum `[text, html]`.

| ID | Severity | Effort | Area | File:line | Finding | Suggestion |
|---|---|---|---|---|---|---|
| RV-1-01 | minor | S | Traceability / priority | InputValidationTests.java:25-26 | VAL-01 rows b, c, e, f, g are approved as P2, but every row runs under `p1`, so a `-Dgroups=p1` run overstates the P1 scope. | Split into two data providers (P1: a, d; P2: b, c, e, f, g) or two `@Test` methods with the right group. |
| RV-1-02 | minor | S | Expected results (R-15) | PayloadLimitTests.java:18-19, 38-39; TranslateContractTests.java:35 | The plan maps R-15 (content type) to "all", but LIM-01, LIM-04 and TR-02 do not check `contentType("application/json")`. TR-01 and `assertError400` do. | Add `.contentType("application/json")` to those three, or put it in a shared `assertSuccess200` helper next to `assertError400`. |
| RV-1-03 | minor | S | Evidence | BaseApiTest.java:40-44 | `assertError400` relies on `enableLoggingOfRequestAndResponseIfValidationFails` for evidence. That goes to stdout, not into the TestNG failure message, so the surefire report for a VAL-01 row shows only the row label and the matcher mismatch. | Accept for now, or check the status with AssertJ using `r.asString()` in the message. |
| RV-1-04 | minor | S | Data conventions | TranslateContractTests.java:33 | The French sentence for TR-02 is a literal in the test, and `TestData` already exists for fixed data. | Move it to `TestData` (e.g. `FRENCH_SENTENCE`). |
| RV-1-05 | nit | S | Assertion strength | TranslateContractTests.java:27 | TR-01 batch: `hasSize(2)` is the only explicit item check. Non-empty strings come only from the schema `minLength`, so they rely on the schema staying strict. Mutation check: drop `minLength` from `translate-success.json` and an empty item passes. | Add `allSatisfy(s -> assertThat(s).isNotBlank())`, or leave as is and note that the schema is the oracle. |
| RV-1-06 | nit | S | Documentation | drill/defects.md:2 | Spec gaps are not supposed to appear in `defects.md`. The line only points to Q-2, which helps the reader. Ids use `Q-2`, while the convention is `Q-NN`. | Rename to `Q-02` in all files for consistency; keep the pointer or remove it. |
| RV-1-07 | nit | M | Framework | src/main/java/com/qa/api/app/AppLauncher.java, client/Auth.java, Tokens.java | Scaffold code for a JAR-launched app and auth that this Docker SUT does not use. It adds noise to the PR. | Remove it, or leave it for a later iteration (API keys). |

Checks that passed: all 9 approved cases are implemented with ids in their descriptions, and nothing outside them was added. Expected results match the approved table: 400 plus the error schema with non-empty `error`, N accepted and N+1 rejected, array size == batchLimit, `fr` with confidence 0–100. Limits come from config. The LIM-03 precondition is asserted. There are no sleeps, the poller reads interval and timeout from config, the data is generated and unique, and there is no shared state. The client returns `Response` with one method per endpoint and has no assertions. `[spec]` sources match `/spec` (400 "Invalid request", `format` enum text/html). The status codes for limits and per-row codes are labelled `[assumption]`, not presented as spec.

**Defects check:** no DEF entries. The LIM-03 / Q-2 classification as a spec gap is correct: the docs say only "Set character limit" and the case was approved as `[assumption: Q-2]`. Reproduced: 3 × 100 chars → HTTP 200. The test carries `open-question` and fails as expected, so it can fail.
**Gaps for later:** char limit on `/detect` and `/translate_file`; multi-byte characters at the boundary (emoji counted as 1 or 2); malformed JSON and wrong types (`q` = number, `q` = array of non-strings); `form-data` requests (the spec declares `in: formData`, but every test sends JSON); a case for `source` not loaded (only `target` is covered); a batch with an empty item `["a", ""]`; `charLimit` -1 (no limit) behaviour; 429 and API keys.
**Resolution:** _(filled in after HG4)_

## Resolution
QE decision at HG4, 11:35: apply RV-1-01..04.
- RV-1-01 fixed. VAL-01 is split into P1 rows (a, d) and P2 rows (b, c, e, f, g). A `-Dgroups=p1` run now executes 8 tests.
- RV-1-02 fixed. A new `assertSuccess200` helper checks status, `application/json` and the success schema; it is used in LIM-01, LIM-04 and TR-02.
- RV-1-03 fixed. Status is now asserted with AssertJ, and the response body goes into the failure message (`assertError400` / `assertSuccess200`).
- RV-1-04 fixed. The French sentence moved to `TestData.FRENCH_SENTENCE`.
- RV-1-05..07 (nits) not applied.

Rerun at 11:37:
- Full suite: 15 run, 14 pass, 1 open-question (LIM-03).
- Green build: 14/14.
