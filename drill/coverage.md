# Coverage – final run 2026-12-10 11:49 (`./mvnw test`)
Time box: this file keeps sections 1, 2, 4 and 6 only.

## 1. Summary
- Requirements: 25. Covered by automated tests: 17. Out of scope or not covered: 8.
- Test cases: 14 designed, 14 automated (IT1 9, IT2 5). They run as 21 tests because VAL-01 has 7 rows and NEG-01 has 2 tests.
- Tests: 17 pass, 1 fail as known-bug (DEF-001), 2 fail as open-question (Q-7), 1 fail as open-question (Q-2), 0 unclassified.
- Defects: 1 Medium (DEF-001).

## 2. Traceability
| R | Requirement (short) | TC | Result | Defect/Q | Status |
|---|---|---|---|---|---|
| R-01 | /languages list | – | – | – | not covered (observed in recon only) |
| R-02 | --load-only restricts languages | VAL-01e | pass | – | covered |
| R-03 | translate 200 + translatedText | TR-01, LIM-01 | pass | – | covered |
| R-04 | auto detect | TR-02 | pass | – | covered |
| R-05 | batch array | TR-01, LIM-04 | pass | – | covered |
| R-06 | html keeps markup | – | – | – | designed in plan, deferred |
| R-07 | format enum | VAL-01f | pass | – | covered |
| R-08 | alternatives | – | – | – | not covered (recon F-1 observed) |
| R-09 | glossary | – | – | – | out of scope |
| R-10 | missing params → 400 | VAL-01a–c, g | pass | – | covered |
| R-11 | bad language → 400 | VAL-01d, e | pass | – | covered |
| R-12 | /detect list | TRN-01 | pass | – | covered |
| R-13 | translate_file → download | INT-01, NEG-01 (download) | pass / fail | DEF-001 | covered – failing (DEF) |
| R-14 | unsupported file type | NEG-01 (.exe) | pass | – | covered |
| R-15 | JSON + error shape | all | pass | – | covered |
| R-16 | /health | SMK-01 | pass | – | covered |
| R-17 | settings reflect config | SMK-01 | pass | – | covered |
| R-18 | limit flags enforced | → R-21, R-22 | | | covered via R-21/22 (req-limit cut) |
| R-19 | /suggest disabled | – | – | – | out of scope |
| R-20 | confidence 0..100 | TR-02, TRN-01 (schema) | pass | – | covered |
| R-21 | char limit N / N+1 | LIM-01, 02, 03 | pass, pass, fail | Q-2 | covered – open question |
| R-22 | batch limit N / N+1 | LIM-04, 05 | pass | – | covered |
| R-23 | req-limit 429 | – | – | – | not covered (cut, HG2) |
| R-24 | missing / invalid key refused | AUTH-01, 02 | fail (429, not 403) | Q-7 | covered – open question |
| R-25 | settings report limits | SMK-01 | pass | – | covered |

## 4. Gaps
| Gap | Priority | Recommendation |
|---|---|---|
| R-23 rate limit 429, and limits shared across replicas | P1 | Dedicated instance plus a 2-replica setup with Redis |
| Valid API key path | P1 | A seeded keys DB or a key-management API |
| R-06 html, R-08 alternatives (duplicate seen in recon), R-01 languages contract | P2 | Next iteration |
| Malformed JSON, wrong types, wrong method, multi-byte at the boundary | P2 | Next iteration |
| IT2 not independently reviewed | P2 | Run qe-reviewer on PR #2 |

## 6. Deliverables
| D | Status | Where |
|---|---|---|
| D-1 test script (enterprise gap) | done | `src/test`, PR #1 and #2 |
| D-2 environment and run steps, init time | done | README "Environment and how to run" |
| D-3 production deployment | done | README brief |
| D-4 testability | done | README brief |
| D-5 CI/CD | done | README brief |
| D-6 troubleshooting 500s | done | README brief |
| D-7 execution proof | done | README "Execution proof" |
| D-8 ≥3 incremental commits | done | 6 commits on the branches plus merges |
| D-9 public AI chat link | missing – the candidate supplies it | – |
| D-10 README (approach, run, results, defects) | done | README |

## Quality statement
- Payload limits and input validation on `/translate` behave consistently, with clean 400 `{"error"}` responses. One exception: the char limit is not enforced across a batch (Q-2).
- Key enforcement does refuse unauthenticated calls, but with a misleading 429 (Q-7).
- File downloads 500 for unknown names (DEF-001), and that will surface as intermittent 500s behind a multi-replica load balancer.
- Not yet trustworthy: rate limiting and any shared-state behaviour across replicas. None of it is tested yet, and it should come next.
